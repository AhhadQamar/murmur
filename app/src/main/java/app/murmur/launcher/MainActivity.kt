// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.compose.LifecycleStartEffect
import app.murmur.launcher.system.isDefaultHome
import app.murmur.launcher.system.rememberSystemSnapshot
import app.murmur.launcher.system.requestDefaultHome
import app.murmur.launcher.ui.drawer.DrawerActions
import app.murmur.launcher.ui.drawer.DrawerScreen
import app.murmur.launcher.ui.home.HomeActions
import app.murmur.launcher.ui.home.HomeScreen
import app.murmur.launcher.ui.menu.AppMenu
import app.murmur.launcher.ui.menu.MenuActions
import app.murmur.launcher.ui.settings.SettingsActions
import app.murmur.launcher.ui.settings.SettingsScreen
import app.murmur.launcher.ui.theme.MurmurTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MurmurViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val state by viewModel.state.collectAsState()
            val system by rememberSystemSnapshot()
            val drawerOpen by viewModel.drawerOpen.collectAsState()
            val settingsOpen by viewModel.settingsOpen.collectAsState()
            val menuKey by viewModel.menuKey.collectAsState()
            val menuApp = remember(menuKey, state.apps) { state.apps?.firstOrNull { it.key == menuKey } }

            // Re-checked every time the screen comes back: the user may have just picked Murmur in settings.
            var isHome by remember { mutableStateOf(isDefaultHome(this@MainActivity)) }
            LifecycleStartEffect(Unit) {
                isHome = isDefaultHome(this@MainActivity)
                onStopOrDispose { }
            }

            LaunchedEffect(Unit) { viewModel.events.collect { showEvent(it) } }

            // Back is handled from the bottom up: the last handler declared that is enabled wins.
            BackHandler { } // on the home screen Back does nothing; a launcher must not close itself
            BackHandler(enabled = drawerOpen) { viewModel.closeDrawer() }
            BackHandler(enabled = settingsOpen) { viewModel.closeSettings() }
            BackHandler(enabled = menuApp != null) { viewModel.closeMenu() }

            val homeActions = remember {
                HomeActions(
                    onMakeDefault = { requestDefaultHome(this@MainActivity) },
                    onOpenClock = { viewModel.openClock() },
                    onLaunch = { viewModel.launch(it) },
                    onOpenMenu = { viewModel.openMenu(it.key) },
                    onOpenDrawer = { viewModel.openDrawer() },
                    onOpenSettings = { viewModel.openSettings() },
                )
            }
            val drawerActions = remember {
                DrawerActions(
                    onClose = { viewModel.closeDrawer() },
                    onLaunch = { viewModel.launch(it) },
                    onOpenMenu = { viewModel.openMenu(it.key) },
                    onCopy = { viewModel.copyResult(it) },
                    onRunBang = { bang, text -> viewModel.runBang(bang, text) },
                    onOpenSetting = { viewModel.openSetting(it.action) },
                    onSearchWeb = { viewModel.searchWeb(it) },
                    onOpenSettings = { viewModel.openSettings() },
                )
            }
            val settingsActions = remember {
                SettingsActions(
                    onClose = { viewModel.closeSettings() },
                    onUpdate = { viewModel.updateSettings(it) },
                    onUnhide = { viewModel.toggleHidden(it.key) },
                )
            }
            val menuActions = remember {
                MenuActions(
                    onDismiss = { viewModel.closeMenu() },
                    onOpen = { viewModel.launch(it) },
                    onInfo = { viewModel.showAppInfo(it); viewModel.closeMenu() },
                    onTogglePin = { viewModel.togglePin(it.key); viewModel.closeMenu() },
                    onToggleHidden = { viewModel.toggleHidden(it.key); viewModel.closeMenu() },
                    onUninstall = { viewModel.uninstall(it); viewModel.closeMenu() },
                    onShortcut = { viewModel.startShortcut(it) },
                    loadShortcuts = { viewModel.shortcutsFor(it) },
                )
            }

            MurmurTheme(accent = ComposeColor(state.settings.accent)) {
                Box(Modifier.fillMaxSize()) {
                    HomeScreen(state = state, system = system, isDefaultHome = isHome, actions = homeActions)

                    AnimatedVisibility(
                        visible = drawerOpen,
                        enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
                    ) {
                        DrawerScreen(state = state, actions = drawerActions)
                    }

                    AnimatedVisibility(
                        visible = settingsOpen,
                        enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(),
                    ) {
                        SettingsScreen(state = state, actions = settingsActions)
                    }

                    menuApp?.let { app ->
                        AppMenu(
                            app = app,
                            pinned = app.key in state.library.pinned,
                            hidden = app.key in state.library.hidden,
                            actions = menuActions,
                        )
                    }
                }
            }
        }
    }

    /** Pressing Home while Murmur is already running arrives here (launchMode singleTask). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.onHomePressed()
    }

    private fun showEvent(event: UiEvent) {
        val message = when (event) {
            is UiEvent.DockFull -> getString(R.string.dock_full, event.max)
            UiEvent.Copied -> getString(R.string.copied)
            is UiEvent.ActionFailed -> getString(
                when (event.action) {
                    FailedAction.App -> R.string.launch_failed
                    FailedAction.Browser -> R.string.no_browser
                    FailedAction.Settings -> R.string.settings_unavailable
                    FailedAction.Clock -> R.string.no_clock_app
                    FailedAction.Uninstall -> R.string.uninstall_failed
                },
            )
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
