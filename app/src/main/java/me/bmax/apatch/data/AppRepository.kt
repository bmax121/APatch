package me.bmax.apatch.data

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.IBinder
import android.os.Parcelable
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.parcelize.Parcelize
import me.bmax.apatch.IAPRootService
import me.bmax.apatch.Natives
import me.bmax.apatch.apApp
import me.bmax.apatch.services.RootServices
import me.bmax.apatch.util.HanziToPinyin
import me.bmax.apatch.util.PkgConfig
import me.bmax.apatch.util.RootIo
import me.bmax.apatch.util.createRootShell
import me.bmax.apatch.util.getRootShell
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AppRepository"

private const val ROOT_SERVICE_CONNECT_TIMEOUT_MS = 10_000L

@Immutable
@Parcelize
data class AppInfo(
    val label: String,
    val lowercaseLabel: String,
    val pinyinLabel: String,
    val packageName: String,
    val isSystem: Boolean,
    val uid: Int,
    val firstInstallTime: Long,
    val versionName: String,
    val versionCode: Long,
    val packageInfo: PackageInfo,
    val config: PkgConfig.Config
) : Parcelable {
    val userId: Int get() = uid / 100_000
    val orderKey: String get() = "$packageName#$uid"
}

object AppRepository {
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps = _apps.asStateFlow()

    val ApplicationInfo.isActuallyInstalled: Boolean
        get() = sourceDir != null && java.io.File(sourceDir).exists()

    private val fetchMutex = Mutex()
    // libsu keeps its pending connection until the root process announces its Binder.
    // This reference and the connection callbacks are confined to the main thread.
    private var pendingRootBinding: RootServiceBinding? = null
    @Volatile
    private var cachedShellSuspect = false

    private var appListScan: Deferred<Result<Unit>>? = null
    private val scanScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Loads the installed-app list used by the superuser UI and the WebUI bridge.
     *
     * Returns a failure instead of leaving [apps] untouched when root is unavailable or the
     * root service cannot be bound: an empty success would be indistinguishable from "no
     * apps" and the UI would stop retrying.
     *
     * A refresh always rescans unless a scan is already running, so a fresh screen sees
     * newly installed apps.
     */
    suspend fun fetchAppList(): Result<Unit> = loadApps(useCache = false)

    /**
     * Returns the cached list when one is available and [useCache] allows it; otherwise
     * starts a scan or joins the one already in flight. This lets the WebUI bridge load
     * the list on first use without racing the superuser screen or another WebUI call.
     */
    suspend fun loadApps(useCache: Boolean = true): Result<Unit> {
        if (useCache && _apps.value.isNotEmpty()) return Result.success(Unit)
        val scan = synchronized(this) {
            appListScan?.takeIf { it.isActive } ?: scanScope.async {
                fetchAppListInternal()
            }.also { appListScan = it }
        }
        return scan.await()
    }

