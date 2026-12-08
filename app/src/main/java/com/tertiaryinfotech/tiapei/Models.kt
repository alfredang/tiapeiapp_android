package com.tertiaryinfotech.tiapei

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key)
private fun JSONObject.intOrNull(key: String): Int? = if (isNull(key) || !has(key)) null else optInt(key)
private fun <T> JSONArray?.list(map: (JSONObject) -> T): List<T> =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it)?.let(map) }

data class User(
    val id: Int, val name: String, val email: String, val phone: String, val photoUrl: String,
    val roles: List<String>, val activeRole: String,
) {
    /** The views this app offers the user. */
    val appRoles: List<String> get() = listOf("student", "teacher").filter { it in roles }

    fun toJson(): String = JSONObject().put("id", id).put("name", name).put("email", email).put("phone", phone)
        .put("photoUrl", photoUrl).put("roles", JSONArray(roles)).put("activeRole", activeRole).toString()

    companion object {
        fun from(o: JSONObject): User {
            val roles = o.optJSONArray("roles")
            return User(
                o.optInt("id"), o.str("name"), o.str("email"), o.str("phone"), o.str("photoUrl"),
                if (roles == null) emptyList() else (0 until roles.length()).map { roles.optString(it) },
                o.str("activeRole"),
            )
        }
    }
}

data class ModuleRef(val no: Int, val title: String)

data class ClassSummary(
    val id: Int, val runCode: String, val title: String, val status: String, val startDate: String, val endDate: String,
    val meetingUrl: String, val percent: Int, val totalSessions: Int, val heldSessions: Int,
    val modulesDone: Int, val modulesTotal: Int, val currentModule: ModuleRef?,
) {
    companion object {
        fun from(o: JSONObject) = ClassSummary(
            o.optInt("id"), o.str("runCode"), o.str("title"), o.str("status"), o.str("startDate"), o.str("endDate"),
            o.str("meetingUrl"), o.optInt("percent"), o.optInt("totalSessions"), o.optInt("heldSessions"),
            o.optInt("modulesDone"), o.optInt("modulesTotal"),
            o.optJSONObject("currentModule")?.let { ModuleRef(it.optInt("no"), it.str("title")) },
        )
        fun list(reply: JSONObject) = reply.optJSONArray("classes").list(::from)
    }
}

data class ExamResult(val id: Int, val title: String, val result: String) {
    companion object { fun from(o: JSONObject) = ExamResult(o.optInt("id"), o.str("title"), o.str("result")) }
}

data class ModuleProgress(
    val id: Int, val no: Int, val title: String, val start: String, val end: String, val total: Int, val held: Int,
    val attended: Int, val state: String, val exams: List<ExamResult>, val certificateId: Int?,
) {
    companion object {
        fun from(o: JSONObject) = ModuleProgress(
            o.optInt("id"), o.optInt("no"), o.str("title"), o.str("start"), o.str("end"), o.optInt("total"), o.optInt("held"),
            o.optInt("attended"), o.str("state"), o.optJSONArray("exams").list(ExamResult::from), o.intOrNull("certificateId"),
        )
    }
}

data class ClassSession(
    val id: Int, val date: String, val startTime: String, val endTime: String, val title: String,
    val moduleNo: Int?, val attendance: String,
)

data class Announcement(val id: Int, val title: String, val body: String, val linkUrl: String, val createdAt: String)

data class Material(val id: Int, val title: String, val url: String, val audience: String)

