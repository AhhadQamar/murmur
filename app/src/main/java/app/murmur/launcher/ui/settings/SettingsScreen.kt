// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.murmur.launcher.MurmurState
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.search.WebEngines
import app.murmur.launcher.settings.AccentChoices
import app.murmur.launcher.settings.MAX_DOCK_SLOTS
import app.murmur.launcher.settings.MIN_DOCK_SLOTS
import app.murmur.launcher.settings.Settings
import app.murmur.launcher.ui.theme.Murmur

/** What the settings screen can ask for. Changes go through [onUpdate], the same call everything else uses. */
@Immutable
class SettingsActions(
    val onClose: () -> Unit,
    val onUpdate: ((Settings) -> Settings) -> Unit,
    val onUnhide: (AppEntry) -> Unit,
) {
    companion object {
        val None = SettingsActions({}, {}, {})
    }
}

/**
 * Only settings that do something today are here. Mood and drawer style exist in the data but have nothing to
 * switch yet, so they get a control when the thing they control exists.
 */
@Composable
fun SettingsScreen(state: MurmurState, actions: SettingsActions, modifier: Modifier = Modifier) {
    val colors = Murmur.colors
    val type = Murmur.type
    val s = state.settings
    val hiddenApps = remember(state.apps, state.library.hidden) {
        state.apps.orEmpty().filter { it.key in state.library.hidden }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.ink)
            // opaque to touches too, so nothing underneath can be tapped through the screen
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding(),
    ) {
        BasicText(
            text = "‹ settings",
            style = type.title.copy(color = colors.text),
            modifier = Modifier
                .clickable(role = Role.Button, onClick = actions.onClose)
                .padding(horizontal = 24.dp, vertical = 18.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Group("look") {
                AccentRow(selected = s.accent) { accent -> actions.onUpdate { it.copy(accent = accent) } }
            }
            Group("home") {
                StepperRow("dock slots", s.dockSlots, MIN_DOCK_SLOTS, MAX_DOCK_SLOTS) { v ->
                    actions.onUpdate { it.copy(dockSlots = v) }
                }
                ToggleRow("mirror layout, for left hand", s.mirrorLayout) { v ->
                    actions.onUpdate { it.copy(mirrorLayout = v) }
                }
                ToggleRow("show frequent apps", s.showFrequent) { v ->
                    actions.onUpdate { it.copy(showFrequent = v) }
                }
            }
            Group("drawer") {
                ToggleRow("open the keyboard with the drawer", s.autoKeyboard) { v ->
                    actions.onUpdate { it.copy(autoKeyboard = v) }
                }
                ToggleRow("open an app when it is the only match", s.instantLaunch) { v ->
                    actions.onUpdate { it.copy(instantLaunch = v) }
                }
                ToggleRow("hide hidden apps from search", s.hideHiddenInSearch) { v ->
                    actions.onUpdate { it.copy(hideHiddenInSearch = v) }
                }
            }
            Group("search") {
                ChoiceRow("web search", WebEngines.byId(s.searchEngine).name) {
                    actions.onUpdate { it.copy(searchEngine = WebEngines.next(it.searchEngine).id) }
                }
            }
            // Without this, hiding an app while "hide hidden apps from search" is on could never be undone.
            if (hiddenApps.isNotEmpty()) {
                Group("hidden apps") {
                    for (app in hiddenApps) ChoiceRow(app.label, "unhide") { actions.onUnhide(app) }
                }
            }
            Box(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = Murmur.colors
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        BasicText(
            text = title,
            style = Murmur.type.caption.copy(color = colors.muted),
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        content()
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = Murmur.colors
    val shape = RoundedCornerShape(13.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = Murmur.type.body.copy(color = colors.text),
            modifier = Modifier.weight(1f).padding(end = 16.dp),
        )
        Box(
            Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(shape)
                .background(if (checked) colors.signal.copy(alpha = 0.2f) else colors.raised)
                .border(1.dp, if (checked) colors.signal else colors.line, shape)
                .padding(2.dp),
        ) {
            Box(
                Modifier
                    .size(20.dp)
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .clip(CircleShape)
                    .background(if (checked) colors.signal else colors.muted),
            )
        }
    }
}

@Composable
private fun StepperRow(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val colors = Murmur.colors
    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text = label, style = Murmur.type.body.copy(color = colors.text), modifier = Modifier.weight(1f))
        StepButton("−", "fewer", enabled = value > min) { onChange(value - 1) }
        BasicText(
            text = value.toString(),
            style = Murmur.type.body.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.width(28.dp),
        )
        StepButton("+", "more", enabled = value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = Murmur.colors
    BasicText(
        text = glyph,
        style = Murmur.type.title.copy(
            color = if (enabled) colors.signal else colors.muted.copy(alpha = 0.4f),
            textAlign = TextAlign.Center,
        ),
        modifier = Modifier
            .size(44.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .wrapContentSize(Alignment.Center),
    )
}

@Composable
private fun AccentRow(selected: Int, onSelect: (Int) -> Unit) {
    val colors = Murmur.colors
    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(text = "accent", style = Murmur.type.body.copy(color = colors.text), modifier = Modifier.weight(1f))
        for (accent in AccentChoices) {
            val isSelected = accent == selected
            Box(
                Modifier
                    .size(44.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(accent) }),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(34.dp)
                        .then(if (isSelected) Modifier.border(2.dp, colors.text, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(accent)))
                }
            }
        }
    }
}

/** A row with a label and a value you tap to change or confirm: the search engine, or "unhide". */
@Composable
private fun ChoiceRow(label: String, value: String, onClick: () -> Unit) {
    val colors = Murmur.colors
    Row(
        Modifier.fillMaxWidth().height(56.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            maxLines = 1,
            style = Murmur.type.body.copy(color = colors.text),
            modifier = Modifier.weight(1f).padding(end = 16.dp),
        )
        BasicText(text = value, maxLines = 1, style = Murmur.type.body.copy(color = colors.signal))
    }
}
