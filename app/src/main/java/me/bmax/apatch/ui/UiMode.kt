package me.bmax.apatch.ui

import androidx.compose.runtime.staticCompositionLocalOf

enum class UiMode(val value: String) {
    Miuix("miuix"),
    APatch("apatch");

    companion object {
        fun fromValue(value: String?): UiMode = when (value) {
            Miuix.value -> Miuix
            else -> APatch
        }
    }
}

val LocalUiMode = staticCompositionLocalOf { UiMode.APatch }
