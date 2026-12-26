// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import androidx.annotation.RequiresApi
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * The installed launcher apps, across every profile the user has (personal, work, Private Space...).
 *
 * - [apps] is null until the first load finishes, which is different from "no apps".
 * - Package changes refresh only the packages that changed. Profile changes trigger a full reload.
 * - All Binder calls and icon rendering run off the main thread.
 *
 * Call [start] and [stop] from the owner's lifecycle. [scope] should be a main-thread scope that is
 * cancelled when the owner goes away (viewModelScope, or a Compose scope for now).
 */
class AppRepository(context: Context, private val scope: CoroutineScope) {

    private val app = context.applicationContext
    private val launcherApps: LauncherApps = app.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager = app.getSystemService(UserManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val order = appOrder()

    private val _apps = MutableStateFlow<List<AppEntry>?>(null)
    val apps: StateFlow<List<AppEntry>?> = _apps.asStateFlow()

    /** Serializes every change to [_apps], so a full reload and package refreshes can't interleave. */
    private val lock = Mutex()
    private var started = false
    private var reloadJob: Job? = null
    private var drainJob: Job? = null
    private val pending = LinkedHashSet<Pair<String, UserHandle>>() // touched on the main thread only

    // ---------- lifecycle ----------

    fun start() {
        if (started) return
        started = true
        launcherApps.registerCallback(callback, mainHandler)
        registerProfileReceiver()
        scheduleFullReload(0)
    }

    fun stop() {
        if (!started) return
        started = false
        launcherApps.unregisterCallback(callback)
        runCatching { app.unregisterReceiver(profileReceiver) }
        reloadJob?.cancel()
        drainJob?.cancel()
        pending.clear()
    }

    // ---------- change tracking ----------

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = enqueue(packageName, user)
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = enqueue(packageName, user)
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = enqueue(packageName, user)
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
            enqueueAll(packageNames, user)
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) =
            enqueueAll(packageNames, user)
        // Suspending apps (digital wellbeing, work profile policies) arrived with Android 7.0.
        @RequiresApi(Build.VERSION_CODES.N)
        override fun onPackagesSuspended(packageNames: Array<out String>?, user: UserHandle?) =
            enqueueAll(packageNames, user)
        @RequiresApi(Build.VERSION_CODES.N)
        override fun onPackagesUnsuspended(packageNames: Array<out String>?, user: UserHandle?) =
            enqueueAll(packageNames, user)
    }

    /** A profile appeared, disappeared, locked or unlocked: package-level events can't describe that. */
    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = scheduleFullReload(PROFILE_DEBOUNCE_MS)
    }

    private fun registerProfileReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
            addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
            // Pausing a work profile ("quiet mode") arrived with Android 7.0.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                addAction(Intent.ACTION_PROFILE_ADDED)
                addAction(Intent.ACTION_PROFILE_REMOVED)
            }
            // Private Space (Android 15) is a profile that locks and unlocks; these tell us when.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                addAction(Intent.ACTION_PROFILE_ACCESSIBLE)
                addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            app.registerReceiver(profileReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            app.registerReceiver(profileReceiver, filter)
        }
    }

    private fun enqueueAll(packages: Array<out String>?, user: UserHandle?) {
        packages?.forEach { enqueue(it, user) }
    }

    /** Adds, updates and removals all take the same path: re-query that one package and merge the result. */
    private fun enqueue(pkg: String?, user: UserHandle?) {
        if (pkg == null || user == null) return
        pending += pkg to user
        if (drainJob?.isActive != true) {
            drainJob = scope.launch {
                delay(PACKAGE_DEBOUNCE_MS) // an install fires several events in a burst; handle them together
                drain()
            }
        }
    }

    private fun scheduleFullReload(delayMs: Long) {
        reloadJob?.cancel()
        reloadJob = scope.launch {
            if (delayMs > 0) delay(delayMs)
            lock.withLock { _apps.value = loadAll() }
        }
    }

    private suspend fun drain() {
        val batch = pending.toList()
        pending.clear()
        if (batch.isEmpty()) return
        lock.withLock {
            var list = _apps.value
            if (list == null) {
                // The first full load is still running and may have missed these changes: load again.
                scheduleFullReload(0)
                return
            }
            for ((pkg, user) in batch) {
                val serial = userManager.getSerialNumberForUser(user)
                val fresh = loadUser(user, pkg, serial)
                list = mergePackage(list!!, pkg, serial, fresh, { it.pkg }, { it.userSerial }, order)
            }
            _apps.value = list
        }
    }

    // ---------- loading ----------

    private suspend fun loadAll(): List<AppEntry> = coroutineScope {
        userManager.userProfiles
            .map { user -> async { loadUser(user, null, userManager.getSerialNumberForUser(user)) } }
            .awaitAll()
            .flatten()
            .sortedWith(order)
    }

    /** Entries for [pkg] (or every package when null) of one profile. A profile we can't read counts as empty. */
    private suspend fun loadUser(user: UserHandle, pkg: String?, serial: Long): List<AppEntry> = coroutineScope {
        val infos = withContext(Dispatchers.Default) {
            try {
                launcherApps.getActivityList(pkg, user)
            } catch (e: Exception) {
                Log.w(TAG, "can't list apps for user $serial", e)
                emptyList()
            }
        }
        val metrics = app.resources.displayMetrics
        val px = (ICON_DP * metrics.density).roundToInt().coerceIn(48, 128)
        val semaphore = Semaphore(MAX_ICON_LOAD_CONCURRENT)
        infos
            .filter { it.componentName.packageName != app.packageName } // Murmur doesn't list itself
            .map { info ->
                async(Dispatchers.Default) {
                    semaphore.withPermit { toEntry(info, user, serial, px, metrics.densityDpi) }
                }
            }
            .awaitAll()
            .filterNotNull()
    }

    private fun toEntry(info: LauncherActivityInfo, user: UserHandle, serial: Long, px: Int, densityDpi: Int): AppEntry? =
        runCatching {
            val component = info.componentName
            AppEntry(
                label = runCatching { info.label.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: component.packageName,
                component = component,
                user = user,
                userSerial = serial,
                // getBadgedIcon adds the work-profile briefcase badge where one applies
                icon = renderIcon(
                    runCatching { info.getBadgedIcon(densityDpi) }.getOrNull() ?: app.packageManager.defaultActivityIcon,
                    px,
                ),
                isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            )
        }.onFailure {
            Log.w(TAG, "skipping ${info.componentName}", it)
        }.getOrNull()

    // ---------- launching ----------

    /** Starts the app in its own profile. [options] carries the launch animation. */
    fun launch(entry: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null): Boolean =
        try {
            launcherApps.startMainActivity(entry.component, entry.user, sourceBounds, options)
            true
        } catch (e: Exception) {
            Log.w(TAG, "couldn't launch ${entry.key}", e)
            false
        }

    fun showAppInfo(entry: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null): Boolean =
        try {
            launcherApps.startAppDetailsActivity(entry.component, entry.user, sourceBounds, options)
            true
        } catch (e: Exception) {
            Log.w(TAG, "couldn't open app info for ${entry.key}", e)
            false
        }

    // ---------- shortcuts ----------

    /** App shortcuts (long-press menu items) exist from Android 7.1; on 6.0 and 7.0 there are none to show. */
    suspend fun shortcuts(entry: AppEntry): List<AppShortcut> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return loadShortcuts(entry)
    }

    @RequiresApi(Build.VERSION_CODES.N_MR1)
    private suspend fun loadShortcuts(entry: AppEntry): List<AppShortcut> = withContext(Dispatchers.Default) {
        try {
            // Only the default launcher may read shortcuts; anyone else would get a SecurityException.
            if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrElse { false }) {
                return@withContext emptyList()
            }
            val query = LauncherApps.ShortcutQuery()
                .setPackage(entry.pkg)
                .setActivity(entry.component)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST,
                )
            launcherApps.getShortcuts(query, entry.user)
                .orEmpty()
                .filter { it.isEnabled }
                .sortedBy { it.rank }
                .take(MAX_SHORTCUTS)
                .map { AppShortcut(it.id, it.`package`, it.shortLabel?.toString() ?: it.id, entry.user) }
        } catch (e: Exception) {
            Log.w(TAG, "no shortcuts for ${entry.pkg}", e)
            emptyList()
        }
    }

    fun startShortcut(shortcut: AppShortcut, options: Bundle? = null): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            launcherApps.startShortcut(shortcut.pkg, shortcut.id, null, options, shortcut.user)
            true
        } catch (e: Exception) {
            Log.w(TAG, "couldn't start shortcut ${shortcut.id}", e)
            false
        }
    }

    private companion object {
        const val TAG = "Murmur"
        const val ICON_DP = 56 // the largest size an icon is drawn at
        const val MAX_SHORTCUTS = 4
        const val MAX_ICON_LOAD_CONCURRENT = 4
        const val PACKAGE_DEBOUNCE_MS = 250L
        const val PROFILE_DEBOUNCE_MS = 300L
    }
}
