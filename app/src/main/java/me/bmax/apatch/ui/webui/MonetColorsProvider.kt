package me.bmax.apatch.ui.webui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import me.bmax.apatch.ui.theme.APatchTheme
import java.util.concurrent.atomic.AtomicReference

/**
 * Generates CSS variables for WebUI modules from APatch's custom design tokens.
 */
object MonetColorsProvider {

    private val colorsCss: AtomicReference<String?> = AtomicReference(null)

    fun getColorsCss(): String {
        return colorsCss.get() ?: ""
    }

    @Composable
    fun UpdateCss() {
        val colors = APatchTheme.colors

        LaunchedEffect(colors) {
            val monetColors = mapOf(
                "primary" to colors.accent.toCssValue(),
                "onPrimary" to colors.onAccent.toCssValue(),
                "primaryContainer" to colors.accentSubtle.toCssValue(),
                "onPrimaryContainer" to colors.textPrimary.toCssValue(),
                "inversePrimary" to colors.accent.toCssValue(),
                "secondary" to colors.textSecondary.toCssValue(),
                "onSecondary" to colors.background.toCssValue(),
                "secondaryContainer" to colors.surfaceVariant.toCssValue(),
                "onSecondaryContainer" to colors.textPrimary.toCssValue(),
                "tertiary" to colors.warning.toCssValue(),
                "onTertiary" to colors.onWarning.toCssValue(),
                "tertiaryContainer" to colors.warningSubtle.toCssValue(),
                "onTertiaryContainer" to colors.textPrimary.toCssValue(),
                "background" to colors.background.toCssValue(),
                "onBackground" to colors.textPrimary.toCssValue(),
                "surface" to colors.surface.toCssValue(),
                "tonalSurface" to colors.surfaceVariant.toCssValue(),
                "onSurface" to colors.textPrimary.toCssValue(),
                "surfaceVariant" to colors.surfaceVariant.toCssValue(),
                "onSurfaceVariant" to colors.textSecondary.toCssValue(),
                "surfaceTint" to colors.accent.toCssValue(),
                "inverseSurface" to colors.textPrimary.toCssValue(),
                "inverseOnSurface" to colors.background.toCssValue(),
                "error" to colors.danger.toCssValue(),
                "onError" to colors.onDanger.toCssValue(),
                "errorContainer" to colors.dangerSubtle.toCssValue(),
                "onErrorContainer" to colors.danger.toCssValue(),
                "outline" to colors.borderStrong.toCssValue(),
                "outlineVariant" to colors.border.toCssValue(),
                "scrim" to colors.scrim.toCssValue(),
                "surfaceBright" to colors.backgroundElevated.toCssValue(),
                "surfaceDim" to colors.background.toCssValue(),
                "surfaceContainer" to colors.surface.toCssValue(),
                "surfaceContainerHigh" to colors.surfaceVariant.toCssValue(),
                "surfaceContainerHighest" to colors.surfacePressed.toCssValue(),
                "surfaceContainerLow" to colors.backgroundElevated.toCssValue(),
                "surfaceContainerLowest" to colors.background.toCssValue(),
                "filledTonalButtonContentColor" to colors.textPrimary.toCssValue(),
                "filledTonalButtonContainerColor" to colors.surfaceVariant.toCssValue(),
                "filledTonalButtonDisabledContentColor" to colors.textTertiary.toCssValue(),
                "filledTonalButtonDisabledContainerColor" to colors.surfaceVariant.toCssValue(),
                "filledCardContentColor" to colors.textPrimary.toCssValue(),
                "filledCardContainerColor" to colors.surface.toCssValue(),
                "filledCardDisabledContentColor" to colors.textTertiary.toCssValue(),
                "filledCardDisabledContainerColor" to colors.surfaceVariant.toCssValue()
            )

            colorsCss.set(monetColors.toCssVars())
        }
    }

    private fun Map<String, String>.toCssVars(): String {
        return buildString {
            append(":root {\n")
            for ((k, v) in this@toCssVars) {
                append("  --$k: $v;\n")
            }
            append("}\n")
        }
    }

    private fun Color.toCssValue(): String {
        fun Float.toHex(): String {
            return (this * 255).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
        }
        return if (alpha == 1f) {
            "#${red.toHex()}${green.toHex()}${blue.toHex()}"
        } else {
            "#${red.toHex()}${green.toHex()}${blue.toHex()}${alpha.toHex()}"
        }
    }
}
