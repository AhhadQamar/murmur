// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import app.murmur.launcher.system.isDefaultHome
import app.murmur.launcher.system.rememberSystemSnapshot
import app.murmur.launcher.system.requestDefaultHome
import app.murmur.launcher.ui.home.HomeActions
import app.murmur.launcher.ui.home.HomeScreen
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

            // Re-checked every time the screen comes back: the user may have just picked Murmur in settings.
            var isHome by remember { mutableStateOf(isDefaultHome(this@MainActivity)) }
            LifecycleStartEffect(Unit) {
                isHome = isDefaultHome(this@MainActivity)
                onStopOrDispose { }
            }

            LaunchedEffect(Unit) { viewModel.events.collect { showEvent(it) } }

            val actions = remember {
                HomeActions(
                    onMakeDefault = { requestDefaultHome(this@MainActivity) },
                    onOpenClock = { viewModel.openClock() },
                    onLaunch = { viewModel.launch(it) },
                    onTogglePin = { viewModel.togglePin(it.key) },
                    onAppInfo = { viewModel.showAppInfo(it) },
                    onUninstall = { viewModel.uninstall(it) },
                )
            }

            MurmurTheme {
                HomeScreen(state = state, system = system, isDefaultHome = isHome, actions = actions)
            }
        }
    }

    private fun showEvent(event: UiEvent) {
        val message = when (event) {
            is UiEvent.DockFull -> getString(R.string.dock_full, event.max)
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
