package dev.caraalink.ui

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.caraalink.R
import dev.caraalink.aa.AndroidAutoServer
import dev.caraalink.connection.ConnectionSnapshot
import dev.caraalink.connection.ConnectionStateHolder
import dev.caraalink.diagnostics.DiagnosticLogger
import dev.caraalink.service.UsbLinkForegroundService
import dev.caraalink.ui.theme.Ink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// IBRAE Auto Bridge (2026-12-05): home rebuilt around the cable route (phone -> Android Auto -> car) and a
// one-word status; "Stop" sends the service's existing ACTION_STOP (the same as the notification's Stop).

private const val SERVER_POLL_MS = 2_000L

/** True while the screen is resumed: polls the head unit server every 2 s. */
@Composable
fun rememberServerRunning(): Boolean {
    var running by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                running = withContext(Dispatchers.IO) { AndroidAutoServer.isRunning() }
                delay(SERVER_POLL_MS)
            }
        }
    }
    return running
}

@Composable
private fun rememberConnection(): ConnectionSnapshot {
    var snapshot by remember { mutableStateOf(ConnectionStateHolder.snapshot) }
    DisposableEffect(Unit) {
        val main = Handler(Looper.getMainLooper())
        val listener: (ConnectionSnapshot) -> Unit = { s -> main.post { snapshot = s } }
        ConnectionStateHolder.addListener(listener)
        onDispose { ConnectionStateHolder.removeListener(listener) }
    }
    return snapshot
}

/** Light status-bar icons on the dark "connected" screen, dark ones everywhere else. */
@Composable
fun SystemBars(night: Boolean) {
    val activity = LocalContext.current as? ComponentActivity ?: return
    LaunchedEffect(night) {
        val style = if (night) {
            SystemBarStyle.dark(Ink.Ink.toArgb())
        } else {
            SystemBarStyle.light(Ink.Paper.toArgb(), Ink.Ink.toArgb())
        }
        activity.enableEdgeToEdge(style, style)
    }
}

/** Zips the logs and opens the share sheet, so a tester far away can send them over any chat app. */
fun shareLogs(context: Context, scope: CoroutineScope) {
    scope.launch {
        runCatching { withContext(Dispatchers.IO) { DiagnosticLogger(context, "app").shareAllLogsIntent() } }
            .onSuccess { context.startActivity(Intent.createChooser(it, null)) }
            .onFailure { Toast.makeText(context, it.toString(), Toast.LENGTH_LONG).show() }
    }
}

@Composable
fun HomeScreen(onOpenSettings: () -> Unit, onOpenHelp: () -> Unit) {
    val context = LocalContext.current
    val serverRunning = rememberServerRunning()
    val carConnected = rememberConnection().phase.isCarConnected()
    val state = homeState(serverRunning, carConnected)
    val night = state == HomeState.CONNECTED
    SystemBars(night)

    val ground = if (night) Ink.Ink else Ink.Paper
    val text = if (night) Ink.NightText else Ink.Ink
    Column(Modifier.fillMaxSize().background(ground).systemBarsPadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Wordmark(if (night) Ink.Paper else Ink.Ink) }
            TextLink(stringResource(R.string.settings), onOpenSettings, color = if (night) Ink.Paper else Ink.Ink)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(if (state == HomeState.NEEDS_TAP) 20.dp else 44.dp))
            when (state) {
                HomeState.READY -> StatusWord(stringResource(R.string.home_ready_title), 128.sp)
                HomeState.NEEDS_TAP -> StatusWord(stringResource(R.string.home_tap_title), 92.sp)
                HomeState.CONNECTED -> StatusWord(stringResource(R.string.home_connected_title), 84.sp, Ink.White)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(
                    when (state) {
                        HomeState.READY -> R.string.home_ready_body
                        HomeState.NEEDS_TAP -> R.string.home_tap_body
                        HomeState.CONNECTED -> R.string.home_connected_body
                    },
                ),
                Modifier.widthIn(max = 320.dp), fontSize = 17.sp, lineHeight = 25.sp, color = text,
            )
            Spacer(Modifier.height(if (state == HomeState.NEEDS_TAP) 28.dp else 44.dp))
            Route(state, onOpenAa = { AndroidAutoServer.openSettings(context) })
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(bottom = 16.dp)) {
            if (night) {
                OutlineButton(
                    stringResource(R.string.home_stop),
                    onClick = {
                        context.startService(
                            Intent(context, UsbLinkForegroundService::class.java).setAction(UsbLinkForegroundService.ACTION_STOP),
                        )
                    },
                    line = Ink.NightRule, content = Ink.Paper,
                )
                Text(stringResource(R.string.home_stop_hint), Modifier.padding(top = 10.dp), fontSize = 14.sp, color = Ink.NightMuted)
            } else {
                TextLink(stringResource(R.string.home_help_link), onOpenHelp)
            }
        }
    }
}

@Composable
private fun Route(state: HomeState, onOpenAa: () -> Unit) {
    when (state) {
        HomeState.READY -> {
            RouteStop(stringResource(R.string.route_phone), stringResource(R.string.route_phone_ok), Node.DONE, Wire.NONE, Wire.SOLID)
            RouteStop(stringResource(R.string.route_aa), stringResource(R.string.route_aa_ready), Node.DONE, Wire.SOLID, Wire.DASHED)
            RouteStop(stringResource(R.string.route_car), stringResource(R.string.route_car_waiting), Node.OPEN, Wire.DASHED, Wire.NONE)
        }
        HomeState.NEEDS_TAP -> {
            RouteStop(stringResource(R.string.route_phone), stringResource(R.string.route_phone_ok), Node.DONE, Wire.NONE, Wire.SOLID)
            RouteStop(stringResource(R.string.route_aa), stringResource(R.string.route_aa_paused), Node.ALERT, Wire.SOLID, Wire.DASHED) {
                Spacer(Modifier.height(12.dp))
                SolidButton(stringResource(R.string.open_aa), onOpenAa, container = Ink.Amber, content = Ink.Ink)
                Text(
                    stringResource(R.string.tap_hint, stringResource(R.string.menu_start_server)),
                    Modifier.padding(top = 14.dp, bottom = 8.dp), fontSize = 14.sp, lineHeight = 20.sp, color = Ink.Ink,
                )
                AaMenuPicture()
            }
            RouteStop(stringResource(R.string.route_car), stringResource(R.string.route_car_waiting), Node.OPEN, Wire.DASHED, Wire.NONE)
        }
        HomeState.CONNECTED -> {
            RouteStop(stringResource(R.string.route_phone), stringResource(R.string.route_phone_live), Node.LIVE, Wire.NONE, Wire.LIVE, night = true)
            RouteStop(stringResource(R.string.route_aa), stringResource(R.string.route_aa_live), Node.LIVE, Wire.LIVE, Wire.LIVE, night = true)
            RouteStop(stringResource(R.string.route_car), stringResource(R.string.route_car_live), Node.LIVE, Wire.LIVE, Wire.NONE, night = true)
        }
    }
}

