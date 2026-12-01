package me.bmax.apatch.ui.page.home

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.coroutines.launch
import me.bmax.apatch.APApplication
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDropdownMenu
import me.bmax.apatch.ui.component.APDropdownMenuItem
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APRadioIndicator
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.SectionHeader
import me.bmax.apatch.ui.component.APWarningCard
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.LatestVersionInfo
import me.bmax.apatch.util.Version
import me.bmax.apatch.util.Version.getManagerVersion
import me.bmax.apatch.util.installJailbreak
import me.bmax.apatch.util.reboot
import me.bmax.apatch.util.softReboot

private val managerVersion = getManagerVersion()

@Composable
internal fun HomeScreenAPatch(modifier: Modifier, viewModel: HomeViewModel) {
    val navigator = LocalNavigator.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val kpState = state.kpState
    val apState = state.apState

    APScaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                onInstallClick = dropUnlessResumed {
                    navigator.navigateToModeSelect()
                },
                navigator = navigator,
                kpState = kpState,
                showInstall = !state.isJailbreak,
            )
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(top = innerPadding.calculateTopPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = innerPadding.calculateBottomPadding() + 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WarningCard()
                KStatusCard(state, navigator)
                if (!state.isJailbreak && kpState != APApplication.State.UNKNOWN_STATE && apState != APApplication.State.ANDROIDPATCH_INSTALLED) {
                    APatchAStatusCard(apState)
                }
                if (rememberCheckUpdate()) {
                    state.newVersionInfo?.let { UpdateCard(it) }
                }
                InfoCard(state)
                APatchLearnMoreCard()
            }
        }
    }
}

