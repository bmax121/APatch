package me.bmax.apatch.ui.navigation

import androidx.annotation.Keep
import kotlinx.serialization.Serializable
import me.bmax.apatch.ui.page.patch.PatchMode

@Serializable
@Keep
enum class MODULE_TYPE {
    KPM, APM
}

@Serializable
@Keep
enum class TERMINAL_TASK_TYPE {
    INSTALL, ACTION
}

@Serializable
object MainRoute

@Serializable
data class InstallPreviewRoute(val uriString: String)

@Serializable
object ModeSelectRoute

@Serializable
object AboutRoute

@Serializable
object ThemeRoute

@Serializable
data class OnlineRoute(val kpmOnly: Boolean = false)

@Serializable
data class PatchesRoute(
    val mode: PatchMode,
    val bootImageUri: String? = null
)

@Serializable
data class TerminalRoute(
    val taskType: TERMINAL_TASK_TYPE,    // INSTALL or ACTION
    val targetId: String,                // uri or module id
    val moduleType: MODULE_TYPE,         // APM or KPM
    val targetIds: List<String> = emptyList()
)
