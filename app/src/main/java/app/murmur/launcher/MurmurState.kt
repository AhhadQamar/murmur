// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.settings.Library
import app.murmur.launcher.settings.Settings
import app.murmur.launcher.settings.frequentKeys
import app.murmur.launcher.settings.pinnedKeys

/**
 * Everything the UI draws from, in one immutable snapshot. [ready] is false until the saved settings and pins
 * have been read, so the UI can wait instead of flashing defaults. [apps] is null until the first app load
 * finishes, which is different from "no apps".
 */
data class MurmurState(
    val ready: Boolean,
    val settings: Settings,
    val library: Library,
    val apps: List<AppEntry>?,
) {
    /** Keys of the apps installed right now. */
    val liveKeys: Set<String> by lazy(LazyThreadSafetyMode.NONE) { apps.orEmpty().mapTo(HashSet()) { it.key } }

    /** Apps that are not hidden, in A-Z order. */
    val visible: List<AppEntry> by lazy(LazyThreadSafetyMode.NONE) {
        apps.orEmpty().filter { it.key !in library.hidden }
    }

    /** The dock, in pin order. */
    val pinned: List<AppEntry> by lazy(LazyThreadSafetyMode.NONE) {
        val byKey = visible.associateBy { it.key }
        library.pinnedKeys(liveKeys, settings.dockSlots).mapNotNull { byKey[it] }
    }

    /** Most-launched apps, for the home screen. */
    val frequent: List<AppEntry> by lazy(LazyThreadSafetyMode.NONE) {
        val byKey = visible.associateBy { it.key }
        frequentKeys(visible.map { it.key }, library.counts).mapNotNull { byKey[it] }
    }

    companion object {
        val Loading = MurmurState(ready = false, settings = Settings(), library = Library(), apps = null)
    }
}

/** What failed, when something couldn't be started. The UI turns this into a short message. */
enum class FailedAction { App, Browser, Settings, Clock, Uninstall }

/** One-off things the UI should tell the user about. */
sealed interface UiEvent {
    data class DockFull(val max: Int) : UiEvent
    data class ActionFailed(val action: FailedAction) : UiEvent
    data object Copied : UiEvent
}
