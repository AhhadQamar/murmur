// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
class MurmurColors(
    val ink: Color,
    val surface: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val signal: Color,
) {
    /** The same palette with the user's chosen accent in place of the default mint. */
    fun withSignal(signal: Color) = MurmurColors(ink, surface, raised, line, text, muted, signal)
}

internal val DefaultColors = MurmurColors(
    ink = Color(Palette.Ink),
    surface = Color(Palette.Surface),
    raised = Color(Palette.Raised),
    line = Color(Palette.Line),
    text = Color(Palette.Text),
    muted = Color(Palette.Muted),
    signal = Color(Palette.Signal),
)