@Composable
private fun UninstallDialog(showDialog: MutableState<Boolean>, navigator: Navigator) {
    val colors = APatchTheme.colors
    var uninstallAll by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val title = stringResource(R.string.home_dialog_uninstall_title)

    APDialog(onDismissRequest = { showDialog.value = false }) {
        APText(
            text = title,
            style = APatchTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            APText(
                text = stringResource(R.string.home_dialog_uninstall_message),
                style = APatchTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            APCard(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                containerColor = colors.background,
            ) {
                UninstallOption(R.string.home_dialog_uninstall_ap_only, uninstallAll == false) { uninstallAll = false }
                APDivider(Modifier.padding(horizontal = 14.dp))
                UninstallOption(R.string.home_dialog_uninstall_all, uninstallAll == true) { uninstallAll = true }
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
        ) {
            APButton(
                onClick = { showDialog.value = false },
                variant = APButtonVariant.Secondary,
                modifier = Modifier.weight(1f),
            ) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
            APButton(
                onClick = dropUnlessResumed {
                    val removeAll = uninstallAll ?: return@dropUnlessResumed
                    showDialog.value = false
                    APApplication.uninstallApatch()
                    if (removeAll) navigator.navigateToPatches(PatchMode.UNPATCH)
                },
                enabled = uninstallAll != null,
                variant = APButtonVariant.Danger,
                modifier = Modifier.weight(1f),
            ) {
                APText(title, style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun UninstallOption(@StringRes label: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        APRadioIndicator(selected = selected)
        APText(stringResource(label), style = APatchTheme.typography.titleSmall)
    }
}

@Composable
private fun RebootDropdownItem(@StringRes id: Int, reason: String = "", onClick: (() -> Unit)? = null) {
    APDropdownMenuItem(
        text = stringResource(id),
        onClick = onClick ?: { reboot(reason) },
    )
}

@Composable
private fun TopBar(
    onInstallClick: () -> Unit,
    navigator: Navigator,
    kpState: APApplication.State,
    showInstall: Boolean,
) {
    val uriHandler = LocalUriHandler.current
    var showDropdownMoreOptions by remember { mutableStateOf(false) }
    var showDropdownReboot by remember { mutableStateOf(false) }

    APTopBar(
        title = stringResource(R.string.app_name),
        subtitle = "v${managerVersion.first} (${managerVersion.second})",
        actions = {
            if (showInstall) {
                APIconButton(onClick = onInstallClick) {
                    APIcon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = stringResource(id = R.string.mode_select_page_title),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            if (kpState != APApplication.State.UNKNOWN_STATE) {
                val downloadTitle = stringResource(id = R.string.reboot_download)
                val downloadConfirmText = stringResource(id = R.string.reboot_download_confirm)
                val edlTitle = stringResource(id = R.string.reboot_edl)
                val edlConfirmText = stringResource(id = R.string.reboot_edl_confirm)
                var pendingRebootReason by remember { mutableStateOf<String?>(null) }
                val rebootConfirmDialog = rememberConfirmDialog(onConfirm = {
                    pendingRebootReason?.let { reboot(it) }
                })

                Box {
                    APIconButton(onClick = { showDropdownReboot = true }) {
                        APIcon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(id = R.string.reboot),
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    APDropdownMenu(
                        expanded = showDropdownReboot,
                        onDismissRequest = { showDropdownReboot = false },
                    ) {
                        RebootDropdownItem(id = R.string.reboot) {
                            showDropdownReboot = false
                            reboot("")
                        }
                        RebootDropdownItem(id = R.string.reboot_soft, reason = "soft_reboot") {
                            showDropdownReboot = false
                            reboot("soft_reboot")
                        }
                        RebootDropdownItem(id = R.string.reboot_recovery, reason = "recovery") {
                            showDropdownReboot = false
                            reboot("recovery")
                        }
                        RebootDropdownItem(id = R.string.reboot_bootloader, reason = "bootloader") {
                            showDropdownReboot = false
                            reboot("bootloader")
                        }
                        RebootDropdownItem(id = R.string.reboot_download, onClick = {
                            showDropdownReboot = false
                            pendingRebootReason = "download"
                            rebootConfirmDialog.showConfirm(
                                title = downloadTitle, content = downloadConfirmText
                            )
                        })
                        RebootDropdownItem(id = R.string.reboot_edl, onClick = {
                            showDropdownReboot = false
                            pendingRebootReason = "edl"
                            rebootConfirmDialog.showConfirm(
                                title = edlTitle, content = edlConfirmText
                            )
                        })
                    }
                }
            }

            Box {
                APIconButton(onClick = { showDropdownMoreOptions = true }) {
                    APIcon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(id = R.string.home_more_options),
                        modifier = Modifier.size(19.dp),
                    )
                }

                APDropdownMenu(
                    expanded = showDropdownMoreOptions,
                    onDismissRequest = { showDropdownMoreOptions = false },
                ) {
                    APDropdownMenuItem(
                        text = stringResource(R.string.home_more_menu_feedback_or_suggestion),
                        icon = Icons.Rounded.Feedback,
                        onClick = {
                            showDropdownMoreOptions = false
                            uriHandler.openUri("https://github.com/bmax121/APatch/issues/new/choose")
                        },
                    )
                    APDropdownMenuItem(
                        text = stringResource(R.string.home_more_menu_about),
                        icon = Icons.Rounded.Info,
                        onClick = {
                            showDropdownMoreOptions = false
                            navigator.navigateToAbout()
                        },
                    )
                }
            }
        }
    )
}

@Composable
private fun KStatusCard(
    state: HomeUiState,
    navigator: Navigator,
) {
    val kpState = state.kpState
    val apState = state.apState
    val colors = APatchTheme.colors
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

    val statusTone = when {
        isJailbreak -> colors.warning
        kpState == APApplication.State.KERNELPATCH_INSTALLED -> colors.success
        kpState == APApplication.State.KERNELPATCH_NEED_UPDATE || kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> colors.warning
        else -> colors.accent
    }

    val isInstalledActive = isJailbreak || kpState == APApplication.State.KERNELPATCH_INSTALLED
    val pulseTransition = rememberInfiniteTransition(label = "statusPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulseAlpha",
    )

    val cardShape = RoundedCornerShape(22.dp)
    APCard(
        shape = cardShape,
        containerColor = colors.surface,
        borderColor = if (isInstalledActive) statusTone.copy(alpha = 0.35f) else colors.borderStrong,
        onClick = if (!isJailbreak && kpState != APApplication.State.KERNELPATCH_INSTALLED) {
            { navigator.navigateToModeSelect() }
        } else null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                statusTone.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.9f, size.height * 0.12f),
                            radius = size.width * 0.72f,
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.9f, size.height * 0.12f),
                    )
                }
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(statusTone.copy(alpha = 0.16f))
                            .border(1.dp, statusTone.copy(alpha = 0.3f), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val statusIcon = when {
                            isJailbreak -> Icons.Rounded.LockOpen
                            kpState == APApplication.State.KERNELPATCH_INSTALLED -> Icons.Rounded.CheckCircle
                            kpState == APApplication.State.KERNELPATCH_NEED_UPDATE || kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> Icons.Rounded.SystemUpdate
                            else -> Icons.AutoMirrored.Rounded.HelpOutline
                        }
                        APIcon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusTone,
                            modifier = Modifier.size(25.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusTone.copy(alpha = if (isInstalledActive) pulseAlpha else 0.75f))
                            )
                            APText(
                                text = stringResource(R.string.kernel_patch),
                                style = APatchTheme.typography.labelSmall,
                                color = statusTone,
                            )
                        }

                        val titleText = when {
                            isJailbreak -> stringResource(R.string.settings_jailbreak_mode)
                            kpState == APApplication.State.KERNELPATCH_INSTALLED -> stringResource(R.string.home_working)
                            kpState == APApplication.State.KERNELPATCH_NEED_UPDATE || kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> stringResource(R.string.home_need_update)
                            else -> stringResource(R.string.home_install_unknown)
                        }
                        APText(
                            text = titleText,
                            style = APatchTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                    }
                }

                when {
                    isJailbreak -> {
                        APText(
                            text = stringResource(R.string.settings_jailbreak_mode_summary),
                            style = APatchTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    kpState == APApplication.State.KERNELPATCH_NEED_UPDATE || kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> {
                        APText(
                            text = stringResource(
                                R.string.kpatch_version_update,
                                Version.installedKPVString(),
                                Version.buildKPVString()
                            ),
                            style = APatchTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                    kpState == APApplication.State.UNKNOWN_STATE -> {
                        APText(
                            text = stringResource(R.string.home_install_unknown_summary),
                            style = APatchTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                if (!isJailbreak && kpState != APApplication.State.UNKNOWN_STATE && kpState != APApplication.State.KERNELPATCH_NEED_UPDATE && kpState != APApplication.State.KERNELPATCH_NEED_REBOOT) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        APBadge(
                            text = "KP ${Version.installedKPVString()}",
                            containerColor = colors.surfaceVariant,
                            contentColor = colors.textPrimary,
                            borderColor = colors.border,
                        )
                        APBadge(
                            text = if (apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED) "Full Mode" else "KernelPatch",
                            containerColor = statusTone.copy(alpha = 0.14f),
                            contentColor = statusTone,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val primaryVariant = when {
                        isJailbreak || kpState == APApplication.State.KERNELPATCH_NEED_UPDATE || kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> APButtonVariant.Primary
                        kpState == APApplication.State.UNKNOWN_STATE -> APButtonVariant.Primary
                        else -> APButtonVariant.Secondary
                    }

                    APButton(
                        onClick = {
                            when {
                                isJailbreak -> softReboot()
                                kpState == APApplication.State.UNKNOWN_STATE -> {
                                    navigator.navigateToModeSelect()
                                }
                                kpState == APApplication.State.KERNELPATCH_NEED_UPDATE -> {
                                    if (Version.installedKPVUInt() < 0x900u) {
                                        navigator.navigateToPatches(PatchMode.PATCH_ONLY)
                                    } else {
                                        navigator.navigateToModeSelect()
                                    }
                                }
                                kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> reboot()
                                kpState == APApplication.State.KERNELPATCH_UNINSTALLING -> {}
                                else -> {
                                    if (apState == APApplication.State.ANDROIDPATCH_INSTALLED || apState == APApplication.State.ANDROIDPATCH_NEED_UPDATE) {
                                        showUninstallDialog.value = true
                                    } else {
                                        navigator.navigateToPatches(PatchMode.UNPATCH)
                                    }
                                }
                            }
                        },
                        variant = primaryVariant,
                        modifier = Modifier.weight(1f),
                    ) {
                        when {
                            isJailbreak -> APText(stringResource(id = R.string.reboot_soft), style = APatchTheme.typography.labelLarge)
                            kpState == APApplication.State.UNKNOWN_STATE -> APText(stringResource(id = R.string.home_ap_cando_install), style = APatchTheme.typography.labelLarge)
                            kpState == APApplication.State.KERNELPATCH_NEED_UPDATE -> APText(stringResource(id = R.string.home_ap_cando_update), style = APatchTheme.typography.labelLarge)
                            kpState == APApplication.State.KERNELPATCH_NEED_REBOOT -> APText(stringResource(id = R.string.home_ap_cando_reboot), style = APatchTheme.typography.labelLarge)
                            kpState == APApplication.State.KERNELPATCH_UNINSTALLING -> APCircularProgress(size = 18.dp, strokeWidth = 2.dp)
                            else -> APText(stringResource(id = R.string.home_ap_cando_uninstall), style = APatchTheme.typography.labelLarge)
                        }
                    }

                    if (kpState == APApplication.State.UNKNOWN_STATE && isPermissive) {
                        APButton(
                            onClick = {
                                scope.launch {
                                    val success = installJailbreak()
                                    if (success) {
                                        Toast.makeText(context, jailbreakTriggeredMsg, Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, jailbreakFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            variant = APButtonVariant.Tonal,
                            modifier = Modifier.weight(1f),
                        ) {
                            APText(stringResource(R.string.jailbreak), style = APatchTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun APatchAStatusCard(apState: APApplication.State) {
    val colors = APatchTheme.colors
    val tone = when (apState) {
        APApplication.State.ANDROIDPATCH_INSTALLED -> colors.success
        APApplication.State.ANDROIDPATCH_NEED_UPDATE, APApplication.State.ANDROIDPATCH_INSTALLING -> colors.warning
        else -> colors.accent
    }

    APCard(
        shape = RoundedCornerShape(20.dp),
        borderColor = colors.borderStrong,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tone.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                APIcon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                APText(
                    text = stringResource(R.string.android_patch),
                    style = APatchTheme.typography.labelSmall,
                    color = tone,
                )
                val statusLabel = when (apState) {
                    APApplication.State.ANDROIDPATCH_NOT_INSTALLED -> stringResource(R.string.home_not_installed)
                    APApplication.State.ANDROIDPATCH_INSTALLING -> stringResource(R.string.home_installing)
                    APApplication.State.ANDROIDPATCH_INSTALLED -> stringResource(R.string.home_working)
                    APApplication.State.ANDROIDPATCH_NEED_UPDATE -> stringResource(R.string.home_need_update)
                    else -> stringResource(R.string.home_install_unknown)
                }
                APText(
                    text = statusLabel,
                    style = APatchTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (apState == APApplication.State.ANDROIDPATCH_NEED_UPDATE) {
                    APText(
                        text = stringResource(
                            R.string.apatch_version_update,
                            Version.installedApdVString,
                            managerVersion.second
                        ),
                        style = APatchTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            if (apState != APApplication.State.UNKNOWN_STATE) {
                APButton(
                    onClick = {
                        when (apState) {
                            APApplication.State.ANDROIDPATCH_NOT_INSTALLED, APApplication.State.ANDROIDPATCH_NEED_UPDATE -> {
                                APApplication.installApatch()
                            }
                            APApplication.State.ANDROIDPATCH_UNINSTALLING -> {}
                            else -> APApplication.uninstallApatch()
                        }
                    },
                    variant = if (apState == APApplication.State.ANDROIDPATCH_NOT_INSTALLED || apState == APApplication.State.ANDROIDPATCH_NEED_UPDATE) {
                        APButtonVariant.Primary
                    } else {
                        APButtonVariant.Secondary
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    when (apState) {
                        APApplication.State.ANDROIDPATCH_NOT_INSTALLED -> APText(stringResource(id = R.string.home_ap_cando_install), style = APatchTheme.typography.labelMedium)
                        APApplication.State.ANDROIDPATCH_NEED_UPDATE -> APText(stringResource(id = R.string.home_ap_cando_update), style = APatchTheme.typography.labelMedium)
                        APApplication.State.ANDROIDPATCH_UNINSTALLING -> APCircularProgress(size = 16.dp, strokeWidth = 2.dp)
                        else -> APText(stringResource(id = R.string.home_ap_cando_uninstall), style = APatchTheme.typography.labelMedium)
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
        APWarningCard(
            message = stringResource(id = R.string.patch_warnning),
            onClose = {
                show = false
                apApp.updateBackupWarningState(false)
            }
        )
    }
}

@Composable
private fun InfoCard(state: HomeUiState) {
    val colors = APatchTheme.colors
    val kpState = state.kpState
    val apState = state.apState
    val selinux = stringResource(when (state.selinux) {
        "Enforcing" -> R.string.home_selinux_status_enforcing
        "Permissive" -> R.string.home_selinux_status_permissive
        "Disabled" -> R.string.home_selinux_status_disabled
        else -> R.string.home_selinux_status_unknown
    })

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = stringResource(R.string.home_kpatch_info_title))

        APCard(shape = RoundedCornerShape(20.dp)) {
            val rows = buildList {
                if (kpState != APApplication.State.UNKNOWN_STATE) {
                    add(InfoRowData(Icons.Rounded.Memory, stringResource(R.string.home_kpatch_version), Version.installedKPVString(), mono = true))
                    add(InfoRowData(Icons.Rounded.Terminal, stringResource(R.string.home_su_path), state.suPath, mono = true))
                }
                if (apState != APApplication.State.UNKNOWN_STATE && apState != APApplication.State.ANDROIDPATCH_NOT_INSTALLED) {
                    add(InfoRowData(Icons.Rounded.VerifiedUser, stringResource(R.string.home_apatch_version), managerVersion.second.toString(), mono = true))
                }
                add(InfoRowData(Icons.Rounded.PhoneAndroid, stringResource(R.string.home_device_info), state.deviceInfo.trim()))
                add(InfoRowData(Icons.Rounded.Memory, stringResource(R.string.home_kernel), state.kernelVersion, mono = true))
                add(InfoRowData(Icons.Rounded.Android, stringResource(R.string.home_system_version), state.androidVersion))
                add(InfoRowData(Icons.Rounded.Fingerprint, stringResource(R.string.home_fingerprint), state.fingerprint, mono = true))
                add(InfoRowData(Icons.Rounded.Security, stringResource(R.string.home_selinux_status), selinux))
            }

            rows.forEachIndexed { index, item ->
                if (index > 0) {
                    APDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        APIcon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        APText(
                            text = item.label,
                            style = APatchTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        APText(
                            text = item.value,
                            style = if (item.mono) APatchTheme.typography.mono.copy(fontSize = 13.sp, lineHeight = 18.sp) else APatchTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

private data class InfoRowData(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val mono: Boolean = false,
)

@Composable
private fun UpdateCard(newVersion: LatestVersionInfo) {
    val currentVersionCode = managerVersion.second
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog

    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.apm_changelog)
    val updateText = stringResource(id = R.string.apm_update)
    val colors = APatchTheme.colors

    AnimatedVisibility(
        visible = newVersionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        APWarningCard(
            message = stringResource(id = R.string.home_new_apatch_found).format(newVersionCode),
            color = colors.accentSubtle,
            contentColor = colors.accent,
            borderColor = colors.accentBorder,
            icon = {
                APIcon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            },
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
private fun APatchLearnMoreCard() {
    val uriHandler = LocalUriHandler.current
    val colors = APatchTheme.colors

    APCard(
        shape = RoundedCornerShape(20.dp),
        onClick = { uriHandler.openUri("https://apatch.dev") },
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accentSubtle),
                contentAlignment = Alignment.Center,
            ) {
                APIcon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                APText(
                    text = stringResource(R.string.home_learn_apatch),
                    style = APatchTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                APText(
                    text = stringResource(R.string.home_click_to_learn_apatch),
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            APIcon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
