use std::{
    collections::{HashMap, HashSet},
    fs::{self, File, OpenOptions},
    io,
    os::unix::io::AsRawFd,
    thread,
    time::Duration,
};

use log::{info, warn};
use serde::{Deserialize, Serialize};

#[derive(Deserialize, Serialize, Clone)]
pub struct PackageConfig {
    pub pkg: String,
    pub exclude: i32,
    pub allow: i32,
    pub uid: i32,
    pub to_uid: i32,
    pub sctx: String,
}

pub struct PackageConfigRead {
    pub configs: Vec<PackageConfig>,
    pub valid: bool,
}

fn strip_bom(s: &str) -> &str {
    s.trim_start_matches('\u{FEFF}')
}

const PER_USER_RANGE: i32 = 100_000;
const HEADER: [&str; 6] = ["pkg", "exclude", "allow", "uid", "to_uid", "sctx"];

fn is_header_record(record: &csv::StringRecord) -> bool {
    if record.len() != HEADER.len() {
        return false;
    }
    record.iter().enumerate().all(|(i, field)| {
        let field = field.trim();
        let field = if i == 0 { strip_bom(field) } else { field };
        field == HEADER[i]
    })
}

fn is_blank_record(record: &csv::StringRecord) -> bool {
    record.len() == 1
        && !record[0].is_empty()
        && record[0].bytes().all(|c| matches!(c, b' ' | b'\t'))
}

fn is_package_name(name: &str) -> bool {
    !name.is_empty()
        && name
            .bytes()
            .all(|c| c.is_ascii_alphanumeric() || matches!(c, b'.' | b'_'))
}

fn is_complete_context(sctx: &str) -> bool {
    let mut fields = sctx.split(':');
    sctx.len() < crate::supercall::SUPERCALL_SCONTEXT_LEN
        && (0..3).all(|_| fields.next().is_some_and(|field| !field.is_empty()))
        && fields
            .next()
            .is_some_and(|level| level.starts_with('s') && level.len() > 1)
}

pub fn read_ap_package_config_validated() -> PackageConfigRead {
    let max_retry = 5;
    for _ in 0..max_retry {
        let file = match File::open("/data/adb/ap/package_config") {
            Ok(file) => file,
            Err(e) => {
                warn!("Error opening file: {}", e);
                thread::sleep(Duration::from_secs(1));
                continue;
            }
        };

        // has_headers(false): the app and apd both emit a header line, but
        // older tools / manual edits may leave the file headerless. With the
        // default has_headers(true) a headerless file would silently swallow
        // its first grant row, so parse every row and skip the literal header
        // by content instead. The header must be detected on the raw
        // StringRecord: deserializing it into PackageConfig (i32 fields)
        // would always fail with `invalid digit` before any content check.
        let mut reader = csv::ReaderBuilder::new()
            .has_headers(false)
            .flexible(true)
            .from_reader(file);
        let mut package_configs = Vec::new();
        let mut uids = HashSet::new();
        let mut success = true;

        for record in reader.records() {
            let mut record = match record {
                Ok(record) => record,
                Err(e) => {
                    warn!("Error reading CSV record: {}", e);
                    success = false;
                    break;
                }
            };
            if is_blank_record(&record) {
                continue;
            }
            if record.len() != HEADER.len()
                || record
                    .iter()
                    .any(|field| field.contains(['\0', '\r', '\n']))
            {
                warn!("Invalid package_config row");
                success = false;
                break;
            }
            record.trim();
            if is_header_record(&record) {
                continue;
            }
            match record.deserialize::<PackageConfig>(None) {
                Ok(mut config) => {
                    // A hand-edited file may carry a UTF-8 BOM on the first
                    // data row; strip it so pkg matching / retain() works.
                    if config.pkg.starts_with('\u{FEFF}') {
                        config.pkg = strip_bom(&config.pkg).to_owned();
                    }
                    if !is_package_name(&config.pkg)
                        || config.uid < 0
                        || config.to_uid < 0
                        || !matches!((config.allow, config.exclude), (0, 0) | (1, 0) | (0, 1))
                        || !is_complete_context(&config.sctx)
                        || !uids.insert(config.uid)
                    {
                        warn!("Invalid or duplicate package_config record");
                        success = false;
                        break;
                    }
                    package_configs.push(config)
                }
                Err(e) => {
                    warn!("Error deserializing record: {}", e);
                    success = false;
                    break;
                }
            }
        }

        if success {
            return PackageConfigRead {
                configs: package_configs,
                valid: true,
            };
        }
        thread::sleep(Duration::from_secs(1));
    }
    PackageConfigRead {
        configs: Vec::new(),
        valid: false,
    }
}

#[allow(dead_code)]
pub fn read_ap_package_config() -> Vec<PackageConfig> {
    read_ap_package_config_validated().configs
}

