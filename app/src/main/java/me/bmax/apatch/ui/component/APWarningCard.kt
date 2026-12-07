package me.bmax.apatch.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.bmax.apatch.ui.theme.apatch.APatchTheme

@Composable
fun APWarningCard(
    message: String,
    color: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null
) {
    val colors = APatchTheme.colors
    val container = color ?: colors.dangerSubtle
    val fg = contentColor ?: if (color != null) colors.textPrimary else colors.danger
    val border = borderColor ?: if (color != null) colors.borderStrong else colors.danger.copy(alpha = 0.3f)

    APCard(
        containerColor = container,
        contentColor = fg,
        borderColor = border,
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fg.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    icon()
                } else {
                    APIcon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            APText(
                text = message,
                style = APatchTheme.typography.bodyMedium,
                color = if (color != null) colors.textPrimary else colors.textPrimary,
                modifier = Modifier.weight(1f),
            )

            if (onClose != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.12f))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    APIcon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        tint = fg,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
