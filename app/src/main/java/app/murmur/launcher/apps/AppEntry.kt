// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

import android.content.ComponentName
import android.graphics.Bitmap
import android.os.UserHandle
import app.murmur.launcher.search.SearchableApp
import java.text.Collator

/**
 * One launcher entry. Everything the UI and search need is computed once, off the main thread,
 * so scrolling and typing never redo that work. The icon is a ready-to-draw bitmap.
 */
class AppEntry(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val userSerial: Long,
    val icon: Bitmap,
    val isSystem: Boolean,
) {
    val pkg: String get() = component.packageName

    /** Identity for pins, hidden apps and launch counts. See [appKey]. */
    val key: String = appKey(component.flattenToString(), userSerial)

    /** True for the personal profile; false for work profile, Private Space and other users. */
    val isPrimaryUser: Boolean get() = userSerial == PRIMARY_USER_SERIAL

    /** Precomputed search data (folded name, words, initials, section letter). */
    val searchable = SearchableApp(key, label)
}

/** Locale-aware A-Z order that ignores case and accents, with the key as a stable tie-break. */
fun appOrder(): Comparator<AppEntry> {
    val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    return Comparator { a, b ->
        val byLabel = collator.compare(a.label, b.label)
        if (byLabel != 0) byLabel else a.key.compareTo(b.key)
    }
}

data class AppShortcut(
    val id: String,
    val pkg: String,
    val label: String,
    val user: UserHandle,
)
