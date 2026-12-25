// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

internal const val TAG = "Murmur"

/** Reading never throws (except cancellation): unreadable storage just means defaults. */
internal fun DataStore<Preferences>.safeData(): Flow<Preferences> =
    data.catch { e ->
        if (e is IOException) {
            Log.e(TAG, "storage unreadable, using defaults", e)
            emit(emptyPreferences())
        } else {
            throw e
        }
    }
