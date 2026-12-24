// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { DefaultColors }
private val LocalType = staticCompositionLocalOf { DefaultType }

/** Access point: `Murmur.colors.signal`, `Murmur.type.body`. */
object Murmur {
    val colors: MurmurColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val type: MurmurTypography
        @Composable @ReadOnlyComposable get() = LocalType.current
}

@Composable
fun MurmurTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalColors provides DefaultColors,
        LocalType provides DefaultType,
        content = content,
    )
}
