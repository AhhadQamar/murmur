// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import app.murmur.launcher.ui.theme.Palette

/**
 * The accent colours the user can pick (ARGB). A closed list, not a colour wheel, so every choice is known to be
 * readable on every surface: AccentsTest checks 4.5:1 contrast for each one. The first is the Signal default.
 */
val AccentChoices: List<Int> = listOf(
    Palette.Signal, // mint
    0xFF8FB7FFL, // sky
    0xFFF2C46BL, // amber
    0xFFFF9E9EL, // rose
    0xFFC9A8FFL, // violet
).map { it.toInt() }
