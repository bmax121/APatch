package me.bmax.apatch.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.SingletonImageLoader
import kotlinx.coroutines.channels.Channel
import me.bmax.apatch.ui.navigation.LocalNavigator
import me.bmax.apatch.ui.navigation.NavGraph
import me.bmax.apatch.ui.navigation.Navigator
import me.bmax.apatch.ui.page.theme.pageScale
import me.bmax.apatch.ui.theme.APatchTheme
import me.bmax.apatch.util.ui.LocalSnackbarHost
import me.bmax.apatch.util.ui.applyAppLocale

open class MainActivity : ComponentActivity() {

    protected open val acceptsModuleActionShortcuts = false

    private var isLoading = true
    private val incomingIntents = Channel<Intent>(Channel.BUFFERED)

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(applyAppLocale(newBase))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incomingIntents.trySend(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { isLoading }
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incomingIntents.trySend(intent)
        // External intents go through the early ZIP preview first, not the raw install screen.
        setIntent(Intent())

        SingletonImageLoader.setSafe { context ->
            ImageLoader.Builder(context)
                .components {
                    add(AppIconKeyer())
                    add(AppIconFetcher.Factory(context))
                }
                .build()
        }

        setContent {
            val navController = rememberNavController()
            val navigator = remember { Navigator(navController) }
            val snackBarHostState = remember { SnackbarHostState() }

            APatchTheme {
                // page scale slider in the theme screen, 0.8x .. 1.1x
                val baseDensity = LocalDensity.current
                val scaledDensity = remember(baseDensity, pageScale) {
                    Density(baseDensity.density * pageScale, baseDensity.fontScale)
                }
                CompositionLocalProvider(
                    LocalNavigator provides navigator,
                    LocalSnackbarHost provides snackBarHostState,
                    LocalDensity provides scaledDensity,
                ) {
                    NavGraph()
                    LaunchedEffect(navigator) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            for (incomingIntent in incomingIntents) {
                                navigator.onNewIntent(incomingIntent, acceptsModuleActionShortcuts)
                            }
                        }
                    }
                }
            }
        }
        isLoading = false
    }
}

class ModuleActionShortcutActivity : MainActivity() {
    override val acceptsModuleActionShortcuts = true
}
