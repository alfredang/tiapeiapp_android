package com.tertiaryinfotech.tiapei

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar

// MARK: Home

private data class HomeData(val classes: List<ClassSummary>, val week: List<CalendarSession>)

/** Home: this week's sessions and the user's classes with their module progress. */
@Composable
fun HomeScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = remember {
        Loader(scope) {
            coroutineScope {
                val a = async { vm.api.get("classes") }
                val b = async { vm.api.get("calendar", mapOf("from" to Day.today(), "to" to Day.plus(7))) }
                HomeData(ClassSummary.list(a.await()), CalendarSession.list(b.await()))
            }
        }
    }
    LaunchedEffect(Unit) { loader.load() }
    val teacher = vm.role == "teacher"

    Page(loader.refreshing, { loader.load(pulled = true) }) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            Text(if (hour in 5..11) "Good morning" else if (hour in 12..17) "Good afternoon" else "Good evening", color = P.muted, fontSize = 14.sp)
            Text(vm.user?.name.orEmpty(), color = P.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Chip(if (teacher) "Teacher view" else "Student view")
        }
        val data = loader.value
        if (data == null) {
            StateBox(loader.loading, loader.error) { loader.load() }
            return@Page
        }
        SectionTitle("This week")
        if (data.week.isEmpty()) AppCard { Text("No sessions in the next 7 days.", color = P.muted, fontSize = 14.sp) }
        else AppCard(padding = 0.dp) {
            data.week.forEachIndexed { index, s ->
                if (index > 0) RowDivider()
                SessionRow(s, onClick = { vm.openClassId = s.classId }, onJoin = { context.openLink(s.meetingUrl) })
            }
        }
        SectionTitle(if (teacher) "Classes I teach" else "My classes")
        if (data.classes.isEmpty()) {
            EmptyNote(Icons.Filled.School, "No classes yet",
                if (teacher) "Classes you are assigned to teach appear here." else "Your class appears here once you are enrolled.")
        } else data.classes.forEach { c ->
            AppCard(onClick = { vm.openClassId = c.id }) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(c.title, color = P.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(listOf(c.runCode, Day.range(c.startDate, c.endDate)).filter { it.isNotEmpty() }.joinToString(" · "), color = P.muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, null, tint = P.muted)
                }
                Spacer(Modifier.height(10.dp))
                ProgressBar(c.percent)
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("${c.percent}% · ${c.heldSessions} of ${c.totalSessions} sessions", color = P.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (c.modulesTotal > 0) Text("${c.modulesDone}/${c.modulesTotal} modules", color = P.muted, fontSize = 12.sp)
                }
                val m = c.currentModule
                if (m != null) { Spacer(Modifier.height(8.dp)); Chip("Now: " + moduleLabel(m.no, m.title)) }
                else if (c.status.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Chip(c.status.replaceFirstChar { it.uppercase() }, if (c.status == "completed") P.ok else P.muted) }
            }
        }
    }
}

@Composable
fun SessionRow(s: CalendarSession, onClick: () -> Unit, onJoin: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(Day.weekday(s.date), color = P.action, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(Day.dayNo(s.date), color = P.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(Day.month(s.date), color = P.muted, fontSize = 11.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.title.ifEmpty { s.classTitle }, color = P.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(listOf(Day.times(s.startTime, s.endTime), s.classTitle).filter { it.isNotEmpty() }.joinToString(" · "), color = P.muted, fontSize = 12.sp)
            if (s.moduleNo != null) Chip(moduleLabel(s.moduleNo, s.moduleTitle))
        }
        if (s.date == Day.today() && webUri(s.meetingUrl) != null) {
            Button(onClick = onJoin, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(containerColor = P.action, contentColor = Color.White)) { Text("Join", fontSize = 13.sp) }
        }
    }
}

// MARK: Calendar

/** Upcoming sessions across the user's classes, by month, with the module of each. */
@Composable
fun CalendarScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var days by remember { mutableIntStateOf(60) }
    val loader = remember { Loader(scope) { CalendarSession.list(vm.api.get("calendar", mapOf("from" to Day.today(), "to" to Day.plus(days)))) } }
    LaunchedEffect(days) { loader.load() }

    Page(loader.refreshing, { loader.load(pulled = true) }) {
        val sessions = loader.value
        if (sessions == null) {
            StateBox(loader.loading, loader.error) { loader.load() }
            return@Page
        }
        if (sessions.isEmpty()) EmptyNote(Icons.Filled.CalendarMonth, "Nothing scheduled", "No sessions in the next $days days.")
        sessions.groupBy { it.date.take(7) }.toSortedMap().forEach { (month, rows) ->
            SectionTitle(Day.monthTitle("$month-01"))
            AppCard(padding = 0.dp) {
                rows.forEachIndexed { index, s ->
                    if (index > 0) RowDivider()
                    SessionRow(s, onClick = { vm.openClassId = s.classId }, onJoin = { context.openLink(s.meetingUrl) })
                }
            }
        }
        if (days < 360) SoftButton("Show later sessions") { days += 90 }
        Text("Times are Singapore time (SGT).", color = P.muted, fontSize = 12.sp)
    }
}

