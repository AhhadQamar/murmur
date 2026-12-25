// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.app.Application
import android.graphics.Rect
import android.os.Bundle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.AppRepository
import app.murmur.launcher.apps.AppShortcut
import app.murmur.launcher.settings.LibraryStore
import app.murmur.launcher.settings.PinResult
import app.murmur.launcher.settings.Settings
import app.murmur.launcher.settings.SettingsStore
import app.murmur.launcher.settings.recordLaunch
import app.murmur.launcher.settings.toggleHidden
import app.murmur.launcher.settings.togglePin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns the app list, the settings and the user's pins. It outlives the Activity, so a recreated Activity
 * doesn't reload apps or flash an empty dock.
 */
class MurmurViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppRepository(application, viewModelScope)
    private val settingsStore = SettingsStore(application)
    private val libraryStore = LibraryStore(application)

    val state: StateFlow<MurmurState> =
        combine(repo.apps, settingsStore.settings, libraryStore.library) { apps, settings, library ->
            MurmurState(ready = true, settings = settings, library = library, apps = apps)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, MurmurState.Loading)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        repo.start()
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

    /** Opens the app and, if that worked, counts the launch. */
    fun launch(entry: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null) {
        if (!repo.launch(entry, sourceBounds, options)) {
            _events.tryEmit(UiEvent.LaunchFailed)
            return
        }
        viewModelScope.launch { libraryStore.update { it.recordLaunch(entry.key) } }
    }

    fun showAppInfo(entry: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null) {
        if (!repo.showAppInfo(entry, sourceBounds, options)) _events.tryEmit(UiEvent.LaunchFailed)
    }

    suspend fun shortcutsFor(entry: AppEntry): List<AppShortcut> = repo.shortcuts(entry)

    fun startShortcut(shortcut: AppShortcut, options: Bundle? = null) {
        if (!repo.startShortcut(shortcut, options)) _events.tryEmit(UiEvent.LaunchFailed)
    }
}
