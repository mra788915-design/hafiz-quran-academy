package com.example.ui.admin

import com.example.data.local.AdmissionApplicationStatus
import com.example.data.local.OnlineAdmissionApplication
import com.example.data.models.AttendanceRecord
import com.example.data.models.AttendanceStatus
import com.example.data.models.ChallanStatus
import com.example.data.models.ExamMarkRecord
import com.example.data.models.FeeChallan
import com.example.data.models.FeePayment
import com.example.data.models.QuranProgressRecord
import com.example.data.models.Student
import com.example.data.models.StudentStatus
import com.example.data.models.Teacher
import com.example.data.models.TeacherAttendanceRecord
import com.example.data.models.UserAccount
import com.example.data.models.UserRole
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class ReportCategory(
    val title: String,
    val urduTitle: String,
    val reportCount: Int
) {
    ADMISSION("Admission Reports", "داخلہ رپورٹس", 7),
    ENROLLMENTS("Enrollments", "اندراج رپورٹس", 6),
    FEE("Fee Reports", "فیس رپورٹس", 5),
    ATTENDANCE("Attendance Reports", "حاضری رپورٹس", 5),
    EXAMS("Exams & Progress", "امتحانات و کارکردگی", 3)
}

data class AdminReportItem(
    val key: String,
    val category: ReportCategory,
    val title: String,
    val urduTitle: String,
    val summary: String,
    val isAlert: Boolean = false,
    val headers: List<String>,
    val rows: List<List<String>>
)

data class AdminReportDataBundle(
    val admissionApps: List<OnlineAdmissionApplication>,
    val students: List<Student>,
    val teachers: List<Teacher>,
    val attendance: List<AttendanceRecord>,
    val teacherAttendance: List<TeacherAttendanceRecord>,
    val quranLogs: List<QuranProgressRecord>,
    val challans: List<FeeChallan>,
    val payments: List<FeePayment>,
    val examMarks: List<ExamMarkRecord>,
    val userAccounts: List<UserAccount>,
    val courseFilter: String,
    val periodFilter: String,
    val teacherFilter: String,
    val nowMillis: Long = System.currentTimeMillis()
)

object AdminReportsEngine {

