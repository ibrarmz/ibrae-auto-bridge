package dev.caraalink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.caraalink.R
import dev.caraalink.ui.theme.Fonts
import dev.caraalink.ui.theme.Ink

// IBRAE Auto Bridge (2026-12-05): building blocks of the "cable" redesign; replaces DashParts.kt and MenuHint.kt.

/** The product name, set wide. */
@Composable
fun Wordmark(color: Color = Ink.Ink) {
    Text(stringResource(R.string.app_name), fontFamily = Fonts.Wordmark, fontSize = 14.sp, letterSpacing = 0.2.sp, color = color)
}

/** The one-word status ("Listo.", "Conectado."): the loudest thing on the screen, on purpose. */
@Composable
fun StatusWord(text: String, size: TextUnit, color: Color = Ink.Ink, modifier: Modifier = Modifier) {
    Text(
        text, modifier, fontFamily = Fonts.Display, fontSize = size, lineHeight = size * 0.88f,
        letterSpacing = (-1.5).sp, color = color,
    )
}

/** Big condensed page title on secondary screens. */
@Composable
fun PageTitle(text: String) {
    Text(text, fontFamily = Fonts.Display, fontSize = 60.sp, lineHeight = 56.sp, letterSpacing = (-1).sp, color = Ink.Ink)
}

/** An underlined text action with a 48 dp touch target. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, color: Color = Ink.Ink, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 13.dp),
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        textDecoration = TextDecoration.Underline,
    )
}

/** A square-shouldered button, like a control on an instrument. */
@Composable
fun SolidButton(text: String, onClick: () -> Unit, container: Color = Ink.Ink, content: Color = Ink.White, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, line: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.5.dp, line, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** How a stop on the cable route is drawn. */
enum class Node { DONE, OPEN, ALERT, LIVE }

/** The wire between two stops: continuous when that part works, dashed while it waits. */
enum class Wire { SOLID, DASHED, LIVE, NONE }

/**
 * One stop on the cable that runs down the screen (phone, Android Auto, car). [wireIn] is the segment arriving
 * from the stop above, [wireOut] the one leaving towards the next.
 */
@Composable
fun RouteStop(
    title: String,
    detail: String,
    node: Node,
    wireIn: Wire,
    wireOut: Wire,
    night: Boolean = false,
    extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val ink = if (night) Ink.Live else Ink.Ink
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier.width(20.dp).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val nodeY = 12.dp.toPx()
                fun wire(kind: Wire, from: Float, to: Float) {
                    if (kind == Wire.NONE || to <= from) return
                    val dashed = kind == Wire.DASHED
                    drawLine(
                        color = when (kind) { Wire.DASHED -> Ink.Wire; Wire.LIVE -> Ink.Live; else -> ink },
                        start = Offset(x, from), end = Offset(x, to), strokeWidth = 2.dp.toPx(),
                        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())) else null,
                    )
                }
                wire(wireIn, 0f, nodeY)
                wire(wireOut, nodeY, size.height)
                val r = 8.dp.toPx()
                when (node) {
                    Node.DONE -> drawCircle(ink, r, Offset(x, nodeY))
                    Node.LIVE -> drawCircle(Ink.Live, r, Offset(x, nodeY))
                    Node.OPEN -> {
                        drawCircle(if (night) Ink.Ink else Ink.Paper, r, Offset(x, nodeY))
                        drawCircle(Ink.Wire, r - 1.dp.toPx(), Offset(x, nodeY), style = Stroke(2.dp.toPx()))
                    }
                    Node.ALERT -> {
                        drawCircle(Ink.AmberHalo, r + 4.dp.toPx(), Offset(x, nodeY))
                        drawCircle(Ink.Amber, r + 2.dp.toPx(), Offset(x, nodeY))
                    }
                }
            },
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f).padding(top = 1.dp, bottom = if (wireOut == Wire.NONE) 0.dp else 26.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (night) Ink.White else Ink.Ink)
            Spacer(Modifier.height(2.dp))
            Text(detail, fontSize = 15.sp, lineHeight = 21.sp, color = if (night) Ink.NightMuted else Ink.Muted)
            extra?.invoke(this)
        }
    }
}

private val Badge = RoundedCornerShape(50)

