use anyhow::Result;
use log::{debug, info, warn};
use std::collections::{BTreeSet, HashMap, HashSet};
use std::fs;
use std::path::{Path, PathBuf};

use crate::supercall::{
    KP_AVC_OP_ADD_ATTR, KP_AVC_OP_ADD_RULES, KP_AVC_OP_ADD_VTYPE, KP_AVC_OP_CLEAR,
    KP_AVC_OP_RESOLVE_CLASS, KP_AVC_OP_RESOLVE_PERM, KP_AVC_OP_STATS, KP_AVC_RULE_F_SRC_ATTR,
    KP_AVC_RULE_F_TGT_ATTR, KP_AVC_RULE_F_TGT_SELF, KpAvcRule, sc_avc_policy,
};

const SELINUX_POLICY_PATH: &str = "/sys/fs/selinux/policy";
const MAX_RULES_BATCH: usize = 256;

/// Minimal bare-root IPC rules for avc_mode (0 virtual types):
/// Privileged root/apd daemons run in `u:r:init:s0` with kernel-side
/// `ext->sel_allow = 1`, so outbound checks are already allowed by the
/// per-task hook; these rules only cover inbound/IPC checks from
/// `servicemanager` and `domain` so `su` / `pm` / `am` / PTY work cleanly
/// even with zero modules or sepolicy rules loaded.
const BASE_ROOT_AVC_RULES: &str = r#"
allow { servicemanager vndservicemanager hwservicemanager } init dir search
allow { servicemanager vndservicemanager hwservicemanager } init file { open read map }
allow { servicemanager vndservicemanager hwservicemanager } init process getattr
allow domain init binder { call transfer }
allow domain init process sigchld
allow domain init fd use
allow domain init fifo_file { write read open getattr }
allow domain init unix_stream_socket { read write getopt setopt shutdown }
allow netd init { tcp_socket udp_socket rawip_socket icmp_socket } { read write getattr getopt setopt }
"#;

/// Magisk compatibility rules (virtual types + kernel file access),
/// loaded on demand only when module `sepolicy.rule` files or explicit
/// `magiskpolicy --magisk` rules are applied.
const MODULE_MAGISK_AVC_RULES: &str = r#"
type magisk_file file_type
typeattribute magisk_file mlstrustedobject
type magisk_log_file file_type
typeattribute magisk_log_file mlstrustedobject
allow * magisk_file file *
allow * magisk_file dir *
allow * magisk_file fifo_file *
allow * magisk_file chr_file *
allow * magisk_file lnk_file *
allow * magisk_file sock_file *
allow kernel adb_data_file file *
allow kernel { fs_type dev_type file_type } file { read write }
"#;

fn fnv1a64(s: &str) -> u64 {
    let mut h: u64 = 0xcbf29ce484222325;
    for &b in s.as_bytes() {
        h ^= b as u64;
        h = h.wrapping_mul(0x100000001b3);
    }
    if h == 0 { 1 } else { h }
}

struct ClassDb<'a> {
    superkey: Option<&'a str>,
    classes: HashMap<String, Option<u16>>,
    perms: HashMap<(u16, String), Option<u32>>,
}

impl<'a> ClassDb<'a> {
    fn new(superkey: Option<&'a str>) -> Self {
        Self {
            superkey,
            classes: HashMap::new(),
            perms: HashMap::new(),
        }
    }

    fn resolve_class(&mut self, class_name: &str) -> Option<u16> {
        if let Some(&cached) = self.classes.get(class_name) {
            return cached;
        }
        let val = std::ffi::CString::new(class_name).ok().and_then(|c| {
            let rc = sc_avc_policy(
                self.superkey,
                KP_AVC_OP_RESOLVE_CLASS,
                c.as_ptr() as libc::c_long,
                0,
                0,
            );
            if rc > 0 && rc <= u16::MAX as libc::c_long {
                Some(rc as u16)
            } else {
                debug!("avc_policy: unknown kernel secclass '{class_name}' (rc={rc})");
                None
            }
        });
        self.classes.insert(class_name.to_string(), val);
        val
    }

