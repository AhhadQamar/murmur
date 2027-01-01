// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.drawer

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.murmur.launcher.MurmurState
import app.murmur.launcher.apps.AppEntry
import app.murmur.launcher.search.AppSearch
import app.murmur.launcher.search.PrimaryAction
import app.murmur.launcher.search.SearchBang
import app.murmur.launcher.search.SearchResults
import app.murmur.launcher.search.SettingsEntry
import app.murmur.launcher.search.WebEngines
import app.murmur.launcher.search.primaryAction
import app.murmur.launcher.ui.tapAndHold
import app.murmur.launcher.ui.theme.Murmur
import app.murmur.launcher.ui.verticalSwipe
import kotlinx.coroutines.delay

private const val INSTANT_LAUNCH_DELAY_MS = 450L

/** What the drawer can ask for. The screen draws; the activity and ViewModel do. */
@Immutable
class DrawerActions(
    val onClose: () -> Unit,
    val onLaunch: (AppEntry) -> Unit,
    val onOpenMenu: (AppEntry) -> Unit,
    val onCopy: (String) -> Unit,
    val onRunBang: (SearchBang, String) -> Unit,
    val onOpenSetting: (SettingsEntry) -> Unit,
    val onSearchWeb: (String) -> Unit,
    val onOpenSettings: () -> Unit,
) {
    companion object {
        val None = DrawerActions({}, {}, {}, {}, { _, _ -> }, {}, {}, {})
    }
}

/**
 * The app drawer: an icon grid, with the search box at the bottom where the thumb is. Typing replaces the grid
 * with results: a calculation, a bang, apps, settings screens, and a web search. Enter does the first of those.
 */
@Composable
fun DrawerScreen(state: MurmurState, actions: DrawerActions, modifier: Modifier = Modifier) {
    val colors = Murmur.colors
    val type = Murmur.type
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val closeThresholdPx = with(LocalDensity.current) { 80.dp.toPx() }

    val searchables = remember(state.apps) { state.apps.orEmpty().map { it.searchable } }
    val byKey = remember(state.apps) { state.apps.orEmpty().associateBy { it.key } }
    val results = remember(query, searchables, state.library, state.settings.hideHiddenInSearch) {
        AppSearch.search(
            query,
            searchables,
            state.library.counts,
            state.library.hidden,
            state.settings.hideHiddenInSearch,
        )
    }

    // Instant launch: exactly one app matches. The pause lets you keep typing; any change cancels it.
    val sole = results.soleApp
    LaunchedEffect(sole?.key, query) {
        if (state.settings.instantLaunch && sole != null) {
            delay(INSTANT_LAUNCH_DELAY_MS)
            byKey[sole.key]?.let { actions.onLaunch(it) }
        }
    }
    LaunchedEffect(Unit) {
        if (state.settings.autoKeyboard) focus.requestFocus()
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.ink)
            // opaque to touches too: without this, taps would fall through to the home screen underneath
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .verticalSwipe(closeThresholdPx, onSwipeDown = actions.onClose)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("all apps · " + state.visible.size, style = type.body.copy(color = colors.muted))
            BasicText(
                text = "settings",
                style = type.body.copy(color = colors.signal),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = actions.onOpenSettings)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }

        Box(Modifier.weight(1f)) {
            if (query.isBlank()) {
                AppGrid(state.visible, actions)
            } else {
                ResultsList(results, byKey, WebEngines.byId(state.settings.searchEngine).name, actions)
            }
        }

        SearchPill(
            query = query,
            onQueryChange = { query = it },
            focus = focus,
            onGo = { dispatch(results.primaryAction(), byKey, actions) },
        )
    }
}