    private suspend fun fetchAppListInternal(): Result<Unit> = fetchMutex.withLock {
        var connection: ServiceConnection? = null
        var temporaryShell: Shell? = null
        try {
            val cached = getRootShell()
            val shell = withContext(Dispatchers.IO) {
                ensureWritableMainJar()
                if (!cachedShellSuspect && cached.isRoot && cached.isAlive) {
                    cached
                } else {
                    createRootShell(requireRoot = true).also { temporaryShell = it }
                }
            }
            val binder = withContext(Dispatchers.Main) {
                withTimeoutOrNull(ROOT_SERVICE_CONNECT_TIMEOUT_MS) {
                    connectRootService(shell)?.let { (binder, boundConnection) ->
                        connection = boundConnection
                        binder
                    }
                }
            } ?: run {
                if (shell === cached) cachedShellSuspect = true
                error("Unable to connect to the root service")
            }
            cachedShellSuspect = false

            withContext(Dispatchers.IO) {
                val service = IAPRootService.Stub.asInterface(binder)
                val allPackages = service.getPackages(0)
                val pm = apApp.packageManager
                val h2p = HanziToPinyin.getInstance()

                val uids = Natives.suUids().toSet()
                // Root-only read, elevated on a throwaway thread (see PkgConfig).
                val configs = PkgConfig.readConfigsPrivileged()

                val newApps = allPackages.list.map { pkg ->
                    async {
                        val appInfo = pkg.applicationInfo ?: return@async null
                        if (!appInfo.isActuallyInstalled) return@async null

                        val uid = appInfo.uid

                        val actProfile = if (uids.contains(uid)) Natives.suProfile(uid) else null

                        val config = (configs[uid] ?: PkgConfig.Config(
                            pkg.packageName,
                            Natives.isUidExcluded(uid),
                            0,
                            Natives.Profile(uid = uid)
                        )).apply {
                            allow = if (actProfile != null) 1 else 0
                            if (actProfile != null) profile = actProfile
                        }

                        val label = appInfo.loadLabel(pm).toString()
                        val pinyin = h2p.toPinyinString(label).lowercase(Locale.getDefault())
                        val lowerLabel = label.lowercase(Locale.getDefault())
                        AppInfo(
                            label = label,
                            lowercaseLabel = lowerLabel,
                            pinyinLabel = pinyin,
                            packageName = pkg.packageName,
                            isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                            uid = uid,
                            firstInstallTime = pkg.firstInstallTime,
                            versionName = pkg.versionName ?: "",
                            versionCode = PackageInfoCompat.getLongVersionCode(pkg),
                            packageInfo = pkg,
                            config = config
                        )
                    }
                }.awaitAll().filterNotNull()
                _apps.value = newApps
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fetch failed", e)
            Result.failure(e)
        } finally {
            // Cancellation must not skip the unbind, or the connection is leaked.
            // Use libsu's unbind so its connection bookkeeping is updated too.
            connection?.let {
                withContext(NonCancellable + Dispatchers.Main) {
                    runCatching { RootServices.unbind(it) }
                }
            }
            temporaryShell?.let {
                withContext(NonCancellable + Dispatchers.IO) {
                    runCatching { it.close() }
                }
            }
        }
    }

    private fun ensureWritableMainJar() {
        val mainJar = File(apApp.createDeviceProtectedStorageContext().cacheDir, "main.jar")
        if (mainJar.exists() && !mainJar.canWrite()) {
            if (!mainJar.delete()) {
                runCatching { RootIo.withRootBlocking { mainJar.delete() } }
            }
        }
    }

    private suspend fun connectRootService(shell: Shell): Pair<IBinder, ServiceConnection>? {
        val binding = pendingRootBinding ?: RootServiceBinding().also {
            val intent = Intent(apApp, RootServices::class.java)
            it.task = RootServices.bindOrTask(intent, ContextCompat.getMainExecutor(apApp), it)
            pendingRootBinding = it
        }
        val result = CompletableDeferred<IBinder?>()
        binding.waiter = result
        var connected = false
        try {
            binding.start(shell, result)
            val binder = result.await() ?: return null
            connected = true
            return binder to binding
        } finally {
            result.cancel()
            binding.waiter = null
            if (!connected && pendingRootBinding !== binding) {
                runCatching { RootServices.unbind(binding) }
            }
        }
    }

    private class RootServiceBinding : ServiceConnection {
        var task: Shell.Task? = null
        var waiter: CompletableDeferred<IBinder?>? = null
        private val launching = AtomicBoolean()

        fun start(shell: Shell, result: CompletableDeferred<IBinder?>) {
            // After a timeout, retry the original task on the next refresh. Registering
            // another connection would only queue it behind libsu's pending launch.
            val launchTask = task ?: return
            if (!launching.compareAndSet(false, true)) return
            try {
                Shell.EXECUTOR.execute {
                    val launchResult = runCatching {
                        if (result.isActive) shell.execTask(launchTask)
                    }
                    launching.set(false)
                    launchResult.exceptionOrNull()?.let { result.completeExceptionally(it) }
                }
            } catch (e: Exception) {
                launching.set(false)
                throw e
            }
        }

        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) = finish(binder)
        override fun onNullBinding(name: ComponentName?) = finish(null)
        override fun onServiceDisconnected(name: ComponentName?) {}

        private fun finish(binder: IBinder?) {
            if (pendingRootBinding === this) pendingRootBinding = null
            val result = waiter
            if (result != null) {
                result.complete(binder)
            } else {
                // A Binder can arrive after the refresh that launched it has timed out.
                runCatching { RootServices.unbind(this) }
            }
        }
    }

    fun updateLocalConfig(uid: Int, newConfig: PkgConfig.Config) {
        _apps.update { currentList ->
            currentList.map { app ->
                if (app.uid == uid) {
                    app.copy(config = newConfig.copy(pkg = app.packageName))
                } else {
                    app
                }
            }
        }
    }

    suspend fun stopRootService() {
        withContext(Dispatchers.Main) {
            try {
                val intent = Intent(apApp, RootServices::class.java)
                RootServices.stop(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Stop RootService failed", e)
            }
        }
    }
}
