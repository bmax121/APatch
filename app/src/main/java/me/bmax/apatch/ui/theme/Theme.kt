package me.bmax.apatch.ui.theme

import android.content.SharedPreferences
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import me.bmax.apatch.ui.LocalUiMode
import me.bmax.apatch.ui.UiMode
import me.bmax.apatch.ui.webui.MonetColorsProvider.UpdateCss
import me.bmax.apatch.ui.theme.apatch.APatchTheme
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private val LocalColorMode = staticCompositionLocalOf { 0 }

@Composable
fun MiuixAppTheme(
    colorMode: Int = 0,
    keyColor: Color? = null,
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val controller = when (colorMode) {
        1 -> ThemeController(ColorSchemeMode.Light)
        2 -> ThemeController(ColorSchemeMode.Dark)
        3 -> ThemeController(ColorSchemeMode.MonetSystem, keyColor = keyColor, isDark = isDark)
        4 -> ThemeController(ColorSchemeMode.MonetLight, keyColor = keyColor)
        5 -> ThemeController(ColorSchemeMode.MonetDark, keyColor = keyColor)
        else -> ThemeController(ColorSchemeMode.System)
    }
    return MiuixTheme(
        controller = controller,
        content = {
            UpdateCss()
            content()
        }
    )
}

data class AppThemeSettings(
    val uiMode: UiMode,
    val colorMode: Int,
    val keyColor: Color?,
)

fun readAppThemeSettings(prefs: SharedPreferences): AppThemeSettings = AppThemeSettings(
    uiMode = UiMode.fromValue(prefs.getString("ui_mode", null)),
    colorMode = prefs.readColorMode(),
    keyColor = prefs.getInt("key_color", 0).takeIf { it != 0 }?.let { Color(it) },
)

internal fun SharedPreferences.readColorMode(): Int = getInt(
    "color_mode",
    when {
        getBoolean("night_mode_follow_sys", true) -> 0
        getBoolean("night_mode_enabled", false) -> 2
        else -> 1
    },
)

@Composable
fun APatchAppTheme(
    settings: AppThemeSettings,
    content: @Composable () -> Unit
) {
    // Move the content across theme branches on ui_mode switch instead of
    // rebuilding it, so NavHost/pager state survives the swap.
    val preservedContent = remember {
        movableContentOf<@Composable () -> Unit> { targetContent ->
            targetContent()
        }
    }

    CompositionLocalProvider(
        LocalUiMode provides settings.uiMode,
        LocalColorMode provides settings.colorMode,
    ) {
        when (settings.uiMode) {
            UiMode.Miuix -> MiuixAppTheme(
                colorMode = settings.colorMode,
                keyColor = settings.keyColor
            ) {
                preservedContent(content)
            }

            UiMode.APatch -> APatchTheme(
                darkThemeOverride = isInDarkTheme(),
            ) { preservedContent(content) }
        }
    }
}

@Composable
@ReadOnlyComposable
fun isInDarkTheme(): Boolean {
    return when (LocalColorMode.current) {
        1, 4 -> false  // Force light mode
        2, 5 -> true   // Force dark mode
        else -> isSystemInDarkTheme()  // Follow system (0 or default)
    }
}
