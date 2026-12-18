package me.bmax.apatch.ui.page.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import me.bmax.apatch.data.repository.SettingsRepository
import me.bmax.apatch.data.repository.SettingsRepositoryImpl
import me.bmax.apatch.ui.theme.refreshTheme

var pageScale: Float by mutableFloatStateOf(1.0f)

data class ThemeState(
    val nightFollowSys: Boolean = true,
    val nightEnabled: Boolean = false,
    val useSystemColor: Boolean = true,
    val customColor: String = "blue",
    val pageScale: Float = 1.0f,
    val showPageScaleDialog: Boolean = false,
)

class ThemeViewModel(
    private val settingsRepo: SettingsRepository = SettingsRepositoryImpl
) : ViewModel() {
    private val _uiState = MutableStateFlow(ThemeState())
    val uiState = _uiState.asStateFlow()

    init {
        val scale = settingsRepo.getPageScale()
        pageScale = scale
        _uiState.update {
            it.copy(
                nightFollowSys = settingsRepo.getBoolean("night_mode_follow_sys", true),
                nightEnabled = settingsRepo.getBoolean("night_mode_enabled", false),
                useSystemColor = settingsRepo.getBoolean("use_system_color_theme", true),
                customColor = settingsRepo.getString("custom_color", "blue"),
                pageScale = scale,
            )
        }
    }

    fun setNightFollowSys(enabled: Boolean) {
        settingsRepo.setBoolean("night_mode_follow_sys", enabled)
        _uiState.update { it.copy(nightFollowSys = enabled) }
        refreshTheme.value = true
    }

    fun setNightEnabled(enabled: Boolean) {
        settingsRepo.setBoolean("night_mode_enabled", enabled)
        _uiState.update { it.copy(nightEnabled = enabled) }
        refreshTheme.value = true
    }

    fun setUseSystemColor(enabled: Boolean) {
        settingsRepo.setBoolean("use_system_color_theme", enabled)
        _uiState.update { it.copy(useSystemColor = enabled) }
        refreshTheme.value = true
    }

    fun setCustomColor(name: String) {
        settingsRepo.setString("custom_color", name)
        _uiState.update { it.copy(customColor = name) }
        refreshTheme.value = true
    }

    fun setPageScale(scale: Float) {
        val clamped = scale.coerceIn(0.8f, 1.1f)
        settingsRepo.setPageScale(clamped)
        pageScale = clamped
        _uiState.update { it.copy(pageScale = clamped) }
    }

    fun showPageScaleDialog() {
        _uiState.update { it.copy(showPageScaleDialog = true) }
    }

    fun dismissPageScaleDialog() {
        _uiState.update { it.copy(showPageScaleDialog = false) }
    }
}
