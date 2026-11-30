package me.bmax.apatch.ui.screen

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APBadge
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCard
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APFloatingActionButton
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.ui.viewmodel.KPModel
import me.bmax.apatch.ui.viewmodel.PatchesViewModel
import me.bmax.apatch.util.Version
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.reboot

private const val TAG = "Patches"

@Destination<RootGraph>
@Composable
fun Patches(mode: PatchesViewModel.PatchMode) {
    val colors = APatchTheme.colors
    var jailbreakBlocked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        jailbreakBlocked = withContext(Dispatchers.IO) { isJailbreakMode() }
    }

    if (jailbreakBlocked) {
        APScaffold(
            topBar = {
                APTopBar(title = stringResource(R.string.patch_config_title))
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding() + 8.dp)
                    .padding(horizontal = 16.dp)
            ) {
                WarningCard(
                    message = stringResource(R.string.jailbreak_no_patch),
                    color = colors.warningSubtle,
                    contentColor = colors.warning,
                    borderColor = colors.warning.copy(alpha = 0.35f),
                )
            }
        }
        return
    }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var needKey by rememberSaveable { mutableStateOf(false) }
    val viewModel = viewModel<PatchesViewModel>()

    LaunchedEffect(mode) {
        viewModel.prepare(mode)
    }

    APScaffold(
        topBar = {
            APTopBar(title = stringResource(R.string.patch_config_title))
        },
        floatingActionButton = {
            if (viewModel.needReboot) {
                val rebootLabel = stringResource(id = R.string.reboot)
                APFloatingActionButton(
                    text = rebootLabel,
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { reboot() }
                        }
                    }
                ) {
                    APIcon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = rebootLabel,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentWidth()
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(scrollState)
                .padding(
                    top = 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + if (viewModel.needReboot) 88.dp else 24.dp,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val context = LocalContext.current

            val permissions = arrayOf(
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
            val permissionsToRequest = permissions.filter {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (permissionsToRequest.isNotEmpty()) {
                ActivityCompat.requestPermissions(
                    context as Activity,
                    permissionsToRequest.toTypedArray(),
                    1001
                )
            }

            PatchMode(mode)
            ErrorView(viewModel.error)
            KernelPatchImageView(viewModel.kpimgInfo)

            LaunchedEffect(selectedBootImage) {
                val bootImage = selectedBootImage
                if (mode == PatchesViewModel.PatchMode.PATCH_ONLY && bootImage != null && viewModel.kimgInfo.banner.isEmpty()) {
                    viewModel.copyAndParseBootimg(bootImage)
                    if (!viewModel.running && viewModel.kimgInfo.banner.isEmpty()) {
                        selectedBootImage = null
                    }
                }
            }

            if (mode == PatchesViewModel.PatchMode.PATCH_ONLY && viewModel.kimgInfo.banner.isEmpty()) {
                SelectFileButton(
                    text = stringResource(id = R.string.patch_select_bootimg_btn),
                    onSelected = { data, uri ->
                        Log.d(TAG, "select boot.img, data: $data, uri: $uri")
                        viewModel.copyAndParseBootimg(uri)
                    }
                )
            }

            if (viewModel.bootSlot.isNotEmpty() || viewModel.bootDev.isNotEmpty()) {
                BootimgView(slot = viewModel.bootSlot, boot = viewModel.bootDev)
            }

            if (viewModel.kimgInfo.banner.isNotEmpty()) {
                KernelImageView(viewModel.kimgInfo)
            }

            if (mode != PatchesViewModel.PatchMode.UNPATCH && viewModel.kimgInfo.banner.isNotEmpty()) {
                APCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    SwitchItem(
                        icon = Icons.Rounded.Key,
                        title = stringResource(R.string.patch_custom_superkey),
                        summary = stringResource(R.string.patch_custom_superkey_summary),
                        checked = needKey,
                        onCheckedChange = { needKey = it }
                    )
                }

                AnimatedVisibility(
                    visible = needKey,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    SetSuperKeyView(viewModel)
                }
            }

            if (mode == PatchesViewModel.PatchMode.PATCH_AND_INSTALL || mode == PatchesViewModel.PatchMode.INSTALL_TO_NEXT_SLOT) {
                viewModel.existedExtras.forEach { extra ->
                    ExtraItem(extra = extra, existed = true, onDelete = {
                        viewModel.existedExtras.remove(extra)
                    })
                }
            }

            if (mode != PatchesViewModel.PatchMode.UNPATCH) {
                viewModel.newExtras.forEach { extra ->
                    ExtraItem(extra = extra, existed = false, onDelete = {
                        val idx = viewModel.newExtras.indexOf(extra)
                        viewModel.newExtras.remove(extra)
                        viewModel.newExtrasFileName.removeAt(idx)
                    })
                }
            }

            if (!viewModel.patching && !viewModel.patchdone && mode != PatchesViewModel.PatchMode.UNPATCH) {
                SelectFileButton(
                    text = stringResource(id = R.string.patch_embed_kpm_btn),
                    variant = APButtonVariant.Tonal,
                    onSelected = { data, uri ->
                        Log.d(TAG, "select kpm, data: $data, uri: $uri")
                        viewModel.embedKPM(uri)
                    }
                )
            }

            if (!viewModel.patching && !viewModel.patchdone) {
                if (mode != PatchesViewModel.PatchMode.UNPATCH) {
                    val isKeyReady = !needKey || viewModel.superkey.isNotEmpty()
                    if (isKeyReady) {
                        StartButton(stringResource(id = R.string.patch_start_patch_btn)) {
                            viewModel.doPatch(mode, needKey)
                        }
                    }
                }
                if (mode == PatchesViewModel.PatchMode.UNPATCH && viewModel.kimgInfo.banner.isNotEmpty()) {
                    StartButton(stringResource(id = R.string.patch_start_unpatch_btn), variant = APButtonVariant.Danger) {
                        viewModel.doUnpatch()
                    }
                }
            }

            if (viewModel.patching || viewModel.patchdone) {
                val consoleShape = RoundedCornerShape(18.dp)
                SelectionContainer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(consoleShape)
                        .background(colors.consoleBg, consoleShape)
                        .border(1.dp, colors.consoleBorder, consoleShape)
                        .padding(14.dp)
                ) {
                    APText(
                        text = viewModel.patchLog,
                        style = APatchTheme.typography.mono,
                        color = colors.consoleText,
                    )
                }
                LaunchedEffect(viewModel.patchLog) {
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
            }

            if (viewModel.running) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    APCircularProgress(size = 32.dp)
                }
            }
        }
    }
}

