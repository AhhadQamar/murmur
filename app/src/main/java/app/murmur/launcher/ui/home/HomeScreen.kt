// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.murmur.launcher.MurmurState
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.appSummary
import app.murmur.launcher.ui.theme.Murmur
import app.murmur.launcher.ui.theme.MurmurTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * TEMPORARY scaffold. Clock, date, app count, "frequent" and a plain list of every app: tap a name to
 * open it, tap "pin" to pin it. It exists so the app list, pins and launch counts can be tried on a phone
 * before the real drawer is built; the Grid drawer replaces the list.
 */
@Composable
fun HomeScreen(
    state: MurmurState,
    onLaunch: (AppEntry) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Murmur.colors
    val type = Murmur.type
    val now by rememberNow()
    // java.time needs Android 8; SimpleDateFormat works everywhere. Used on the UI thread only.
    // Reading the configuration makes this redraw when the user changes the system language
    // (Locale.getDefault() alone would not, which is what the NonObservableLocale lint check is about).
    val configuration = LocalConfiguration.current
    val locale = remember(configuration) { systemLocale() }
    val clockFormat = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE · d MMM", locale) }
    val pinnedKeys = state.library.pinned.toSet()
    val summary = state.apps?.let { list -> appSummary(list.size, list.count { !it.isPrimaryUser }) }

    Box(modifier.fillMaxSize().background(colors.ink)) {
        RippleRings(Modifier.fillMaxSize(), colors.line)
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(start = 28.dp, end = 12.dp, top = 40.dp)) {
            BasicText(text = clockFormat.format(Date(now)), style = type.clock.copy(color = colors.text))
            BasicText(
                text = dateFormat.format(Date(now)).lowercase(locale),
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

            LazyColumn(Modifier.weight(1f).padding(top = 16.dp)) {
                if (state.settings.showFrequent && state.frequent.isNotEmpty()) {
                    item(key = "frequent-label") { SectionLabel("frequent") }
                    items(state.frequent, key = { "frequent-" + it.key }) { app ->
                        AppRow(app.label, app.key in pinnedKeys, { onLaunch(app) }, { onTogglePin(app) })
                    }
                }
                item(key = "all-label") { SectionLabel("all apps") }
                items(state.visible, key = { it.key }) { app ->
                    AppRow(app.label, app.key in pinnedKeys, { onLaunch(app) }, { onTogglePin(app) })
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    BasicText(
        text = text,
        style = Murmur.type.caption.copy(color = Murmur.colors.muted),
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp, start = 2.dp),
    )
}

@Composable
private fun AppRow(name: String, pinned: Boolean, onLaunch: () -> Unit, onTogglePin: () -> Unit) {
    val colors = Murmur.colors
    val type = Murmur.type
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = name,
            style = type.body.copy(color = colors.text),
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(role = Role.Button, onClick = onLaunch)
                .wrapContentHeight(Alignment.CenterVertically),
        )
        BasicText(
            text = if (pinned) "unpin" else "pin",
            style = type.caption.copy(color = if (pinned) colors.signal else colors.muted),
            modifier = Modifier
                .fillMaxHeight()
                .clickable(role = Role.Button, onClick = onTogglePin)
                .padding(horizontal = 16.dp)
                .wrapContentHeight(Alignment.CenterVertically),
        )
    }
}

/** Kept out of the composable on purpose: the composable observes the configuration, this just reads the value. */
private fun systemLocale(): Locale = Locale.getDefault()

/** The current time in milliseconds, refreshed once per minute on the minute boundary. */
@Composable
private fun rememberNow(): State<Long> =
    produceState(System.currentTimeMillis()) {
        while (true) {
            val n = System.currentTimeMillis()
            value = n
            delay(60_000L - n % 60_000L)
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
    MurmurTheme { HomeScreen(MurmurState.Loading, onLaunch = {}, onTogglePin = {}) }
}
