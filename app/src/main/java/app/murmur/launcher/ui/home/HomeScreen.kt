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
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.murmur.launcher.MurmurState
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.appSummary
import app.murmur.launcher.system.SystemSnapshot
import app.murmur.launcher.ui.theme.Murmur
import app.murmur.launcher.ui.theme.MurmurTheme

/** Everything the home screen can ask for. The screen draws; the activity and ViewModel do. */
@Immutable
class HomeActions(
    val onMakeDefault: () -> Unit,
    val onOpenClock: () -> Unit,
    val onLaunch: (AppEntry) -> Unit,
    val onTogglePin: (AppEntry) -> Unit,
    val onAppInfo: (AppEntry) -> Unit,
    val onUninstall: (AppEntry) -> Unit,
) {
    companion object {
        val None = HomeActions({}, {}, {}, {}, {}, {})
    }
}

private class RowAction(val label: String, val highlighted: Boolean, val onClick: () -> Unit)

/**
 * TEMPORARY scaffold. Clock (tap: open the clock app), a status line, a prompt to make Murmur the home app,
 * "frequent", and a plain list of every app: tap a name to open it; "info", "pin" and "remove" sit beside it.
 * It exists so the app list, pins, launching and the system actions can be tried on a phone before the real
 * drawer is built; the Grid drawer replaces the list.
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
    val pinnedKeys = state.library.pinned.toSet()
    val summary = state.apps?.let { list -> appSummary(list.size, list.count { !it.isPrimaryUser }) }
    val status = listOfNotNull(summary, system.batteryText, system.alarm).joinToString(" · ")

    fun rowActions(app: AppEntry): List<RowAction> {
        val pinned = app.key in pinnedKeys
        return buildList {
            add(RowAction("info", false) { actions.onAppInfo(app) })
            add(RowAction(if (pinned) "unpin" else "pin", pinned) { actions.onTogglePin(app) })
            if (!app.isSystem) add(RowAction("remove", false) { actions.onUninstall(app) })
        }
    }

    Box(modifier.fillMaxSize().background(colors.ink)) {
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

            LazyColumn(Modifier.weight(1f).padding(top = 12.dp)) {
                if (state.settings.showFrequent && state.frequent.isNotEmpty()) {
                    item(key = "frequent-label") { SectionLabel("frequent") }
                    items(state.frequent, key = { "frequent-" + it.key }) { app ->
                        AppRow(app.label, rowActions(app), onLaunch = { actions.onLaunch(app) })
                    }
                }
                item(key = "all-label") { SectionLabel("all apps") }
                items(state.visible, key = { it.key }) { app ->
                    AppRow(app.label, rowActions(app), onLaunch = { actions.onLaunch(app) })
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
private fun AppRow(name: String, actions: List<RowAction>, onLaunch: () -> Unit) {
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
        for (action in actions) {
            BasicText(
                text = action.label,
                style = type.caption.copy(color = if (action.highlighted) colors.signal else colors.muted),
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .padding(horizontal = 8.dp)
                    .wrapContentHeight(Alignment.CenterVertically),
            )
        }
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
    MurmurTheme {
        HomeScreen(
            state = MurmurState.Loading,
            system = SystemSnapshot(time = "07:30", date = "sunday · 20 dec", battery = 82, charging = false, alarm = "alarm 06:45"),
            isDefaultHome = false,
            actions = HomeActions.None,
        )
    }
}
