package me.bmax.apatch.ui.component.moduleinstalldialog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.bmax.apatch.R
import me.bmax.apatch.ui.component.APButton
import me.bmax.apatch.ui.component.APButtonVariant
import me.bmax.apatch.ui.component.APDialog
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APDivider
import me.bmax.apatch.ui.component.APSurface
import me.bmax.apatch.ui.component.APText
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import me.bmax.apatch.util.InstallPreview

@Composable
fun ModuleInstallDialogAPatch(
    data: InstallPreview,
    moduleIcon: android.graphics.Bitmap?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    APDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (moduleIcon != null) {
                    Image(
                        bitmap = moduleIcon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            APText(
                text = data.name,
                style = APatchTheme.typography.titleLarge,
                color = APatchTheme.colors.textPrimary,
                fontWeight = FontWeight(550),
                textAlign = TextAlign.Center
            )

            APText(
                text = data.id,
                style = APatchTheme.typography.bodyMedium,
                color = APatchTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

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
                        label = stringResource(R.string.module_info_author),
                        value = data.author
                    )
                    InfoItemAPatch(
                        label = stringResource(R.string.module_info_version),
                        value = data.version
                    )
                    InfoItemAPatch(
                        label = stringResource(R.string.module_info_version_code),
                        value = data.versionCode.toString()
                    )

                    APDivider()

                    APText(
                        text = data.description,
                        style = APatchTheme.typography.bodyMedium,
                        color = APatchTheme.colors.textPrimary,
                    )

                    data.errorMessage?.let { error ->
                        APText(
                            text = error,
                            color = APatchTheme.colors.danger,
                            style = APatchTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                APButton(
                    onClick = onDismiss,
                    variant = APButtonVariant.Secondary,
                ) {
                    APText(stringResource(android.R.string.cancel), style = APatchTheme.typography.labelLarge)
                }
                APButton(
                    onClick = onConfirm,
                    variant = APButtonVariant.Primary,
                ) {
                    APText(stringResource(R.string.apm_install), style = APatchTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InfoItemAPatch(label: String, value: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        APText(
            text = label,
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.textSecondary,
        )
        APText(
            text = value ?: "",
            style = APatchTheme.typography.bodyMedium,
            color = APatchTheme.colors.textPrimary,
            textAlign = TextAlign.End
        )
    }
}