@Composable
private fun StartButton(
    text: String,
    variant: APButtonVariant = APButtonVariant.Primary,
    onClick: () -> Unit,
) {
    APButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        variant = variant,
    ) {
        APText(text = text, style = APatchTheme.typography.labelLarge)
    }
}

@Composable
private fun ExtraConfigDialog(kpmInfo: KPModel.KPMInfo, onDismiss: () -> Unit) {
    val colors = APatchTheme.colors
    var event by remember { mutableStateOf(kpmInfo.event) }
    var args by remember { mutableStateOf(kpmInfo.args) }

    APDialog(onDismissRequest = onDismiss) {
        APText(
            text = stringResource(id = R.string.kpm_control_dialog_title),
            style = APatchTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        APTextField(
            value = event,
            onValueChange = {
                event = it
                kpmInfo.event = it
            },
            label = stringResource(id = R.string.patch_item_extra_event),
        )

        Spacer(modifier = Modifier.height(12.dp))

        APTextField(
            value = args,
            onValueChange = {
                args = it
                kpmInfo.args = it
            },
            label = stringResource(id = R.string.patch_item_extra_args),
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            APButton(onClick = onDismiss, variant = APButtonVariant.Primary) {
                APText(stringResource(id = android.R.string.ok), style = APatchTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ExtraItem(extra: KPModel.IExtraInfo, existed: Boolean, onDelete: () -> Unit) {
    val colors = APatchTheme.colors
    var showConfigDialog by remember { mutableStateOf(false) }

    if (showConfigDialog && extra is KPModel.KPMInfo) {
        ExtraConfigDialog(extra, onDismiss = { showConfigDialog = false })
    }

    APCard(
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                APBadge(
                    text = stringResource(
                        id = if (existed) R.string.patch_item_existed_extra_kpm else R.string.patch_item_new_extra_kpm
                    ) + " " + extra.type.toString().uppercase(),
                    containerColor = if (existed) colors.surfaceVariant else colors.accentSubtle,
                    contentColor = if (existed) colors.textPrimary else colors.accent,
                )
                Spacer(Modifier.weight(1f))
                if (extra.type == KPModel.ExtraType.KPM) {
                    APIconButton(onClick = { showConfigDialog = true }, size = 34.dp) {
                        APIcon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Config",
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                APIconButton(onClick = onDelete, size = 34.dp) {
                    APIcon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "Delete",
                        tint = colors.danger,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            if (extra.type == KPModel.ExtraType.KPM) {
                Spacer(Modifier.height(4.dp))
                val kpmInfo: KPModel.KPMInfo = extra as KPModel.KPMInfo
                APText(
                    text = "${stringResource(id = R.string.patch_item_extra_name)} ${kpmInfo.name}",
                    style = APatchTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                APText(
                    text = "${stringResource(id = R.string.patch_item_extra_version)} ${kpmInfo.version}",
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                APText(
                    text = "${stringResource(id = R.string.patch_item_extra_kpm_license)} ${kpmInfo.license}",
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                APText(
                    text = "${stringResource(id = R.string.patch_item_extra_author)} ${kpmInfo.author}",
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                APText(
                    text = "${stringResource(id = R.string.patch_item_extra_kpm_desciption)} ${kpmInfo.description}",
                    style = APatchTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun SetSuperKeyView(viewModel: PatchesViewModel) {
    val colors = APatchTheme.colors
    var skey by remember { mutableStateOf(viewModel.superkey) }
    var showWarn by remember { mutableStateOf(!viewModel.checkSuperKeyValidation(skey)) }
    var keyVisible by remember { mutableStateOf(false) }

    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            APText(
                text = stringResource(id = R.string.patch_item_skey),
                style = APatchTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            if (showWarn) {
                APText(
                    text = stringResource(id = R.string.patch_item_set_skey_label),
                    style = APatchTheme.typography.bodySmall,
                    color = colors.danger,
                )
            }
            APTextField(
                value = skey,
                label = stringResource(id = R.string.patch_set_superkey),
                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = showWarn,
                onValueChange = {
                    skey = it
                    if (viewModel.checkSuperKeyValidation(it)) {
                        viewModel.superkey = it
                        showWarn = false
                    } else {
                        viewModel.superkey = ""
                        showWarn = true
                    }
                },
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { keyVisible = !keyVisible },
                        contentAlignment = Alignment.Center,
                    ) {
                        APIcon(
                            imageVector = if (keyVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun KernelPatchImageView(kpImgInfo: KPModel.KPImgInfo) {
    if (kpImgInfo.version.isEmpty()) return
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                APIcon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                APText(
                    text = stringResource(id = R.string.patch_item_kpimg),
                    style = APatchTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
            }
            APText(
                text = stringResource(id = R.string.patch_item_kpimg_version) + " " + Version.uInt2String(
                    kpImgInfo.version.substring(2).toUInt(16)
                ),
                style = APatchTheme.typography.mono,
                color = colors.textSecondary,
            )
            APText(
                text = stringResource(id = R.string.patch_item_kpimg_comile_time) + " " + kpImgInfo.compileTime,
                style = APatchTheme.typography.mono,
                color = colors.textSecondary,
            )
            APText(
                text = stringResource(id = R.string.patch_item_kpimg_config) + " " + kpImgInfo.config,
                style = APatchTheme.typography.mono,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun BootimgView(slot: String, boot: String) {
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                APIcon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                APText(
                    text = stringResource(id = R.string.patch_item_bootimg),
                    style = APatchTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
            }
            if (slot.isNotEmpty()) {
                APText(
                    text = stringResource(id = R.string.patch_item_bootimg_slot) + " " + slot,
                    style = APatchTheme.typography.mono,
                    color = colors.textSecondary,
                )
            }
            APText(
                text = stringResource(id = R.string.patch_item_bootimg_dev) + " " + boot,
                style = APatchTheme.typography.mono,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun KernelImageView(kImgInfo: KPModel.KImgInfo) {
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            APText(
                text = stringResource(id = R.string.patch_item_kernel),
                style = APatchTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            APText(
                text = kImgInfo.banner,
                style = APatchTheme.typography.mono,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun SelectFileButton(
    text: String,
    variant: APButtonVariant = APButtonVariant.Primary,
    onSelected: (data: Intent, uri: Uri) -> Unit,
) {
    val selectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val data = it.data ?: return@rememberLauncherForActivityResult
        val uri = data.data ?: return@rememberLauncherForActivityResult
        onSelected(data, uri)
    }

    APButton(
        modifier = Modifier.fillMaxWidth(),
        variant = variant,
        onClick = {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            selectFileLauncher.launch(intent)
        }
    ) {
        APText(text = text, style = APatchTheme.typography.labelLarge)
    }
}

@Composable
private fun ErrorView(error: String) {
    if (error.isEmpty()) return
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        containerColor = colors.dangerSubtle,
        borderColor = colors.danger.copy(alpha = 0.35f),
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            APText(
                text = stringResource(id = R.string.patch_item_error),
                style = APatchTheme.typography.titleSmall,
                color = colors.danger,
            )
            APText(
                text = error,
                style = APatchTheme.typography.bodyMedium,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun PatchMode(mode: PatchesViewModel.PatchMode) {
    val colors = APatchTheme.colors
    APCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        containerColor = colors.surfaceVariant,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        APText(
            text = stringResource(id = mode.sId),
            style = APatchTheme.typography.titleSmall,
            color = colors.textPrimary,
        )
    }
}
