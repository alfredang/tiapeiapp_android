package com.tertiaryinfotech.tiapei

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The academy's back-office look: pale blue page, white surfaces, navy ink, blue actions. */
data class Palette(
    val dark: Boolean, val page: Color, val surface: Color, val ink: Color, val muted: Color, val line: Color,
    val action: Color, val ok: Color, val warn: Color, val bad: Color,
)

private val Light = Palette(
    false, Color(0xFFEEF3FB), Color.White, Color(0xFF0F1D47), Color(0xFF5B6785), Color(0x1A0F1D47),
    Color(0xFF2F5BE6), Color(0xFF047857), Color(0xFF92400E), Color(0xFFB91C1C),
)
private val Dark = Palette(
    true, Color(0xFF0B1220), Color(0xFF111A2E), Color(0xFFE5EAF5), Color(0xFF94A3B8), Color(0x2994A3B8),
    Color(0xFF608EFA), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFFF87171),
)

val NavyTop = Color(0xFF0D3E91)
val NavyBottom = Color(0xFF0A2D6F)

private val LocalPalette = staticCompositionLocalOf { Light }
val P: Palette @Composable get() = LocalPalette.current

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) Dark else Light
    val scheme = if (p.dark) darkColorScheme(primary = p.action, background = p.page, surface = p.surface, onSurface = p.ink, onBackground = p.ink, error = p.bad,
        secondaryContainer = Color(0xFF1E2F5A), onSecondaryContainer = p.ink, outline = Color(0xFF3B4A6B), onSurfaceVariant = p.muted)
    else lightColorScheme(primary = p.action, background = p.page, surface = p.surface, onSurface = p.ink, onBackground = p.ink, error = p.bad,
        secondaryContainer = Color(0xFFDDE6FB), onSecondaryContainer = p.ink, outline = Color(0xFFB9C3DA), onSurfaceVariant = p.muted)
    CompositionLocalProvider(LocalPalette provides p) { MaterialTheme(colorScheme = scheme, content = content) }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val colors = CardDefaults.cardColors(containerColor = P.surface)
    val border = BorderStroke(1.dp, P.line)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) {
            Column(Modifier.padding(padding), content = content)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = shape, colors = colors, border = border) {
            Column(Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text.uppercase(), color = P.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp,
        modifier = Modifier.fillMaxWidth().semantics { heading() })
}

@Composable
fun Chip(text: String, color: Color = P.action) {
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp))
}

@Composable
fun ProgressBar(percent: Int) {
    LinearProgressIndicator(
        progress = { (percent / 100f).coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = P.action, trackColor = P.line, drawStopIndicator = {},
    )
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled && !busy, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = P.action, contentColor = Color.White)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        else {
            if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 44.dp), shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = P.action.copy(alpha = 0.1f), contentColor = P.action)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

/** Loading spinner or an error with "Try again", for a screen that has nothing to show yet. */
@Composable
fun StateBox(loading: Boolean, error: String?, retry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (error != null) {
            Text(error, color = P.ink, textAlign = TextAlign.Center, fontSize = 14.sp)
            OutlinedButton(onClick = retry) { Text("Try again") }
        } else if (loading) {
            CircularProgressIndicator(color = P.action)
        }
    }
}

@Composable
fun EmptyNote(icon: ImageVector, title: String, text: String) {
    AppCard {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = P.muted, modifier = Modifier.size(28.dp))
            Text(title, color = P.ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(text, color = P.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}

/** A scrolling page with pull-to-refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(refreshing: Boolean, onRefresh: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun RowDivider() = HorizontalDivider(color = P.line)

/** Only http(s) links from the server are opened; anything else is ignored. */
fun webUri(raw: String): Uri? {
    val uri = try { Uri.parse(raw.trim()) } catch (e: Exception) { return null }
    return if (uri.scheme?.lowercase() in setOf("https", "http") && !uri.host.isNullOrEmpty()) uri else null
}

fun Context.openLink(raw: String) {
    val uri = webUri(raw) ?: return
    try { startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: ActivityNotFoundException) { /* no browser */ }
}

/** Opens a page inside the app in a Custom Tab; falls back to the browser. */
fun Context.openInApp(raw: String) {
    val uri = webUri(raw) ?: return
    try { CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(this, uri) } catch (e: Exception) { openLink(raw) }
}

fun Context.sendEmail(address: String) {
    try { startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: ActivityNotFoundException) { /* no mail app */ }
}

/** "Module 2: CompTIA Security+": course module titles often carry their own "Module N" prefix. */
fun moduleLabel(no: Int, title: String?): String = when {
    title.isNullOrEmpty() -> "Module $no"
    Regex("^\\s*module\\s*\\d+", RegexOption.IGNORE_CASE).containsMatchIn(title) -> title
    else -> "Module $no: $title"
}

@Composable
fun attendanceLabel(status: String): Pair<String, Color>? = when (status) {
    "present" -> "Present" to P.ok
    "late" -> "Late" to P.warn
    "absent" -> "Absent" to P.bad
    "excused" -> "Excused" to P.muted
    else -> null
}

@Composable
fun resultLabel(result: String): Pair<String, Color> = when (result) {
    "C" -> "Competent" to P.ok
    "NYC" -> "Not yet competent" to P.bad
    else -> "Pending" to P.muted
}
