// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// A damaged file is replaced by defaults instead of crashing the launcher on every start.
private val Context.settingsDataStore by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private val ACCENT = intPreferencesKey("accent")
private val MOOD = stringPreferencesKey("mood")
private val DOCK_SLOTS = intPreferencesKey("dock_slots")
private val MIRROR_LAYOUT = booleanPreferencesKey("mirror_layout")
private val DRAWER_STYLE = stringPreferencesKey("drawer_style")
private val DRAWER_ICONS = booleanPreferencesKey("drawer_icons")
private val SEARCH_ENGINE = stringPreferencesKey("search_engine")
private val SHOW_FREQUENT = booleanPreferencesKey("show_frequent")
private val AUTO_KEYBOARD = booleanPreferencesKey("auto_keyboard")
private val INSTANT_LAUNCH = booleanPreferencesKey("instant_launch")
private val HIDE_HIDDEN_IN_SEARCH = booleanPreferencesKey("hide_hidden_in_search")

/** Persists [Settings]. A setting missing from storage reads as its default, so adding one needs no migration. */
class SettingsStore(context: Context) {
    private val ds = context.applicationContext.settingsDataStore

    val settings: Flow<Settings> = ds.safeData().map { it.toSettings() }.distinctUntilChanged()

    /** Read, change and write in one DataStore transaction, so two quick changes can't overwrite each other. */
    suspend fun update(transform: (Settings) -> Settings) {
        try {
            ds.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "couldn't save settings", e)
        }
    }
}

private fun Preferences.toSettings(): Settings {
    val d = Settings()
    return Settings(
        accent = this[ACCENT] ?: d.accent,
        mood = Mood.fromId(this[MOOD]),
        dockSlots = this[DOCK_SLOTS] ?: d.dockSlots,
        mirrorLayout = this[MIRROR_LAYOUT] ?: d.mirrorLayout,
        drawerStyle = DrawerStyle.fromId(this[DRAWER_STYLE]),
        drawerIcons = this[DRAWER_ICONS] ?: d.drawerIcons,
        searchEngine = this[SEARCH_ENGINE] ?: d.searchEngine,
        showFrequent = this[SHOW_FREQUENT] ?: d.showFrequent,
        autoKeyboard = this[AUTO_KEYBOARD] ?: d.autoKeyboard,
        instantLaunch = this[INSTANT_LAUNCH] ?: d.instantLaunch,
        hideHiddenInSearch = this[HIDE_HIDDEN_IN_SEARCH] ?: d.hideHiddenInSearch,
    ).coerced()
}

private fun MutablePreferences.write(s: Settings) {
    val c = s.coerced()
    this[ACCENT] = c.accent
    this[MOOD] = c.mood.id
    this[DOCK_SLOTS] = c.dockSlots
    this[MIRROR_LAYOUT] = c.mirrorLayout
    this[DRAWER_STYLE] = c.drawerStyle.id
    this[DRAWER_ICONS] = c.drawerIcons
    this[SEARCH_ENGINE] = c.searchEngine
    this[SHOW_FREQUENT] = c.showFrequent
    this[AUTO_KEYBOARD] = c.autoKeyboard
    this[INSTANT_LAUNCH] = c.instantLaunch
    this[HIDE_HIDDEN_IN_SEARCH] = c.hideHiddenInSearch
}
