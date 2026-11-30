package me.bmax.apatch.ui.screen

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.PatchesDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APRadioIndicator
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.rememberConfirmDialog
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.PatchesViewModel
import me.bmax.apatch.util.isABDevice
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.rootAvailable

var selectedBootImage by mutableStateOf<Uri?>(null)

@Destination<RootGraph>
@Composable
fun InstallModeSelectScreen(navigator: DestinationsNavigator) {
    val colors = APatchTheme.colors
    val hasRoot = rootAvailable()
    val isAbDevice = isABDevice()
    var jailbreakBlocked by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        jailbreakBlocked = withContext(Dispatchers.IO) { isJailbreakMode() }
    }

    val options = buildList {
        add(InstallMethod.SelectFile)
        if (hasRoot) add(InstallMethod.DirectInstall)
        if (hasRoot && isAbDevice) add(InstallMethod.DirectInstallToInactiveSlot)
    }
    var selectedOption by rememberSaveable { mutableStateOf<InstallMethod?>(null) }
    val selectedMethod = selectedOption?.takeIf { it in options && jailbreakBlocked == false }

    val selectImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (it.resultCode == Activity.RESULT_OK) {
            it.data?.data?.let { uri ->
                selectedBootImage = uri
                navigator.navigate(PatchesDestination(PatchesViewModel.PatchMode.PATCH_ONLY))
            }
        }
    }
    val confirmDialog = rememberConfirmDialog(onConfirm = {
        navigator.navigate(PatchesDestination(PatchesViewModel.PatchMode.INSTALL_TO_NEXT_SLOT))
    }, onDismiss = null)
    val dialogTitle = stringResource(android.R.string.dialog_alert_title)
    val dialogContent = stringResource(R.string.mode_select_page_install_inactive_slot_warning)

    val onNext = dropUnlessResumed {
        when (selectedMethod) {
            InstallMethod.SelectFile -> {
                selectedBootImage = null
                selectImageLauncher.launch(Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "application/octet-stream"
                })
            }
            InstallMethod.DirectInstall -> {
                navigator.navigate(PatchesDestination(PatchesViewModel.PatchMode.PATCH_AND_INSTALL))
            }
            InstallMethod.DirectInstallToInactiveSlot -> confirmDialog.showConfirm(dialogTitle, dialogContent)
            null -> Unit
        }
    }

    APScaffold(topBar = {
        APTopBar(
            title = stringResource(R.string.mode_select_page_title),
            onBack = dropUnlessResumed { navigator.popBackStack() },
        )
    }) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize()
                .wrapContentWidth()
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (jailbreakBlocked == true) {
                    WarningCard(
                        message = stringResource(R.string.jailbreak_no_patch),
                        color = colors.warningSubtle,
                        contentColor = colors.warning,
                        borderColor = colors.warning.copy(alpha = 0.35f),
                    )
                }
                if (!hasRoot) {
                    WarningCard(
                        message = stringResource(R.string.home_install_unknown_summary),
                        color = colors.surfaceVariant,
                        contentColor = colors.textSecondary,
                        borderColor = colors.borderStrong,
                    )
                }
                if (jailbreakBlocked == false) {
                    APCard(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                        options.forEachIndexed { index, option ->
                            if (index > 0) APDivider(Modifier.padding(horizontal = 16.dp))
                            val selected = option == selectedMethod
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .selectable(selected, role = Role.RadioButton) { selectedOption = option }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                APRadioIndicator(selected = selected)
                                APText(
                                    text = stringResource(option.label),
                                    style = APatchTheme.typography.titleSmall,
                                )
                            }
                        }
                    }
                }
            }
            if (jailbreakBlocked == false) {
                APButton(
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedMethod != null,
                ) {
                    APText(
                        text = stringResource(R.string.home_patch_next_step),
                        style = APatchTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

private enum class InstallMethod(@param:StringRes val label: Int) {
    SelectFile(R.string.mode_select_page_select_file),
    DirectInstall(R.string.mode_select_page_patch_and_install),
    DirectInstallToInactiveSlot(R.string.mode_select_page_install_inactive_slot),
}
