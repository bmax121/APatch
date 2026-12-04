package me.bmax.apatch.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavHostController
import me.bmax.apatch.ui.page.patch.PatchMode
import me.bmax.apatch.util.ModuleParser

val LocalNavigator = staticCompositionLocalOf<Navigator> {
    error("NavController not provided")
}

@Stable
class Navigator(val navController: NavHostController) {
    fun onNewIntent(intent: Intent, acceptsModuleActionShortcuts: Boolean) {
        if (intent.getStringExtra("shortcut_type") == "module_action") {
            val moduleId = intent.getStringExtra("module_id") ?: return
            if (acceptsModuleActionShortcuts && ModuleParser.isValidModuleId(moduleId)) {
                navigateToExecuteAction(moduleId)
            }
            return
        }

        val uri: Uri? = intent.data
            ?: if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra("uris", Uri::class.java)?.firstOrNull()
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra<Uri>("uris")?.firstOrNull()
            }

        if (uri != null) {
            navController.navigate(InstallPreviewRoute(uri.toString()))
        }
    }

    private var _switchToTabHandler: ((Int) -> Unit)? = null

    fun bindPager(handler: (Int) -> Unit) {
        this._switchToTabHandler = handler
    }

    fun switchToTab(index: Int) {
        _switchToTabHandler?.invoke(index)
    }

    fun navigateToModeSelect() = navController.navigate(ModeSelectRoute)
    fun navigateToAbout() = navController.navigate(AboutRoute)
    fun navigateToTheme() = navController.navigate(ThemeRoute)

    fun navigateToOnline(kpmOnly: Boolean) {
        navController.navigate(OnlineRoute(kpmOnly)) {
            launchSingleTop = true
        }
    }

    fun navigateToPatches(mode: PatchMode, uri: Uri? = null) {
        navController.navigate(PatchesRoute(mode, uri?.toString()))
    }

    fun navigateToExecuteAction(moduleId: String) {
        navController.navigate(
            TerminalRoute(
                taskType = TERMINAL_TASK_TYPE.ACTION,
                targetId = moduleId,
                moduleType = MODULE_TYPE.APM
            )
        ) {
            launchSingleTop = true
        }
    }

    fun navigateToInstall(uri: Uri, type: MODULE_TYPE = MODULE_TYPE.APM) {
        navController.navigate(
            TerminalRoute(
                taskType = TERMINAL_TASK_TYPE.INSTALL,
                targetId = uri.toString(),
                moduleType = type
            )
        ) {
            launchSingleTop = true
        }
    }

    fun navigateToInstall(uris: List<Uri>, type: MODULE_TYPE = MODULE_TYPE.APM) {
        if (uris.size == 1) {
            navigateToInstall(uris.first(), type)
            return
        }
        navController.navigate(
            TerminalRoute(
                taskType = TERMINAL_TASK_TYPE.INSTALL,
                targetId = uris.first().toString(),
                moduleType = type,
                targetIds = uris.map(Uri::toString)
            )
        ) { launchSingleTop = true }
    }

    fun popBackStack() = navController.popBackStack()
}
