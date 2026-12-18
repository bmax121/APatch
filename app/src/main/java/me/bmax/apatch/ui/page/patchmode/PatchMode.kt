package me.bmax.apatch.ui.page.patchmode

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.dialog.rememberConfirmDialog
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.page.patch.OtaPatchProgressDialog
import me.bmax.apatch.ui.page.patch.OtaUrlDialog
import me.bmax.apatch.ui.page.patch.PatchMode

sealed class InstallMethod {
    data class SelectFile(
        @param:StringRes override val label: Int = R.string.mode_select_page_select_file
    ) : InstallMethod()

    data object ExtractOtaUrl : InstallMethod() {
        override val label = R.string.mode_select_page_ota_url
    }

    data object DirectInstall : InstallMethod() {
        override val label = R.string.mode_select_page_patch_and_install
    }

    data object DirectInstallToInactiveSlot : InstallMethod() {
        override val label = R.string.mode_select_page_install_inactive_slot
    }

    abstract val label: Int
}

private fun InstallMethod.summaryRes(): Int? = when (this) {
    is InstallMethod.SelectFile -> R.string.mode_install_method_select_file_summary
    is InstallMethod.ExtractOtaUrl -> R.string.mode_install_method_ota_url_summary
    is InstallMethod.DirectInstall -> R.string.mode_install_method_direct_install_summary
    is InstallMethod.DirectInstallToInactiveSlot -> R.string.mode_install_method_inactive_slot_summary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatchMode(viewModel: PatchModeViewModel = viewModel()) {
    val navigator = LocalNavigator.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val otaLog by viewModel.otaLog.collectAsStateWithLifecycle()
    var showOtaDialog by remember { mutableStateOf(false) }

    val selectImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                viewModel.onFileSelected(uri)
                navigator.navigateToPatches(PatchMode.PATCH_ONLY, uri)
            }
        }
    }

    val slotConfirm = rememberConfirmDialog(onConfirm = {
        navigator.navigateToPatches(PatchMode.INSTALL_TO_NEXT_SLOT)
    })
    val slotTitle = stringResource(android.R.string.dialog_alert_title)
    val slotContent = stringResource(R.string.mode_select_page_install_inactive_slot_warning)

    val options = buildList {
        add(InstallMethod.SelectFile())
        add(InstallMethod.ExtractOtaUrl)
        if (state.rootAvailable) {
            add(InstallMethod.DirectInstall)
            if (state.isAbDevice) add(InstallMethod.DirectInstallToInactiveSlot)
        }
    }

    val onClick = { option: InstallMethod ->
        viewModel.onOptionSelected(option)
        when (option) {
            is InstallMethod.SelectFile -> selectImageLauncher.launch(
                Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/octet-stream" }
            )

            is InstallMethod.ExtractOtaUrl -> showOtaDialog = true

            is InstallMethod.DirectInstall -> navigator.navigateToPatches(PatchMode.PATCH_AND_INSTALL)

            is InstallMethod.DirectInstallToInactiveSlot -> slotConfirm.showConfirm(slotTitle, slotContent)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.mode_select_page_title)) },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (state.jailbreakBlocked) {
                Box(Modifier.padding(12.dp)) {
                    WarningCard(
                        message = stringResource(R.string.jailbreak_no_patch),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
            if (!state.rootAvailable && !state.isProbing) {
                Box(Modifier.padding(12.dp)) {
                    WarningCard(
                        message = stringResource(R.string.home_install_unknown_summary),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
            if (!state.jailbreakBlocked) {
                options.forEach { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClick(option) }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        RadioButton(
                            selected = option::class == state.selectedOption?.let { it::class },
                            onClick = { onClick(option) }
                        )
                        Column {
                            Text(
                                text = stringResource(option.label),
                                style = MaterialTheme.typography.titleMedium
                            )
                            option.summaryRes()?.let {
                                Text(
                                    text = stringResource(it),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOtaDialog) {
        OtaUrlDialog(
            onDismiss = { showOtaDialog = false },
            onConfirm = { url ->
                showOtaDialog = false
                viewModel.startOtaDirectPatch(url)
            }
        )
    }

    OtaPatchProgressDialog(
        state = state.otaPatch,
        log = otaLog,
        onCancel = viewModel::cancelOtaDirectPatch,
        onDismiss = viewModel::dismissOtaDirectPatch,
    )
}
