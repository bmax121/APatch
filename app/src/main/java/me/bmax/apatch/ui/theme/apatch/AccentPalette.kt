package me.bmax.apatch.ui.theme.apatch

import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import me.bmax.apatch.R

data class AccentPreset(
    val key: String,
    @param:StringRes val nameRes: Int,
    val lightAccent: Color,
    val darkAccent: Color,
    val secondaryLight: Color = lightAccent,
    val secondaryDark: Color = darkAccent,
)

val AccentPresets: List<AccentPreset> = listOf(
    AccentPreset("blue", R.string.blue_theme, Color(0xFF2563EB), Color(0xFF60A5FA)),
    AccentPreset("indigo", R.string.indigo_theme, Color(0xFF4F46E5), Color(0xFF818CF8)),
    AccentPreset("cyan", R.string.cyan_theme, Color(0xFF0891B2), Color(0xFF22D3EE)),
    AccentPreset("light_blue", R.string.light_blue_theme, Color(0xFF0284C7), Color(0xFF38BDF8)),
    AccentPreset("teal", R.string.teal_theme, Color(0xFF0D9488), Color(0xFF2DD4BF)),
    AccentPreset("green", R.string.green_theme, Color(0xFF16A34A), Color(0xFF4ADE80)),
    AccentPreset("light_green", R.string.light_green_theme, Color(0xFF65A30D), Color(0xFFA3E635)),
    AccentPreset("lime", R.string.lime_theme, Color(0xFF84CC16), Color(0xFFBEF264)),
    AccentPreset("amber", R.string.amber_theme, Color(0xFFD97706), Color(0xFFFBBF24)),
    AccentPreset("yellow", R.string.yellow_theme, Color(0xFFCA8A04), Color(0xFFFACC15)),
    AccentPreset("orange", R.string.orange_theme, Color(0xFFEA580C), Color(0xFFFB923C)),
    AccentPreset("deep_orange", R.string.deep_orange_theme, Color(0xFFDC2626), Color(0xFFF87171)),
    AccentPreset("red", R.string.red_theme, Color(0xFFE11D48), Color(0xFFFB7185)),
    AccentPreset("pink", R.string.pink_theme, Color(0xFFDB2777), Color(0xFFF472B6)),
    AccentPreset("sakura", R.string.sakura_theme, Color(0xFFEC4899), Color(0xFFF9A8D4)),
    AccentPreset("purple", R.string.purple_theme, Color(0xFF9333EA), Color(0xFFC084FC)),
    AccentPreset("deep_purple", R.string.deep_purple_theme, Color(0xFF7C3AED), Color(0xFFA78BFA)),
    AccentPreset("brown", R.string.brown_theme, Color(0xFF92400E), Color(0xFFD97706)),
    AccentPreset("blue_grey", R.string.blue_grey_theme, Color(0xFF475569), Color(0xFF94A3B8)),
)

fun findAccentPreset(key: String?): AccentPreset {
    return AccentPresets.find { it.key == key } ?: AccentPresets.first()
}

fun resolveDynamicAccent(context: Context, darkTheme: Boolean): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    return runCatching {
        val resId = if (darkTheme) {
            android.R.color.system_accent1_300
        } else {
            android.R.color.system_accent1_600
        }
        val raw = Color(ContextCompat.getColor(context, resId))
        // Ensure vibrant readability against obsidian dark or alabaster light canvas
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(raw.toArgb(), hsl)
        hsl[1] = hsl[1].coerceAtLeast(0.42f)
        hsl[2] = if (darkTheme) hsl[2].coerceIn(0.62f, 0.78f) else hsl[2].coerceIn(0.38f, 0.52f)
        Color(ColorUtils.HSLToColor(hsl))
    }.getOrNull()
}

fun contrastOnColor(background: Color): Color {
    return if (background.luminance() > 0.45f) Color(0xFF0B0E14) else Color(0xFFFFFFFF)
}
