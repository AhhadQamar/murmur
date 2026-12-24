// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.murmur.launcher.ui.theme.Murmur
import app.murmur.launcher.ui.theme.MurmurTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private val ClockFormat = DateTimeFormatter.ofPattern("HH:mm")
private val DateFormat = DateTimeFormatter.ofPattern("EEEE · d MMM")

/**
 * Skeleton home screen: proves the theme tokens, font and build pipeline.
 * The real home (frequent list, dock arc, gestures) is built on top of this.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier, summary: String? = null) {
    val colors = Murmur.colors
    val type = Murmur.type
    val now by rememberNow()

    Box(modifier.fillMaxSize().background(colors.ink)) {
        RippleRings(Modifier.fillMaxSize(), colors.line)
        Column(Modifier.systemBarsPadding().padding(start = 28.dp, top = 40.dp)) {
            BasicText(
                text = now.format(ClockFormat),
                style = type.clock.copy(color = colors.text),
            )
            BasicText(
                text = now.format(DateFormat).lowercase(),
                style = type.body.copy(color = colors.muted),
                modifier = Modifier.padding(top = 8.dp, start = 2.dp),
            )
            if (summary != null) {
                BasicText(
                    text = summary,
                    style = type.caption.copy(color = colors.muted),
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                )
            }
        }
    }
}

/** Ticks once per minute, aligned to the minute boundary. */
@Composable
private fun rememberNow(): State<LocalDateTime> =
    produceState(LocalDateTime.now()) {
        while (true) {
            val n = LocalDateTime.now()
            value = n
            delay((60 - n.second) * 1000L - n.nano / 1_000_000L)
        }
    }

/** The brand motif: ripples radiating from the bottom-right (where the thumb is). */
@Composable
private fun RippleRings(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val center = Offset(size.width - 34.dp.toPx(), size.height - 44.dp.toPx())
        val stroke = Stroke(width = 1.dp.toPx())
        for (i in 1..6) {
            drawCircle(
                color = color.copy(alpha = 1f - i * 0.12f),
                radius = i * 64.dp.toPx(),
                center = center,
                style = stroke,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun HomePreview() {
    MurmurTheme { HomeScreen() }
}
