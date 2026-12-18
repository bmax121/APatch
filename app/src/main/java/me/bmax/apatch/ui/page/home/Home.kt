package me.bmax.apatch.ui.page.home

import android.content.SharedPreferences
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.LocalModuleCounts
import me.bmax.apatch.ui.component.ProvideMenuShape
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.LatestVersionInfo
import me.bmax.apatch.util.RebootMode
import me.bmax.apatch.util.Version
import me.bmax.apatch.util.Version.getManagerVersion
import me.bmax.apatch.util.installJailbreak
import me.bmax.apatch.util.migrateStockBootBackup
import me.bmax.apatch.util.ui.APDialogBlurBehindUtils

private val managerVersion = getManagerVersion()

@Composable
fun HomeScreen(
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean = true,
    viewModel: HomeViewModel = viewModel(),
) {
    val counts = LocalModuleCounts.current
    val checkUpdate = rememberCheckUpdate()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(isCurrentPage, checkUpdate) {
        if (isCurrentPage && checkUpdate) viewModel.checkUpdate()
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { migrateStockBootBackup() }
    }

    LaunchedEffect(viewModel) {
        viewModel.uiState
            .map { Triple(it.apmCount, it.kpmCount, it.suCount) }
            .distinctUntilChanged()
            .collect { (apm, kpm, su) ->
                counts.apmCount = apm
                counts.kpmCount = kpm
                counts.suCount = su
            }
    }

    HomeContent(state, modifier, bottomPadding, checkUpdate)
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    modifier: Modifier,
    bottomPadding: Dp,
    checkUpdate: Boolean,
) {
    val navigator = LocalNavigator.current
    val kpState = state.kpState
    val apState = state.apState

    Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                onInstallClick = { navigator.navigateToModeSelect() },
                kpState = kpState,
                showInstall = !state.isJailbreak
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(0.dp))
            WarningCard()
            KStatusCard(state, navigator)
            if (kpState != APApplication.State.UNKNOWN_STATE &&
                apState != APApplication.State.ANDROIDPATCH_INSTALLED
            ) {
                AStatusCard(apState)
            }
            if (checkUpdate) {
                state.newVersionInfo?.let { UpdateCard(it) }
            }
            InfoCard(state)
            LearnMoreCard()
            Spacer(Modifier.height(16.dp + bottomPadding))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UninstallDialog(showDialog: MutableState<Boolean>, navigator: Navigator) {
    var removeAll by rememberSaveable { mutableStateOf(false) }
    BasicAlertDialog(
        onDismissRequest = { showDialog.value = false },
        properties = DialogProperties(decorFitsSystemWindows = true, usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.width(320.dp).wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            color = AlertDialogDefaults.containerColor,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.home_dialog_uninstall_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Text(
                    text = stringResource(R.string.home_dialog_uninstall_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { removeAll = false }
                ) {
                    RadioButton(selected = !removeAll, onClick = { removeAll = false })
                    Text(stringResource(R.string.home_dialog_uninstall_ap_only))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { removeAll = true }
                ) {
                    RadioButton(selected = removeAll, onClick = { removeAll = true })
                    Text(stringResource(R.string.home_dialog_uninstall_all))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showDialog.value = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                    TextButton(onClick = {
                        showDialog.value = false
                        APApplication.uninstallApatch()
                        if (removeAll) navigator.navigateToPatches(PatchMode.UNPATCH)
                    }) {
                        Text(stringResource(R.string.home_dialog_uninstall_title))
                    }
                }
            }
            val dialogWindowProvider = LocalView.current.parent as DialogWindowProvider
            APDialogBlurBehindUtils.setupWindowBlurListener(dialogWindowProvider.window)
        }
    }
}

