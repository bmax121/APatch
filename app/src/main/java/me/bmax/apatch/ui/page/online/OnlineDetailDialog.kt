package me.bmax.apatch.ui.page.online

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import me.bmax.apatch.R
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.component.APAlertDialog
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APCircularProgress
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APIcon
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.ModuleRepo
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator as MiuixCircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.window.WindowDialog

@Composable
fun OnlineModuleDetailDialog(
    module: OnlineModule,
    kpatchReady: Boolean,
    cachedDoc: ModuleRepo.RepoModuleDoc?,
    loadDoc: suspend () -> ModuleRepo.ModuleDocResult,
    onDismiss: () -> Unit,
    onInstall: (ModuleRepo.RepoModuleDoc) -> Unit
) {
    var doc by remember(module) { mutableStateOf(cachedDoc) }
    var loading by remember(module) { mutableStateOf(cachedDoc == null) }
    var failed by remember(module) { mutableStateOf(false) }
    var unavailable by remember(module) { mutableStateOf(false) }
    var unavailableMessage by remember(module) { mutableStateOf<String?>(null) }
    var attempt by remember(module) { mutableIntStateOf(0) }

    LaunchedEffect(module, attempt) {
        failed = false
        unavailable = false
        unavailableMessage = null
        if (doc == null) loading = true
        val result = loadDoc()
        loading = false
        when {
            result.doc != null -> doc = result.doc

            doc == null && result.unavailable -> {
                unavailable = true
                unavailableMessage = result.error
            }

            doc == null -> failed = true
        }
    }

    when (LocalUiMode.current) {
        UiMode.APatch -> OnlineDetailDialogAPatch(
            module = module,
            doc = doc,
            loading = loading,
            failed = failed,
            unavailable = unavailable,
            unavailableMessage = unavailableMessage,
            kpatchReady = kpatchReady,
            onDismiss = onDismiss,
            onRetry = { attempt++ },
            onInstall = onInstall
        )

        UiMode.Miuix -> OnlineDetailDialogMiuix(
            module = module,
            doc = doc,
            loading = loading,
            failed = failed,
            unavailable = unavailable,
            unavailableMessage = unavailableMessage,
            kpatchReady = kpatchReady,
            onDismiss = onDismiss,
            onRetry = { attempt++ },
            onInstall = onInstall
        )
    }
}

private fun updateAvailable(module: OnlineModule, doc: ModuleRepo.RepoModuleDoc): Boolean {
    val installed = module.installedModule ?: return false
    return ModuleRepo.isNewerVersion(doc, installed.version, installed.versionCode)
}

@Composable
private fun statusText(module: OnlineModule, doc: ModuleRepo.RepoModuleDoc): String {
    return when {
        updateAvailable(module, doc) -> stringResource(
            R.string.online_update_available,
            doc.version
        )

        module.installed -> if (module.installedVersion.isBlank()) {
            stringResource(R.string.online_installed)
        } else {
            stringResource(R.string.online_installed_version, module.installedVersion)
        }

        else -> ""
    }
}

