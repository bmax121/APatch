package me.bmax.apatch.ui.page.patchmode

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APRadioIndicator
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSettingsGroup
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.ActionItem
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.loadingindicator.LoadingIndicator
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.OtaPatchProgressDialog
import me.bmax.apatch.ui.page.patch.OtaUrlDialog
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun PatchModeAPatch(viewModel: PatchModeViewModel = viewModel()) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otaLog by viewModel.otaLog.collectAsStateWithLifecycle()

    val selectImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                viewModel.onFileSelected(uri)
                navigator.navigateToPatches(PatchMode.PATCH_ONLY, uri)
            }
        }
    }

    val alertTitle = stringResource(android.R.string.dialog_alert_title)
    val inactiveSlotWarning =
        stringResource(R.string.mode_select_page_install_inactive_slot_warning)
    val confirmDialog = rememberConfirmDialog(
        onConfirm = {
            navigator.navigateToPatches(PatchMode.INSTALL_TO_NEXT_SLOT)
        },
        onDismiss = null
    )
    var showOtaDialog by remember { mutableStateOf(false) }
    var pendingOtaUrl by remember { mutableStateOf<String?>(null) }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        pendingOtaUrl?.let { url ->
            pendingOtaUrl = null
            viewModel.startOtaDirectPatch(url)
        }
    }

    if (showOtaDialog) {
        OtaUrlDialog(
            onDismiss = { showOtaDialog = false },
            onConfirm = { url ->
                showOtaDialog = false
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    val perms = arrayOf(
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                    )
                    val missing = perms.filter {
                        ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                    }
                    if (missing.isNotEmpty()) {
                        pendingOtaUrl = url
                        storagePermissionLauncher.launch(missing.toTypedArray())
                        return@OtaUrlDialog
                    }
                }
                viewModel.startOtaDirectPatch(url)
            }
        )
    }

    OtaPatchProgressDialog(
        state = state.otaPatch,
        log = otaLog,
        onCancel = { viewModel.cancelOtaDirectPatch() },
        onDismiss = { viewModel.dismissOtaDirectPatch() },
    )

    APScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            APTopBar(
                title = stringResource(R.string.mode_select_page_title),
                onBack = dropUnlessResumed { navigator.popBackStack() },
            )
        }
    ) { paddingValues ->
        if (state.isProbing) {
            LoadingIndicator(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
            return@APScaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            if (state.jailbreakBlocked) {
                APSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = APatchTheme.colors.dangerSubtle,
                    contentColor = APatchTheme.colors.danger
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        APIcon(
                            imageVector = Icons.Filled.Error,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        APText(
                            text = stringResource(R.string.jailbreak_no_patch),
                            style = APatchTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            } else if (!state.rootAvailable) {
                APSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = APatchTheme.colors.dangerSubtle,
                    contentColor = APatchTheme.colors.danger
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        APIcon(
                            imageVector = Icons.Filled.Error,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        APText(
                            text = stringResource(R.string.home_install_unknown_summary),
                            style = APatchTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            if (!state.jailbreakBlocked) {
                val radioOptions = remember(state.rootAvailable, state.isAbDevice) {
                    buildList {
                        add(InstallMethod.SelectFile())
                        add(InstallMethod.ExtractOtaUrl)
                        if (state.rootAvailable) {
                            add(InstallMethod.DirectInstall)
                            if (state.isAbDevice) add(InstallMethod.DirectInstallToInactiveSlot)
                        }
                    }
                }

                APSettingsGroup(modifier = Modifier.padding(horizontal = 16.dp)) {
                    radioOptions.forEach { option ->
                        val isSelected = state.selectedOption?.javaClass == option.javaClass
                        ActionItem(
                            title = stringResource(option.label),
                            summary = stringResource(when (option) {
                                is InstallMethod.SelectFile -> R.string.mode_install_method_select_file_summary
                                is InstallMethod.ExtractOtaUrl -> R.string.mode_install_method_ota_url_summary
                                is InstallMethod.DirectInstall -> R.string.mode_install_method_direct_install_summary
                                is InstallMethod.DirectInstallToInactiveSlot -> R.string.mode_install_method_inactive_slot_summary
                            }),
                            trailing = { APRadioIndicator(selected = isSelected) },
                            onClick = { viewModel.onOptionSelected(option) },
                        )
                    }
                }

                APButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp),
                    enabled = state.selectedOption != null,
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        when (state.selectedOption) {
                            is InstallMethod.SelectFile -> {
                                selectImageLauncher.launch(
                                    Intent(Intent.ACTION_GET_CONTENT).apply {
                                        type = "application/octet-stream"
                                    }
                                )
                            }

                            is InstallMethod.ExtractOtaUrl -> {
                                showOtaDialog = true
                            }

                            is InstallMethod.DirectInstall -> {
                                navigator.navigateToPatches(PatchMode.PATCH_AND_INSTALL)
                            }

                            is InstallMethod.DirectInstallToInactiveSlot -> {
                                confirmDialog.showConfirm(alertTitle, inactiveSlotWarning, true)
                            }

                            null -> {}
                        }
                    }
                ) {
                    APText(
                        text = when (state.selectedOption) {
                            is InstallMethod.SelectFile -> stringResource(R.string.action_select_file)
                            is InstallMethod.ExtractOtaUrl -> stringResource(R.string.action_enter_ota_url)
                            else -> stringResource(R.string.action_start_install)
                        },
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
