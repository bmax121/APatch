package me.bmax.apatch.ui.page.patch

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APIconButton
import me.bmax.apatch.ui.component.APScaffold
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.component.APTextField
import me.bmax.apatch.ui.component.APTopBar
import me.bmax.apatch.ui.component.WarningCard
import me.bmax.apatch.ui.component.SwitchItem
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.page.kpm.KPModel
import me.bmax.apatch.ui.page.patch.utils.checkSuperKeyValidation
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.Version
import me.bmax.apatch.util.reboot

private const val TAG = "KernelPatchModule"

@Composable
fun PatchesScreenAPatch(
    mode: PatchMode,
    bootImageUri: Uri? = null,
    viewModel: PatchesViewModel = viewModel()
) {
    val navigator = LocalNavigator.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val patchLog = viewModel.log.collectAsStateWithLifecycle()

    val context = LocalContext.current

    val scrollState = rememberScrollState()

    if (uiState.jailbreakBlocked) {
        APScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                APTopBar(
                    title = stringResource(R.string.patch_config_title),
                    onBack = dropUnlessResumed { navigator.popBackStack() },
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(12.dp)
            ) {
                WarningCard(
                    message = stringResource(R.string.jailbreak_no_patch),
                    containerColor = APatchTheme.colors.divider
                )
            }
        }
        return
    }

    var needKey by rememberSaveable { mutableStateOf(false) }

    val selectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                viewModel.copyAndParseBootimg(uri)
            }
        }
    }

    LaunchedEffect(mode) {
        viewModel.prepare(mode)
        if (mode == PatchMode.PATCH_ONLY && bootImageUri != null) {
            viewModel.copyAndParseBootimg(bootImageUri)
        }
    }

    LaunchedEffect(Unit) {
        val permissions = arrayOf(
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
        val toRequest = permissions.filter {
            ContextCompat.checkSelfPermission(
                context, it
            ) != PackageManager.PERMISSION_GRANTED
        }
        if (toRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                context as Activity,
                toRequest.toTypedArray(),
                1001
            )
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { scrollState.maxValue }
            .distinctUntilChanged()
            .collect { scrollState.scrollTo(it) }
    }

    APScaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            APTopBar(
                title = stringResource(R.string.patch_config_title),
                onBack = dropUnlessResumed { navigator.popBackStack() },
            )
        },
        bottomBar = {
            if (!uiState.isRunning) {
                BottomButtonsAPatch(
                    viewModel = viewModel,
                    uiState = uiState,
                    mode = mode,
                    needKey = needKey,
                    navigator = navigator,
                    selectFileLauncher = selectFileLauncher
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            APText(
                text = stringResource(mode.sId),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            if (uiState.error.isNotEmpty()) {
                ErrorViewAPatch(uiState.error)
            }

            if (uiState.kpimgInfo.version.isNotEmpty()) {
                KernelPatchImageViewAPatch(uiState.kpimgInfo)
            }

            if (uiState.bootSlot.isNotEmpty() || uiState.bootDev.isNotEmpty()) {
                BootimgViewAPatch(
                    slot = uiState.bootSlot,
                    boot = uiState.bootDev
                )
            }

            if (uiState.kimgInfo.banner.isNotEmpty()) {
                KernelImageViewAPatch(uiState.kimgInfo)
            }

            if (mode != PatchMode.UNPATCH && uiState.kimgInfo.banner.isNotEmpty()) {
                APSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = APatchTheme.colors.surface
                ) {
                    Column {
                        SwitchItem(
                            icon = Icons.Default.Key,
                            title = stringResource(R.string.patch_custom_superkey),
                            summary = stringResource(R.string.patch_custom_superkey_summary),
                            checked = needKey,
                            onCheckedChange = { checked ->
                                needKey = checked
                            }
                        )
                        AnimatedVisibility(
                            visible = needKey,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            SetSuperKeyViewAPatch(viewModel, uiState)
                        }
                    }
                }
            }

            if (mode != PatchMode.UNPATCH) {
                uiState.existedExtras.toList().forEach { extra ->
                    ExtraItemAPatch(
                        extra = extra,
                        existed = true,
                        onDelete = {
                            viewModel.removeExistedExtra(extra)
                        }
                    )
                }

                uiState.newExtras.toList().forEach { extra ->
                    ExtraItemAPatch(
                        extra = extra,
                        existed = false,
                        onDelete = {
                            val idx = uiState.newExtras.indexOf(extra)
                            viewModel.removeNewExtra(idx)
                        }
                    )
                }

                if (!uiState.isPatching && !uiState.isPatchDone) {
                    AddKpmItemAPatch { uri ->
                        viewModel.embedKPM(uri)
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.isPatching || uiState.isPatchDone
            ) {
                APSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = APatchTheme.colors.surface
                ) {
                    SelectionContainer {
                        APText(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            text = patchLog.value,
                            fontSize = 11.sp,
                            style = APatchTheme.typography.mono,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
    if (uiState.isRunning) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(APatchTheme.colors.surface.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            APCircularProgress()
        }
    }
}

@Composable
private fun BottomButtonsAPatch(
    viewModel: PatchesViewModel,
    uiState: PatchUiState,
    mode: PatchMode,
    needKey: Boolean,
    navigator: Navigator,
    selectFileLauncher: ActivityResultLauncher<Intent>,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(APatchTheme.colors.background)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        when {
            uiState.isPatching -> {
                APButton(
                    enabled = false,
                    onClick = {},
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    APCircularProgress(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    APText(stringResource(R.string.patch_patching))
                }
            }

            uiState.needReboot -> {
                APButton(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { reboot() }
                        }
                    }
                ) {
                    APText(stringResource(R.string.reboot))
                }
            }

            uiState.isPatchDone -> {
                APButton(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    onClick = { navigator.popBackStack() }
                ) {
                    APText(stringResource(android.R.string.ok))
                }
            }

            mode == PatchMode.PATCH_ONLY && uiState.kimgInfo.banner.isEmpty() -> {
                APButton(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    onClick = {
                        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                        selectFileLauncher.launch(intent)
                    }
                ) {
                    APText(stringResource(R.string.patch_select_bootimg_btn))
                }
            }

            else -> {
                val isUnpatch = mode == PatchMode.UNPATCH
                val isSecurityReady = !needKey || uiState.superkey.isNotEmpty()

                val shouldShow = if (isUnpatch) uiState.kimgInfo.banner.isNotEmpty() else true
                val isEnabled = !isUnpatch && isSecurityReady || isUnpatch

                val btnText =
                    stringResource(if (isUnpatch) R.string.patch_start_unpatch_btn else R.string.patch_start_patch_btn)

                if (shouldShow) {
                    APButton(
                        shape = RoundedCornerShape(16.dp),
                        enabled = isEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        onClick = {
                            if (isUnpatch) viewModel.doUnpatch() else viewModel.doPatch(
                                mode,
                                needKey
                            )
                        }
                    ) {
                        APText(btnText)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtraConfigDialogAPatch(
    kpmInfo: KPModel.KPMInfo,
    onDismiss: () -> Unit
) {
    var event by remember { mutableStateOf(kpmInfo.event) }
    var args by remember { mutableStateOf(kpmInfo.args) }

    APDialog(onDismissRequest = onDismiss) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                APText(
                    text = stringResource(R.string.kpm_control_dialog_title),
                    style = APatchTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(16.dp))
                APTextField(
                    value = event,
                    label = stringResource(R.string.patch_item_extra_event),
                    onValueChange = { event = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                APTextField(
                    value = args,
                    label = stringResource(id = R.string.patch_item_extra_args),
                    onValueChange = { args = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    APButton(onClick = onDismiss, variant = APButtonVariant.Ghost) {
                        APText(stringResource(android.R.string.cancel))
                    }
                    Spacer(Modifier.width(8.dp))
                    APButton(
                        onClick = {
                            kpmInfo.event = event
                            kpmInfo.args = args
                            onDismiss()
                        }
                    ) {
                        APText(stringResource(android.R.string.ok))
                    }
                }
            }
    }
}

@Composable
private fun ExtraItemAPatch(
    extra: KPModel.IExtraInfo,
    existed: Boolean,
    onDelete: () -> Unit
) {
    val showConfigDialog = remember { mutableStateOf(false) }

    if (extra is KPModel.KPMInfo && showConfigDialog.value) {
        ExtraConfigDialogAPatch(
            kpmInfo = extra,
            onDismiss = { showConfigDialog.value = false }
        )
    }

    APSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = APatchTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    APText(
                        text = if (extra is KPModel.KPMInfo) extra.name else extra.type.toString(),
                        style = APatchTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    APText(
                        text = stringResource(if (existed) R.string.patch_item_existed_extra_kpm else R.string.patch_item_new_extra_kpm),
                        color = APatchTheme.colors.accent
                    )
                }

                if (extra.type == KPModel.ExtraType.KPM) {
                    APIconButton(onClick = { showConfigDialog.value = true }) {
                        APIcon(Icons.Default.Settings, null, modifier = Modifier.size(20.dp))
                    }
                }
                APIconButton(onClick = onDelete) {
                    APIcon(Icons.Default.Delete, null, modifier = Modifier.size(20.dp))
                }
            }

            if (extra is KPModel.KPMInfo) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DetailTextAPatch(stringResource(R.string.patch_item_extra_version), extra.version)
                    DetailTextAPatch(stringResource(R.string.patch_item_extra_kpm_license), extra.license)
                    DetailTextAPatch(stringResource(R.string.patch_item_extra_author), extra.author)
                    DetailTextAPatch(
                        stringResource(R.string.patch_item_extra_kpm_desciption),
                        extra.description
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailTextAPatch(label: String, value: String) {
    APText(
        text = "$label $value",
        fontSize = 12.sp,
        fontWeight = FontWeight(550),
        color = APatchTheme.colors.textSecondary,
    )
}

@Composable
private fun AddKpmItemAPatch(onSelected: (Uri) -> Unit) {
    val selectFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                Log.d(TAG, "select kpm, uri=$uri")
                onSelected(uri)
            }
        }
    }

    APSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                selectFileLauncher.launch(intent)
            },
        shape = RoundedCornerShape(16.dp),
        color = APatchTheme.colors.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            APIcon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = APatchTheme.colors.accent,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer(rotationZ = -90f)
            )
            Spacer(Modifier.width(8.dp))
            APText(
                text = stringResource(id = R.string.patch_embed_kpm_btn),
                style = APatchTheme.typography.bodyLarge,
                color = APatchTheme.colors.accent
            )
        }
    }
}

@Composable
private fun SetSuperKeyViewAPatch(viewModel: PatchesViewModel, uiState: PatchUiState) {
    var skey by remember { mutableStateOf(uiState.superkey) }
    var keyVisible by remember { mutableStateOf(false) }
    val showWarn by remember {
        derivedStateOf { !checkSuperKeyValidation(skey) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (showWarn) {
            APText(
                color = APatchTheme.colors.danger,
                text = stringResource(id = R.string.patch_item_set_skey_label),
                style = APatchTheme.typography.bodySmall
            )
            Spacer(Modifier.height(6.dp))
        }

        Box {
            APTextField(
                value = skey,
                label = stringResource(id = R.string.patch_set_superkey),
                visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                onValueChange = {
                    skey = it
                    viewModel.setSuperKey(it)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            APIconButton(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 5.dp),
                onClick = { keyVisible = !keyVisible }
            ) {
                APIcon(
                    imageVector = if (keyVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = null,
                    tint = APatchTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun KernelPatchImageViewAPatch(kpImgInfo: KPModel.KPImgInfo) {
    if (kpImgInfo.version.isEmpty()) return
    InfoCardAPatch {
        InfoTitleAPatch(stringResource(id = R.string.patch_item_kpimg))
        Spacer(Modifier.height(8.dp))
        DetailTextAPatch(
            stringResource(id = R.string.patch_item_kpimg_version),
            Version.uInt2String(kpImgInfo.version.substring(2).toUInt(16))
        )
        DetailTextAPatch(
            stringResource(id = R.string.patch_item_kpimg_comile_time),
            kpImgInfo.compileTime
        )
        DetailTextAPatch(
            stringResource(id = R.string.patch_item_kpimg_config),
            kpImgInfo.config
        )
    }
}

@Composable
private fun BootimgViewAPatch(slot: String, boot: String) {
    InfoCardAPatch {
        InfoTitleAPatch(stringResource(id = R.string.patch_item_bootimg))
        Spacer(Modifier.height(8.dp))
        if (slot.isNotEmpty()) {
            DetailTextAPatch(
                stringResource(id = R.string.patch_item_bootimg_slot),
                slot
            )
        }
        DetailTextAPatch(
            stringResource(id = R.string.patch_item_bootimg_dev),
            boot
        )
    }
}

@Composable
private fun KernelImageViewAPatch(kImgInfo: KPModel.KImgInfo) {
    InfoCardAPatch {
        InfoTitleAPatch(stringResource(id = R.string.patch_item_kernel))
        Spacer(Modifier.height(8.dp))
        APText(text = kImgInfo.banner, style = APatchTheme.typography.bodyMedium)
    }
}

@Composable
private fun ErrorViewAPatch(error: String) {
    if (error.isEmpty()) return
    InfoCardAPatch {
        APText(
            text = stringResource(id = R.string.patch_item_error),
            style = APatchTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = APatchTheme.colors.danger,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        APText(
            text = error,
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.danger
        )
    }
}

@Composable
private fun InfoCardAPatch(content: @Composable ColumnScope.() -> Unit) {
    APSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = APatchTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            content = content
        )
    }
}

@Composable
private fun InfoTitleAPatch(text: String) {
    APText(
        text = text,
        style = APatchTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}
