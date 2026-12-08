package com.tertiaryinfotech.tiapei

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TABS = listOf("Overview", "Timetable", "Notices", "Courseware")

/** One class: overview with the module timeline, timetable, notices and courseware. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassScreen(vm: AppViewModel, classId: Int, onTitle: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val loader = remember(classId) { Loader(scope) { ClassDetail.from(vm.api.get("classes/$classId")) } }
    LaunchedEffect(classId) { loader.load() }
    var tab by rememberSaveable(classId) { mutableIntStateOf(vm.debugClassTab) }
    val d = loader.value
    LaunchedEffect(d?.runCode) { d?.runCode?.takeIf { it.isNotEmpty() }?.let(onTitle) }

    Page(loader.refreshing, { loader.load(pulled = true) }) {
        if (d == null) {
            StateBox(loader.loading, loader.error) { loader.load() }
            return@Page
        }
        val student = d.view == "student"
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(d.title, color = P.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                InfoRow(Icons.Filled.CalendarMonth, Day.range(d.startDate, d.endDate))
                InfoRow(Icons.Filled.Schedule, d.schedule)
                InfoRow(Icons.Filled.Place, listOf(d.mode.replaceFirstChar { it.uppercase() }, d.venue).filter { it.isNotEmpty() }.joinToString(" · "))
                ProgressBar(d.percent)
                Text("${d.percent}% · ${d.heldSessions} of ${d.totalSessions} sessions held", color = P.muted, fontSize = 12.sp)
                if (webUri(d.meetingUrl) != null) PrimaryButton("Join live class", icon = Icons.Filled.Videocam) { context.openLink(d.meetingUrl) }
                if (webUri(d.whatsappUrl) != null) SoftButton("Class WhatsApp group", icon = Icons.Filled.Chat) { context.openLink(d.whatsappUrl) }
            }
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TABS.forEachIndexed { index, label ->
                SegmentedButton(selected = tab == index, onClick = { tab = index }, shape = SegmentedButtonDefaults.itemShape(index, TABS.size), icon = {}) {
                    Text(label, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        when (tab) {
            0 -> Overview(d, student)
            1 -> Timetable(d, student)
            2 -> if (d.announcements.isEmpty()) EmptyNote(Icons.Filled.Campaign, "No notices", "Announcements from your teacher and the academy appear here.")
            else d.announcements.forEach { a ->
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(a.title, color = P.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(Day.stamp(a.createdAt), color = P.muted, fontSize = 12.sp)
                        if (a.body.isNotEmpty()) Text(a.body, color = P.ink, fontSize = 14.sp)
                        if (webUri(a.linkUrl) != null) TextButton(onClick = { context.openInApp(a.linkUrl) }, contentPadding = PaddingValues(0.dp)) { Text("Open link") }
                    }
                }
            }
            else -> if (d.materials.isEmpty()) EmptyNote(Icons.AutoMirrored.Filled.MenuBook, "No courseware yet", "Slides, guides and other materials for this course appear here.")
            else AppCard(padding = 0.dp) {
                d.materials.forEachIndexed { index, m ->
                    if (index > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().clickable { context.openLink(m.url) }.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, null, tint = P.action, modifier = Modifier.size(22.dp))
                        Text(m.title, color = P.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (m.audience == "teacher") Chip("Teacher", P.warn)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = P.muted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    if (text.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = P.muted, modifier = Modifier.size(18.dp))
        Text(text, color = P.ink, fontSize = 14.sp)
    }
}

@Composable
private fun Overview(d: ClassDetail, student: Boolean) {
    SectionTitle("Module timeline")
    if (d.modules.isEmpty()) AppCard { Text("The timetable has not been set yet.", color = P.muted, fontSize = 14.sp) }
    else AppCard(padding = 0.dp) {
        Spacer(Modifier.height(6.dp))
        d.modules.forEachIndexed { index, m ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(26.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.width(2.dp).height(12.dp).background(if (index == 0) P.surface else P.line))
                    ModuleDot(m)
                    Box(Modifier.width(2.dp).weight(1f).background(if (index == d.modules.lastIndex) P.surface else P.line))
                }
                Column(Modifier.weight(1f).padding(top = 12.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (m.id == 0) "Other sessions" else m.title, color = P.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (m.state == "current") Chip("Now")
                        if (m.certificateId != null) Icon(Icons.Filled.WorkspacePremium, "Certificate earned", tint = P.ok, modifier = Modifier.size(18.dp))
                    }
                    Text(listOf(Day.range(m.start, m.end), "${m.held}/${m.total} sessions", if (student && m.held > 0) "attended ${m.attended}" else "")
                        .filter { it.isNotEmpty() }.joinToString(" · "), color = P.muted, fontSize = 12.sp)
                    m.exams.forEach { ExamLine(it, student) }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (d.finalExams.isNotEmpty()) {
        SectionTitle("Whole-course assessments")
        AppCard { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { d.finalExams.forEach { ExamLine(it, student) } } }
    }
    if (student && d.finalCertificateId != null) AppCard {
        Text("Final certificate awarded. See the Certificates tab.", color = P.ok, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ExamLine(exam: ExamResult, student: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(exam.title, color = P.ink, fontSize = 12.sp, modifier = Modifier.weight(1f))
        if (student) { val (label, color) = resultLabel(exam.result); Chip(label, color) }
    }
}

@Composable
private fun Timetable(d: ClassDetail, student: Boolean) {
    if (d.sessions.isEmpty()) {
        EmptyNote(Icons.Filled.CalendarMonth, "No sessions yet", "Sessions appear here once the timetable is generated.")
        return
    }
    val today = Day.today()
    val next = d.sessions.firstOrNull { it.date >= today }?.id
    d.sessions.groupBy { it.moduleNo ?: 0 }.toSortedMap(compareBy { if (it == 0) Int.MAX_VALUE else it }).forEach { (no, rows) ->
        val title = d.modules.firstOrNull { it.no == no && it.id != 0 }?.title
        SectionTitle(if (no == 0) "Other sessions" else moduleLabel(no, title))
        AppCard(padding = 0.dp) {
            rows.forEachIndexed { index, s ->
                if (index > 0) RowDivider()
                Row(Modifier.fillMaxWidth().alpha(if (s.date < today) 0.75f else 1f).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(s.title.ifEmpty { "Session" }, color = P.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(listOf(Day.long(s.date), Day.times(s.startTime, s.endTime)).filter { it.isNotEmpty() }.joinToString(" · "), color = P.muted, fontSize = 12.sp)
                    }
                    val mark = attendanceLabel(s.attendance)
                    when {
                        s.id == next -> Chip(if (s.date == today) "Today" else "Next")
                        mark != null -> Chip(mark.first, mark.second)
                        student && s.date < today -> Chip("Unmarked", P.muted)
                    }
                }
            }
        }
    }
}