@Composable
private fun OnlineDetailDialogAPatch(
    module: OnlineModule,
    doc: ModuleRepo.RepoModuleDoc?,
    loading: Boolean,
    failed: Boolean,
    unavailable: Boolean,
    unavailableMessage: String?,
    kpatchReady: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onInstall: (ModuleRepo.RepoModuleDoc) -> Unit
) {
    val title = doc?.name?.ifBlank { module.id } ?: module.id
    val canUpdate = doc != null && updateAvailable(module, doc)
    val context = LocalContext.current
    val githubUrl = ModuleRepo.resolveGithubUrl(doc?.sourceUrl.orEmpty(), module.repo.rawUrlOrigin)

    APAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            APText(
                text = title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column {
                when {
                    loading && doc == null -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        APCircularProgress()
                    }

                    unavailable && doc == null -> Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        APText(stringResource(R.string.online_not_available))
                        if (!unavailableMessage.isNullOrBlank()) {
                            APText(
                                text = unavailableMessage,
                                style = APatchTheme.typography.labelSmall,
                                color = APatchTheme.colors.borderStrong
                            )
                        }
                    }

                    failed && doc == null -> APText(
                        text = stringResource(R.string.online_detail_failed)
                    )

                    doc != null -> {
                        val status = statusText(module, doc)
                        if (status.isNotBlank()) {
                            APText(
                                text = status,
                                style = APatchTheme.typography.labelMedium,
                                color = APatchTheme.colors.accent
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        APSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = APatchTheme.colors.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InfoItemAPatch(
                                    label = stringResource(R.string.module_info_version),
                                    value = doc.version
                                )
                                InfoItemAPatch(
                                    label = stringResource(R.string.module_info_author),
                                    value = doc.authors.joinToString(", ")
                                )
                                if (doc.license.isNotBlank()) {
                                    InfoItemAPatch(
                                        label = stringResource(R.string.module_info_license),
                                        value = doc.license
                                    )
                                }
                                if (githubUrl != null) {
                                    GithubLinkItemAPatch(
                                        label = stringResource(R.string.about_github),
                                        value = ModuleRepo.formatGithubLabel(githubUrl),
                                        onClick = { openExternalUrl(context, githubUrl) }
                                    )
                                }
                                val description =
                                    doc.descriptionText().ifBlank { doc.summaryText() }
                                if (description.isNotBlank()) {
                                    APDivider()
                                    APText(
                                        text = description,
                                        style = APatchTheme.typography.bodyMedium,
                                        color = APatchTheme.colors.textPrimary,
                                        maxLines = 10,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .heightIn(max = 240.dp)
                                            .verticalScroll(rememberScrollState())
                                    )
                                }
                            }
                        }
                        if (module.kpm && !kpatchReady) {
                            Spacer(Modifier.height(8.dp))
                            APText(
                                text = stringResource(R.string.kpm_kp_not_installed),
                                style = APatchTheme.typography.labelSmall,
                                color = APatchTheme.colors.danger
                            )
                        }
                    }
                }
                if (doc == null && !loading && githubUrl != null) {
                    Spacer(Modifier.height(10.dp))
                    GithubLinkItemAPatch(
                        label = stringResource(R.string.about_github),
                        value = ModuleRepo.formatGithubLabel(githubUrl),
                        onClick = { openExternalUrl(context, githubUrl) }
                    )
                }
            }
        },
        confirmButton = {
            when {
                doc != null && doc.downloadUrl.isNotBlank() &&
                    (!module.installed || canUpdate) -> APButton(
                    onClick = { onInstall(doc) },
                    enabled = !module.kpm || kpatchReady,
                    variant = APButtonVariant.Primary,
                ) {
                    APText(
                        stringResource(
                            if (canUpdate) R.string.online_update else R.string.online_install
                        ),
                        style = APatchTheme.typography.labelLarge,
                    )
                }

                failed && doc == null -> APButton(
                    onClick = onRetry,
                    variant = APButtonVariant.Primary,
                ) {
                    APText(stringResource(R.string.online_retry), style = APatchTheme.typography.labelLarge)
                }
            }
        },
        dismissButton = {
            APButton(onClick = onDismiss, variant = APButtonVariant.Secondary) {
                APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun OnlineDetailDialogMiuix(
    module: OnlineModule,
    doc: ModuleRepo.RepoModuleDoc?,
    loading: Boolean,
    failed: Boolean,
    unavailable: Boolean,
    unavailableMessage: String?,
    kpatchReady: Boolean,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onInstall: (ModuleRepo.RepoModuleDoc) -> Unit
) {
    val title = doc?.name?.ifBlank { module.id } ?: module.id
    val canUpdate = doc != null && updateAvailable(module, doc)
    val context = LocalContext.current
    val githubUrl = ModuleRepo.resolveGithubUrl(doc?.sourceUrl.orEmpty(), module.repo.rawUrlOrigin)

    WindowDialog(
        show = true,
        title = title,
        onDismissRequest = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            when {
                loading && doc == null -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MiuixCircularProgressIndicator()
                }

                unavailable && doc == null -> Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MiuixText(
                        text = stringResource(R.string.online_not_available),
                        fontSize = 14.sp,
                        color = colorScheme.onSurfaceVariantSummary
                    )
                    if (!unavailableMessage.isNullOrBlank()) {
                        MiuixText(
                            text = unavailableMessage,
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary
                        )
                    }
                }

                failed && doc == null -> MiuixText(
                    text = stringResource(R.string.online_detail_failed),
                    fontSize = 14.sp,
                    color = colorScheme.onSurfaceVariantSummary
                )

                doc != null -> {
                    val status = statusText(module, doc)
                    if (status.isNotBlank()) {
                        MiuixText(
                            text = status,
                            fontSize = 12.sp,
                            color = colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InfoItemMiuix(
                            label = stringResource(R.string.module_info_version),
                            value = doc.version
                        )
                        InfoItemMiuix(
                            label = stringResource(R.string.module_info_author),
                            value = doc.authors.joinToString(", ")
                        )
                        if (doc.license.isNotBlank()) {
                            InfoItemMiuix(
                                label = stringResource(R.string.module_info_license),
                                value = doc.license
                            )
                        }
                        if (githubUrl != null) {
                            GithubLinkItemMiuix(
                                label = stringResource(R.string.about_github),
                                value = ModuleRepo.formatGithubLabel(githubUrl),
                                onClick = { openExternalUrl(context, githubUrl) }
                            )
                        }
                        val description = doc.descriptionText().ifBlank { doc.summaryText() }
                        if (description.isNotBlank()) {
                            MiuixText(
                                text = description,
                                fontSize = 14.sp,
                                color = colorScheme.onSurface,
                                maxLines = 10,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (module.kpm && !kpatchReady) {
                        Spacer(Modifier.height(8.dp))
                        MiuixText(
                            text = stringResource(R.string.kpm_kp_not_installed),
                            fontSize = 12.sp,
                            color = colorScheme.error
                        )
                    }
                }
            }

            if (doc == null && !loading && githubUrl != null) {
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                    GithubLinkItemMiuix(
                        label = stringResource(R.string.about_github),
                        value = ModuleRepo.formatGithubLabel(githubUrl),
                        onClick = { openExternalUrl(context, githubUrl) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                MiuixTextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                when {
                    failed && doc == null -> MiuixTextButton(
                        text = stringResource(R.string.online_retry),
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary()
                    )

                    doc != null && doc.downloadUrl.isNotBlank() &&
                        (!module.installed || canUpdate) -> MiuixTextButton(
                        text = stringResource(
                            if (canUpdate) R.string.online_update else R.string.online_install
                        ),
                        onClick = { onInstall(doc) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        enabled = !module.kpm || kpatchReady
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoItemAPatch(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        APText(
            text = label,
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.textSecondary
        )
        APText(
            text = value,
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.textPrimary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun InfoItemMiuix(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiuixText(
            text = label,
            fontSize = 12.sp,
            color = colorScheme.onSurfaceVariantSummary
        )
        MiuixText(
            text = value,
            fontSize = 14.sp,
            color = colorScheme.onSurface,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun GithubLinkItemAPatch(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        APText(
            text = label,
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.textSecondary
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            APText(
                text = value,
                style = APatchTheme.typography.bodyMedium.copy(
                    textDecoration = TextDecoration.Underline
                ),
                color = APatchTheme.colors.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false)
            )
            APIcon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = label,
                tint = APatchTheme.colors.accent,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun GithubLinkItemMiuix(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MiuixText(
            text = label,
            fontSize = 12.sp,
            color = colorScheme.onSurfaceVariantSummary
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiuixText(
                text = value,
                fontSize = 14.sp,
                color = colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f, fill = false)
            )
            MiuixIcon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = label,
                tint = colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