@Composable
private fun StepBadge(n: Int) {
    Box(Modifier.size(18.dp).background(Ink.Ink, Badge), contentAlignment = Alignment.Center) {
        Text(n.toString(), color = Ink.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * A small drawing of Android Auto's own screen: its ⋮ button top right (1) and, in the menu it opens,
 * "Start head unit server" (2). It makes clear the tap happens inside Android Auto, not in this app.
 */
@Composable
fun AaMenuPicture(modifier: Modifier = Modifier) {
    val description = stringResource(R.string.tap_picture_description)
    Box(
        modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, Ink.Rule, RoundedCornerShape(10.dp))
            .background(Ink.White)
            .semantics { contentDescription = description },
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().height(38.dp).padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Android Auto", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink.Ink, modifier = Modifier.weight(1f))
                StepBadge(1)
                Spacer(Modifier.width(6.dp))
                Box(Modifier.size(26.dp).border(2.dp, Ink.Amber, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = Ink.Ink, modifier = Modifier.size(18.dp))
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.Paper))
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(0.46f, 0.34f, 0.40f).forEach {
                    Box(Modifier.fillMaxWidth(it).height(7.dp).background(Ink.Paper, RoundedCornerShape(2.dp)))
                }
            }
        }
        Column(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 40.dp, end = 8.dp)
                .width(200.dp)
                .shadow(8.dp, RoundedCornerShape(6.dp))
                .background(Ink.White, RoundedCornerShape(6.dp))
                .padding(4.dp),
        ) {
            Box(Modifier.padding(horizontal = 8.dp, vertical = 9.dp).fillMaxWidth(0.55f).height(7.dp).background(Ink.Paper, RoundedCornerShape(2.dp)))
            Row(
                Modifier.fillMaxWidth().background(Ink.AmberWash, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepBadge(2)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.menu_start_server), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Ink.Ink)
            }
        }
    }
}

/** A secondary screen: "Back", a big condensed title, then scrolling content. */
@Composable
fun SubPage(title: String, onBack: () -> Unit, footer: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink.Paper).systemBarsPadding().padding(horizontal = 24.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            TextLink(stringResource(R.string.back), onBack, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(12.dp))
            PageTitle(title)
            content()
            Spacer(Modifier.height(16.dp))
        }
        if (footer != null) Column(Modifier.padding(bottom = 20.dp), content = footer)
    }
}

@Composable
fun GroupTitle(text: String, top: Dp = 24.dp) {
    Text(text, Modifier.padding(top = top, bottom = 2.dp), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink.Ink)
}

@Composable
fun RowRule() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.Rule))
}

private const val SHORT_VALUE_CHARS = 14

/** A tappable settings row: label, optional current value, and a subtle chevron. */
@Composable
fun NavRow(label: String, value: String? = null, divider: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // IBRAE Link (2026-12-05): a long value goes under the label (like SwitchRow) so neither wraps.
        val below = value != null && value.length > SHORT_VALUE_CHARS
        Column(Modifier.weight(1f).padding(vertical = if (below) 10.dp else 12.dp)) {
            Text(label, fontSize = 16.sp, color = Ink.Ink)
            if (below) Text(value!!, fontSize = 14.sp, color = Ink.Muted)
        }
        if (value != null && !below) Text(value, Modifier.padding(start = 12.dp), fontSize = 16.sp, color = Ink.Muted, maxLines = 1)
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Ink.Wire,
            modifier = Modifier.padding(start = 6.dp).size(20.dp),
        )
    }
    if (divider) RowRule()
}

@Composable
fun SwitchRow(label: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit, divider: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Switch) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(label, fontSize = 16.sp, color = Ink.Ink)
            Text(detail, fontSize = 14.sp, color = Ink.Muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Ink.Ink, checkedThumbColor = Ink.Paper,
                uncheckedTrackColor = Ink.Paper, uncheckedBorderColor = Ink.Wire, uncheckedThumbColor = Ink.Wire,
            ),
        )
    }
    if (divider) RowRule()
}

/** Version and build, the line every screenshot a user sends should carry. */
@Composable
fun BuildLine(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.settings_version, dev.caraalink.BuildConfig.VERSION_NAME, dev.caraalink.BuildConfig.GIT_SHA),
        modifier, fontSize = 13.sp, color = Ink.Muted,
    )
}
