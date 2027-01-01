// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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

/** Where the arc's centre sits: this far in from the anchored screen edge, and up from the bottom (in dp). */
private const val DOCK_MARGIN_X = 34f
private const val DOCK_MARGIN_Y = 40f

/** Everything the home screen can ask for. The screen draws; the activity and ViewModel do. */
@Immutable
class HomeActions(
    val onMakeDefault: () -> Unit,
    val onOpenClock: () -> Unit,
    val onLaunch: (AppEntry) -> Unit,
    val onOpenMenu: (AppEntry) -> Unit,
    val onOpenDrawer: () -> Unit,
    val onOpenSettings: () -> Unit,
) {
    companion object {
        val None = HomeActions({}, {}, {}, {}, {}, {})
    }
}

/**
 * Clock (tap: the clock app; press and hold: Murmur's settings), a status line, a prompt to make Murmur the home
 * app, your frequent apps, and the dock: pinned apps on an arc around the bottom corner under your thumb.
 * The arc flips to the left corner in the left-hand layout. Swipe up, or tap the hint, for the drawer.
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
    val mirrored = state.settings.mirrorLayout
    val summary = state.apps?.let { list -> appSummary(list.size, list.count { !it.isPrimaryUser }) }
    val status = listOfNotNull(summary, system.batteryText, system.alarm).joinToString(" · ")
    val pinnedKeys = state.library.pinned.toSet()
    // an app that is already in the dock doesn't need to appear again
    val frequent = if (state.settings.showFrequent) state.frequent.filter { it.key !in pinnedKeys } else emptyList()

    Box(
        modifier
            .fillMaxSize()
            .background(colors.ink)
            .verticalSwipe(openThresholdPx, onSwipeUp = actions.onOpenDrawer),
    ) {
        // everything is laid out inside the area clear of the status and navigation bars
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            RippleRings(Modifier.fillMaxSize(), colors.line, mirrored)
            Column(Modifier.fillMaxSize().padding(start = 28.dp, end = 12.dp, top = 40.dp)) {
                BasicText(
                    text = system.time,
                    style = type.clock.copy(color = colors.text),
                    modifier = Modifier.tapAndHold(onTap = actions.onOpenClock, onHold = actions.onOpenSettings),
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
                    if (frequent.isNotEmpty()) {
                        SectionLabel("frequent")
                        for (app in frequent) HomeRow(app, actions)
                    }
                }

                // on the side away from the dock, so the two never meet
                BasicText(
                    text = "swipe up for apps",
                    style = type.caption.copy(color = colors.muted),
                    modifier = Modifier
                        .align(if (mirrored) Alignment.End else Alignment.Start)
                        .clickable(role = Role.Button, onClick = actions.onOpenDrawer)
                        .padding(top = 14.dp, bottom = 18.dp, start = 2.dp, end = 2.dp),
                )
            }
            Dock(state.pinned, state.settings.dockSlots, mirrored, actions)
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

/**
 * The pinned apps on an arc around the bottom corner. Positions come from [dockPositions] (pure and tested);
 * this only places them. Anchoring to the other edge is all the left-hand mirror needs.
 */
@Composable
private fun BoxScope.Dock(apps: List<AppEntry>, slots: Int, mirrored: Boolean, actions: HomeActions) {
    val points = remember(apps.size, slots) { dockPositions(apps.size, slots, DOCK_MARGIN_X, DOCK_MARGIN_Y) }
    val anchor = if (mirrored) Alignment.BottomStart else Alignment.BottomEnd
    val half = DOCK_TILE_DP / 2
    for ((i, app) in apps.withIndex()) {
        val p = points.getOrNull(i) ?: continue
        key(app.key) {
            val image = remember(app) { app.icon.asImageBitmap() }
            Image(
                bitmap = image,
                contentDescription = app.label,
                modifier = Modifier
                    .align(anchor)
                    .offset(x = (if (mirrored) p.x - half else half - p.x).dp, y = (half - p.y).dp)
                    .size(DOCK_TILE_DP.dp)
                    .tapAndHold(onTap = { actions.onLaunch(app) }, onHold = { actions.onOpenMenu(app) }),
            )
        }
    }
}

/** The brand motif: ripples radiating from the dock's corner, the one under your thumb. */
@Composable
private fun RippleRings(modifier: Modifier, color: Color, mirrored: Boolean) {
    Canvas(modifier) {
        val x = DOCK_MARGIN_X.dp.toPx()
        val center = Offset(if (mirrored) x else size.width - x, size.height - DOCK_MARGIN_Y.dp.toPx())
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
