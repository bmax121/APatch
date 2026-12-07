package me.bmax.apatch.ui.page.patchmode

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.component.loadingindicator.LoadingIndicator
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.OtaPatchProgressDialog
import me.bmax.apatch.ui.page.patch.OtaUrlDialog
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.ui.theme.blurEffect
import me.bmax.apatch.ui.theme.getAppBarColor
import me.bmax.apatch.ui.theme.rememberBlurBackdrop
import me.bmax.apatch.ui.theme.withBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.CheckboxPreference

@Composable
fun PatchModeMiuix(viewModel: PatchModeViewModel = viewModel()) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otaLog by viewModel.otaLog.collectAsStateWithLifecycle()
    val backdrop = rememberBlurBackdrop()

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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopBar(
                title = stringResource(R.string.mode_select_page_title),
                backdrop = backdrop,
                onBack = dropUnlessResumed { navigator.popBackStack() }
            )
        }
    ) { paddingValues ->
        if (state.isProbing) {
            LoadingIndicator(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .withBackdrop(backdrop)
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // waring card
            if (state.jailbreakBlocked) {
                WarningCard(message = stringResource(R.string.jailbreak_no_patch))
                Spacer(modifier = Modifier.height(16.dp))
            } else if (!state.rootAvailable) {
                WarningCard(message = stringResource(R.string.home_install_unknown_summary))
                Spacer(modifier = Modifier.height(16.dp))
            }

            // mode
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

            if (!state.jailbreakBlocked) {
                Card {
                    radioOptions.forEach { option ->
                        CheckboxPreference(
                            title = stringResource(id = option.label),
                            summary = when (option) {
                                is InstallMethod.SelectFile -> stringResource(R.string.mode_install_method_select_file_summary)
                                is InstallMethod.ExtractOtaUrl -> stringResource(R.string.mode_install_method_ota_url_summary)
                                is InstallMethod.DirectInstall -> stringResource(R.string.mode_install_method_direct_install_summary)
                                is InstallMethod.DirectInstallToInactiveSlot -> stringResource(R.string.mode_install_method_inactive_slot_summary)
                            },
                            checked = state.selectedOption?.javaClass == option.javaClass,
                            onCheckedChange = { viewModel.onOptionSelected(option) }
                        )
                    }
                }

                TextButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    text = when (state.selectedOption) {
                        is InstallMethod.SelectFile -> stringResource(R.string.action_select_file)
                        is InstallMethod.ExtractOtaUrl -> stringResource(R.string.action_enter_ota_url)
                        else -> stringResource(R.string.action_start_install)
                    },
                    enabled = state.selectedOption != null,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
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
                )
            }
        }
    }
}


@Composable
private fun TopBar(
    title: String,
    backdrop: LayerBackdrop?,
    onBack: () -> Unit
) {
    SmallTopAppBar(
        modifier = Modifier.blurEffect(backdrop),
        color = backdrop.getAppBarColor(),
        title = title,
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(MiuixIcons.Back, contentDescription = null)
            }
        },
    )
}
