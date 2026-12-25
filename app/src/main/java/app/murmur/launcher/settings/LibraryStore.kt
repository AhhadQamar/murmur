// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Separate file from the settings: launch counts change on every app launch, settings almost never.
private val Context.libraryDataStore by preferencesDataStore(
    name = "library",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

private val PINNED = stringPreferencesKey("pinned")
private val HIDDEN = stringSetPreferencesKey("hidden")
private val COUNTS = stringPreferencesKey("counts")

/** Persists the [Library] (pins, hidden apps, launch counts). */
class LibraryStore(context: Context) {
    private val ds = context.applicationContext.libraryDataStore

    val library: Flow<Library> = ds.safeData().map { it.toLibrary() }.distinctUntilChanged()

    suspend fun update(transform: (Library) -> Library) {
        try {
            ds.edit { prefs -> prefs.write(transform(prefs.toLibrary())) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "couldn't save library", e)
        }
    }
}

private fun Preferences.toLibrary() = Library(
    pinned = decodeKeys(this[PINNED]),
    hidden = this[HIDDEN].orEmpty(),
    counts = decodeCounts(this[COUNTS]),
)

private fun MutablePreferences.write(l: Library) {
    this[PINNED] = encodeKeys(l.pinned)
    this[HIDDEN] = l.hidden
    this[COUNTS] = encodeCounts(l.counts)
}