private fun dispatch(action: PrimaryAction, byKey: Map<String, AppEntry>, actions: DrawerActions) {
    when (action) {
        is PrimaryAction.CopyCalc -> actions.onCopy(action.result)
        is PrimaryAction.RunBang -> actions.onRunBang(action.bang, action.text)
        is PrimaryAction.OpenApp -> byKey[action.app.key]?.let { actions.onLaunch(it) }
        is PrimaryAction.OpenSetting -> actions.onOpenSetting(action.entry)
        is PrimaryAction.SearchWeb -> actions.onSearchWeb(action.text)
        PrimaryAction.None -> Unit
    }
}

@Composable
private fun AppGrid(apps: List<AppEntry>, actions: DrawerActions) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(apps, key = { it.key }) { app ->
            AppCell(app, onTap = { actions.onLaunch(app) }, onHold = { actions.onOpenMenu(app) })
        }
    }
}

@Composable
private fun AppCell(app: AppEntry, onTap: () -> Unit, onHold: () -> Unit) {
    val colors = Murmur.colors
    val image = remember(app) { app.icon.asImageBitmap() }
    Column(
        Modifier.fillMaxWidth().height(92.dp).tapAndHold(onTap, onHold).padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(bitmap = image, contentDescription = null, modifier = Modifier.size(52.dp))
        BasicText(
            text = app.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = Murmur.type.caption.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp),
        )
    }
}

@Composable
private fun ResultsList(
    results: SearchResults,
    byKey: Map<String, AppEntry>,
    engineName: String,
    actions: DrawerActions,
) {
    val apps = remember(results, byKey) { results.apps.mapNotNull { byKey[it.key] } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
        results.calc?.let { value ->
            item(key = "calc") {
                ResultRow(title = "= " + value, hint = "tap to copy", accent = true, onTap = { actions.onCopy(value) })
            }
        }
        results.bang?.let { (bang, text) ->
            item(key = "bang") {
                ResultRow(
                    title = bang.name + ": " + text,
                    hint = "search " + bang.name,
                    accent = true,
                    onTap = { actions.onRunBang(bang, text) },
                )
            }
        }
        items(apps, key = { "app-" + it.key }) { app ->
            ResultRow(
                title = app.label,
                icon = app.icon,
                onTap = { actions.onLaunch(app) },
                onHold = { actions.onOpenMenu(app) },
            )
        }
        items(results.settings, key = { "setting-" + it.action }) { entry ->
            ResultRow(title = entry.label, hint = "setting", onTap = { actions.onOpenSetting(entry) })
        }
        results.webQuery?.let { text ->
            item(key = "web") {
                ResultRow(
                    title = "search the web for “" + text + "”",
                    hint = engineName,
                    onTap = { actions.onSearchWeb(text) },
                )
            }
        }
    }
}

@Composable
private fun ResultRow(
    title: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    accent: Boolean = false,
    icon: Bitmap? = null,
    onHold: () -> Unit = {},
) {
    val colors = Murmur.colors
    val type = Murmur.type
    Row(
        modifier.fillMaxWidth().height(56.dp).tapAndHold(onTap, onHold).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp)) {
            if (icon != null) {
                val image = remember(icon) { icon.asImageBitmap() }
                Image(bitmap = image, contentDescription = null, modifier = Modifier.size(36.dp))
            }
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            BasicText(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = type.body.copy(color = if (accent) colors.signal else colors.text),
            )
            if (hint != null) {
                BasicText(text = hint, maxLines = 1, style = type.caption.copy(color = colors.muted))
            }
        }
    }
}

@Composable
private fun SearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    focus: FocusRequester,
    onGo: () -> Unit,
) {
    val colors = Murmur.colors
    val type = Murmur.type
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .height(52.dp)
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.line, shape)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(">", style = type.body.copy(color = colors.signal))
        Box(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = type.body.copy(color = colors.text),
            cursorBrush = SolidColor(colors.signal),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier.weight(1f).focusRequester(focus),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        BasicText("search or type a sum", style = type.body.copy(color = colors.muted))
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            BasicText(
                text = "×",
                style = type.body.copy(color = colors.muted),
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = { onQueryChange("") })
                    .padding(start = 12.dp),
            )
        }
    }
}
