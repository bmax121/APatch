package me.bmax.apatch.ui.page.online

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.util.ModuleRepo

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

    val loadedDoc = doc
    val currentUnavailableMessage = unavailableMessage
    val title = loadedDoc?.name?.ifBlank { module.id } ?: module.id
    val canUpdate = loadedDoc != null && updateAvailable(module, loadedDoc)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                when {
                    loading && loadedDoc == null -> Box(
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }

                    unavailable && loadedDoc == null -> Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(stringResource(R.string.online_not_available))
                        if (!currentUnavailableMessage.isNullOrBlank()) {
                            Text(
                                text = currentUnavailableMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    failed && loadedDoc == null -> Text(stringResource(R.string.online_detail_failed))

                    loadedDoc != null -> {
                        val status = statusText(module, loadedDoc)
                        if (status.isNotBlank()) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InfoItem(stringResource(R.string.module_info_version), loadedDoc.version)
                                InfoItem(
                                    stringResource(R.string.module_info_author),
                                    loadedDoc.authors.joinToString(", ")
                                )
                                if (loadedDoc.license.isNotBlank()) {
                                    InfoItem(stringResource(R.string.module_info_license), loadedDoc.license)
                                }
                                val description = loadedDoc.descriptionText().ifBlank { loadedDoc.summaryText() }
                                if (description.isNotBlank()) {
                                    HorizontalDivider()
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.bodyMedium,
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
                            Text(
                                text = stringResource(R.string.kpm_kp_not_installed),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                loadedDoc != null && loadedDoc.downloadUrl.isNotBlank() &&
                    (!module.installed || canUpdate) -> TextButton(
                    onClick = { loadedDoc.let(onInstall) },
                    enabled = !module.kpm || kpatchReady
                ) {
                    Text(stringResource(if (canUpdate) R.string.online_update else R.string.online_install))
                }

                failed && loadedDoc == null -> TextButton(onClick = { attempt++ }) {
                    Text(stringResource(R.string.online_retry))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

private fun updateAvailable(module: OnlineModule, doc: ModuleRepo.RepoModuleDoc): Boolean {
    val installed = module.installedModule ?: return false
    return ModuleRepo.isNewerVersion(doc, installed.version, installed.versionCode)
}

@Composable
private fun statusText(module: OnlineModule, doc: ModuleRepo.RepoModuleDoc): String {
    return when {
        updateAvailable(module, doc) -> stringResource(R.string.online_update_available, doc.version)
        module.installed -> if (module.installedVersion.isBlank()) {
            stringResource(R.string.online_installed)
        } else {
            stringResource(R.string.online_installed_version, module.installedVersion)
        }
        else -> ""
    }
}

@Composable
private fun InfoItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.End
        )
    }
}