pub fn write_ap_package_config(package_configs: &[PackageConfig]) -> io::Result<()> {
    let max_retry = 5;
    for _ in 0..max_retry {
        let temp_path = "/data/adb/ap/package_config.tmp";
        let file = match File::create(temp_path) {
            Ok(file) => file,
            Err(e) => {
                warn!("Error creating temp file: {}", e);
                thread::sleep(Duration::from_secs(1));
                continue;
            }
        };

        let mut writer = csv::WriterBuilder::new()
            .has_headers(false)
            .from_writer(file);
        let mut success = true;

        if let Err(e) = writer.write_record(HEADER) {
            warn!("Error serializing header: {}", e);
            success = false;
        }

        if success {
            for config in package_configs {
                if let Err(e) = writer.serialize(config) {
                    warn!("Error serializing record: {}", e);
                    success = false;
                    break;
                }
            }
        }

        if !success {
            thread::sleep(Duration::from_secs(1));
            continue;
        }

        if let Err(e) = writer.flush() {
            warn!("Error flushing writer: {}", e);
            thread::sleep(Duration::from_secs(1));
            continue;
        }

        if let Err(e) = writer.get_ref().sync_all() {
            warn!("Error syncing temp file: {}", e);
            thread::sleep(Duration::from_secs(1));
            continue;
        }

        if let Err(e) = std::fs::rename(temp_path, "/data/adb/ap/package_config") {
            warn!("Error renaming temp file: {}", e);
            thread::sleep(Duration::from_secs(1));
            continue;
        }
        return Ok(());
    }
    Err(io::Error::other("Failed after max retries"))
}

struct PackageConfigLock(File);

impl PackageConfigLock {
    fn acquire() -> io::Result<Self> {
        let file = OpenOptions::new()
            .read(true)
            .write(true)
            .create(true)
            .truncate(false)
            .open("/data/adb/ap/package_config.lock")?;
        let fl = libc::flock {
            l_type: libc::F_WRLCK as i16,
            l_whence: libc::SEEK_SET as i16,
            l_start: 0,
            l_len: 0,
            l_pid: 0,
        };
        if unsafe { libc::fcntl(file.as_raw_fd(), libc::F_SETLKW, &fl) } != 0 {
            return Err(io::Error::last_os_error());
        }
        Ok(Self(file))
    }
}

impl Drop for PackageConfigLock {
    fn drop(&mut self) {
        let fl = libc::flock {
            l_type: libc::F_UNLCK as i16,
            l_whence: libc::SEEK_SET as i16,
            l_start: 0,
            l_len: 0,
            l_pid: 0,
        };
        unsafe { libc::fcntl(self.0.as_raw_fd(), libc::F_SETLK, &fl) };
    }
}

fn parse_packages_list(list: &str) -> io::Result<HashMap<&str, i32>> {
    if !list.ends_with('\n') {
        return Err(io::Error::new(
            io::ErrorKind::InvalidData,
            "Empty or truncated packages.list",
        ));
    }

    let mut packages = HashMap::new();
    for (i, line) in list.lines().enumerate() {
        let invalid = || {
            io::Error::new(
                io::ErrorKind::InvalidData,
                format!("Invalid packages.list entry at line {}", i + 1),
            )
        };
        let mut fields = line.split_ascii_whitespace();
        let pkg = fields.next().ok_or_else(invalid)?;
        let uid = fields
            .next()
            .ok_or_else(invalid)?
            .parse::<i32>()
            .map_err(|_| invalid())?;
        if !is_package_name(pkg)
            || uid < 0
            || !matches!(fields.next(), Some("0" | "1"))
            || fields.take(3).count() != 3
            || packages.insert(pkg, uid % PER_USER_RANGE).is_some()
        {
            return Err(invalid());
        }
    }
    Ok(packages)
}

pub struct SyncedPackageConfig {
    pub configs: Vec<PackageConfig>,
    _lock: PackageConfigLock,
}

pub fn synchronize_package_uid() -> io::Result<SyncedPackageConfig> {
    info!("[synchronize_package_uid] Start synchronizing root list with system packages...");

    let max_retry = 5;
    for _ in 0..max_retry {
        let lock = PackageConfigLock::acquire()?;
        let list = match fs::read_to_string("/data/system/packages.list") {
            Ok(list) => list,
            Err(e) => {
                drop(lock);
                warn!("Error reading packages.list: {}", e);
                thread::sleep(Duration::from_secs(1));
                continue;
            }
        };
        let packages = parse_packages_list(&list)?;
        let read = read_ap_package_config_validated();
        if !read.valid {
            return Err(io::Error::other("package_config is unreadable"));
        }
        let mut configs = read.configs;
        let original_len = configs.len();
        configs.retain(|config| {
            packages.get(config.pkg.as_str()).copied() == Some(config.uid % PER_USER_RANGE)
        });
        if configs.len() != original_len {
            write_ap_package_config(&configs)?;
            info!(
                "Removed {} stale package configurations",
                original_len - configs.len()
            );
        }
        return Ok(SyncedPackageConfig {
            configs,
            _lock: lock,
        });
    }
    Err(io::Error::other("Failed after max retries"))
}
