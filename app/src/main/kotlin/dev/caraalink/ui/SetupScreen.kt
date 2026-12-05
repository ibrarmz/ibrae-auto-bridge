package dev.caraalink.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.caraalink.R
import dev.caraalink.aa.AndroidAutoServer
import dev.caraalink.settings.AppSettings
import dev.caraalink.ui.theme.Fonts
import dev.caraalink.ui.theme.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// IBRAE Auto Bridge: approximate location is asked for (night mode) but optional; precise location is never requested.
// IBRAE Auto Bridge (2026-12-05): setup drawn as the same cable route, one numbered stop per step.
private val SETUP_PERMISSIONS = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    add(Manifest.permission.ACCESS_COARSE_LOCATION)
    add(Manifest.permission.RECORD_AUDIO)
}.toTypedArray()

private fun Context.granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** Location is left out on purpose: without it Android Auto just keeps its own day/night default. */
fun permissionsGranted(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        context.granted(Manifest.permission.RECORD_AUDIO)

private fun progress(context: Context, serverRunning: Boolean) = SetupProgress(
    permissionsGranted = permissionsGranted(context),
    devModeConfirmed = AppSettings.devModeConfirmed(context),
    serverRunning = serverRunning,
    carConnectedOnce = AppSettings.carConnectedOnce(context),
)

@Composable
fun SetupScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(progress(context, serverRunning = false).currentStep()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    SystemBars(night = false)

    // Re-check everything while visible: permissions change in system settings, the server in Android Auto.
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val running = withContext(Dispatchers.IO) { AndroidAutoServer.isRunning() }
                step = progress(context, running).currentStep()
                if (step == 5) {
                    AppSettings.setSetupComplete(context, true)
                    onDone()
                    return@repeatOnLifecycle
                }
                delay(2_000)
            }
        }
    }
    // The resume after the dialog re-runs the check above; this only marks that we asked.
    val askPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        requested = true
    }
    val openAa = { AndroidAutoServer.openSettings(context); Unit }

    Column(Modifier.fillMaxSize().background(Ink.Paper).systemBarsPadding().padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Wordmark() }
            Text(stringResource(R.string.setup_step, minOf(step, 4)), fontSize = 15.sp, color = Ink.Muted)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.setup_title), fontFamily = Fonts.Display, fontSize = 56.sp, lineHeight = 52.sp,
                letterSpacing = (-0.5).sp, color = Ink.Ink,
            )
            Spacer(Modifier.height(28.dp))
            SetupStop(1, step, R.string.setup_perm_title, R.string.setup_perm_body) {
                SolidButton(stringResource(R.string.setup_perm_button), {
                    if (requested) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } else {
                        askPermissions.launch(SETUP_PERMISSIONS)
                    }
                })
            }
            SetupStop(2, step, R.string.setup_dev_title, R.string.setup_dev_body) {
                SolidButton(stringResource(R.string.open_aa), openAa)
                TextLink(stringResource(R.string.setup_dev_done), {
                    AppSettings.setDevModeConfirmed(context, true)
                    step = 3
                })
            }
            SetupStop(3, step, R.string.setup_server_title, R.string.setup_server_body) {
                SolidButton(stringResource(R.string.open_aa), openAa)
                Spacer(Modifier.height(12.dp))
                AaMenuPicture()
            }
            SetupStop(4, step, R.string.setup_car_title, R.string.setup_car_body, last = true, action = null)
            Text(
                stringResource(R.string.setup_private), Modifier.widthIn(max = 320.dp).padding(top = 36.dp, bottom = 24.dp),
                fontSize = 14.sp, lineHeight = 21.sp, color = Ink.Muted,
            )
        }
    }
}

/** One numbered stop: filled when done, outlined in ink while current (with its action), grey when ahead. */
@Composable
private fun SetupStop(
    number: Int,
    current: Int,
    title: Int,
    body: Int,
    last: Boolean = false,
    action: (@Composable ColumnScope.() -> Unit)?,
) {
    val done = number < current
    val active = number == current
    val bodyText = stringResource(body, stringResource(R.string.menu_start_server))
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier.width(24.dp).fillMaxHeight().drawBehind {
                if (last) return@drawBehind
                val x = size.width / 2
                drawLine(
                    if (done) Ink.Ink else Ink.Wire, Offset(x, 12.dp.toPx()), Offset(x, size.height), 2.dp.toPx(),
                    pathEffect = if (done) null else PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                )
            },
        ) {
            val mod = Modifier.size(24.dp)
            when {
                done -> Box(mod.background(Ink.Ink, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Ink.White, modifier = Modifier.size(15.dp))
                }
                active -> Box(mod.background(Ink.White, CircleShape).border(2.dp, Ink.Ink, CircleShape), contentAlignment = Alignment.Center) {
                    Text(number.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink.Ink)
                }
                else -> Box(mod.background(Ink.Paper, CircleShape).border(2.dp, Ink.Wire, CircleShape), contentAlignment = Alignment.Center) {
                    Text(number.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink.Muted)
                }
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f).padding(top = 1.dp, bottom = if (last) 0.dp else 24.dp)) {
            Text(
                stringResource(title), fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                color = if (done || active) Ink.Ink else Ink.Muted,
            )
            Spacer(Modifier.height(3.dp))
            Text(bodyText, fontSize = 15.sp, lineHeight = 22.sp, color = Ink.Muted)
            if (active && action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}
