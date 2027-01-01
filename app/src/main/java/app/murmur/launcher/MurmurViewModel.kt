// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.app.Application
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.AppRepository
import app.murmur.launcher.apps.AppShortcut
import app.murmur.launcher.search.SearchBang
import app.murmur.launcher.search.WebEngines
import app.murmur.launcher.search.buildSearchUrl
import app.murmur.launcher.settings.LibraryStore
import app.murmur.launcher.settings.PinResult
import app.murmur.launcher.settings.Settings
import app.murmur.launcher.settings.SettingsStore
import app.murmur.launcher.settings.recordLaunch
import app.murmur.launcher.settings.toggleHidden
import app.murmur.launcher.settings.togglePin
import app.murmur.launcher.system.copyToClipboard
import app.murmur.launcher.system.findClockApp
import app.murmur.launcher.system.launchAnimation
import app.murmur.launcher.system.openSettingsPage
import app.murmur.launcher.system.openUrl
import app.murmur.launcher.system.startSafely
import app.murmur.launcher.system.uninstallApp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns the app list, the settings and the user's pins. It outlives the Activity, so a recreated Activity
 * doesn't reload apps or flash an empty dock.
 */
class MurmurViewModel(private val appContext: Application) : AndroidViewModel(appContext) {
    private val repo = AppRepository(appContext, viewModelScope)
    private val settingsStore = SettingsStore(appContext)
    private val libraryStore = LibraryStore(appContext)

    val state: StateFlow<MurmurState> =
        combine(repo.apps, settingsStore.settings, libraryStore.library) { apps, settings, library ->
            MurmurState(ready = true, settings = settings, library = library, apps = apps)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MurmurState.Loading)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    /** Key of the app whose long-press menu is open. A key, not an AppEntry, so it vanishes if the app does. */
    private val _menuKey = MutableStateFlow<String?>(null)
    val menuKey: StateFlow<String?> = _menuKey.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    init {
        repo.start()
    }

    fun openSettings() {
        _settingsOpen.value = true
    }

    fun closeSettings() {
        _settingsOpen.value = false
    }

    fun openDrawer() {
        _drawerOpen.value = true
    }

    fun closeDrawer() {
        _drawerOpen.value = false
    }

    fun openMenu(key: String) {
        _menuKey.value = key
    }

    fun closeMenu() {
        _menuKey.value = null
    }

    /** The Home button: back to the plain home screen, whatever was open. */
    fun onHomePressed() = closeOverlays()

    private fun closeOverlays() {
        _drawerOpen.value = false
        _settingsOpen.value = false
        _menuKey.value = null
    }

    override fun onCleared() {
        repo.stop()
    }

    fun updateSettings(transform: (Settings) -> Settings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun togglePin(key: String) {
        val current = state.value
        viewModelScope.launch {
            var result = PinResult.Unpinned
            // decided inside the update, so it sees the latest stored pins, not a stale snapshot
            libraryStore.update { lib ->
                val (next, r) = lib.togglePin(key, current.liveKeys, current.settings.dockSlots)
                result = r
                next
            }
            if (result == PinResult.DockFull) _events.tryEmit(UiEvent.DockFull(current.settings.dockSlots))
        }
    }

    fun toggleHidden(key: String) {
        viewModelScope.launch { libraryStore.update { it.toggleHidden(key) } }
    }

    private fun fail(action: FailedAction) {
        _events.tryEmit(UiEvent.ActionFailed(action))
    }

    /** Opens the app with Murmur's transition and, if that worked, counts the launch. */
    fun launch(
        entry: AppEntry,
        sourceBounds: Rect? = null,
        options: Bundle? = launchAnimation(appContext),
    ) {
        if (!repo.launch(entry, sourceBounds, options)) {
            fail(FailedAction.App)
            return
        }
        closeOverlays() // coming back to Murmur should show home, not a half-finished search
        viewModelScope.launch { libraryStore.update { it.recordLaunch(entry.key) } }
    }

    fun showAppInfo(entry: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null) {
        if (!repo.showAppInfo(entry, sourceBounds, options)) fail(FailedAction.App)
    }

    /** Starts the system uninstaller. The user confirms there; we don't know the outcome. */
    fun uninstall(entry: AppEntry) {
        if (!uninstallApp(appContext, entry)) fail(FailedAction.Uninstall)
    }

    /**
     * Opens the phone's clock app: the installed one we can find in the app list, else Android's generic "show
     * alarms" request. Not counted as a launch: tapping the clock shouldn't push Clock into "frequent".
     */
    fun openClock() {
        val app = findClockApp(state.value.apps.orEmpty(), { it.pkg }, { it.label })
        if (app != null && repo.launch(app, null, launchAnimation(appContext))) return
        if (!startSafely(appContext, Intent(AlarmClock.ACTION_SHOW_ALARMS))) fail(FailedAction.Clock)
    }

    suspend fun shortcutsFor(entry: AppEntry): List<AppShortcut> = repo.shortcuts(entry)

    fun startShortcut(shortcut: AppShortcut, options: Bundle? = null) {
        if (repo.startShortcut(shortcut, options)) closeOverlays() else fail(FailedAction.App)
    }

    // ---- search results ----

    /** Copies a calculator result. Android 13+ shows its own "copied" message, so we only add ours before that. */
    fun copyResult(text: String) {
        copyToClipboard(appContext, text)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) _events.tryEmit(UiEvent.Copied)
    }

    /** Opens a bang search such as "y cats" (YouTube). */
    fun runBang(bang: SearchBang, text: String) = openWebPage(buildSearchUrl(bang.url, text))

    /** Searches the web with the engine chosen in settings. */
    fun searchWeb(text: String) {
        val engine = WebEngines.byId(state.value.settings.searchEngine)
        openWebPage(buildSearchUrl(engine.url, text))
    }

    private fun openWebPage(url: String) {
        if (openUrl(appContext, url)) closeOverlays() else fail(FailedAction.Browser)
    }

    /** Opens a system settings screen found by search. */
    fun openSetting(action: String) {
        if (openSettingsPage(appContext, action)) closeOverlays() else fail(FailedAction.Settings)
    }
}
