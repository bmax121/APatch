package me.bmax.apatch.ui.webui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import java.util.concurrent.atomic.AtomicReference
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * @author rifsxd
 * @date 2025/6/2.
 */
object MonetColorsProvider {

    private val colorsCss: AtomicReference<String?> = AtomicReference(null)

    fun getColorsCss(): String {
        return colorsCss.get() ?: ""
    }

    @Composable
    fun UpdateCss() {
        when (LocalUiMode.current) {
            UiMode.Miuix -> UpdateCssMiuix()
            UiMode.APatch -> UpdateCssAPatch()
        }
    }

    @Composable
    private fun UpdateCssMiuix() {
        val colorScheme = MiuixTheme.colorScheme

        LaunchedEffect(colorScheme) {
            // Generate CSS only when colorScheme changes
            val monetColors = mapOf(
                // App Base Colors
                "primary" to colorScheme.primary.toCssValue(),
                "onPrimary" to colorScheme.onPrimary.toCssValue(),
                "primaryContainer" to colorScheme.primaryContainer.toCssValue(),
                "onPrimaryContainer" to colorScheme.onPrimaryContainer.toCssValue(),
                "inversePrimary" to colorScheme.primaryVariant.toCssValue(),
                "secondary" to colorScheme.secondary.toCssValue(),
                "onSecondary" to colorScheme.onSecondary.toCssValue(),
                "secondaryContainer" to colorScheme.secondaryContainer.toCssValue(),
                "onSecondaryContainer" to colorScheme.onSecondaryContainer.toCssValue(),
                "tertiary" to colorScheme.tertiaryContainerVariant.toCssValue(),
                "onTertiary" to colorScheme.tertiaryContainer.toCssValue(),
                "tertiaryContainer" to colorScheme.tertiaryContainer.toCssValue(),
                "onTertiaryContainer" to colorScheme.onTertiaryContainer.toCssValue(),
                "background" to colorScheme.background.toCssValue(),
                "onBackground" to colorScheme.onBackground.toCssValue(),
                "surface" to colorScheme.surface.toCssValue(),
                "tonalSurface" to colorScheme.surfaceContainer.toCssValue(),
                "onSurface" to colorScheme.onSurface.toCssValue(),
                "surfaceVariant" to colorScheme.surfaceVariant.toCssValue(),
                "onSurfaceVariant" to colorScheme.onSurfaceVariantSummary.toCssValue(),
                "surfaceTint" to colorScheme.primary.toCssValue(),
                "inverseSurface" to colorScheme.disabledOnSurface.toCssValue(),
                "inverseOnSurface" to colorScheme.surfaceContainer.toCssValue(),
                "error" to colorScheme.error.toCssValue(),
                "onError" to colorScheme.onError.toCssValue(),
                "errorContainer" to colorScheme.errorContainer.toCssValue(),
                "onErrorContainer" to colorScheme.onErrorContainer.toCssValue(),
                "outline" to colorScheme.outline.toCssValue(),
                "outlineVariant" to colorScheme.dividerLine.toCssValue(),
                "scrim" to colorScheme.windowDimming.toCssValue(),
                "surfaceBright" to colorScheme.surface.toCssValue(),
                "surfaceDim" to colorScheme.surface.toCssValue(),
                "surfaceContainer" to colorScheme.surfaceContainer.toCssValue(),
                "surfaceContainerHigh" to colorScheme.surfaceContainerHigh.toCssValue(),
                "surfaceContainerHighest" to colorScheme.surfaceContainerHighest.toCssValue(),
                "surfaceContainerLow" to colorScheme.surfaceContainer.toCssValue(),
                "surfaceContainerLowest" to colorScheme.surfaceContainer.toCssValue(),
                "filledTonalButtonContentColor" to colorScheme.onPrimaryContainer.toCssValue(),
                "filledTonalButtonContainerColor" to colorScheme.secondaryContainer.toCssValue(),
                "filledTonalButtonDisabledContentColor" to colorScheme.onSurfaceVariantSummary.toCssValue(),
                "filledTonalButtonDisabledContainerColor" to colorScheme.surfaceVariant.toCssValue(),
                "filledCardContentColor" to colorScheme.onPrimaryContainer.toCssValue(),
                "filledCardContainerColor" to colorScheme.primaryContainer.toCssValue(),
                "filledCardDisabledContentColor" to colorScheme.onSurfaceVariantSummary.toCssValue(),
                "filledCardDisabledContainerColor" to colorScheme.surfaceVariant.toCssValue()
            )

            colorsCss.set(monetColors.toCssVars())
        }
    }

    @Composable
    private fun UpdateCssAPatch() {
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