@Composable
private fun RebootDropdownItem(mode: RebootMode, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(stringResource(mode.labelRes)) }, onClick = onClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(onInstallClick: () -> Unit, kpState: APApplication.State, showInstall: Boolean) {
    val uriHandler = LocalUriHandler.current
    val navigator = LocalNavigator.current
    var showDropdownMoreOptions by remember { mutableStateOf(false) }
    var showDropdownReboot by remember { mutableStateOf(false) }
    val doReboot = me.bmax.apatch.ui.component.dialog.rememberRebootAction()

    TopAppBar(title = {
        Text(stringResource(R.string.app_name))
    }, actions = {
        if (showInstall) {
            IconButton(onClick = onInstallClick) {
                Icon(
                    imageVector = Icons.Filled.InstallMobile,
                    contentDescription = stringResource(id = R.string.mode_select_page_title)
                )
            }
        }

        if (kpState != APApplication.State.UNKNOWN_STATE) {
            IconButton(onClick = { showDropdownReboot = true }) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(id = R.string.reboot)
                )

                ProvideMenuShape(RoundedCornerShape(10.dp)) {
                    DropdownMenu(expanded = showDropdownReboot, onDismissRequest = {
                        showDropdownReboot = false
                    }) {
                        RebootMode.entries.forEach { mode ->
                            RebootDropdownItem(mode = mode) {
                                showDropdownReboot = false
                                doReboot(mode)
                            }
                        }
                    }
                }
            }
        }

        Box {
            IconButton(onClick = { showDropdownMoreOptions = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(id = R.string.settings)
                )
                ProvideMenuShape(RoundedCornerShape(10.dp)) {
                    DropdownMenu(expanded = showDropdownMoreOptions, onDismissRequest = {
                        showDropdownMoreOptions = false
                    }) {
                        DropdownMenuItem(text = {
                            Text(stringResource(R.string.home_more_menu_feedback_or_suggestion))
                        }, onClick = {
                            showDropdownMoreOptions = false
                            uriHandler.openUri("https://github.com/bmax121/APatch/issues/new/choose")
                        })
                        DropdownMenuItem(text = {
                            Text(stringResource(R.string.home_more_menu_about))
                        }, onClick = {
                            navigator.navigateToAbout()
                            showDropdownMoreOptions = false
                        })
                    }
                }
            }
        }
    })
}

