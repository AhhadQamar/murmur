// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LocalColors = staticCompositionLocalOf { DefaultColors }
private val LocalType = staticCompositionLocalOf { DefaultType }

/** Access point: `Murmur.colors.signal`, `Murmur.type.body`. */
object Murmur {
    val colors: MurmurColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val type: MurmurTypography
        @Composable @ReadOnlyComposable get() = LocalType.current
}

/** [accent] replaces the default mint accent (the user's choice in settings). */
@Composable
fun MurmurTheme(accent: Color? = null, content: @Composable () -> Unit) {
    val colors = remember(accent) { if (accent == null) DefaultColors else DefaultColors.withSignal(accent) }
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalType provides DefaultType,
        content = content,
    )
}
