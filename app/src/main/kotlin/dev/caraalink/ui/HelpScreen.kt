package dev.caraalink.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.caraalink.R
import dev.caraalink.aa.AndroidAutoServer
import dev.caraalink.settings.AppSettings
import dev.caraalink.ui.theme.Ink

// IBRAE Auto Bridge (2026-12-05): help as one expandable list in the same words the home screen uses.
// IBRAE Link (2026-12-05): answers that send you into Android Auto carry a button that opens it,
// since newer phones show no Android Auto icon (the owner couldn't find it).
private class Faq(val q: Int, val a: Int, val opensAa: Boolean = false)

private val FAQ = listOf(
    Faq(R.string.help_where_q, R.string.help_where_a, opensAa = true),
    Faq(R.string.help_blank_q, R.string.help_blank_a),
    Faq(R.string.help_tap_q, R.string.help_tap_a, opensAa = true),
    Faq(R.string.help_dots_q, R.string.help_dots_a, opensAa = true),
    Faq(R.string.help_ask_q, R.string.help_ask_a),
    Faq(R.string.help_starting_q, R.string.help_starting_a, opensAa = true),
    Faq(R.string.help_qdlink_q, R.string.help_qdlink_a),
)

@Composable
fun HelpScreen(onBack: () -> Unit, onRunSetup: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableIntStateOf(0) }
    val menu = stringResource(R.string.menu_start_server)
    val stopMenu = stringResource(R.string.menu_stop_server)
    SystemBars(night = false)

    SubPage(
        stringResource(R.string.help), onBack,
        footer = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                SolidButton(stringResource(R.string.home_send_logs), { shareLogs(context, scope) })
                TextLink(stringResource(R.string.help_setup_again), {
                    AppSettings.setSetupComplete(context, false)
                    AppSettings.setDevModeConfirmed(context, false)
                    onRunSetup()
                })
            }
        },
    ) {
        Text(
            stringResource(R.string.help_intro), Modifier.padding(top = 12.dp, bottom = 16.dp),
            fontSize = 16.sp, lineHeight = 23.sp, color = Ink.Muted,
        )
        RowRule()
        FAQ.forEachIndexed { i, item ->
            val expanded = open == i
            val state = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)
            Column(Modifier.fillMaxWidth().animateContentSize()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable(role = Role.Button) { open = if (expanded) -1 else i }
                        .semantics { stateDescription = state }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(item.q), Modifier.weight(1f), fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = Ink.Ink)
                    Spacer(Modifier.width(16.dp))
                    Text(if (expanded) "−" else "+", fontSize = 24.sp, color = Ink.Muted)
                }
                if (expanded) {
                    Text(
                        stringResource(item.a, menu, stopMenu),
                        Modifier.padding(end = 36.dp, bottom = if (item.opensAa) 12.dp else 18.dp),
                        fontSize = 15.sp, lineHeight = 23.sp, color = Ink.Muted,
                    )
                    if (item.opensAa) {
                        OutlineButton(stringResource(R.string.open_aa), { AndroidAutoServer.openSettings(context) }, line = Ink.Ink, content = Ink.Ink)
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
            RowRule()
        }
        Spacer(Modifier.height(8.dp))
    }
}