    fn resolve_perm(&mut self, tclass: u16, perm_name: &str) -> Option<u32> {
        let key = (tclass, perm_name.to_string());
        if let Some(&cached) = self.perms.get(&key) {
            return cached;
        }
        let val = std::ffi::CString::new(perm_name).ok().and_then(|c| {
            let rc = sc_avc_policy(
                self.superkey,
                KP_AVC_OP_RESOLVE_PERM,
                tclass as libc::c_long,
                c.as_ptr() as libc::c_long,
                0,
            );
            if (1..=32).contains(&rc) {
                Some(1u32 << ((rc as u32) - 1))
            } else {
                debug!("avc_policy: unknown kernel perm '{perm_name}' for class {tclass} (rc={rc})");
                None
            }
        });
        self.perms.insert(key, val);
        val
    }

    fn resolve(&mut self, class_name: &str, perm_names: &[String]) -> Option<(u16, u32)> {
        if class_name == "*" {
            return Some((0, u32::MAX));
        }
        let tclass = self.resolve_class(class_name)?;
        let mut mask = 0u32;
        for p in perm_names {
            if p == "*" {
                mask = u32::MAX;
                break;
            }
            if let Some(bit) = self.resolve_perm(tclass, p) {
                mask |= bit;
            }
        }
        if mask == 0 {
            return None;
        }
        Some((tclass, mask))
    }
}

struct StockTypeDb {
    types: HashSet<String>,
    attrs: HashSet<String>,
    attr_members: HashMap<String, BTreeSet<String>>,
}

impl StockTypeDb {
    #[cfg(any(target_os = "android", target_os = "linux"))]
    fn load() -> Self {
        use std::ffi::CString;
        use std::io::Read;
        use std::os::fd::FromRawFd;

        unsafe extern "C" {
            fn sepol_db_from_file(path: *const libc::c_char) -> *mut libc::c_void;
            fn sepol_db_free(db: *mut libc::c_void);
            fn sepol_print_types(db: *mut libc::c_void, attributes: libc::c_int);
        }

        let mut db = Self {
            types: HashSet::new(),
            attrs: HashSet::new(),
            attr_members: HashMap::new(),
        };

        let mut fds = [0i32; 2];
        if unsafe { libc::pipe(fds.as_mut_ptr()) } != 0 {
            warn!("avc_policy: pipe() failed");
            return db;
        }

        unsafe {
            libc::fflush(std::ptr::null_mut());
        }
        let pid = unsafe { libc::fork() };
        if pid < 0 {
            unsafe {
                libc::close(fds[0]);
                libc::close(fds[1]);
            }
            warn!("avc_policy: fork() failed");
            return db;
        }

        if pid == 0 {
            unsafe {
                libc::close(fds[0]);
                libc::dup2(fds[1], libc::STDOUT_FILENO);
                libc::close(fds[1]);
                if let Ok(cpath) = CString::new(SELINUX_POLICY_PATH) {
                    let pol = sepol_db_from_file(cpath.as_ptr());
                    if !pol.is_null() {
                        sepol_print_types(pol, 1);
                        sepol_print_types(pol, 0);
                        libc::fflush(std::ptr::null_mut());
                        sepol_db_free(pol);
                    }
                }
                libc::_exit(0);
            }
        }

        unsafe {
            libc::close(fds[1]);
        }
        let mut output = String::new();
        let mut reader = unsafe { fs::File::from_raw_fd(fds[0]) };
        let _ = reader.read_to_string(&mut output);
        drop(reader);

        let mut status = 0i32;
        unsafe {
            libc::waitpid(pid, &mut status, 0);
        }

        for line in output.lines() {
            let line = line.trim();
            if let Some(attr) = line.strip_prefix("attribute ") {
                let attr = attr.trim();
                if !attr.is_empty() {
                    db.attrs.insert(attr.to_string());
                }
            } else if let Some(rest) = line.strip_prefix("type ") {
                let mut parts = rest.splitn(2, '{');
                let tname = parts.next().unwrap_or("").trim();
                if tname.is_empty() {
                    continue;
                }
                db.types.insert(tname.to_string());
                if let Some(attr_part) = parts.next() {
                    let attr_part = attr_part.trim_end_matches('}').trim();
                    for attr in attr_part.split_whitespace() {
                        db.attrs.insert(attr.to_string());
                        db.attr_members
                            .entry(attr.to_string())
                            .or_default()
                            .insert(tname.to_string());
                    }
                }
            }
        }

        info!(
            "avc_policy: indexed stock policy ({} types, {} attributes)",
            db.types.len(),
            db.attrs.len()
        );
        db
    }

    #[cfg(not(any(target_os = "android", target_os = "linux")))]
    fn load() -> Self {
        Self {
            types: HashSet::new(),
            attrs: HashSet::new(),
            attr_members: HashMap::new(),
        }
    }
}