// MARK: Certificates

/** The student's certificates: one per module, plus the final one. */
@Composable
fun CertificatesScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = remember { Loader(scope) { Certificate.list(vm.api.get("certificates")) } }
    LaunchedEffect(Unit) { loader.load() }
    var opening by remember { mutableStateOf<Int?>(null) }
    var openError by remember { mutableStateOf<String?>(null) }

    Page(loader.refreshing, { loader.load(pulled = true) }) {
        val items = loader.value
        if (items == null) {
            StateBox(loader.loading, loader.error) { loader.load() }
            return@Page
        }
        if (items.isEmpty()) {
            EmptyNote(Icons.Filled.WorkspacePremium, "No certificates yet",
                "A certificate is issued for each module once its sessions are over and you are assessed Competent, and a final certificate when every module is complete.")
            return@Page
        }
        openError?.let { Text(it, color = P.bad, fontSize = 13.sp) }
        items.forEach { cert ->
            val final = cert.type == "final"
            val tint = if (final) P.warn else P.action
            AppCard(onClick = {
                if (opening == null) scope.launch {
                    opening = cert.id; openError = null
                    try {
                        val url = vm.api.get("certificates/${cert.id}/link").optString("url")
                        if (webUri(url) != null) context.openInApp(url) else openError = "This certificate cannot be opened just now."
                    } catch (e: ApiException) { openError = e.message }
                    opening = null
                }
            }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(if (final) Icons.Filled.WorkspacePremium else Icons.Filled.Verified, null, tint = tint, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Chip(if (final) "Final certificate" else "Module certificate", tint)
                        Text(cert.title, color = P.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        if (cert.courseTitle.isNotEmpty() && cert.courseTitle != cert.title) Text(cert.courseTitle, color = P.muted, fontSize = 12.sp)
                        Text("${cert.certNo} · issued ${Day.stamp(cert.issuedAt)}", color = P.muted, fontSize = 12.sp)
                    }
                    if (opening == cert.id) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = P.action)
                    else Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = P.muted, modifier = Modifier.size(18.dp))
                }
            }
        }
        Text("Tap a certificate to view it. Use the browser menu, then Print, to save it as a PDF.", color = P.muted, fontSize = 12.sp)
    }
}

// MARK: Account

/** Profile, the student / teacher view switch, links and sign-out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var confirm by remember { mutableStateOf(false) }
    val user = vm.user

    Page(false, {}) {
        if (user != null) {
            AppCard {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(P.action), contentAlignment = Alignment.Center) {
                        Text(user.name.split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase(),
                            color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(user.name, color = P.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(user.email, color = P.muted, fontSize = 14.sp)
                        if (user.phone.isNotEmpty()) Text(user.phone, color = P.muted, fontSize = 12.sp)
                    }
                }
            }
            if (user.appRoles.size > 1) {
                SectionTitle("View as")
                AppCard {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        user.appRoles.forEachIndexed { index, r ->
                            SegmentedButton(selected = vm.role == r, onClick = { vm.switchRole(r) },
                                shape = SegmentedButtonDefaults.itemShape(index, user.appRoles.size)) { Text(r.replaceFirstChar { it.uppercase() }) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("You hold both roles. Switch to see your classes as a student or as a teacher.", color = P.muted, fontSize = 12.sp)
                }
            }
        }
        SectionTitle("More")
        AppCard(padding = 0.dp) {
            LinkRow(Icons.Filled.Language, "Open the web portal", "Exams, attendance sign-in, fees and your profile") { context.openLink(Site.portalUrl) }
            RowDivider()
            LinkRow(Icons.Filled.Email, "Contact the academy", Site.email) { context.sendEmail(Site.email) }
            RowDivider()
            LinkRow(Icons.Filled.PrivacyTip, "Privacy policy", null) { context.openLink(Site.privacyUrl) }
            RowDivider()
            LinkRow(Icons.Filled.Description, "Terms of use", null) { context.openLink(Site.termsUrl) }
        }
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = P.surface, contentColor = P.bad)) { Text("Sign out", fontWeight = FontWeight.SemiBold) }
        Text("${Site.appName} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n${Site.legalName}", color = P.muted, fontSize = 12.sp,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Sign out of ${Site.appName}?") },
        confirmButton = { TextButton(onClick = { confirm = false; vm.signOut() }) { Text("Sign out", color = P.bad) } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = P.action, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = P.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = P.muted, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = P.muted, modifier = Modifier.size(16.dp))
    }
}

/** The numbered dot of one module on the timeline. */
@Composable
fun ModuleDot(module: ModuleProgress) {
    val color = when (module.state) { "done" -> P.ok; "current" -> P.action; else -> P.muted.copy(alpha = 0.5f) }
    Box(Modifier.size(26.dp).clip(CircleShape).background(if (module.state == "upcoming") P.surface else color).border(2.dp, color, CircleShape), contentAlignment = Alignment.Center) {
        Text(if (module.state == "done") "✓" else if (module.id == 0) "•" else module.no.toString(),
            color = if (module.state == "upcoming") P.muted else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 12.sp)
    }
}
