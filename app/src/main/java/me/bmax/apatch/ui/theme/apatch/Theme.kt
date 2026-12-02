package me.bmax.apatch.ui.theme.apatch

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.MutableLiveData
import me.bmax.apatch.APApplication
import me.bmax.apatch.ui.component.APPressIndication
import me.bmax.apatch.ui.webui.MonetColorsProvider

@Immutable
data class APatchColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfacePressed: Color,
    val surfaceDock: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val accentBorder: Color,
    val success: Color,
    val onSuccess: Color,
    val successSubtle: Color,
    val warning: Color,
    val onWarning: Color,
    val warningSubtle: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerSubtle: Color,
    val consoleBg: Color,
    val consoleText: Color,
    val consoleBorder: Color,
    val scrim: Color,
)

private fun buildDarkColors(accent: Color): APatchColors {
    val onAccent = contrastOnColor(accent)
    return APatchColors(
        isDark = true,
        background = Color(0xFF0A0C10),
        backgroundElevated = Color(0xFF10131A),
        surface = Color(0xFF131720),
        surfaceVariant = Color(0xFF1B202C),
        surfacePressed = Color(0xFF222838),
        surfaceDock = Color(0xEB151923),
        border = Color(0x14FFFFFF),
        borderStrong = Color(0x26FFFFFF),
        divider = Color(0x10FFFFFF),
        textPrimary = Color(0xFFF2F5FA),
        textSecondary = Color(0xFF9BA5B7),
        textTertiary = Color(0xFF667085),
        accent = accent,
        onAccent = onAccent,
        accentSubtle = accent.copy(alpha = 0.15f),
        accentBorder = accent.copy(alpha = 0.35f),
        success = Color(0xFF10B981),
        onSuccess = Color(0xFF042218),
        successSubtle = Color(0x2410B981),
        warning = Color(0xFFF59E0B),
        onWarning = Color(0xFF261700),
        warningSubtle = Color(0x24F59E0B),
        danger = Color(0xFFEF4444),
        onDanger = Color(0xFFFFFFFF),
        dangerSubtle = Color(0x24EF4444),
        consoleBg = Color(0xFF0B0E14),
        consoleText = Color(0xFFD6DEEB),
        consoleBorder = Color(0x1AFFFFFF),
        scrim = Color(0xB3000000),
    )
}

private fun buildLightColors(accent: Color): APatchColors {
    val onAccent = contrastOnColor(accent)
    return APatchColors(
        isDark = false,
        background = Color(0xFFF4F6FA),
        backgroundElevated = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEEF2F7),
        surfacePressed = Color(0xFFE4E9F2),
        surfaceDock = Color(0xF0FFFFFF),
        border = Color(0x120F172A),
        borderStrong = Color(0x220F172A),
        divider = Color(0x0D0F172A),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textTertiary = Color(0xFF94A3B8),
        accent = accent,
        onAccent = onAccent,
        accentSubtle = accent.copy(alpha = 0.11f),
        accentBorder = accent.copy(alpha = 0.28f),
        success = Color(0xFF059669),
        onSuccess = Color(0xFFFFFFFF),
        successSubtle = Color(0x1A059669),
        warning = Color(0xFFD97706),
        onWarning = Color(0xFFFFFFFF),
        warningSubtle = Color(0x1AD97706),
        danger = Color(0xFFDC2626),
        onDanger = Color(0xFFFFFFFF),
        dangerSubtle = Color(0x1ADC2626),
        consoleBg = Color(0xFF111622),
        consoleText = Color(0xFFE2E8F0),
        consoleBorder = Color(0x220F172A),
        scrim = Color(0x660F172A),
    )
}

val LocalAPatchColors = staticCompositionLocalOf { buildDarkColors(Color(0xFF60A5FA)) }
val LocalAPatchTypography = staticCompositionLocalOf { DefaultAPatchTypography }
val LocalAPContentColor = compositionLocalOf { Color(0xFFF2F5FA) }

object APatchTheme {
    val colors: APatchColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAPatchColors.current

    val typography: APatchTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalAPatchTypography.current
}

@Composable
private fun SystemBarStyle(
    darkMode: Boolean,
    statusBarScrim: Color = Color.Transparent,
    navigationBarScrim: Color = Color.Transparent
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity ?: return

    SideEffect {
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                statusBarScrim.toArgb(),
                statusBarScrim.toArgb(),
            ) { darkMode },
            navigationBarStyle = when {
                darkMode -> SystemBarStyle.dark(navigationBarScrim.toArgb())
                else -> SystemBarStyle.light(
                    navigationBarScrim.toArgb(),
                    navigationBarScrim.toArgb(),
                )
            }
        )
    }
}

val refreshTheme = MutableLiveData(false)

@Composable
fun APatchTheme(
    darkThemeOverride: Boolean? = null,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = APApplication.sharedPreferences

    var darkThemeFollowSys by remember {
        mutableStateOf(prefs.getBoolean("night_mode_follow_sys", true))
    }
    var nightModeEnabled by remember {
        mutableStateOf(prefs.getBoolean("night_mode_enabled", false))
    }
    var dynamicColor by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                prefs.getBoolean("use_system_color_theme", true)
            } else false
        )
    }
    var customColorScheme by remember {
        mutableStateOf(prefs.getString("custom_color", "blue"))
    }

    val refreshThemeObserver by refreshTheme.observeAsState(false)
    if (refreshThemeObserver == true) {
        darkThemeFollowSys = prefs.getBoolean("night_mode_follow_sys", true)
        nightModeEnabled = prefs.getBoolean("night_mode_enabled", false)
        dynamicColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            prefs.getBoolean("use_system_color_theme", true)
        } else false
        customColorScheme = prefs.getString("custom_color", "blue")
        refreshTheme.postValue(false)
    }

    val darkTheme = darkThemeOverride ?: if (darkThemeFollowSys) {
        isSystemInDarkTheme()
    } else {
        nightModeEnabled
    }

    val preset = remember(customColorScheme) { findAccentPreset(customColorScheme) }
    val accentColor = accentOverride ?: remember(dynamicColor, darkTheme, preset) {
        val dynamic = if (dynamicColor) resolveDynamicAccent(context, darkTheme) else null
        dynamic ?: if (darkTheme) preset.darkAccent else preset.lightAccent
    }

    val colors = remember(darkTheme, accentColor) {
        if (darkTheme) buildDarkColors(accentColor) else buildLightColors(accentColor)
    }

    SystemBarStyle(darkMode = darkTheme)

    CompositionLocalProvider(
        LocalAPatchColors provides colors,
        LocalAPatchTypography provides DefaultAPatchTypography,
        LocalAPContentColor provides colors.textPrimary,
        LocalIndication provides APPressIndication,
    ) {
        MonetColorsProvider.UpdateCss()
        content()
    }
}