/// Tokenize a single policy statement, grouping `{ a b c }` into one token list.
fn tokenize_statement(stmt: &str) -> Vec<Vec<String>> {
    let mut groups: Vec<Vec<String>> = Vec::new();
    let bytes = stmt.as_bytes();
    let mut i = 0;
    let n = bytes.len();

    while i < n {
        while i < n && bytes[i].is_ascii_whitespace() {
            i += 1;
        }
        if i >= n {
            break;
        }
        if bytes[i] == b'{' {
            i += 1;
            let mut items = Vec::new();
            while i < n && bytes[i] != b'}' {
                while i < n && bytes[i].is_ascii_whitespace() {
                    i += 1;
                }
                if i >= n || bytes[i] == b'}' {
                    break;
                }
                let start = i;
                while i < n && !bytes[i].is_ascii_whitespace() && bytes[i] != b'}' {
                    i += 1;
                }
                if i > start {
                    items.push(stmt[start..i].to_string());
                }
            }
            if i < n && bytes[i] == b'}' {
                i += 1;
            }
            if !items.is_empty() {
                groups.push(items);
            }
        } else {
            let start = i;
            while i < n && !bytes[i].is_ascii_whitespace() && bytes[i] != b'{' && bytes[i] != b'}'
            {
                i += 1;
            }
            if i > start {
                groups.push(vec![stmt[start..i].to_string()]);
            }
        }
    }

    groups
}

struct ParsedAllow {
    srcs: Vec<String>,
    tgts: Vec<String>,
    classes: Vec<String>,
    perms: Vec<String>,
}

struct Compiler {
    vtypes: BTreeSet<String>,
    extra_attr_members: HashMap<String, BTreeSet<String>>,
    allows: Vec<ParsedAllow>,
}

impl Compiler {
    fn new() -> Self {
        Self {
            vtypes: BTreeSet::new(),
            extra_attr_members: HashMap::new(),
            allows: Vec::new(),
        }
    }

    fn feed_text(&mut self, text: &str) {
        for raw_line in text.lines() {
            let line = match raw_line.find('#') {
                Some(idx) => &raw_line[..idx],
                None => raw_line,
            };
            for stmt in line.split(';') {
                let stmt = stmt.trim();
                if stmt.is_empty() {
                    continue;
                }
                self.feed_statement(stmt);
            }
        }
    }

    fn feed_statement(&mut self, stmt: &str) {
        let mut tokens = tokenize_statement(stmt);
        if tokens.is_empty() || tokens[0].len() != 1 {
            return;
        }
        let op = tokens[0][0].as_str();
        match op {
            "type" | "create" => {
                if tokens.len() < 2 {
                    return;
                }
                for tname in &tokens[1] {
                    if !tname.is_empty() && tname != "*" {
                        self.vtypes.insert(tname.clone());
                        for attr_group in tokens.iter().skip(2) {
                            for attr in attr_group {
                                self.extra_attr_members
                                    .entry(attr.clone())
                                    .or_default()
                                    .insert(tname.clone());
                            }
                        }
                    }
                }
            }
            "typeattribute" | "attradd" => {
                if tokens.len() < 3 {
                    return;
                }
                for tname in &tokens[1] {
                    for attr_group in tokens.iter().skip(2) {
                        for attr in attr_group {
                            self.extra_attr_members
                                .entry(attr.clone())
                                .or_default()
                                .insert(tname.clone());
                        }
                    }
                }
            }
            "permissive" => {
                if tokens.len() < 2 {
                    return;
                }
                let mut srcs = Vec::new();
                for group in tokens.iter().skip(1) {
                    srcs.extend(group.iter().cloned());
                }
                if !srcs.is_empty() {
                    self.allows.push(ParsedAllow {
                        srcs,
                        tgts: vec!["*".to_string()],
                        classes: vec!["*".to_string()],
                        perms: vec!["*".to_string()],
                    });
                }
            }
            "allow" => {
                // Support both `allow src tgt class perms` (5 groups)
                // and `allow src tgt:class perms` (4 groups).
                if tokens.len() == 4 && tokens[2].len() == 1 && tokens[2][0].contains(':') {
                    let combined = tokens[2][0].clone();
                    if let Some((t, c)) = combined.split_once(':') {
                        tokens[2] = vec![t.to_string()];
                        tokens.insert(3, vec![c.to_string()]);
                    }
                }
                if tokens.len() < 5 {
                    return;
                }
                self.allows.push(ParsedAllow {
                    srcs: tokens[1].clone(),
                    tgts: tokens[2].clone(),
                    classes: tokens[3].clone(),
                    perms: tokens[4].clone(),
                });
            }
            _ => {
                debug!("avc_policy: ignoring unsupported statement '{stmt}'");
            }
        }
    }

