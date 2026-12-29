// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.murmur.launcher.MurmurState
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.appSummary
import app.murmur.launcher.system.SystemSnapshot
import app.murmur.launcher.ui.tapAndHold
import app.murmur.launcher.ui.theme.Murmur
import app.murmur.launcher.ui.theme.MurmurTheme
import app.murmur.launcher.ui.verticalSwipe

/** Everything the home screen can ask for. The screen draws; the activity and ViewModel do. */
@Immutable
class HomeActions(
    val onMakeDefault: () -> Unit,
    val onOpenClock: () -> Unit,
    val onLaunch: (AppEntry) -> Unit,
    val onOpenMenu: (AppEntry) -> Unit,
    val onOpenDrawer: () -> Unit,
) {
    companion object {
        val None = HomeActions({}, {}, {}, {}, {})
    }
}

/**
 * TEMPORARY layout. Clock (tap: open the clock app), a status line, a prompt to make Murmur the home app, then
 * the pinned and frequent apps as a plain list. Swipe up, or tap the hint, for the drawer. The thumb-side dock
 * arc from the design replaces the "pinned" list.
 */
@Composable
fun HomeScreen(
    state: MurmurState,
    system: SystemSnapshot,
    isDefaultHome: Boolean,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    val colors = Murmur.colors
    val type = Murmur.type
    val openThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val summary = state.apps?.let { list -> appSummary(list.size, list.count { !it.isPrimaryUser }) }
    val status = listOfNotNull(summary, system.batteryText, system.alarm).joinToString(" · ")
    val pinnedKeys = state.library.pinned.toSet()
    // an app that is pinned doesn't need to appear twice
    val frequent = if (state.settings.showFrequent) state.frequent.filter { it.key !in pinnedKeys } else emptyList()

    Box(
        modifier
            .fillMaxSize()
            .background(colors.ink)
            .verticalSwipe(openThresholdPx, onSwipeUp = actions.onOpenDrawer),
    ) {
        RippleRings(Modifier.fillMaxSize(), colors.line)
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(start = 28.dp, end = 12.dp, top = 40.dp)) {
            BasicText(
                text = system.time,
                style = type.clock.copy(color = colors.text),
                modifier = Modifier.clickable(role = Role.Button, onClick = actions.onOpenClock),
            )
            BasicText(
                text = system.date,
                style = type.body.copy(color = colors.muted),
                modifier = Modifier.padding(top = 8.dp, start = 2.dp),
            )
            if (status.isNotEmpty()) {
                BasicText(
                    text = status,
                    style = type.caption.copy(color = colors.muted),
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp),
                )
            }
            if (!isDefaultHome) {
                BasicText(
                    text = "make murmur your home app",
                    style = type.caption.copy(color = colors.signal),
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = actions.onMakeDefault)
                        .padding(top = 12.dp, bottom = 4.dp, start = 2.dp, end = 12.dp),
                )
            }

            // Not scrollable on purpose: a scrolling list would swallow the swipe-up that opens the drawer.
            Column(Modifier.weight(1f).clipToBounds().padding(top = 8.dp)) {
                if (state.pinned.isNotEmpty()) {
                    SectionLabel("pinned")
                    for (app in state.pinned) HomeRow(app, actions)
                }
                if (frequent.isNotEmpty()) {
                    SectionLabel("frequent")
                    for (app in frequent) HomeRow(app, actions)
                }
            }

            BasicText(
                text = "swipe up for all apps",
                style = type.caption.copy(color = colors.muted),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = actions.onOpenDrawer)
                    .padding(top = 14.dp, bottom = 18.dp, start = 2.dp, end = 12.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    BasicText(
        text = text,
        style = Murmur.type.caption.copy(color = Murmur.colors.muted),
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 2.dp),
    )
}

@Composable
private fun HomeRow(app: AppEntry, actions: HomeActions) {
    BasicText(
        text = app.label,
        maxLines = 1,
        style = Murmur.type.body.copy(color = Murmur.colors.text),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .tapAndHold(onTap = { actions.onLaunch(app) }, onHold = { actions.onOpenMenu(app) })
            .wrapContentHeight(Alignment.CenterVertically),
    )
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
    MurmurTheme {
        HomeScreen(
            state = MurmurState.Loading,
            system = SystemSnapshot(time = "07:30", date = "sunday · 20 dec", battery = 82, charging = false, alarm = "alarm 06:45"),
            isDefaultHome = false,
            actions = HomeActions.None,
        )
    }
}