@Composable
private fun KStatusCard(state: HomeUiState, navigator: Navigator) {
    val kpState = state.kpState
    val apState = state.apState
    val showUninstallDialog = remember { mutableStateOf(false) }
    if (showUninstallDialog.value) {
        UninstallDialog(showDialog = showUninstallDialog, navigator)
    }

    val isPermissive = state.selinux.equals("Permissive", ignoreCase = true)
    val isJailbreak = state.isJailbreak
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val jailbreakFailedMsg = stringResource(R.string.settings_jailbreak_failed)
    val jailbreakTriggeredMsg = stringResource(R.string.jailbreak_triggered)

    val cardBackgroundColor = when {
        isJailbreak -> MaterialTheme.colorScheme.tertiaryContainer
        kpState == APApplication.State.KERNELPATCH_INSTALLED -> MaterialTheme.colorScheme.primary
        kpState == APApplication.State.KERNELPATCH_NEED_UPDATE ||
            kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.secondaryContainer
    }

    val rebootDialog = rememberConfirmDialog(onConfirm = { me.bmax.apatch.util.reboot() })
    val rebootTitle = stringResource(R.string.reboot)
    val rebootContent = stringResource(R.string.home_kp_reboot_confirm)

    ElevatedCard(
        onClick = {
            if (!isJailbreak && kpState != APApplication.State.KERNELPATCH_INSTALLED) {
                navigator.navigateToModeSelect()
            }
        },
        colors = CardDefaults.elevatedCardColors(containerColor = cardBackgroundColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (kpState == APApplication.State.UNKNOWN_STATE) 0.dp else 6.dp
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isJailbreak && kpState == APApplication.State.KERNELPATCH_NEED_UPDATE) {
                Row { Text(text = stringResource(R.string.kernel_patch), style = MaterialTheme.typography.titleMedium) }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isJailbreak -> Icon(Icons.Filled.LockOpen, stringResource(R.string.settings_jailbreak_mode))
                    kpState == APApplication.State.KERNELPATCH_INSTALLED ->
                        Icon(Icons.Filled.CheckCircle, stringResource(R.string.home_working))
                    kpState == APApplication.State.KERNELPATCH_NEED_UPDATE ||
                        kpState == APApplication.State.KERNELPATCH_NEED_REBOOT ->
                        Icon(Icons.Outlined.SystemUpdate, stringResource(R.string.home_need_update))
                    else -> Icon(Icons.AutoMirrored.Outlined.HelpOutline, "Unknown")
                }
                Column(Modifier.weight(2f).padding(start = 16.dp, end = 1.dp)) {
                    when {
                        isJailbreak -> {
                            Text(
                                text = stringResource(R.string.settings_jailbreak_mode),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.settings_jailbreak_mode_summary),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        kpState == APApplication.State.KERNELPATCH_INSTALLED -> {
                            Text(
                                text = stringResource(R.string.home_working),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        kpState == APApplication.State.KERNELPATCH_NEED_UPDATE ||
                            kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> {
                            Text(
                                text = stringResource(R.string.home_need_update),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.kpatch_version_update,
                                    Version.installedKPVString(),
                                    Version.buildKPVString()
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        else -> {
                            Text(
                                text = stringResource(R.string.home_install_unknown),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.home_install_unknown_summary),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    if (!isJailbreak && kpState != APApplication.State.UNKNOWN_STATE &&
                        kpState != APApplication.State.KERNELPATCH_NEED_UPDATE &&
                        kpState != APApplication.State.KERNELPATCH_NEED_REBOOT
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${Version.installedKPVString()} (${managerVersion.second}) - " +
                                if (apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED) "Full" else "KernelPatch",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                    Button(onClick = {
                        when {
                            isJailbreak -> me.bmax.apatch.util.softReboot()
                            kpState == APApplication.State.UNKNOWN_STATE -> navigator.navigateToModeSelect()
                            kpState == APApplication.State.KERNELPATCH_NEED_UPDATE -> {
                                if (Version.installedKPVUInt() < 0x900u) {
                                    navigator.navigateToPatches(PatchMode.PATCH_ONLY)
                                } else {
                                    navigator.navigateToModeSelect()
                                }
                            }
                            kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> {
                                rebootDialog.showConfirm(title = rebootTitle, content = rebootContent)
                            }
                            kpState == APApplication.State.KERNELPATCH_UNINSTALLING -> {}
                            else -> {
                                if (apState == APApplication.State.ANDROIDPATCH_INSTALLED ||
                                    apState == APApplication.State.ANDROIDPATCH_NEED_UPDATE
                                ) {
                                    showUninstallDialog.value = true
                                } else {
                                    navigator.navigateToPatches(PatchMode.UNPATCH)
                                }
                            }
                        }
                    }, content = {
                        when {
                            isJailbreak -> Text(text = stringResource(id = R.string.reboot_soft))
                            kpState == APApplication.State.UNKNOWN_STATE ->
                                Text(text = stringResource(id = R.string.home_ap_cando_install))
                            kpState == APApplication.State.KERNELPATCH_NEED_UPDATE ->
                                Text(text = stringResource(id = R.string.home_ap_cando_update))
                            kpState == APApplication.State.KERNELPATCH_NEED_REBOOT ->
                                Text(text = stringResource(id = R.string.home_ap_cando_reboot))
                            kpState == APApplication.State.KERNELPATCH_UNINSTALLING ->
                                Icon(Icons.Outlined.Cached, contentDescription = "busy")
                            else -> Text(text = stringResource(id = R.string.home_ap_cando_uninstall))
                        }
                    })

                    if (kpState == APApplication.State.UNKNOWN_STATE && isPermissive) {
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            scope.launch {
                                val success = installJailbreak()
                                if (success) {
                                    Toast.makeText(context, jailbreakTriggeredMsg, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, jailbreakFailedMsg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }, content = { Text(stringResource(R.string.jailbreak)) })
                    }
                }
            }
        }
    }
}

@Composable
private fun AStatusCard(apState: APApplication.State) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row { Text(text = stringResource(R.string.android_patch), style = MaterialTheme.typography.titleMedium) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (apState) {
                    APApplication.State.ANDROIDPATCH_NOT_INSTALLED ->
                        Icon(Icons.Outlined.Block, stringResource(R.string.home_not_installed))
                    APApplication.State.ANDROIDPATCH_INSTALLING ->
                        Icon(Icons.Outlined.InstallMobile, stringResource(R.string.home_installing))
                    APApplication.State.ANDROIDPATCH_INSTALLED ->
                        Icon(Icons.Outlined.CheckCircle, stringResource(R.string.home_working))
                    APApplication.State.ANDROIDPATCH_NEED_UPDATE ->
                        Icon(Icons.Outlined.SystemUpdate, stringResource(R.string.home_need_update))
                    else -> Icon(
                        Icons.AutoMirrored.Outlined.HelpOutline,
                        stringResource(R.string.home_install_unknown)
                    )
                }
                Column(Modifier.weight(2f).padding(start = 16.dp)) {
                    when (apState) {
                        APApplication.State.ANDROIDPATCH_NOT_INSTALLED -> Text(
                            text = stringResource(R.string.home_not_installed),
                            style = MaterialTheme.typography.titleMedium
                        )
                        APApplication.State.ANDROIDPATCH_INSTALLING -> Text(
                            text = stringResource(R.string.home_installing),
                            style = MaterialTheme.typography.titleMedium
                        )
                        APApplication.State.ANDROIDPATCH_INSTALLED -> Text(
                            text = stringResource(R.string.home_working),
                            style = MaterialTheme.typography.titleMedium
                        )
                        APApplication.State.ANDROIDPATCH_NEED_UPDATE -> {
                            Text(
                                text = stringResource(R.string.home_need_update),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.apatch_version_update,
                                    Version.installedApdVString,
                                    managerVersion.second
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        else -> Text(
                            text = stringResource(R.string.home_install_unknown),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                if (apState != APApplication.State.UNKNOWN_STATE) {
                    Column(modifier = Modifier.align(Alignment.CenterVertically)) {
                        Button(onClick = {
                            when (apState) {
                                APApplication.State.ANDROIDPATCH_NOT_INSTALLED,
                                APApplication.State.ANDROIDPATCH_NEED_UPDATE -> APApplication.installApatch()
                                APApplication.State.ANDROIDPATCH_UNINSTALLING -> {}
                                else -> APApplication.uninstallApatch()
                            }
                        }, content = {
                            when (apState) {
                                APApplication.State.ANDROIDPATCH_NOT_INSTALLED ->
                                    Text(text = stringResource(id = R.string.home_ap_cando_install))
                                APApplication.State.ANDROIDPATCH_NEED_UPDATE ->
                                    Text(text = stringResource(id = R.string.home_ap_cando_update))
                                APApplication.State.ANDROIDPATCH_UNINSTALLING ->
                                    Icon(Icons.Outlined.Cached, contentDescription = "busy")
                                else -> Text(text = stringResource(id = R.string.home_ap_cando_uninstall))
                            }
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningCard() {
    var show by rememberSaveable { mutableStateOf(apApp.getBackupWarningState()) }
    if (show) {
        ElevatedCard(
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "warning")
                }
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.CenterHorizontally),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(id = R.string.patch_warnning),
                        )
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            Icons.Outlined.Clear,
                            contentDescription = "",
                            modifier = Modifier.clickable {
                                show = false
                                apApp.updateBackupWarningState(false)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(state: HomeUiState) {
    ElevatedCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 16.dp)
        ) {
            @Composable
            fun InfoCardItem(label: String, content: String) {
                Text(text = label, style = MaterialTheme.typography.bodyLarge)
                Text(text = content, style = MaterialTheme.typography.bodyMedium)
            }

            if (state.kpState != APApplication.State.UNKNOWN_STATE) {
                InfoCardItem(stringResource(R.string.home_kpatch_version), Version.installedKPVString())
                Spacer(Modifier.height(16.dp))
                InfoCardItem(stringResource(R.string.home_su_path), state.suPath)
                Spacer(Modifier.height(16.dp))
            }

            if (state.apState != APApplication.State.UNKNOWN_STATE &&
                state.apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED
            ) {
                InfoCardItem(stringResource(R.string.home_apatch_version), managerVersion.second.toString())
                Spacer(Modifier.height(16.dp))
            }

            val selinux = stringResource(when (state.selinux) {
                "Enforcing" -> R.string.home_selinux_status_enforcing
                "Permissive" -> R.string.home_selinux_status_permissive
                "Disabled" -> R.string.home_selinux_status_disabled
                else -> R.string.home_selinux_status_unknown
            })

            InfoCardItem(stringResource(R.string.home_device_info), state.deviceInfo.trim())
            Spacer(Modifier.height(16.dp))
            InfoCardItem(stringResource(R.string.home_kernel), state.kernelVersion)
            Spacer(Modifier.height(16.dp))
            InfoCardItem(stringResource(R.string.home_system_version), state.androidVersion)
            Spacer(Modifier.height(16.dp))
            InfoCardItem(stringResource(R.string.home_fingerprint), state.fingerprint)
            Spacer(Modifier.height(16.dp))
            InfoCardItem(stringResource(R.string.home_selinux_status), selinux)
        }
    }
}

@Composable
private fun UpdateCard(newVersion: LatestVersionInfo) {
    val currentVersionCode = managerVersion.second
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog

    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.apm_changelog)
    val updateText = stringResource(id = R.string.apm_update)

    AnimatedVisibility(
        visible = newVersionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        WarningCard(
            message = stringResource(id = R.string.home_new_apatch_found).format(newVersionCode),
            color = MaterialTheme.colorScheme.outlineVariant,
            onClick = {
                if (changelog.isEmpty()) {
                    uriHandler.openUri(newVersionUrl)
                } else {
                    updateDialog.showConfirm(
                        title = title, content = changelog, markdown = true, confirm = updateText
                    )
                }
            }
        )
    }
}

@Composable
private fun LearnMoreCard() {
    val uriHandler = LocalUriHandler.current

    ElevatedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { uriHandler.openUri("https://apatch.dev") }
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.home_learn_apatch),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_click_to_learn_apatch),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
internal fun rememberCheckUpdate(): Boolean {
    val prefs = APApplication.sharedPreferences
    val enabled by produceState(initialValue = prefs.getBoolean("check_update", true)) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == "check_update") value = p.getBoolean(key, true)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return enabled
}