    fn apply(self, superkey: Option<&str>, clear_first: bool) -> Result<()> {
        if clear_first {
            let rc = sc_avc_policy(superkey, KP_AVC_OP_CLEAR, 0, 0, 0);
            if rc < 0 {
                warn!("avc_policy: KP_AVC_OP_CLEAR returned {rc}");
            }
        }

        if self.vtypes.is_empty() && self.allows.is_empty() {
            return Ok(());
        }

        let mut class_db = ClassDb::new(superkey);
        let mut stock_db = StockTypeDb::load();

        // Merge module typeattribute additions into stock_db.attr_members
        for (attr, members) in &self.extra_attr_members {
            stock_db.attrs.insert(attr.clone());
            let entry = stock_db.attr_members.entry(attr.clone()).or_default();
            for m in members {
                entry.insert(m.clone());
            }
        }

        // Register virtual types (types declared by modules that don't exist in stock policy)
        let mut reg_vtypes = 0usize;
        for vt in &self.vtypes {
            if stock_db.types.contains(vt) {
                continue;
            }
            if let Ok(cname) = std::ffi::CString::new(vt.as_str()) {
                let rc = sc_avc_policy(
                    superkey,
                    KP_AVC_OP_ADD_VTYPE,
                    cname.as_ptr() as libc::c_long,
                    0,
                    0,
                );
                if rc == 0 {
                    reg_vtypes += 1;
                } else {
                    warn!("avc_policy: failed to register vtype '{vt}': {rc}");
                }
            }
        }

        // Helper to lazily upload referenced attributes to the kernel
        let mut uploaded_attrs: HashMap<String, u64> = HashMap::new();
        let mut ensure_attr = |attr_name: &str| -> Option<u64> {
            if let Some(&idx) = uploaded_attrs.get(attr_name) {
                return Some(idx);
            }
            let members = stock_db.attr_members.get(attr_name)?;
            if members.is_empty() {
                return None;
            }
            let hashes: Vec<u64> = members.iter().map(|m| fnv1a64(m)).collect();
            let rc = sc_avc_policy(
                superkey,
                KP_AVC_OP_ADD_ATTR,
                fnv1a64(attr_name) as libc::c_long,
                hashes.as_ptr() as libc::c_long,
                hashes.len() as libc::c_long,
            );
            if rc < 0 {
                warn!(
                    "avc_policy: failed to upload attr '{attr_name}' ({} members): {rc}",
                    hashes.len()
                );
                return None;
            }
            let idx = rc as u64;
            uploaded_attrs.insert(attr_name.to_string(), idx);
            Some(idx)
        };

        let mut rules: Vec<KpAvcRule> = Vec::new();
        for allow in &self.allows {
            for cls in &allow.classes {
                let Some((tclass, perms)) = class_db.resolve(cls, &allow.perms) else {
                    continue;
                };
                for src in &allow.srcs {
                    let src_eff = if src == "magisk" && !stock_db.types.contains("magisk") {
                        "init"
                    } else {
                        src.as_str()
                    };
                    let (src_val, src_flag) = if src_eff == "*" {
                        (0u64, 0u8)
                    } else if !stock_db.types.contains(src_eff)
                        && !self.vtypes.contains(src_eff)
                        && stock_db.attrs.contains(src_eff)
                    {
                        let Some(idx) = ensure_attr(src_eff) else {
                            continue;
                        };
                        (idx, KP_AVC_RULE_F_SRC_ATTR)
                    } else {
                        (fnv1a64(src_eff), 0u8)
                    };

                    for tgt in &allow.tgts {
                        let tgt_eff = if tgt == "magisk" && !stock_db.types.contains("magisk") {
                            "init"
                        } else {
                            tgt.as_str()
                        };
                        let (tgt_val, tgt_flag) = if tgt_eff == "*" {
                            (0u64, 0u8)
                        } else if tgt_eff == "self" {
                            (0u64, KP_AVC_RULE_F_TGT_SELF)
                        } else if !stock_db.types.contains(tgt_eff)
                            && !self.vtypes.contains(tgt_eff)
                            && stock_db.attrs.contains(tgt_eff)
                        {
                            let Some(idx) = ensure_attr(tgt_eff) else {
                                continue;
                            };
                            (idx, KP_AVC_RULE_F_TGT_ATTR)
                        } else {
                            (fnv1a64(tgt_eff), 0u8)
                        };

                        rules.push(KpAvcRule {
                            src: src_val,
                            tgt: tgt_val,
                            perms,
                            tclass,
                            flags: src_flag | tgt_flag,
                            reserved: 0,
                        });
                    }
                }
            }
        }

        let mut total_added = 0usize;
        for chunk in rules.chunks(MAX_RULES_BATCH) {
            let rc = sc_avc_policy(
                superkey,
                KP_AVC_OP_ADD_RULES,
                chunk.as_ptr() as libc::c_long,
                chunk.len() as libc::c_long,
                0,
            );
            if rc < 0 {
                warn!("avc_policy: KP_AVC_OP_ADD_RULES failed: {rc}");
            } else {
                total_added += rc as usize;
            }
        }

        let stats = sc_avc_policy(superkey, KP_AVC_OP_STATS, 0, 0, 0);
        info!(
            "avc_policy: applied vtypes={reg_vtypes} attrs={} rules={total_added} (kernel stats=0x{stats:x})",
            uploaded_attrs.len()
        );
        Ok(())
    }
}

