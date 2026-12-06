package dev.caraalink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.caraalink.BuildConfig
import dev.caraalink.R
import dev.caraalink.ui.theme.Fonts
import dev.caraalink.ui.theme.Ink

private const val AUTHOR_URL = "https://github.com/alimorgaan/AA-Bridge"
private const val CREDIT_URL = "https://github.com/JObersi10/CarAALink"

// IBRAE Auto Bridge (2026-12-05): own source repo (GPL-3.0 §6 corresponding source) and opt-in donation
// links. They only open the browser when tapped; the app itself still makes no network connections.
private const val SOURCE_URL = "https://github.com/ibrarmz/ibrae-auto-bridge"
private const val SPONSORS_URL = "https://github.com/sponsors/ibrarmz"
// Mercado Pago payment link, e.g. "https://link.mercadopago.com.mx/<alias>". Left blank, the button is hidden.
private const val MERCADO_PAGO_URL = "https://link.mercadopago.com.mx/ibraelink"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val uri = LocalUriHandler.current
    val open = { url: String -> runCatching { uri.openUri(url) }; Unit }
    SystemBars(night = false)

    Column(Modifier.fillMaxSize().background(Ink.Paper).systemBarsPadding().verticalScroll(rememberScrollState())) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            TextLink(stringResource(R.string.back), onBack, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.app_name), fontFamily = Fonts.Wordmark, fontSize = 32.sp, lineHeight = 34.sp, color = Ink.Ink)
            Text(
                stringResource(R.string.about_tagline, BuildConfig.VERSION_NAME), Modifier.padding(top = 10.dp),
                fontSize = 15.sp, color = Ink.Muted,
            )
        }

        Column(Modifier.padding(top = 28.dp).fillMaxWidth().background(Ink.Ink).padding(horizontal = 24.dp, vertical = 28.dp)) {
            Text(
                stringResource(R.string.about_donate_title), fontFamily = Fonts.Display, fontSize = 46.sp, lineHeight = 43.sp,
                color = Ink.White,
            )
            Text(
                stringResource(R.string.about_donate_body), Modifier.padding(top = 14.dp).widthIn(max = 340.dp),
                fontSize = 15.sp, lineHeight = 23.sp, color = Ink.NightText,
            )
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolidButton(stringResource(R.string.about_donate_github), { open(SPONSORS_URL) }, container = Ink.Paper, content = Ink.Ink)
                if (MERCADO_PAGO_URL.isNotBlank()) {
                    OutlineButton(stringResource(R.string.about_donate_mercadopago), { open(MERCADO_PAGO_URL) }, line = Ink.NightRule, content = Ink.Paper)
                }
            }
        }

        Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
            LinkRow(stringResource(R.string.about_source)) { open(SOURCE_URL) }
            LinkRow(stringResource(R.string.made_by)) { open(AUTHOR_URL) }
            LinkRow(stringResource(R.string.about_credit), divider = false) { open(CREDIT_URL) }
            Text(
                stringResource(R.string.about_privacy), Modifier.padding(top = 24.dp, bottom = 16.dp).widthIn(max = 320.dp),
                fontSize = 14.sp, lineHeight = 21.sp, color = Ink.Muted,
            )
        }
    }
}

/** A row that leaves the app: the arrow says it opens the browser. */
@Composable
private fun LinkRow(label: String, divider: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(vertical = 12.dp), fontSize = 16.sp, fontWeight = FontWeight.Normal, color = Ink.Ink)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = Ink.Wire, modifier = Modifier.rotate(-45f))
    }
    if (divider) RowRule()
}