data class ClassDetail(
    val view: String, val id: Int, val runCode: String, val title: String, val mode: String, val startDate: String,
    val endDate: String, val schedule: String, val venue: String, val meetingUrl: String, val whatsappUrl: String,
    val percent: Int, val totalSessions: Int, val heldSessions: Int, val modules: List<ModuleProgress>,
    val finalExams: List<ExamResult>, val finalCertificateId: Int?, val sessions: List<ClassSession>,
    val announcements: List<Announcement>, val materials: List<Material>,
) {
    companion object {
        fun from(reply: JSONObject): ClassDetail {
            val c = reply.optJSONObject("class") ?: JSONObject()
            val p = reply.optJSONObject("progress") ?: JSONObject()
            return ClassDetail(
                reply.str("view"), c.optInt("id"), c.str("runCode"), c.str("title"), c.str("mode"), c.str("startDate"),
                c.str("endDate"), c.str("schedule"), c.str("venue"), c.str("meetingUrl"), c.str("whatsappUrl"),
                p.optInt("percent"), p.optInt("totalSessions"), p.optInt("heldSessions"),
                p.optJSONArray("modules").list(ModuleProgress::from), p.optJSONArray("finalExams").list(ExamResult::from),
                p.intOrNull("finalCertificateId"),
                reply.optJSONArray("sessions").list {
                    ClassSession(it.optInt("id"), it.str("date"), it.str("startTime"), it.str("endTime"), it.str("title"),
                        it.intOrNull("moduleNo"), it.str("attendance"))
                },
                reply.optJSONArray("announcements").list {
                    Announcement(it.optInt("id"), it.str("title"), it.str("body"), it.str("linkUrl"), it.str("createdAt"))
                },
                reply.optJSONArray("materials").list { Material(it.optInt("id"), it.str("title"), it.str("url"), it.str("audience")) },
            )
        }
    }
}

data class CalendarSession(
    val id: Int, val classId: Int, val classTitle: String, val date: String, val startTime: String, val endTime: String,
    val title: String, val moduleNo: Int?, val moduleTitle: String, val meetingUrl: String,
) {
    companion object {
        fun list(reply: JSONObject) = reply.optJSONArray("sessions").list {
            CalendarSession(it.optInt("id"), it.optInt("classId"), it.str("classTitle"), it.str("date"), it.str("startTime"),
                it.str("endTime"), it.str("title"), it.intOrNull("moduleNo"), it.str("moduleTitle"), it.str("meetingUrl"))
        }
    }
}

data class Certificate(
    val id: Int, val type: String, val title: String, val courseTitle: String, val certNo: String, val issuedAt: String,
) {
    companion object {
        fun list(reply: JSONObject) = reply.optJSONArray("certificates").list {
            Certificate(it.optInt("id"), it.str("type"), it.str("title"), it.str("courseTitle"), it.str("certNo"), it.str("issuedAt"))
        }
    }
}

/** Dates and times as the site sends them ("2026-12-08", "19:00"), shown in Singapore time. */
object Day {
    private val zone = TimeZone.getTimeZone(Site.timeZone)
    private fun fmt(pattern: String, locale: Locale = Locale.ENGLISH) = SimpleDateFormat(pattern, locale).apply { timeZone = zone }

    private fun date(raw: String): Date? = try { fmt("yyyy-MM-dd", Locale.US).parse(raw.take(10)) } catch (e: Exception) { null }
    private fun show(raw: String, pattern: String) = if (raw.isEmpty()) "" else date(raw)?.let { fmt(pattern).format(it) } ?: raw

    fun today(): String = fmt("yyyy-MM-dd", Locale.US).format(Date())
    fun plus(days: Int): String = fmt("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() + days * 86_400_000L))

    fun long(raw: String) = show(raw, "EEE, d MMM yyyy")
    fun short(raw: String) = show(raw, "d MMM yyyy")
    fun weekday(raw: String) = show(raw, "EEE").uppercase()
    fun dayNo(raw: String) = show(raw, "d")
    fun month(raw: String) = show(raw, "MMM").uppercase()
    fun monthTitle(raw: String) = show(raw, "MMMM yyyy")

    /** "19:00:00" → "7:00 pm". */
    fun time(raw: String): String {
        val parts = raw.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return raw
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return raw
        return "%d:%02d %s".format(if (h % 12 == 0) 12 else h % 12, m, if (h < 12) "am" else "pm")
    }

    fun times(start: String, end: String): String {
        val a = time(start); val b = time(end)
        return if (a.isEmpty()) "" else if (b.isEmpty()) a else "$a – $b"
    }

    fun range(start: String, end: String): String {
        val a = short(start); val b = short(end)
        return if (a.isEmpty()) b else if (b.isEmpty() || a == b) a else "$a – $b"
    }

    /** An ISO timestamp ("2026-12-08T03:04:05.000Z") as a Singapore date. */
    fun stamp(raw: String): String {
        if (raw.isEmpty()) return ""
        for (pattern in listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX")) {
            try {
                val d = SimpleDateFormat(pattern, Locale.US).parse(raw) ?: continue
                return fmt("d MMM yyyy").format(d)
            } catch (e: Exception) { /* try the next pattern */ }
        }
        return raw.take(10)
    }
}