pub fn load_module_rule_files(files: &[PathBuf], superkey: Option<&str>) -> Result<()> {
    if files.is_empty() {
        return Ok(());
    }
    let mut compiler = Compiler::new();
    info!("avc_policy: loading module Magisk compatibility rules + {} rule file(s)", files.len());
    compiler.feed_text(MODULE_MAGISK_AVC_RULES);
    for file in files {
        match fs::read_to_string(file) {
            Ok(content) => {
                info!("avc_policy: parsing {}", file.display());
                compiler.feed_text(&content);
            }
            Err(e) => {
                warn!("avc_policy: failed to read {}: {e}", file.display());
            }
        }
    }
    compiler.apply(superkey, false)
}

pub fn init_base_root_rules(superkey: Option<&str>) -> Result<()> {
    let mut compiler = Compiler::new();
    info!("avc_policy: loading minimal base root IPC rules (initial clear)");
    compiler.feed_text(BASE_ROOT_AVC_RULES);
    compiler.apply(superkey, true)
}

pub fn apply_base_root_rules(superkey: Option<&str>) -> Result<()> {
    let mut compiler = Compiler::new();
    info!("avc_policy: loading minimal base root IPC rules");
    compiler.feed_text(BASE_ROOT_AVC_RULES);
    compiler.apply(superkey, false)
}

pub fn apply_live_statements(
    include_magisk: bool,
    files: &[PathBuf],
    statements: &[String],
    superkey: Option<&str>,
) -> Result<()> {
    let mut compiler = Compiler::new();
    let mut need_module_compat = include_magisk;
    let mut file_contents = Vec::with_capacity(files.len());
    for file in files {
        if let Ok(content) = fs::read_to_string(file) {
            if !need_module_compat
                && (content.contains("magisk_file") || content.contains("magisk_log_file"))
            {
                need_module_compat = true;
            }
            file_contents.push(content);
        }
    }
    if !need_module_compat {
        for stmt in statements {
            if stmt.contains("magisk_file") || stmt.contains("magisk_log_file") {
                need_module_compat = true;
                break;
            }
        }
    }
    if include_magisk {
        compiler.feed_text(BASE_ROOT_AVC_RULES);
    }
    if need_module_compat {
        compiler.feed_text(MODULE_MAGISK_AVC_RULES);
    }
    for content in &file_contents {
        compiler.feed_text(content);
    }
    for stmt in statements {
        compiler.feed_text(stmt);
    }
    compiler.apply(superkey, false)
}

pub fn collect_active_module_rule_files(modules_dir: &Path) -> Vec<PathBuf> {
    let mut files = Vec::new();
    let Ok(dir) = fs::read_dir(modules_dir) else {
        return files;
    };
    for entry in dir.flatten() {
        let path = entry.path();
        if !path.is_dir() {
            continue;
        }
        if path.join(crate::defs::DISABLE_FILE_NAME).exists()
            || path.join(crate::defs::REMOVE_FILE_NAME).exists()
        {
            continue;
        }
        let rule_file = path.join("sepolicy.rule");
        if rule_file.exists() {
            files.push(rule_file);
        }
    }
    files
}
