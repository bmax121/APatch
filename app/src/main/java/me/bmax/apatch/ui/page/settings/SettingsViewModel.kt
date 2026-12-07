package me.bmax.apatch.ui.page.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import android.util.Log
import androidx.core.app.LocaleManagerCompat
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.bmax.apatch.APApplication
import me.bmax.apatch.Natives
import me.bmax.apatch.R
import me.bmax.apatch.apApp
import me.bmax.apatch.data.repository.SettingsRepository
import me.bmax.apatch.data.repository.SettingsRepositoryImpl
import me.bmax.apatch.util.getKernelVersionCode
import me.bmax.apatch.util.isGkiKernel
import me.bmax.apatch.util.isJailbreakMode
import me.bmax.apatch.util.rootShellForResult

class SettingsViewModel(
    private val settingsRepo: SettingsRepository = SettingsRepositoryImpl
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadPersistentSettings()
        observeApatchState()
        refreshCacheSize()
        refreshSuPath()
        refreshJailbreakState()
    }

    private fun refreshJailbreakState() {
        viewModelScope.launch(Dispatchers.IO) {
            val jailbreak = isJailbreakMode()
            _uiState.update { it.copy(isJailbreak = jailbreak) }
        }
    }

    private fun loadPersistentSettings() {
        val languagesValues = apApp.resources.getStringArray(R.array.languages_values)
        // Read the persisted override first so the displayed language stays in
        // sync on API < 33, where LocaleManager persistence is unavailable.
        val tag = apApp.getSharedPreferences(APApplication.SP_NAME, Context.MODE_PRIVATE)
            .getString("app_lang", "")
        val currentTag = if (tag.isNullOrEmpty()) {
            val currentLocales = LocaleManagerCompat.getApplicationLocales(apApp)
            if (currentLocales.isEmpty) null else currentLocales.get(0)?.toLanguageTag()
        } else {
            tag
        }

        _uiState.update {
            it.copy(
                selinuxHideEnabled = settingsRepo.getBoolean(SELINUX_HIDE_PREF, false),
                enableWebDebugging = settingsRepo.getBoolean("enable_web_debugging", false),
                checkUpdate = settingsRepo.getBoolean("check_update", true),
                currentLanguageIndex = languagesValues.indexOf(tag).coerceAtLeast(0),
                kernelVersionCode = getKernelVersionCode(),
                isGki = isGkiKernel()
            )
        }
    }

    private fun observeApatchState() {
        viewModelScope.launch {
            APApplication.apStateLiveData.asFlow().collectLatest { state ->
                val kReady = state != APApplication.State.UNKNOWN_STATE
                val aReady = state in listOf(
                    APApplication.State.ANDROIDPATCH_INSTALLING,
                    APApplication.State.ANDROIDPATCH_INSTALLED,
                    APApplication.State.ANDROIDPATCH_NEED_UPDATE
                )

                // Publish ready flags immediately so a slow or wedged root shell never hides Settings options.
                _uiState.update {
                    it.copy(
                        isKpatchReady = kReady,
                        isApatchReady = aReady,
                        isApatchInstalled = state == APApplication.State.ANDROIDPATCH_INSTALLED ||
                                state == APApplication.State.ANDROIDPATCH_NEED_UPDATE,
                    )
                }

                val globalMount = if (kReady && aReady) {
                    withContext(Dispatchers.IO) {
                        settingsRepo.isGlobalNamespaceEnabled()
                    }
                } else {
                    false
                }
                _uiState.update { it.copy(isGlobalNamespaceEnabled = globalMount) }
            }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val size = settingsRepo.calculateCacheSize()
            _uiState.update { it.copy(cacheSize = size) }
        }
    }

    fun refreshSuPath() {
        viewModelScope.launch(Dispatchers.IO) {
            val suPath = Natives.suPath()
            _uiState.update { it.copy(suPath = suPath) }
        }
    }

    fun toggleGlobalNamespace(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = settingsRepo.setGlobalNamespaceEnabled(enabled)
            if (success) {
                _uiState.update { it.copy(isGlobalNamespaceEnabled = enabled) }
            }
        }
    }

    /**
     * Enabling SELinux hide on an untested kernel asks for confirmation first;
     * disabling is always safe and applied immediately.
     */
    fun requestSelinuxHide(enabled: Boolean) {
        if (enabled && _uiState.value.selinuxHideNeedsWarning) {
            showDialog(SettingDialogType.SELINUX_HIDE_WARNING)
        } else {
            applySelinuxHide(enabled)
        }
    }

    fun confirmSelinuxHide() {
        dismissDialog()
        applySelinuxHide(true)
    }

    private fun applySelinuxHide(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val command = if (enabled) {
                "touch ${APApplication.SELINUX_HIDE_FILE}"
            } else {
                "rm -f ${APApplication.SELINUX_HIDE_FILE}"
            }
            val success = runCatching { rootShellForResult(command).isSuccess }
                .getOrDefault(false)
            Log.d("SelinuxHideToggle", "$command result: $success")
            if (success) {
                settingsRepo.setBoolean(SELINUX_HIDE_PREF, enabled)
                _uiState.update { it.copy(selinuxHideEnabled = enabled) }
            }
        }
    }

    fun setWebDebugging(enabled: Boolean) {
        settingsRepo.setBoolean("enable_web_debugging", enabled)
        _uiState.update { it.copy(enableWebDebugging = enabled) }
    }

    fun setCheckUpdate(enabled: Boolean) {
        settingsRepo.setBoolean("check_update", enabled)
        _uiState.update { it.copy(checkUpdate = enabled) }
    }

    fun showDialog(dialogType: SettingDialogType) {
        if (dialogType == SettingDialogType.RESET_SU_PATH) {
            refreshSuPath()
        }
        _uiState.update { it.copy(currentDialog = dialogType) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(currentDialog = SettingDialogType.NONE) }
    }

    fun resetSuPath(newPath: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = settingsRepo.resetSuPath(newPath)
            withContext(Dispatchers.Main) {
                onResult(success)
            }
        }
    }

    fun updateLanguage(context: Context, localeTag: String, index: Int) {
        _uiState.update { it.copy(currentLanguageIndex = index) }

        // Persist the override so attachBaseContext() on MainActivity can apply
        // it on API < 33 (LocaleManager handles persistence natively on 33+).
        APApplication.sharedPreferences.edit {
            putString("app_lang", localeTag)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val locales = if (localeTag.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(localeTag)
            }
            // Native API 33+ handles persistence and lifecycle automatically.
            localeManager.applicationLocales = locales
        } else {
            // Recreate the activity so attachBaseContext() re-applies the locale.
            (context as? Activity)?.recreate()
        }
    }

    companion object {
        private const val SELINUX_HIDE_PREF = "selinux_hide_enabled"
    }
}