    private val numFmt: NumberFormat = NumberFormat.getNumberInstance(Locale.US)

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return if (clean.contains(",") || clean.contains("\"")) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else clean
    }

    fun toExcelCsv(report: AdminReportItem): String = buildString {
        // UTF-8 BOM so Microsoft Excel renders Urdu/Arabic cleanly
        append('\uFEFF')
        appendLine("${report.title} — ${report.summary}")
        appendLine(report.headers.joinToString(",") { csvEscape(it) })
        report.rows.forEach { row ->
            appendLine(row.joinToString(",") { csvEscape(it) })
        }
    }

    fun buildReportsForCategory(
        category: ReportCategory,
        data: AdminReportDataBundle
    ): List<AdminReportItem> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(data.nowMillis))
        val monthPrefix = today.take(7)
        val thirtyDaysAgoMs = data.nowMillis - 30L * 86_400_000L

        fun matchesCourse(text: String): Boolean =
            data.courseFilter == "All Courses" || text.contains(data.courseFilter, ignoreCase = true)

        fun matchesTeacher(name: String): Boolean =
            data.teacherFilter == "All Teachers" || name.contains(data.teacherFilter, ignoreCase = true)

        fun matchesPeriodDate(dateStr: String): Boolean = when (data.periodFilter) {
            "Today" -> dateStr == today
            "This Month" -> dateStr.startsWith(monthPrefix)
            "Last 30 Days" -> {
                val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr)?.time }.getOrNull()
                parsed == null || parsed >= thirtyDaysAgoMs
            }
            else -> true
        }

        val filteredApps = data.admissionApps.filter { app ->
            val appDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(app.submittedAtMillis.takeIf { it > 0 } ?: data.nowMillis))
            matchesCourse(app.course) && matchesPeriodDate(appDate)
        }
        val filteredStudents = data.students.filter { st ->
            matchesCourse(st.quranLevel) && matchesTeacher(st.teacherName)
        }
        val activeStudents = filteredStudents.filter { it.status == StudentStatus.ACTIVE }
        val filteredChallans = data.challans.filter { ch ->
            matchesCourse(ch.className) && matchesPeriodDate(ch.issueDate)
        }
        val filteredAttendance = data.attendance.filter { a ->
            val st = data.students.firstOrNull { it.id == a.studentId }
            val courseOk = st == null || matchesCourse(st.quranLevel)
            val teacherOk = st == null || matchesTeacher(st.teacherName)
            courseOk && teacherOk && matchesPeriodDate(a.date)
        }
        val filteredLogs = data.quranLogs.filter { l ->
            val st = data.students.firstOrNull { it.id == l.studentId }
            val courseOk = st == null || matchesCourse(st.quranLevel)
            courseOk && matchesTeacher(l.teacherName) && matchesPeriodDate(l.date)
        }

        return when (category) {
            ReportCategory.ADMISSION -> {
                val pending = filteredApps.count { it.status == AdmissionApplicationStatus.PENDING }
                val trial = filteredApps.count { it.status == AdmissionApplicationStatus.TRIAL }
                val approved = filteredApps.count { it.status == AdmissionApplicationStatus.APPROVED }
                val rejected = filteredApps.count { it.status == AdmissionApplicationStatus.REJECTED }
                val paidApps = filteredApps.filter { it.feePaid }
                val maleApps = filteredApps.count { it.gender.equals("Male", true) }
                val femaleApps = filteredApps.count { it.gender.equals("Female", true) }
                val trialTotal = filteredApps.count { it.admissionType.contains("Trial", true) || it.convertedFromTrial || it.status == AdmissionApplicationStatus.TRIAL }
                val trialConverted = filteredApps.count { it.convertedFromTrial && it.status == AdmissionApplicationStatus.APPROVED }
                val convPct = if (trialTotal == 0) 0 else (trialConverted * 100 / trialTotal)

                listOf(
                    AdminReportItem(
                        key = "ADM_STATUS",
                        category = category,
                        title = "Admission Status Report",
                        urduTitle = "داخلہ اسٹیٹس رپورٹ",
                        summary = "$pending Pending • $trial Trial • $approved Approved • $rejected Rejected",
                        isAlert = pending > 0,
                        headers = listOf("App ID", "Student", "Course", "Type", "Status"),
                        rows = filteredApps.map { listOf(it.id, it.fullName, it.course, it.admissionType, it.status.labelEn) }
                    ),
                    AdminReportItem(
                        key = "ADM_FEE_PAID",
                        category = category,
                        title = "Form Collections Fee Paid Report",
                        urduTitle = "فیس ادائیگی و پروف رپورٹ",
                        summary = "${paidApps.size} Paid • ${filteredApps.size - paidApps.size} Proof Pending",
                        headers = listOf("App ID", "Challan", "Student", "Amount", "Fee Status"),
                        rows = filteredApps.map {
                            listOf(it.id, it.generatedChallanId, it.fullName, "Rs. ${it.netPayable.toInt()}", if (it.feePaid) "Paid" else "Pending Proof")
                        }
                    ),
                    AdminReportItem(
                        key = "ADM_GENDER",
                        category = category,
                        title = "Student Gender Wise Count",
                        urduTitle = "طلبہ و طالبات کی گنتی",
                        summary = "$maleApps Male (Qari) • $femaleApps Female (Qaria)",
                        headers = listOf("Gender", "Teacher Plan", "Applicants", "Share %"),
                        rows = listOf(
                            listOf("Male", "Male Qari", "$maleApps", if (filteredApps.isEmpty()) "0%" else "${maleApps * 100 / filteredApps.size}%"),
                            listOf("Female", "Female Qaria", "$femaleApps", if (filteredApps.isEmpty()) "0%" else "${femaleApps * 100 / filteredApps.size}%")
                        )
                    ),
                    AdminReportItem(
                        key = "ADM_COLLECTION_SUMMARY",
                        category = category,
                        title = "Form Collection Summary",
                        urduTitle = "فارم کلکشن خلاصہ",
                        summary = "${filteredApps.size} Total Forms • ${data.periodFilter}",
                        headers = listOf("Date", "Forms Count", "Paid Forms", "Pending Forms"),
                        rows = filteredApps.groupBy {
                            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it.submittedAtMillis.takeIf { ms -> ms > 0 } ?: data.nowMillis))
                        }.map { (d, list) ->
                            listOf(d, "${list.size}", "${list.count { it.feePaid }}", "${list.count { !it.feePaid }}")
                        }
                    ),
                    AdminReportItem(
                        key = "ADM_AGING",
                        category = category,
                        title = "Admission Aging Report",
                        urduTitle = "زیرِ التوا درخواستوں کی مدت",
                        summary = "${filteredApps.count { it.status == AdmissionApplicationStatus.PENDING || it.status == AdmissionApplicationStatus.TRIAL }} Open Requests",
                        isAlert = filteredApps.any {
                            (it.status == AdmissionApplicationStatus.PENDING || it.status == AdmissionApplicationStatus.TRIAL) &&
                                ((data.nowMillis - it.submittedAtMillis) / 86_400_000L) >= 3
                        },
                        headers = listOf("App ID", "Student", "Status", "Days Pending", "Contact"),
                        rows = filteredApps.filter {
                            it.status == AdmissionApplicationStatus.PENDING || it.status == AdmissionApplicationStatus.TRIAL
                        }.map {
                            val days = max(0L, (data.nowMillis - it.submittedAtMillis) / 86_400_000L)
                            listOf(it.id, it.fullName, it.status.labelEn, "$days day(s)", it.parentWhatsapp)
                        }
                    ),
                    AdminReportItem(
                        key = "ADM_COURSE_WISE",
                        category = category,
                        title = "Course Wise Count",
                        urduTitle = "کورس کے مطابق گنتی",
                        summary = "${filteredApps.size} Applicants across Courses",
                        headers = listOf("Course", "Applicants", "Approved", "Est. Monthly"),
                        rows = listOf("Noorani Qaida", "Nazra with Tajweed", "Hifz-ul-Quran", "Tarjuma & Tafseer").map { cName ->
                            val grp = filteredApps.filter { it.course.contains(cName.substringBefore(" "), ignoreCase = true) }
                            val totalAmt = grp.sumOf { it.netPayable }
                            listOf(cName, "${grp.size}", "${grp.count { it.status == AdmissionApplicationStatus.APPROVED }}", "Rs. ${numFmt.format(totalAmt.toInt())}")
                        }
                    ),
                    AdminReportItem(
                        key = "ADM_TRIAL_CONVERSION",
                        category = category,
                        title = "Trial to Admission Conversion",
                        urduTitle = "ٹرائل سے مستقل داخلہ شرح",
                        summary = "$trialConverted / $trialTotal Converted ($convPct%)",
                        headers = listOf("Metric", "Count", "Rate %"),
                        rows = listOf(
                            listOf("Free Trial Requests", "$trialTotal", "100%"),
                            listOf("Converted to Regular", "$trialConverted", "$convPct%"),
                            listOf("Still on Trial", "$trial", if (trialTotal == 0) "0%" else "${trial * 100 / trialTotal}%")
                        )
                    )
                )
            }

            ReportCategory.ENROLLMENTS -> {
                val suspended = filteredStudents.filter { it.status == StudentStatus.INACTIVE }
                val withdrawn = filteredStudents.filter { it.status == StudentStatus.WITHDRAWN }
                val loginAccounts = data.userAccounts.filter { it.role == UserRole.STUDENT || it.role == UserRole.PARENT }

                listOf(
                    AdminReportItem(
                        key = "ENR_STUDENTS_LIST",
                        category = category,
                        title = "Enrollments Students Lists",
                        urduTitle = "فعال طلبہ کی ڈائریکٹری",
                        summary = "${activeStudents.size} Active Enrolled Students",
                        headers = listOf("ID", "Student", "Course", "Teacher", "Status"),
                        rows = activeStudents.map { listOf(it.admissionNumber, it.fullName, it.quranLevel, it.teacherName.ifBlank { "-" }, it.status.name) }
                    ),
                    AdminReportItem(
                        key = "ENR_SECTION_WISE",
                        category = category,
                        title = "Enrollments Count Section Wise",
                        urduTitle = "بیچ اور وقت کے مطابق گنتی",
                        summary = "${activeStudents.groupBy { it.className.ifBlank { "General" } }.size} Active Sections/Batches",
                        headers = listOf("Batch / Timing", "Students", "Male", "Female"),
                        rows = activeStudents.groupBy { it.className.ifBlank { "General" } }.map { (sec, grp) ->
                            listOf(sec, "${grp.size}", "${grp.count { it.gender.equals("Male", true) }}", "${grp.count { it.gender.equals("Female", true) }}")
                        }
                    ),
                    AdminReportItem(
                        key = "ENR_CONTACTS",
                        category = category,
                        title = "Enrollments Contact Lists",
                        urduTitle = "والدین کے رابطہ نمبرز",
                        summary = "${activeStudents.size} WhatsApp / Phone Records",
                        headers = listOf("Student", "Parent", "WhatsApp / Phone", "City / Address"),
                        rows = activeStudents.map { listOf(it.fullName, it.guardianName, it.contactNumber, it.address.ifBlank { "-" }) }
                    ),
                    AdminReportItem(
                        key = "ENR_CREDENTIALS",
                        category = category,
                        title = "Students Username & Password",
                        urduTitle = "پورٹل لاگ ان کریڈنشلز",
                        summary = "${loginAccounts.size} Portal Accounts (Admin Confidential)",
                        isAlert = true,
                        headers = listOf("Name", "Role", "Username", "Password", "Active"),
                        rows = loginAccounts.map { listOf(it.name, it.role.name, it.username, it.password, if (it.isActive) "Yes" else "No") }
                    ),
                    AdminReportItem(
                        key = "ENR_SUSPENDED",
                        category = category,
                        title = "Suspend / Struck Off Students",
                        urduTitle = "معطل / خارج طلبہ",
                        summary = "${suspended.size} Inactive / Suspended Students",
                        isAlert = suspended.isNotEmpty(),
                        headers = listOf("Roll #", "Student", "Course", "Reason / Notes", "Phone"),
                        rows = suspended.map { listOf(it.admissionNumber, it.fullName, it.quranLevel, it.notes.ifBlank { "See Admin Notes" }, it.contactNumber) }
                    ),
                    AdminReportItem(
                        key = "ENR_WITHDRAWAL",
                        category = category,
                        title = "Admission Withdrawal Register",
                        urduTitle = "داخلہ چھوڑنے والوں کا ریکارڈ",
                        summary = "${withdrawn.size} Withdrawn Students",
                        headers = listOf("Roll #", "Student", "Course", "Last Sabaq / Para", "Reason"),
                        rows = withdrawn.map {
                            val lastLog = data.quranLogs.firstOrNull { l -> l.studentId == it.id }
                            val lastSabaq = lastLog?.let { "${it.surahName} (${it.sabaqAyatStart}-${it.sabaqAyatEnd})" } ?: "-"
                            listOf(it.admissionNumber, it.fullName, it.quranLevel, lastSabaq, it.notes.ifBlank { "Withdrawn" })
                        }
                    )
                )
            }

            ReportCategory.FEE -> {
                val totalBilled = filteredChallans.sumOf { it.totalPayable }
                val totalCollected = filteredChallans.sumOf { it.amountPaid }
                val defaulters = filteredChallans.filter { it.remainingBalance > 0.0 && it.status != ChallanStatus.CANCELLED }
                val defaulterTotal = defaulters.sumOf { it.remainingBalance }
                val scholarships = filteredStudents.filter {
                    it.feeCategory.contains("Scholar", true) || it.feeCategory.contains("Sibling", true) ||
                        it.feeCategory.contains("Need", true) || it.feeCategory.contains("Half", true)
                }
                val fsStudents = filteredStudents.filter { it.isFsEligible || it.fsStatus.equals("Approved", true) }
                val exitStudents = filteredStudents.filter { it.status == StudentStatus.WITHDRAWN || it.status == StudentStatus.INACTIVE }
                val exitDues = exitStudents.map { st ->
                    st to data.challans.filter { it.studentId == st.id && it.status != ChallanStatus.CANCELLED }.sumOf { it.remainingBalance }
                }

                listOf(
                    AdminReportItem(
                        key = "FEE_PROGRAM_WISE",
                        category = category,
                        title = "Program-wise Fee Report",
                        urduTitle = "کورس کے مطابق فیس خلاصہ",
                        summary = "Billed: Rs. ${numFmt.format(totalBilled.toInt())} • Collected: Rs. ${numFmt.format(totalCollected.toInt())}",
                        headers = listOf("Course / Class", "Challans", "Billed", "Collected", "Balance"),
                        rows = filteredChallans.groupBy { it.className.ifBlank { "General" } }.map { (cls, list) ->
                            val b = list.sumOf { it.totalPayable }
                            val c = list.sumOf { it.amountPaid }
                            val bal = (b - c).coerceAtLeast(0.0)
                            listOf(cls, "${list.size}", "Rs. ${numFmt.format(b.toInt())}", "Rs. ${numFmt.format(c.toInt())}", "Rs. ${numFmt.format(bal.toInt())}")
                        }
                    ),
                    AdminReportItem(
                        key = "FEE_DEFAULTERS",
                        category = category,
                        title = "Fee Defaulter Report",
                        urduTitle = "فیس نادہندہ طلبہ",
                        summary = "${defaulters.size} Defaulters • Total Due: Rs. ${numFmt.format(defaulterTotal.toInt())}",
                        isAlert = defaulters.isNotEmpty(),
                        headers = listOf("Challan #", "Student", "Roll #", "Month", "Due"),
                        rows = defaulters.map { listOf(it.challanNumber, it.studentName, it.admissionNumber, it.billingMonth, "Rs. ${numFmt.format(it.remainingBalance.toInt())}") }
                    ),
                    AdminReportItem(
                        key = "FEE_SCHOLARSHIP",
                        category = category,
                        title = "Scholarship & Discount Report",
                        urduTitle = "اسکالرشپ و رعایت یافتہ طلبہ",
                        summary = "${scholarships.size} Students • Fee Waivers / Discounts",
                        headers = listOf("Roll #", "Student", "Category", "Monthly Fee", "Status"),
                        rows = scholarships.map { listOf(it.admissionNumber, it.fullName, it.feeCategory, "Rs. ${it.monthlyFee.toInt()}", it.status.name) }
                    ),
                    AdminReportItem(
                        key = "FEE_SABILILLAH",
                        category = category,
                        title = "FS (Fee Sabilillah) Enrolled Students",
                        urduTitle = "فی سبیل اللہ / مفت طلبہ",
                        summary = "${fsStudents.size} Students • Sponsored / Charity",
                        headers = listOf("Roll #", "Student", "Course", "FS Status", "Monthly Value"),
                        rows = fsStudents.map { listOf(it.admissionNumber, it.fullName, it.quranLevel, it.fsStatus, "Rs. ${it.monthlyFee.toInt()}") }
                    ),
                    AdminReportItem(
                        key = "FEE_FINAL_DUES",
                        category = category,
                        title = "Final Dues & Clearances",
                        urduTitle = "آخری بقایا و کلیئرنس",
                        summary = "${exitDues.count { it.second > 0 }} Pending Clearances",
                        isAlert = exitDues.any { it.second > 0 },
                        headers = listOf("Roll #", "Student", "Status", "Final Balance", "Clearance"),
                        rows = exitDues.map { (st, due) ->
                            listOf(st.admissionNumber, st.fullName, st.status.name, "Rs. ${numFmt.format(due.toInt())}", if (due <= 0.0) "Cleared" else "Pending")
                        }
                    )
                )
            }

            ReportCategory.ATTENDANCE -> {
                val pres = filteredAttendance.count { it.status == AttendanceStatus.PRESENT }
                val abs = filteredAttendance.count { it.status == AttendanceStatus.ABSENT }
                val lvs = filteredAttendance.count { it.status == AttendanceStatus.LEAVE }
                val absentRecords = filteredAttendance.filter { it.status == AttendanceStatus.ABSENT }
                val teacherMarkedIds = data.teacherAttendance.filter { matchesPeriodDate(it.date) }.map { it.teacherId }.toSet()

                listOf(
                    AdminReportItem(
                        key = "ATT_SUMMARY",
                        category = category,
                        title = "Attendance Summary",
                        urduTitle = "حاضری کا خلاصہ",
                        summary = "$pres Present • $abs Absent • $lvs Leave",
                        headers = listOf("Status", "Count", "Share %"),
                        rows = listOf(
                            listOf("Present", "$pres", if (filteredAttendance.isEmpty()) "0%" else "${pres * 100 / filteredAttendance.size}%"),
                            listOf("Absent", "$abs", if (filteredAttendance.isEmpty()) "0%" else "${abs * 100 / filteredAttendance.size}%"),
                            listOf("Leave", "$lvs", if (filteredAttendance.isEmpty()) "0%" else "${lvs * 100 / filteredAttendance.size}%")
                        )
                    ),
                    AdminReportItem(
                        key = "ATT_INDIVIDUAL",
                        category = category,
                        title = "Attendance Individual Summary",
                        urduTitle = "انفرادی طالب علم حاضری کارڈ",
                        summary = "${activeStudents.size} Student Monthly Cards",
                        headers = listOf("Roll #", "Student", "Present", "Absent", "Rate %"),
                        rows = activeStudents.map { st ->
                            val recs = filteredAttendance.filter { it.studentId == st.id }
                            val p = recs.count { it.status == AttendanceStatus.PRESENT }
                            val a = recs.count { it.status == AttendanceStatus.ABSENT }
                            val pct = if (recs.isEmpty()) 100 else (p * 100 / recs.size)
                            listOf(st.admissionNumber, st.fullName, "$p", "$a", "$pct%")
                        }
                    ),
                    AdminReportItem(
                        key = "ATT_ABSENT_REG",
                        category = category,
                        title = "Attendance Register (Absent)",
                        urduTitle = "غیر حاضر طلبہ کا رجسٹر",
                        summary = "${absentRecords.size} Absent Entries for Follow-up",
                        isAlert = absentRecords.isNotEmpty(),
                        headers = listOf("Date", "Student", "Class", "Remarks", "Phone"),
                        rows = absentRecords.map { rec ->
                            val phone = data.students.firstOrNull { it.id == rec.studentId }?.contactNumber.orEmpty()
                            listOf(rec.date, rec.studentName, rec.className, rec.remarks.ifBlank { "-" }, phone.ifBlank { "-" })
                        }
                    ),
                    AdminReportItem(
                        key = "ATT_TEACHER_MARKED",
                        category = category,
                        title = "Teacher Marked Attendance",
                        urduTitle = "اساتذہ کی حاضری انٹری رپورٹ",
                        summary = "${teacherMarkedIds.size} Marked • ${(data.teachers.size - teacherMarkedIds.size).coerceAtLeast(0)} Missing",
                        isAlert = data.teachers.size > teacherMarkedIds.size,
                        headers = listOf("Teacher", "Classes", "Status", "Period"),
                        rows = data.teachers.map { t ->
                            listOf(t.fullName, t.assignedClasses.ifBlank { "-" }, if (t.id in teacherMarkedIds) "Marked" else "Missing", data.periodFilter)
                        }
                    ),
                    AdminReportItem(
                        key = "ATT_TEACHER_WISE",
                        category = category,
                        title = "Teacher Wise Attendance Status",
                        urduTitle = "استاد کے بیچ کی اوسط حاضری",
                        summary = "${data.teachers.size} Ustads • Batch Averages",
                        headers = listOf("Teacher", "Students", "Present", "Leave", "Avg %"),
                        rows = data.teachers.filter { matchesTeacher(it.fullName) }.map { t ->
                            val tStudents = activeStudents.filter { it.teacherId == t.id }.map { it.id }.toSet()
                            val recs = filteredAttendance.filter { it.studentId in tStudents }
                            val p = recs.count { it.status == AttendanceStatus.PRESENT }
                            val l = recs.count { it.status == AttendanceStatus.LEAVE }
                            val avg = if (recs.isEmpty()) 100 else (p * 100 / recs.size)
                            listOf(t.fullName, "${tStudents.size}", "$p", "$l", "$avg%")
                        }
                    )
                )
            }

            ReportCategory.EXAMS -> {
                val filteredMarks = data.examMarks.filter { m ->
                    val st = data.students.firstOrNull { it.id == m.studentId }
                    st == null || (matchesCourse(st.quranLevel) && matchesTeacher(st.teacherName))
                }
                listOf(
                    AdminReportItem(
                        key = "EXAM_COMBINED",
                        category = category,
                        title = "Monthly Attendance & Academic Report",
                        urduTitle = "ماہانہ حاضری اور سبق کارڈ",
                        summary = "${activeStudents.size} Combined Parent Cards",
                        headers = listOf("Student", "Att %", "Logs", "Avg Mistakes", "Latest Surah"),
                        rows = activeStudents.map { st ->
                            val recs = filteredAttendance.filter { it.studentId == st.id }
                            val attPct = if (recs.isEmpty()) 100 else (recs.count { it.status == AttendanceStatus.PRESENT } * 100 / recs.size)
                            val logs = filteredLogs.filter { it.studentId == st.id }
                            val avgMistakes = if (logs.isEmpty()) "0" else String.format(Locale.US, "%.1f", logs.map { it.mistakesCount }.average())
                            val lastSurah = logs.firstOrNull()?.surahName ?: "-"
                            listOf(st.fullName, "$attPct%", "${logs.size}", avgMistakes, lastSurah)
                        }
                    ),
                    AdminReportItem(
                        key = "EXAM_RESULT_SHEET",
                        category = category,
                        title = "Student Exam Report",
                        urduTitle = "امتحانی رزلٹ شیٹ",
                        summary = "${filteredMarks.size} Exam / Test Entries",
                        headers = listOf("Student", "Exam", "Marks", "Grade", "Status"),
                        rows = filteredMarks.map { m ->
                            listOf(m.studentName, m.examTitle, "${m.obtainedMarks.toInt()}/${m.totalMarks.toInt()}", m.grade, if (m.isAbsent) "Absent" else "Evaluated")
                        }
                    ),
                    AdminReportItem(
                        key = "EXAM_TREND",
                        category = category,
                        title = "Student Academic Analysis Report",
                        urduTitle = "بہتری اور روانی کا تجزیہ",
                        summary = "${filteredLogs.size} Sabaq / Manzil Trend Records",
                        headers = listOf("Student", "Recent Logs", "Early Mistakes", "Latest Mistakes", "Trend"),
                        rows = activeStudents.map { st ->
                            val logs = data.quranLogs.filter { it.studentId == st.id }.sortedBy { it.date }
                            if (logs.size < 2) {
                                listOf(st.fullName, "${logs.size}", "-", logs.lastOrNull()?.mistakesCount?.toString() ?: "-", "Insufficient Data")
                            } else {
                                val mid = logs.size / 2
                                val earlyAvg = logs.take(mid).map { it.mistakesCount }.average()
                                val lateAvg = logs.drop(mid).map { it.mistakesCount }.average()
                                val trend = when {
                                    lateAvg < earlyAvg -> "Improving ↑"
                                    lateAvg > earlyAvg -> "Needs Focus ↓"
                                    else -> "Steady →"
                                }
                                listOf(st.fullName, "${logs.size}", String.format(Locale.US, "%.1f", earlyAvg), String.format(Locale.US, "%.1f", lateAvg), trend)
                            }
                        }
                    )
                )
            }
        }
    }
}
