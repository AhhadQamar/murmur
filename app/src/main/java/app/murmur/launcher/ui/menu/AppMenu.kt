// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.apps.AppShortcut
import app.murmur.launcher.ui.theme.Murmur

/** What the long-press menu can do. */
@Immutable
class MenuActions(
    val onDismiss: () -> Unit,
    val onOpen: (AppEntry) -> Unit,
    val onInfo: (AppEntry) -> Unit,
    val onTogglePin: (AppEntry) -> Unit,
    val onToggleHidden: (AppEntry) -> Unit,
    val onUninstall: (AppEntry) -> Unit,
    val onShortcut: (AppShortcut) -> Unit,
    val loadShortcuts: suspend (AppEntry) -> List<AppShortcut>,
) {
    companion object {
        val None = MenuActions({}, {}, {}, {}, {}, {}, {}, { emptyList() })
    }
}

/**
 * The menu that opens when you press and hold an app: its shortcuts (Android 7.1+), then open, app info,
 * pin, hide and uninstall. Tapping outside it, or Back, closes it.
 */
@Composable
fun AppMenu(
    app: AppEntry,
    pinned: Boolean,
    hidden: Boolean,
    actions: MenuActions,
    modifier: Modifier = Modifier,
) {
    val colors = Murmur.colors
    val type = Murmur.type
    val shape = RoundedCornerShape(24.dp)
    val shortcuts by produceState(initialValue = emptyList<AppShortcut>(), app.key) {
        value = actions.loadShortcuts(app)
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .pointerInput(Unit) { detectTapGestures { actions.onDismiss() } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(16.dp)
                .clip(shape)
                .background(colors.surface)
                .border(1.dp, colors.line, shape)
                // taps on the card itself must not reach the dismiss area behind it
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(vertical = 8.dp),
        ) {
            BasicText(
                text = app.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = type.title.copy(color = colors.text),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            for (shortcut in shortcuts) {
                MenuItem(shortcut.label) { actions.onShortcut(shortcut) }
            }
            if (shortcuts.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            }
            MenuItem("open") { actions.onOpen(app) }
            MenuItem("app info") { actions.onInfo(app) }
            MenuItem(if (pinned) "unpin" else "pin", highlighted = pinned) { actions.onTogglePin(app) }
            MenuItem(if (hidden) "unhide" else "hide") { actions.onToggleHidden(app) }
            if (!app.isSystem) MenuItem("uninstall") { actions.onUninstall(app) }
        }
    }
}

@Composable
private fun MenuItem(label: String, highlighted: Boolean = false, onClick: () -> Unit) {
    val colors = Murmur.colors
    BasicText(
        text = label,
        maxLines = 1,
        style = Murmur.type.body.copy(color = if (highlighted) colors.signal else colors.text),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp)
            .wrapContentHeight(Alignment.CenterVertically),
    )
}
