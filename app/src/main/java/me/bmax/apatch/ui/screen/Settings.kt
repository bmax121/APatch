package me.bmax.apatch.ui.screen

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Commit
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.BuildConfig
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APBottomSheet
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APSnackbarHost
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.RadioItem
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.rememberLoadingDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.theme.AccentPresets
import me.bmax.apatch.ui.theme.findAccentPreset
import me.bmax.apatch.ui.theme.refreshTheme
import me.bmax.apatch.util.getBugreportFile
import me.bmax.apatch.util.getKernelVersionCode
import me.bmax.apatch.util.isGkiKernel
import me.bmax.apatch.util.isGlobalNamespaceEnabled
import me.bmax.apatch.util.outputStream
import me.bmax.apatch.util.rootShellForResult
import me.bmax.apatch.util.setGlobalNamespaceEnabled
import me.bmax.apatch.util.ui.LocalSnackbarHost
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Destination<RootGraph>
@Composable
fun SettingScreen() {
    val colors = APatchTheme.colors
    val state by APApplication.apStateLiveData.observeAsState(APApplication.State.UNKNOWN_STATE)
    val kPatchReady = state != APApplication.State.UNKNOWN_STATE
    val aPatchReady =
        (state == APApplication.State.ANDROIDPATCH_INSTALLING || state == APApplication.State.ANDROIDPATCH_INSTALLED || state == APApplication.State.ANDROIDPATCH_NEED_UPDATE)
    var isGlobalNamespaceEnabled by rememberSaveable { mutableStateOf(false) }
    var namespaceLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(kPatchReady && aPatchReady) {
        if (kPatchReady && aPatchReady) {
            isGlobalNamespaceEnabled = withContext(Dispatchers.IO) { isGlobalNamespaceEnabled() }
            namespaceLoaded = true
        }
    }

    val snackBarHost = LocalSnackbarHost.current

    APScaffold(
        topBar = {
            APTopBar(title = stringResource(R.string.settings))
        },
        snackbarHost = { APSnackbarHost(snackBarHost) }
    ) { paddingValues ->

        val loadingDialog = rememberLoadingDialog()

        val showLanguageDialog = rememberSaveable { mutableStateOf(false) }
        LanguageDialog(showLanguageDialog)

        val showResetSuPathDialog = remember { mutableStateOf(false) }
        if (showResetSuPathDialog.value) {
            ResetSUPathDialog(showResetSuPathDialog)
        }

        val showThemeChooseDialog = remember { mutableStateOf(false) }
        if (showThemeChooseDialog.value) {
            ThemeChooseDialog(showThemeChooseDialog)
        }

        var showLogBottomSheet by remember { mutableStateOf(false) }
        val saveLog = stringResource(R.string.save_log)

        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        val logSavedMessage = stringResource(R.string.log_saved)
        val exportBugreportLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/gzip")
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch(Dispatchers.IO) {
                    loadingDialog.show()
                    uri.outputStream().use { output ->
                        getBugreportFile(context).inputStream().use {
                            it.copyTo(output)
                        }
                    }
                    loadingDialog.hide()
                    snackBarHost.showSnackbar(message = logSavedMessage)
                }
            }
        }

        val prefs = APApplication.sharedPreferences

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = paddingValues.calculateTopPadding() + 6.dp,
                    bottom = paddingValues.calculateBottomPadding() + 24.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            APSettingsGroup(title = stringResource(R.string.settings_custom_color_theme)) {
                var checkUpdate by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("check_update", true))
                }
                SwitchItem(
                    icon = Icons.Rounded.Update,
                    title = stringResource(id = R.string.settings_check_update),
                    summary = stringResource(id = R.string.settings_check_update_summary),
                    checked = checkUpdate
                ) {
                    prefs.edit { putBoolean("check_update", it) }
                    checkUpdate = it
                }

                APDivider(modifier = Modifier.padding(horizontal = 16.dp))

                var nightFollowSystem by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("night_mode_follow_sys", true))
                }
                SwitchItem(
                    icon = Icons.Rounded.InvertColors,
                    title = stringResource(id = R.string.settings_night_mode_follow_sys),
                    summary = stringResource(id = R.string.settings_night_mode_follow_sys_summary),
                    checked = nightFollowSystem
                ) {
                    prefs.edit { putBoolean("night_mode_follow_sys", it) }
                    nightFollowSystem = it
                    refreshTheme.value = true
                }

                if (!nightFollowSystem) {
                    APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    var nightThemeEnabled by rememberSaveable {
                        mutableStateOf(prefs.getBoolean("night_mode_enabled", false))
                    }
                    SwitchItem(
                        icon = Icons.Rounded.DarkMode,
                        title = stringResource(id = R.string.settings_night_theme_enabled),
                        checked = nightThemeEnabled
                    ) {
                        prefs.edit { putBoolean("night_mode_enabled", it) }
                        nightThemeEnabled = it
                        refreshTheme.value = true
                    }
                }

                val isDynamicColorSupport = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                if (isDynamicColorSupport) {
                    APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    var useSystemDynamicColor by rememberSaveable {
                        mutableStateOf(prefs.getBoolean("use_system_color_theme", true))
                    }
                    SwitchItem(
                        icon = Icons.Rounded.ColorLens,
                        title = stringResource(id = R.string.settings_use_system_color_theme),
                        summary = stringResource(id = R.string.settings_use_system_color_theme_summary),
                        checked = useSystemDynamicColor
                    ) {
                        prefs.edit { putBoolean("use_system_color_theme", it) }
                        useSystemDynamicColor = it
                        refreshTheme.value = true
                    }

                    if (!useSystemDynamicColor) {
                        APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        val colorMode = prefs.getString("custom_color", "blue")
                        val preset = findAccentPreset(colorMode)
                        ActionItem(
                            icon = Icons.Rounded.FormatColorFill,
                            title = stringResource(id = R.string.settings_custom_color_theme),
                            summary = stringResource(preset.nameRes),
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (colors.isDark) preset.darkAccent else preset.lightAccent)
                                        .border(1.dp, colors.borderStrong, CircleShape)
                                )
                            },
                            onClick = { showThemeChooseDialog.value = true },
                        )
                    }
                } else {
                    APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    val colorMode = prefs.getString("custom_color", "blue")
                    val preset = findAccentPreset(colorMode)
                    ActionItem(
                        icon = Icons.Rounded.FormatColorFill,
                        title = stringResource(id = R.string.settings_custom_color_theme),
                        summary = stringResource(preset.nameRes),
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (colors.isDark) preset.darkAccent else preset.lightAccent)
                                    .border(1.dp, colors.borderStrong, CircleShape)
                            )
                        },
                        onClick = { showThemeChooseDialog.value = true },
                    )
                }

                APDivider(modifier = Modifier.padding(horizontal = 16.dp))

                ActionItem(
                    icon = Icons.Rounded.Translate,
                    title = stringResource(id = R.string.settings_app_language),
                    summary = AppCompatDelegate.getApplicationLocales()[0]?.displayLanguage?.replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                    } ?: stringResource(id = R.string.system_default),
                    onClick = { showLanguageDialog.value = true },
                )
            }

            if (kPatchReady || aPatchReady) {
                APSettingsGroup(title = stringResource(R.string.kernel_patch)) {
                    var hasPrev = false

                    if (kPatchReady && aPatchReady) {
                        SwitchItem(
                            icon = Icons.Rounded.Engineering,
                            title = stringResource(id = R.string.settings_global_namespace_mode),
                            summary = stringResource(id = R.string.settings_global_namespace_mode_summary),
                            checked = isGlobalNamespaceEnabled,
                            enabled = namespaceLoaded,
                            onCheckedChange = {
                                setGlobalNamespaceEnabled(if (isGlobalNamespaceEnabled) "0" else "1")
                                isGlobalNamespaceEnabled = it
                            }
                        )
                        hasPrev = true

                        val kernelVersion = remember { getKernelVersionCode() }
                        val kernelSupported = (kernelVersion ?: 0) >= 419
                        val isGki = remember { isGkiKernel() }
                        var selinuxHideEnabled by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("selinux_hide_enabled", false))
                        }
                        val showSelinuxHideWarning = remember { mutableStateOf(false) }

                        fun applySelinuxHide(enabled: Boolean) {
                            scope.launch(Dispatchers.IO) {
                                val command = if (enabled) {
                                    "touch ${APApplication.SELINUX_HIDE_FILE}"
                                } else {
                                    "rm -f ${APApplication.SELINUX_HIDE_FILE}"
                                }
                                val result = rootShellForResult(command)
                                Log.d("SelinuxHideToggle", "$command result: ${result.code}")
                                if (result.isSuccess) {
                                    prefs.edit { putBoolean("selinux_hide_enabled", enabled) }
                                    selinuxHideEnabled = enabled
                                }
                            }
                        }

                        APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SwitchItem(
                            icon = Icons.Rounded.Security,
                            title = stringResource(id = R.string.settings_selinux_hide),
                            summary = stringResource(id = R.string.settings_selinux_hide_summary),
                            checked = selinuxHideEnabled,
                            enabled = kernelSupported,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    val below510 = (kernelVersion ?: 0) < 510
                                    if (below510 || !isGki) {
                                        showSelinuxHideWarning.value = true
                                    } else {
                                        applySelinuxHide(true)
                                    }
                                } else {
                                    applySelinuxHide(false)
                                }
                            }
                        )

                        if (showSelinuxHideWarning.value) {
                            SelinuxHideWarningDialog(
                                showDialog = showSelinuxHideWarning,
                                kernelVersion = kernelVersion,
                                isGki = isGki,
                                onConfirm = { applySelinuxHide(true) },
                            )
                        }
                    }

                    if (aPatchReady) {
                        if (hasPrev) APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        var enableWebDebugging by rememberSaveable {
                            mutableStateOf(prefs.getBoolean("enable_web_debugging", false))
                        }
                        SwitchItem(
                            icon = Icons.Rounded.DeveloperMode,
                            title = stringResource(id = R.string.enable_web_debugging),
                            summary = stringResource(id = R.string.enable_web_debugging_summary),
                            checked = enableWebDebugging
                        ) {
                            APApplication.sharedPreferences.edit {
                                putBoolean("enable_web_debugging", it)
                            }
                            enableWebDebugging = it
                        }
                        hasPrev = true
                    }

                    if (kPatchReady) {
                        if (hasPrev) APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ActionItem(
                            icon = Icons.Rounded.Commit,
                            title = stringResource(id = R.string.setting_reset_su_path),
                            summary = Natives.suPath(),
                            onClick = { showResetSuPathDialog.value = true },
                        )
                    }
                }
            }

            APSettingsGroup {
                ActionItem(
                    icon = Icons.Rounded.BugReport,
                    title = stringResource(id = R.string.send_log),
                    onClick = { showLogBottomSheet = true },
                )
            }
        }

        if (showLogBottomSheet) {
            APBottomSheet(onDismissRequest = { showLogBottomSheet = false }) {
                APText(
                    text = stringResource(id = R.string.send_log),
                    style = APatchTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    APCard(
                        modifier = Modifier.weight(1f),
                        containerColor = colors.surfaceVariant,
                        shape = RoundedCornerShape(18.dp),
                        onClick = {
                            scope.launch {
                                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH_mm")
                                val current = LocalDateTime.now().format(formatter)
                                exportBugreportLauncher.launch("APatch_bugreport_${current}.tar.gz")
                                showLogBottomSheet = false
                            }
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.accentSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                APIcon(
                                    imageVector = Icons.Rounded.Save,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            APText(
                                text = stringResource(id = R.string.save_log),
                                style = APatchTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    APCard(
                        modifier = Modifier.weight(1f),
                        containerColor = colors.surfaceVariant,
                        shape = RoundedCornerShape(18.dp),
                        onClick = {
                            scope.launch {
                                val bugreport = loadingDialog.withLoading {
                                    withContext(Dispatchers.IO) {
                                        getBugreportFile(context)
                                    }
                                }

                                val uri: Uri = FileProvider.getUriForFile(
                                    context,
                                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                                    bugreport
                                )

                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    setDataAndType(uri, "application/gzip")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }

                                context.startActivity(Intent.createChooser(shareIntent, saveLog))
                                showLogBottomSheet = false
                            }
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.accentSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                APIcon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            APText(
                                text = stringResource(id = R.string.send_log),
                                style = APatchTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeChooseDialog(showDialog: MutableState<Boolean>) {
    val prefs = APApplication.sharedPreferences
    val colors = APatchTheme.colors
    val currentKey = prefs.getString("custom_color", "blue")

    APDialog(onDismissRequest = { showDialog.value = false }) {
        APText(
            text = stringResource(id = R.string.settings_custom_color_theme),
            style = APatchTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        LazyColumn(
            modifier = Modifier.heightIn(max = 380.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(AccentPresets) { preset ->
                val selected = preset.key == currentKey
                val swatch = if (colors.isDark) preset.darkAccent else preset.lightAccent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) colors.accentSubtle else colors.surfaceVariant.copy(alpha = 0.45f))
                        .clickable {
                            showDialog.value = false
                            prefs.edit { putString("custom_color", preset.key) }
                            refreshTheme.value = true
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.5.dp, colors.borderStrong, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    APText(
                        text = stringResource(preset.nameRes),
                        style = APatchTheme.typography.bodyLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) colors.accent else colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        APIcon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

val suPathChecked: (path: String) -> Boolean = {
    it.startsWith("/") && it.trim().length > 1
}

@Composable
fun ResetSUPathDialog(showDialog: MutableState<Boolean>) {
    val context = LocalContext.current
    val colors = APatchTheme.colors
    var suPath by remember { mutableStateOf(Natives.suPath()) }

    APDialog(onDismissRequest = { showDialog.value = false }) {
        APText(
            text = stringResource(id = R.string.setting_reset_su_path),
            style = APatchTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        APTextField(
            value = suPath,
            onValueChange = { suPath = it },
            label = stringResource(id = R.string.setting_reset_su_new_path),
            isError = !suPathChecked(suPath),
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { showDialog.value = false },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(id = android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }

            APButton(
                enabled = suPathChecked(suPath),
                variant = APButtonVariant.Primary,
                onClick = {
                    showDialog.value = false
                    val success = Natives.resetSuPath(suPath)
                    Toast.makeText(
                        context,
                        if (success) R.string.success else R.string.failure,
                        Toast.LENGTH_SHORT
                    ).show()
                    rootShellForResult("echo $suPath > ${APApplication.SU_PATH_FILE}")
                }
            ) {
                APText(stringResource(id = android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SelinuxHideWarningDialog(
    showDialog: MutableState<Boolean>,
    kernelVersion: Int?,
    isGki: Boolean,
    onConfirm: () -> Unit,
) {
    val colors = APatchTheme.colors
    APDialog(onDismissRequest = { showDialog.value = false }) {
        APText(
            text = stringResource(id = R.string.settings_selinux_hide_warning_title),
            style = APatchTheme.typography.titleLarge,
            color = colors.warning,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        if ((kernelVersion ?: 0) < 510) {
            APText(
                text = stringResource(id = R.string.settings_selinux_hide_warning_below_5_10),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        if (!isGki) {
            APText(
                text = stringResource(id = R.string.settings_selinux_hide_warning_non_gki),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(bottom = 14.dp),
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { showDialog.value = false },
                variant = APButtonVariant.Secondary,
            ) {
                APText(stringResource(id = android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                onClick = {
                    showDialog.value = false
                    onConfirm()
                },
                variant = APButtonVariant.Primary,
            ) {
                APText(stringResource(id = android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun LanguageDialog(showLanguageDialog: MutableState<Boolean>) {
    val languages = stringArrayResource(id = R.array.languages)
    val languagesValues = stringArrayResource(id = R.array.languages_values)
    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()

    if (showLanguageDialog.value) {
        APDialog(onDismissRequest = { showLanguageDialog.value = false }) {
            APText(
                text = stringResource(id = R.string.settings_app_language),
                style = APatchTheme.typography.titleLarge,
                color = APatchTheme.colors.textPrimary,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                itemsIndexed(languages) { index, item ->
                    val isSelected = if (index == 0) currentTag.isEmpty() else currentTag == languagesValues[index]
                    RadioItem(
                        title = item,
                        selected = isSelected,
                        onClick = {
                            showLanguageDialog.value = false
                            if (index == 0) {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.getEmptyLocaleList()
                                )
                            } else {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(languagesValues[index])
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
