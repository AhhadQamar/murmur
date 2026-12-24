// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import java.text.Normalizer
import java.util.Locale

private val Marks = Regex("\\p{M}+")

/** Lowercase and strip accents, so "cafe" finds "Café". */
fun String.foldForSearch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(Marks, "").lowercase(Locale.ROOT)

/**
 * Drawer section for a label: its first letter A-Z, or '#' for anything else.
 * NFD splits "É" into "E" plus a combining accent, so accented Latin labels land under their base letter.
 *
 * Known limitation: non-Latin scripts (Arabic, Urdu, CJK...) all land under '#'.
 */
fun sectionLetter(label: String): Char {
    val c = Normalizer.normalize(label.trim(), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}
