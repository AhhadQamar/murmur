// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import app.murmur.launcher.search.WebEngines
import app.murmur.launcher.ui.theme.Palette

/** What the background does. Fixed: always the Signal palette. Day: colours drift through the day. Wallpaper: show the user's. */
enum class Mood(val id: String) {
    Fixed("fixed"),
    Day("day"),
    Wallpaper("wallpaper");

    companion object {
        /** Unknown or missing ids (a setting from a newer version, say) fall back to the default. */
        fun fromId(id: String?): Mood = entries.firstOrNull { it.id == id } ?: Fixed
    }
}

/** Grid is the default; Index and Tide are the alternatives from the design. */
enum class DrawerStyle(val id: String) {
    Grid("grid"),
    Index("index"),
    Tide("tide");

    companion object {
        fun fromId(id: String?): DrawerStyle = entries.firstOrNull { it.id == id } ?: Grid
    }
}

const val MIN_DOCK_SLOTS = 3
const val MAX_DOCK_SLOTS = 6
const val DEFAULT_DOCK_SLOTS = 5

/**
 * Every user-changeable setting, in one immutable object. To add a setting: add a field here, then its
 * two lines in SettingsStore. Nothing else. Change one with `update { it.copy(...) }`.
 */
data class Settings(
    /** ARGB. The one accent colour. */
    val accent: Int = Palette.Signal.toInt(),
    val mood: Mood = Mood.Fixed,
    val dockSlots: Int = DEFAULT_DOCK_SLOTS,
    /** Mirrors the dock arc to the bottom-left, for left-handed use. */
    val mirrorLayout: Boolean = false,
    val drawerStyle: DrawerStyle = DrawerStyle.Grid,
    /** Show app icons in the text drawers (Index, Tide). Grid always shows icons. */
    val drawerIcons: Boolean = false,
    val searchEngine: String = WebEngines.all.first().id,
    val showFrequent: Boolean = true,
    /** Open the keyboard when the drawer opens. */
    val autoKeyboard: Boolean = false,
    /** Open the app by itself when it is the only search result. */
    val instantLaunch: Boolean = false,
    val hideHiddenInSearch: Boolean = false,
) {
    /** Puts out-of-range values (from a hand-edited backup, or a future version) back inside what the UI supports. */
    fun coerced(): Settings = copy(
        dockSlots = dockSlots.coerceIn(MIN_DOCK_SLOTS, MAX_DOCK_SLOTS),
        searchEngine = WebEngines.byId(searchEngine).id,
        // an accent not on our list (hand-edited backup, future version) might be unreadable: use the default
        accent = if (accent in AccentChoices) accent else AccentChoices.first(),
    )
}
