package dev.caraalink.ui

import android.Manifest
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ArrayRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import dev.caraalink.R
import dev.caraalink.aa.AndroidAutoServer
import dev.caraalink.aa.ParkedSensor
import dev.caraalink.settings.AppSettings
import dev.caraalink.settings.SettingsActivity
import dev.caraalink.ui.theme.Ink

// IBRAE Auto Bridge (2026-12-05): the settings people actually change are here, with plain names; everything
// else stays under "Advanced options" (SettingsActivity). Keys and defaults match res/xml/root_preferences.xml.

/** A list preference shown as a row: its current label, and a dialog to pick another. */
private data class Choice(val key: String, val default: String, @ArrayRes val labels: Int, @ArrayRes val values: Int)

private val SHAPE = Choice("car_orientation", "auto", R.array.car_orientation_entries, R.array.car_orientation_values)
private val FILL = Choice("aa_fill_mode", "fit", R.array.aa_fill_mode_entries, R.array.aa_fill_mode_values)
private val AUDIO = Choice("aa_audio_route", "phone_direct", R.array.aa_audio_route_entries, R.array.aa_audio_route_values)

@Composable
fun SettingsScreen(onBack: () -> Unit, onHelp: () -> Unit, onAbout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var version by remember { mutableStateOf(0) } // bumps after a change so rows re-read their value
    var picking by remember { mutableStateOf<Choice?>(null) }
    var reconnect by remember { mutableStateOf(prefs.getBoolean("auto_reconnect_usb", true)) }
    val advanced = { context.startActivity(Intent(context, SettingsActivity::class.java)) }
    // IBRAE Link (2026-12-05): opt-in; on only with precise location granted (Android 12+ asks for both at once).
    var parked by remember { mutableStateOf(ParkedSensor.enabled(context)) }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        AppSettings.setParkedUnlock(context, granted)
        parked = granted
        if (!granted) Toast.makeText(context, R.string.settings_parked_denied, Toast.LENGTH_LONG).show()
    }
    SystemBars(night = false)

    @Composable
    fun label(choice: Choice): String {
        @Suppress("UNUSED_EXPRESSION") version
        val labels = stringArrayResource(choice.labels)
        val values = stringArrayResource(choice.values)
        val current = prefs.getString(choice.key, choice.default)
        return labels.getOrNull(values.indexOf(current)) ?: ""
    }

    SubPage(stringResource(R.string.settings), onBack, footer = { BuildLine() }) {
        GroupTitle(stringResource(R.string.settings_car_screen), top = 28.dp)
        NavRow(stringResource(R.string.settings_fill), shortLabel(label(FILL))) { picking = FILL }
        NavRow(stringResource(R.string.settings_shape), shortLabel(label(SHAPE))) { picking = SHAPE }
        NavRow(stringResource(R.string.settings_profiles), divider = false, onClick = advanced)

        GroupTitle(stringResource(R.string.settings_connection))
        // IBRAE Link (2026-12-05): Android Auto has no icon on newer phones; reachable here at any time.
        NavRow(stringResource(R.string.open_aa)) { AndroidAutoServer.openSettings(context) }
        SwitchRow(
            stringResource(R.string.settings_reconnect), stringResource(R.string.settings_reconnect_body), reconnect,
            onChange = { reconnect = it; prefs.edit().putBoolean("auto_reconnect_usb", it).apply() },
        )
        NavRow(stringResource(R.string.settings_audio), shortLabel(label(AUDIO))) { picking = AUDIO }
        SwitchRow(
            stringResource(R.string.settings_parked), stringResource(R.string.settings_parked_body), parked,
            onChange = { on ->
                if (!on) { AppSettings.setParkedUnlock(context, false); parked = false }
                else if (ParkedSensor.hasPreciseLocation(context)) { AppSettings.setParkedUnlock(context, true); parked = true }
                else askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            },
            divider = false,
        )

        GroupTitle(stringResource(R.string.settings_more))
        NavRow(stringResource(R.string.help), onClick = onHelp)
        NavRow(stringResource(R.string.settings_about), onClick = onAbout)
        NavRow(stringResource(R.string.home_send_logs)) { shareLogs(context, scope) }
        NavRow(stringResource(R.string.settings_advanced), divider = false, onClick = advanced)
    }

    picking?.let { choice ->
        val labels = stringArrayResource(choice.labels)
        val values = stringArrayResource(choice.values)
        val current = prefs.getString(choice.key, choice.default)
        AlertDialog(
            onDismissRequest = { picking = null },
            containerColor = Ink.Paper,
            title = {
                Text(
                    stringResource(
                        when (choice) {
                            SHAPE -> R.string.settings_shape
                            FILL -> R.string.settings_fill
                            else -> R.string.settings_audio
                        },
                    ),
                    color = Ink.Ink,
                )
            },
            text = {
                Column {
                    labels.forEachIndexed { i, text ->
                        val select = {
                            prefs.edit().putString(choice.key, values[i]).apply()
                            version++
                            picking = null
                        }
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.RadioButton, onClick = select),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = values[i] == current, onClick = select,
                                colors = RadioButtonDefaults.colors(selectedColor = Ink.Ink, unselectedColor = Ink.Wire),
                            )
                            Text(text, Modifier.padding(start = 6.dp), fontSize = 16.sp, color = Ink.Ink)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = null }) { Text(stringResource(R.string.close), color = Ink.Ink) } },
        )
    }
}

/** The value column shows the option's name only, not its explanation in parentheses. */
private fun shortLabel(label: String): String = label.substringBefore(" (").trim()
