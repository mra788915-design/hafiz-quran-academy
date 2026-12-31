package com.example.ui.teacher

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.admin.CreateOrEditExamDialog
import com.example.ui.admin.EditMadniQaidaLogDialog
import com.example.ui.admin.EditNamazLogDialog
import com.example.ui.admin.EditQuranLessonDialog
import com.example.ui.admin.ExamTypeBadge
import com.example.ui.admin.HifazManagementScreen
import com.example.ui.admin.MadniQaidaLogCardItem
import com.example.ui.admin.NamazLogCardItem
import com.example.ui.admin.QuranProgressCardItem
import com.example.ui.admin.RecordMadniQaidaLogDialog
import com.example.ui.admin.RecordNamazLogDialog
import com.example.ui.admin.RecordQuranLessonDialog
import com.example.ui.admin.TimetableManagementScreen
import com.example.ui.admin.UploadBatchExamMarksDialog
import com.example.ui.components.AttendanceCalendarCard
import com.example.ui.components.BoardResultSearchScreen
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.HomeworkAndRecitationScreen
import com.example.ui.components.IslamicLibraryPortalScreen
import com.example.ui.components.LeaveRequestCardItem
import com.example.ui.components.OnlineClassesManagementView
import com.example.ui.components.PortalMenuGridCard
import com.example.ui.components.PortalSubScreenBackBar
import com.example.ui.components.PortalWelcomeBanner
import com.example.ui.components.ReviewLeaveDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentDigitalIdCardDialog
import com.example.ui.components.TeacherStudentNamazReportView
import com.example.util.ChallanPdfGenerator
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveOrangeBg
import com.example.ui.theme.adaptiveOrangeFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TeacherPortalMainScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val allClasses by viewModel.classes.collectAsState(initial = emptyList())
    val allStudents by viewModel.activeStudents.collectAsState(initial = emptyList())
    val allTeachers by viewModel.teachers.collectAsState(initial = emptyList())
    val allTeacherAtt by viewModel.teacherAttendance.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()
    val progressList by viewModel.quranProgressList.collectAsState(initial = emptyList())
    val namazLogs by viewModel.namazLogsList.collectAsState(initial = emptyList())
    val qaidaLogs by viewModel.madniQaidaLogsList.collectAsState(initial = emptyList())
    val allLeaves by viewModel.leaveRequestsList.collectAsState(initial = emptyList())
    val allExams by viewModel.exams.collectAsState(initial = emptyList())
    val allExamMarks by viewModel.examMarks.collectAsState(initial = emptyList())
    val allOnlineClasses by viewModel.onlineClasses.collectAsState(initial = emptyList())
    val holidays by viewModel.holidays.collectAsState(initial = emptyList())
    val allAttendance by viewModel.allAttendance.collectAsState(initial = emptyList())

    val myTeacherProfile = remember(allTeachers, currentUser) {
        allTeachers.firstOrNull { it.id == currentUser.teacherId }
    }
    val myTeacherAttendanceLogs = remember(allTeacherAtt, currentUser) {
        allTeacherAtt.filter { it.teacherId == currentUser.teacherId }
    }

    // Strictly isolate to classes & students assigned to this authenticated Teacher ONLY
    val assignedClasses = remember(allClasses, currentUser) {
        allClasses.filter { cls ->
            (currentUser.teacherId != null && cls.assignedTeacherId == currentUser.teacherId) ||
                    cls.id in currentUser.assignedClassIds
        }
    }

    val assignedClsIds = remember(assignedClasses, currentUser) {
        assignedClasses.map { it.id }.toSet() + currentUser.assignedClassIds
    }

    val teacherStudents = remember(allStudents, currentUser, assignedClsIds) {
        allStudents.filter { stud ->
            (currentUser.teacherId != null && stud.teacherId == currentUser.teacherId) ||
                    stud.classId in assignedClsIds
        }
    }

    val myStudentIds = remember(teacherStudents) { teacherStudents.map { it.id }.toSet() }
    val teacherProgressList = remember(progressList, myStudentIds, currentUser) {
        progressList.filter { rec ->
            rec.studentId in myStudentIds || (currentUser.teacherId != null && rec.teacherId == currentUser.teacherId)
        }
    }
    val teacherNamazList = remember(namazLogs, myStudentIds, currentUser) {
        namazLogs.filter { rec ->
            rec.studentId in myStudentIds || (currentUser.teacherId != null && rec.teacherId == currentUser.teacherId)
        }
    }
    val teacherQaidaList = remember(qaidaLogs, myStudentIds, currentUser) {
        qaidaLogs.filter { rec ->
            rec.studentId in myStudentIds || (currentUser.teacherId != null && rec.teacherId == currentUser.teacherId)
        }
    }
    val teacherLeavesList = remember(allLeaves, myStudentIds, assignedClsIds, currentUser) {
        allLeaves.filter { req ->
            req.studentId in myStudentIds ||
                req.classId in assignedClsIds ||
                (currentUser.teacherId != null && req.teacherId == currentUser.teacherId)
        }.sortedWith(
            compareBy<LeaveRequest> { if (it.status == ApprovalStatus.PENDING) 0 else 1 }
                .thenByDescending { it.createdAt }
        )
    }
    val pendingLeavesCount = remember(teacherLeavesList) {
        teacherLeavesList.count { it.status == ApprovalStatus.PENDING }
    }
    val teacherExams = remember(allExams, assignedClsIds) {
        allExams.filter { it.classId in assignedClsIds }
    }
    val teacherMarksByExam = remember(allExamMarks, myStudentIds) {
        allExamMarks.filter { it.studentId in myStudentIds }.groupBy { it.examId }
    }
    val teacherOnlineClasses = remember(allOnlineClasses, assignedClsIds) {
        allOnlineClasses.filter { it.classId in assignedClsIds }
    }
    val hasLiveOnlineClass = remember(teacherOnlineClasses) {
        teacherOnlineClasses.any { it.status == OnlineClassStatus.LIVE_NOW }
    }
    val allPrayerCheckIns by viewModel.studentPrayerCheckIns.collectAsState(initial = emptyList())
    val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val teacherPrayerCheckIns = remember(allPrayerCheckIns, myStudentIds) {
        allPrayerCheckIns.filter { it.studentId in myStudentIds }
    }
    val todayFullPrayersCount = remember(teacherStudents, teacherPrayerCheckIns, todayDateStr) {
        teacherStudents.count { st ->
            teacherPrayerCheckIns.count { it.studentId == st.id && it.date == todayDateStr } >= 5
        }
    }

    var selectedSection by remember { mutableStateOf<Int?>(null) } // null = 2-Column Home Grid
    var showBoardResultSearch by remember { mutableStateOf(false) }
    var attCalendarMode by remember { mutableStateOf(false) }
    var selectedCalendarStudent by remember { mutableStateOf<Student?>(null) }
    var selectedLogSubTab by remember { mutableStateOf(0) } // 0: Quran, 1: Namaz, 2: Madni Qaida
    var teacherExamTypeFilter by remember { mutableStateOf<ExamType?>(null) }
    var examForMarksUpload by remember { mutableStateOf<AcademyExam?>(null) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var editingTeacherExam by remember { mutableStateOf<AcademyExam?>(null) }

    var showLessonDialog by remember { mutableStateOf(false) }
    var editingProgress by remember { mutableStateOf<QuranProgressRecord?>(null) }
    var deletingProgress by remember { mutableStateOf<QuranProgressRecord?>(null) }

    var showNamazDialog by remember { mutableStateOf(false) }
    var editingNamaz by remember { mutableStateOf<NamazLogRecord?>(null) }
    var deletingNamaz by remember { mutableStateOf<NamazLogRecord?>(null) }

    var showQaidaDialog by remember { mutableStateOf(false) }
    var editingQaida by remember { mutableStateOf<MadniQaidaLogRecord?>(null) }
    var deletingQaida by remember { mutableStateOf<MadniQaidaLogRecord?>(null) }

    var reviewingLeave by remember { mutableStateOf<Pair<LeaveRequest, Boolean>?>(null) }

    var selectedClassForAtt by remember { mutableStateOf<AcademyClass?>(null) }
    var selectedAttDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var showClearAttConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(teacherStudents) {
        if (selectedCalendarStudent == null || teacherStudents.none { it.id == selectedCalendarStudent?.id }) {
            selectedCalendarStudent = teacherStudents.firstOrNull()
        }
    }

    BackHandler(enabled = selectedSection != null && !showBoardResultSearch) {
        selectedSection = null
    }

    if (showBoardResultSearch) {
        BackHandler { showBoardResultSearch = false }
        BoardResultSearchScreen(
            viewModel = viewModel,
            onBackClick = { showBoardResultSearch = false },
            suggestedStudents = teacherStudents,
            modifier = modifier
        )
        return
    }

    LaunchedEffect(assignedClasses) {
        if (selectedClassForAtt == null || assignedClasses.none { it.id == selectedClassForAtt?.id }) {
            selectedClassForAtt = assignedClasses.firstOrNull()
        }
    }

    val existingAttendance by remember(selectedClassForAtt, selectedAttDate) {
        if (selectedClassForAtt != null) {
            viewModel.repository.getAttendanceByClassAndDate(selectedClassForAtt!!.id, selectedAttDate)
        } else {
            flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    val existingAttByStudent = remember(existingAttendance) {
        existingAttendance.associateBy { it.studentId }
    }

    val attendanceMarks = remember { mutableStateMapOf<String, AttendanceStatus>() }
    val attendanceRemarks = remember { mutableStateMapOf<String, String>() }

    val classStudentsForAtt = remember(teacherStudents, selectedClassForAtt) {
        if (selectedClassForAtt == null) emptyList()
        else teacherStudents.filter { it.classId == selectedClassForAtt!!.id }
    }

    LaunchedEffect(classStudentsForAtt, existingAttendance) {
        attendanceMarks.clear()
        attendanceRemarks.clear()
        classStudentsForAtt.forEach { s ->
            val rec = existingAttByStudent[s.id]
            attendanceMarks[s.id] = rec?.status ?: AttendanceStatus.PRESENT
            if (rec != null && rec.remarks.isNotBlank()) {
                attendanceRemarks[s.id] = rec.remarks
            }
        }
    }

    val attDateHoliday = remember(holidays, selectedAttDate) {
        holidays.firstOrNull { it.date.trim() == selectedAttDate.trim() }
    }
    val isAttDateSunday = remember(selectedAttDate) {
        runCatching {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedAttDate.trim())
            if (d != null) Calendar.getInstance().apply { time = d }.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            else false
        }.getOrDefault(false)
    }

    if (showClearAttConfirm && selectedClassForAtt != null) {
        AlertDialog(
            onDismissRequest = { showClearAttConfirm = false },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Clear Attendance for $selectedAttDate?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove all ${existingAttendance.size} attendance records for ${selectedClassForAtt!!.name} on $selectedAttDate?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearClassAttendanceForDate(selectedClassForAtt!!.id, selectedAttDate)
                        showClearAttConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("teacher_confirm_clear_att_btn")
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAttConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (selectedSection == 2 && teacherStudents.isNotEmpty()) {
                val (fabLabel, fabTag, onFabClick) = when (selectedLogSubTab) {
                    1 -> Triple("Log Namaz", "teacher_log_namaz_fab") { showNamazDialog = true }
                    2 -> Triple("Log Qaida", "teacher_log_qaida_fab") { showQaidaDialog = true }
                    else -> Triple("Log Quran", "teacher_log_recitation_fab") { showLessonDialog = true }
                }
                ExtendedFloatingActionButton(
                    onClick = onFabClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = fabLabel) },
                    text = { Text(fabLabel) },
                    modifier = Modifier.testTag(fabTag)
                )
            } else if (selectedSection == 4 && assignedClasses.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTeacherExam = null
                        showCreateExamDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Quiz or Exam") },
                    text = { Text("Add Quiz / Exam") },
                    modifier = Modifier.testTag("teacher_add_exam_fab")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (selectedSection != null) {
                val (sectionTitle, sectionSub) = when (selectedSection) {
                    0 -> "Assigned Students" to "${teacherStudents.size} Students in ${assignedClasses.size} Halaqahs"
                    1 -> "Attendance & Calendar" to "Daily Marking & Monthly Color Dots"
                    2 -> "Sabaq & Tarbiyah Logs" to "Quran, Namaz & Madni Qaida"
                    3 -> "Student Leave Requests" to "$pendingLeavesCount Pending Approval"
                    4 -> "Exams & Marks" to "${teacherExams.size} Scheduled Assessments"
                    5 -> "Online Live Classes" to "In-App Studio & Meet Links"
                    6 -> "Quran, Qaida & Duas" to "Tap Arabic Word to Recite"
                    7 -> "30-Para Hifaz Tracker" to "Manage Sabaq Para Progress"
                    8 -> "Halaqah Timetable" to "Weekly Class Schedule"
                    9 -> "Homework & Audio Review" to "Assign Homework & Grade Tilawat"
                    else -> "Student Namaz Report" to "Daily 5-Time Prayer Tracking"
                }
                PortalSubScreenBackBar(
                    title = sectionTitle,
                    subtitle = sectionSub,
                    onBack = { selectedSection = null }
                )
            }

            AnimatedContent(
                targetState = selectedSection,
                transitionSpec = {
                    fadeIn(animationSpec = tween(140)).togetherWith(fadeOut(animationSpec = tween(110)))
                },
                label = "teacher_tab_anim"
            ) { activeTab ->
            when (activeTab) {
                null -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            PortalWelcomeBanner(
                                greetingName = currentUser.name,
                                contextPillLabel = "${assignedClasses.size} Halaqahs • ${teacherStudents.size} Students",
                                subtitle = "Teacher Faculty Portal • اساتذہ کرام",
                                gradientColors = if (com.example.ui.theme.LocalIsDarkTheme.current) listOf(Color(0xFF073234), Color(0xFF0F5655), Color(0xFF136F6B))
                                else listOf(Color(0xFF055A44), Color(0xFF0E7A5F), Color(0xFF149172)),
                                trailingActionContent = {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                                val file = ChallanPdfGenerator.generateIdCardPdf(
                                                    context = context,
                                                    isTeacher = true,
                                                    fullName = currentUser.name,
                                                    secondaryLabel = myTeacherProfile?.email?.ifBlank { "Faculty Member" } ?: "Faculty Member",
                                                    idNumber = myTeacherProfile?.id?.take(8)?.uppercase(Locale.US) ?: "USTADH",
                                                    classOrSubjects = assignedClasses.joinToString(", ") { it.name }.ifBlank { "Assigned Halaqahs" },
                                                    phone = myTeacherProfile?.contactNumber ?: "",
                                                    branchName = settings.address.ifBlank { "Main Campus" },
                                                    issuedDate = today,
                                                    settings = settings
                                                )
                                                ChallanPdfGenerator.printOrOpenPdf(context, file)
                                            }
                                            .testTag("teacher_print_id_pdf_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Badge, contentDescription = "ID PDF", tint = Color.White, modifier = Modifier.size(15.dp))
                                            Text("ID PDF", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                        }
                                    }
                                }
                            )
                        }

                        if (myTeacherAttendanceLogs.isNotEmpty()) {
                            item {
                                val presentCount = myTeacherAttendanceLogs.count { it.status == AttendanceStatus.PRESENT }
                                val leaveCount = myTeacherAttendanceLogs.count { it.status == AttendanceStatus.LEAVE }
                                val absentCount = myTeacherAttendanceLogs.count { it.status == AttendanceStatus.ABSENT }
                                val isDark = LocalIsDarkTheme.current
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = adaptiveSuccessBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveSuccessFg(isDark).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = adaptiveSuccessFg(isDark), modifier = Modifier.size(20.dp))
                                            Text(
                                                text = "My Faculty Attendance: $presentCount Present • $leaveCount Leave • $absentCount Absent",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = adaptiveSuccessFg(isDark)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (pendingLeavesCount > 0 || holidays.isNotEmpty()) {
                            item {
                                val isDark = LocalIsDarkTheme.current
                                val nextHoliday = holidays.firstOrNull()
                                val bannerBg = if (pendingLeavesCount > 0) adaptiveWarningBg(isDark) else adaptiveInfoBg(isDark)
                                val bannerFg = if (pendingLeavesCount > 0) adaptiveWarningFg(isDark) else adaptiveInfoFg(isDark)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bannerBg,
                                    border = BorderStroke(1.dp, bannerFg.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (pendingLeavesCount > 0) {
                                                selectedSection = 3
                                            } else {
                                                attCalendarMode = true
                                                selectedSection = 1
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (pendingLeavesCount > 0) Icons.Default.PendingActions else Icons.Default.EventAvailable,
                                            contentDescription = null,
                                            tint = bannerFg
                                        )
                                        Text(
                                            text = if (pendingLeavesCount > 0) {
                                                "$pendingLeavesCount leave request(s) awaiting your approval • Tap to review"
                                            } else {
                                                "Academy Holiday: ${nextHoliday?.title} (${nextHoliday?.date}) — ${nextHoliday?.reason}"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = bannerFg,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = bannerFg)
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Students",
                                    subtitle = "${teacherStudents.size} Assigned",
                                    icon = Icons.Default.People,
                                    accentColor = Color(0xFF0EA5E9),
                                    badgeText = "${teacherStudents.size}",
                                    onClick = { selectedSection = 0 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_students")
                                )
                                PortalMenuGridCard(
                                    title = "Attendance",
                                    subtitle = "Mark Register",
                                    icon = Icons.Default.FactCheck,
                                    accentColor = Color(0xFF16A34A),
                                    onClick = {
                                        attCalendarMode = false
                                        selectedSection = 1
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_attendance")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Sabaq & Logs",
                                    subtitle = "Quran, Namaz, Qaida",
                                    icon = Icons.Default.AutoStories,
                                    accentColor = Color(0xFF7C3AED),
                                    badgeText = "${teacherProgressList.size + teacherNamazList.size + teacherQaidaList.size}",
                                    onClick = { selectedSection = 2 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_logs")
                                )
                                PortalMenuGridCard(
                                    title = "Leave Requests",
                                    subtitle = "Review & Approve",
                                    icon = Icons.Default.EventBusy,
                                    accentColor = Color(0xFFF59E0B),
                                    badgeText = if (pendingLeavesCount > 0) "$pendingLeavesCount" else "${teacherLeavesList.size}",
                                    showLiveDot = pendingLeavesCount > 0,
                                    onClick = { selectedSection = 3 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_leaves")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Exams & Marks",
                                    subtitle = "Quizzes, Mid & Final",
                                    icon = Icons.Default.Assessment,
                                    accentColor = Color(0xFFEC4899),
                                    badgeText = "${teacherExams.size}",
                                    onClick = { selectedSection = 4 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_exams")
                                )
                                PortalMenuGridCard(
                                    title = "Online Classes",
                                    subtitle = "Live Classroom",
                                    icon = Icons.Default.VideoCall,
                                    accentColor = Color(0xFF2563EB),
                                    badgeText = if (hasLiveOnlineClass) "LIVE" else "${teacherOnlineClasses.size}",
                                    showLiveDot = hasLiveOnlineClass,
                                    onClick = { selectedSection = 5 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_online")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Quran & Duas",
                                    subtitle = "Tap Word Recite",
                                    icon = Icons.Default.MenuBook,
                                    accentColor = Color(0xFF059669),
                                    badgeText = "AUDIO",
                                    onClick = { selectedSection = 6 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_learn")
                                )
                                PortalMenuGridCard(
                                    title = "Att Calendar",
                                    subtitle = "${holidays.size} Holidays • Dots",
                                    icon = Icons.Default.CalendarMonth,
                                    accentColor = Color(0xFFF97316),
                                    badgeText = "${holidays.size}",
                                    onClick = {
                                        attCalendarMode = true
                                        selectedSection = 1
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_att_calendar")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Hifaz 30-Para",
                                    subtitle = "Update Para Grid",
                                    icon = Icons.Default.AutoStories,
                                    accentColor = Color(0xFF0B4F32),
                                    badgeText = "30 PARA",
                                    onClick = { selectedSection = 7 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_hifaz")
                                )
                                PortalMenuGridCard(
                                    title = "Timetable",
                                    subtitle = "Class Schedule",
                                    icon = Icons.Default.Schedule,
                                    accentColor = Color(0xFF0284C7),
                                    onClick = { selectedSection = 8 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_timetable")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Homework & Audio",
                                    subtitle = "Assign & Grade Tilawat",
                                    icon = Icons.Default.Mic,
                                    accentColor = Color(0xFF9333EA),
                                    badgeText = "AUDIO",
                                    onClick = { selectedSection = 9 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_homework_audio")
                                )
                                PortalMenuGridCard(
                                    title = "Namaz Reports",
                                    subtitle = "5-Prayer Tracker",
                                    icon = Icons.Default.Mosque,
                                    accentColor = Color(0xFF0F766E),
                                    badgeText = "$todayFullPrayersCount FULL",
                                    onClick = { selectedSection = 10 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("teacher_tab_namaz_report")
                                )
                            }
                        }
                    }
                }
                0 -> {
                    if (teacherStudents.isEmpty()) {
                        EmptyPlaceholderCard(
                            title = "No students assigned yet",
                            subtitle = "Students enrolled in your assigned Halaqah by Administration automatically appear here.",
                            icon = Icons.Default.People
                        )
                    } else {
                        var studentForIdCard by remember { mutableStateOf<Student?>(null) }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(teacherStudents, key = { it.id }) { student ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { studentForIdCard = student },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = student.fullName.trim().take(1).uppercase(Locale.US),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = student.fullName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                val isDark = LocalIsDarkTheme.current
                                                StatusBadge(student.quranLevel, adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "Adm #${student.admissionNumber} • S/o ${student.guardianName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Halaqah: ${student.className}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        studentForIdCard?.let { st ->
                            StudentDigitalIdCardDialog(
                                student = st,
                                onDismiss = { studentForIdCard = null }
                            )
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = !attCalendarMode,
                                onClick = { attCalendarMode = false },
                                leadingIcon = { Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Mark Register") }
                            )
                            FilterChip(
                                selected = attCalendarMode,
                                onClick = { attCalendarMode = true },
                                leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Student Calendar") },
                                modifier = Modifier.testTag("teacher_att_calendar_chip")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (attCalendarMode) {
                            if (teacherStudents.isEmpty()) {
                                EmptyPlaceholderCard(
                                    title = "No students assigned yet",
                                    subtitle = "Once students are assigned to your Halaqah, you can inspect their attendance calendar here.",
                                    icon = Icons.Default.CalendarMonth
                                )
                            } else {
                                val calStudent = selectedCalendarStudent ?: teacherStudents.first()
                                val calStudentAtt = remember(allAttendance, calStudent) {
                                    allAttendance.filter { it.studentId == calStudent.id }
                                }
                                val calStudentLeaves = remember(teacherLeavesList, calStudent) {
                                    teacherLeavesList.filter { it.studentId == calStudent.id }
                                }

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(teacherStudents, key = { it.id }) { st ->
                                                FilterChip(
                                                    selected = calStudent.id == st.id,
                                                    onClick = { selectedCalendarStudent = st },
                                                    label = { Text(st.fullName) }
                                                )
                                            }
                                        }
                                    }
                                    item {
                                        AttendanceCalendarCard(
                                            studentName = calStudent.fullName,
                                            attendanceRecords = calStudentAtt,
                                            holidays = holidays,
                                            leaveRequests = calStudentLeaves,
                                            isAdmin = false
                                        )
                                    }
                                }
                            }
                        } else if (assignedClasses.isEmpty()) {
                            EmptyPlaceholderCard(
                                title = "No assigned classes",
                                subtitle = "Attendance can only be marked for Halaqahs assigned to your account.",
                                icon = Icons.Default.FactCheck
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = selectedAttDate,
                                    onValueChange = { selectedAttDate = it },
                                    label = { Text("Date (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (existingAttendance.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showClearAttConfirm = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Clear Date", fontSize = 12.sp)
                                    }
                                }
                            }

                            if (attDateHoliday != null) {
                                val isDark = LocalIsDarkTheme.current
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = adaptiveInfoBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.EventAvailable, contentDescription = null, tint = adaptiveInfoFg(isDark), modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Academy Holiday: ${attDateHoliday.title} — ${attDateHoliday.reason}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = adaptiveInfoFg(isDark)
                                        )
                                    }
                                }
                            } else if (isAttDateSunday) {
                                val isDark = LocalIsDarkTheme.current
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = adaptiveOrangeBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveOrangeFg(isDark).copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Weekend, contentDescription = null, tint = adaptiveOrangeFg(isDark), modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Sunday Weekly Off — No regular Academy classes on $selectedAttDate.",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = adaptiveOrangeFg(isDark)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(assignedClasses) { cls ->
                                    FilterChip(
                                        selected = selectedClassForAtt?.id == cls.id,
                                        onClick = { selectedClassForAtt = cls },
                                        label = { Text(cls.name) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            if (classStudentsForAtt.isEmpty()) {
                                EmptyPlaceholderCard(
                                    title = "No students in ${selectedClassForAtt?.name ?: "this class"}",
                                    subtitle = "Once Admin enrolls students into this Halaqah, you can mark attendance here.",
                                    icon = Icons.Default.People
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(classStudentsForAtt, key = { it.id }) { stud ->
                                        val currentStatus = attendanceMarks[stud.id] ?: AttendanceStatus.PRESENT
                                        val savedRec = existingAttByStudent[stud.id]
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${stud.fullName} (${stud.admissionNumber})",
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    if (savedRec != null) {
                                                        IconButton(
                                                            onClick = { viewModel.deleteAttendanceRecord(savedRec.id) },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.DeleteOutline,
                                                                contentDescription = "Remove Record",
                                                                tint = Color(0xFFDC2626),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    AttendanceStatus.values().forEach { statusOption ->
                                                        FilterChip(
                                                            selected = currentStatus == statusOption,
                                                            onClick = { attendanceMarks[stud.id] = statusOption },
                                                            label = { Text(statusOption.name, fontSize = 11.sp) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val cls = selectedClassForAtt ?: return@Button
                                        val filteredMap = classStudentsForAtt.associate { s ->
                                            s.id to (attendanceMarks[s.id] ?: AttendanceStatus.PRESENT)
                                        }
                                        viewModel.saveAttendance(
                                            cls.id,
                                            cls.name,
                                            selectedAttDate,
                                            filteredMap,
                                            attendanceRemarks.toMap()
                                        ) {}
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (existingAttendance.isNotEmpty()) "Update Attendance" else "Save Class Attendance")
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 0,
                                    onClick = { selectedLogSubTab = 0 },
                                    leadingIcon = { Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Quran (${teacherProgressList.size})", fontSize = 12.sp) },
                                    modifier = Modifier.testTag("teacher_subtab_quran_logs")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 1,
                                    onClick = { selectedLogSubTab = 1 },
                                    leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Namaz (${teacherNamazList.size})", fontSize = 12.sp) },
                                    modifier = Modifier.testTag("teacher_subtab_namaz_logs")
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 2,
                                    onClick = { selectedLogSubTab = 2 },
                                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Madni Qaida (${teacherQaidaList.size})", fontSize = 12.sp) },
                                    modifier = Modifier.testTag("teacher_subtab_qaida_logs")
                                )
                            }
                        }

                        when (selectedLogSubTab) {
                            0 -> {
                                if (teacherProgressList.isEmpty()) {
                                    EmptyPlaceholderCard(
                                        title = "No Quran lesson records",
                                        subtitle = "Tap 'Log Quran' to record Sabaq, Sabqi, and Manzil for your assigned students.",
                                        icon = Icons.Default.AutoStories
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 84.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(teacherProgressList, key = { it.id }) { rec ->
                                            QuranProgressCardItem(
                                                record = rec,
                                                onEdit = { editingProgress = rec },
                                                onDelete = { deletingProgress = rec }
                                            )
                                        }
                                    }
                                }
                            }
                            1 -> {
                                if (teacherNamazList.isEmpty()) {
                                    EmptyPlaceholderCard(
                                        title = "No Namaz & Dua logs yet",
                                        subtitle = "Tap 'Log Namaz' to record daily Salah, Wudu, and Masnoon Duas progress.",
                                        icon = Icons.Default.Mosque
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 84.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(teacherNamazList, key = { it.id }) { rec ->
                                            NamazLogCardItem(
                                                record = rec,
                                                onEdit = { editingNamaz = rec },
                                                onDelete = { deletingNamaz = rec }
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (teacherQaidaList.isEmpty()) {
                                    EmptyPlaceholderCard(
                                        title = "No Madni Qaida logs yet",
                                        subtitle = "Tap 'Log Qaida' to track Huroof, Harakat, and Tajweed Sabaq lessons.",
                                        icon = Icons.Default.MenuBook
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 84.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        items(teacherQaidaList, key = { it.id }) { rec ->
                                            MadniQaidaLogCardItem(
                                                record = rec,
                                                onEdit = { editingQaida = rec },
                                                onDelete = { deletingQaida = rec }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    if (teacherLeavesList.isEmpty()) {
                        EmptyPlaceholderCard(
                            title = "No student leave requests",
                            subtitle = "Leave applications submitted by Parents for students in your Halaqah will appear here for approval.",
                            icon = Icons.Default.EventBusy
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (pendingLeavesCount > 0) {
                                item {
                                    val isDark = LocalIsDarkTheme.current
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = adaptiveWarningBg(isDark))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Default.PendingActions, contentDescription = null, tint = adaptiveWarningFg(isDark))
                                            Text(
                                                text = "$pendingLeavesCount pending leave request(s) awaiting your review.",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = adaptiveWarningFg(isDark)
                                            )
                                        }
                                    }
                                }
                            }
                            items(teacherLeavesList, key = { it.id }) { leave ->
                                LeaveRequestCardItem(
                                    leave = leave,
                                    showReviewerActions = true,
                                    showCancelOrDeleteAction = false,
                                    onApprove = { reviewingLeave = leave to true },
                                    onReject = { reviewingLeave = leave to false }
                                )
                            }
                        }
                    }
                }
                4 -> {
                    val filteredTeacherExams = remember(teacherExams, teacherExamTypeFilter) {
                        if (teacherExamTypeFilter == null) teacherExams
                        else teacherExams.filter { it.examType == teacherExamTypeFilter }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = teacherExamTypeFilter == null,
                                    onClick = { teacherExamTypeFilter = null },
                                    label = { Text("All (${teacherExams.size})") }
                                )
                            }
                            items(ExamType.values()) { t ->
                                val cnt = teacherExams.count { it.examType == t }
                                FilterChip(
                                    selected = teacherExamTypeFilter == t,
                                    onClick = { teacherExamTypeFilter = t },
                                    label = { Text("${t.shortLabel} ($cnt)") }
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                viewModel.resetBoardResultLookup()
                                showBoardResultSearch = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .heightIn(min = 48.dp)
                                .testTag("open_board_result_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("آن لائن بورڈ رزلٹ کارڈ (رول نمبر سرچ)", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (assignedClasses.isNotEmpty()) {
                            Button(
                                onClick = {
                                    editingTeacherExam = null
                                    showCreateExamDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("teacher_add_exam_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create New Quiz / Mid / Final Exam")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (filteredTeacherExams.isEmpty()) {
                            EmptyPlaceholderCard(
                                title = "No scheduled exams for your classes",
                                subtitle = if (assignedClasses.isEmpty()) {
                                    "No Halaqah is assigned to you yet. Once Administration assigns your class, you can create Quizzes, Mid Exams, or Final Exams here."
                                } else {
                                    "Tap 'Create New Quiz / Mid / Final Exam' above to schedule an exam for your assigned class and upload student marks."
                                },
                                icon = Icons.Default.Assessment
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item {
                                    val isDark = LocalIsDarkTheme.current
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = adaptiveInfoBg(isDark))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Default.EditNote, contentDescription = null, tint = adaptiveInfoFg(isDark))
                                            Text(
                                                text = "Schedule Quizzes, Mid Exams, or Final Exams for your assigned classes and upload student marks. (Exam/mark deletion remains Admin-only.)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = adaptiveInfoFg(isDark)
                                            )
                                        }
                                    }
                                }

                                items(filteredTeacherExams, key = { it.id }) { exam ->
                                    val classStudents = teacherStudents.filter { it.classId == exam.classId }
                                    val examMarks = teacherMarksByExam[exam.id].orEmpty()
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                ExamTypeBadge(exam.examType)
                                                Text(
                                                    text = exam.examDate,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = exam.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "${exam.className} • ${exam.subjectName} • Term ${exam.academicTerm}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Max Marks: ${exam.totalMarks.toInt()} (Passing: ${exam.passingMarks.toInt()}) • Marks Entered: ${examMarks.size}/${classStudents.size}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { examForMarksUpload = exam },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("teacher_upload_marks_btn_${exam.id}"),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        if (examMarks.isEmpty()) "Upload Marks" else "Update Marks (${examMarks.size}/${classStudents.size})",
                                                        maxLines = 1
                                                    )
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        editingTeacherExam = exam
                                                        showCreateExamDialog = true
                                                    },
                                                    modifier = Modifier.testTag("teacher_edit_exam_btn_${exam.id}"),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Exam", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Edit")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    OnlineClassesManagementView(
                        viewModel = viewModel,
                        assignedClassesOverride = assignedClasses,
                        isTeacherMode = true
                    )
                }

                6 -> {
                    IslamicLibraryPortalScreen(
                        portalSubtitle = "Learn & Teach Quran, Madni Qaida, Namaz & Masnoon Duas",
                        showHeroHeader = false
                    )
                }

                7 -> {
                    HifazManagementScreen(
                        viewModel = viewModel,
                        studentScopeOverride = teacherStudents,
                        canEdit = true
                    )
                }

                8 -> {
                    TimetableManagementScreen(
                        viewModel = viewModel,
                        canEdit = false,
                        allowedClassIds = assignedClsIds
                    )
                }

                9 -> {
                    HomeworkAndRecitationScreen(
                        viewModel = viewModel,
                        isTeacherOrAdmin = true,
                        assignedClassesOverride = assignedClasses,
                        studentScopeOverride = teacherStudents
                    )
                }

                10 -> {
                    TeacherStudentNamazReportView(
                        students = teacherStudents,
                        checkIns = teacherPrayerCheckIns,
                        todayDate = todayDateStr
                    )
                }
            }
            }
        }
    }

    if (showLessonDialog && teacherStudents.isNotEmpty()) {
        RecordQuranLessonDialog(
            students = teacherStudents,
            onDismiss = { showLessonDialog = false },
            onSubmitDetailed = { studentId, date, surah, sNum, juz, start, end, rating, sabqi, manzil, mistakes, remarks, target, isCompleted ->
                viewModel.recordQuranProgress(
                    studentId = studentId,
                    date = date,
                    surahName = surah,
                    surahNumber = sNum,
                    juzNumber = juz,
                    sabaqStart = start,
                    sabaqEnd = end,
                    rating = rating,
                    sabqiSummary = sabqi,
                    manzilSummary = manzil,
                    mistakesCount = mistakes,
                    teacherRemarks = remarks,
                    nextTarget = target,
                    isLessonCompleted = isCompleted
                ) {
                    showLessonDialog = false
                }
            }
        )
    }

    editingProgress?.let { rec ->
        EditQuranLessonDialog(
            record = rec,
            onDismiss = { editingProgress = null },
            onSave = { updated ->
                viewModel.updateQuranProgress(updated) {
                    editingProgress = null
                }
            }
        )
    }

    deletingProgress?.let { rec ->
        AlertDialog(
            onDismissRequest = { deletingProgress = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Quran Lesson Log?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove ${rec.studentName}'s ${rec.surahName} recitation record from ${rec.date}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteQuranProgress(rec.id)
                        deletingProgress = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProgress = null }) { Text("Cancel") }
            }
        )
    }

    if (showNamazDialog && teacherStudents.isNotEmpty()) {
        RecordNamazLogDialog(
            students = teacherStudents,
            onDismiss = { showNamazDialog = false },
            onSubmit = { studentId, date, prayerName, duaTopic, rating, wuduNotes, remarks, target ->
                viewModel.recordNamazLog(
                    studentId, date, prayerName, duaTopic, rating, wuduNotes, remarks, target
                ) {
                    showNamazDialog = false
                }
            }
        )
    }

    editingNamaz?.let { rec ->
        EditNamazLogDialog(
            record = rec,
            onDismiss = { editingNamaz = null },
            onSave = { updated ->
                viewModel.updateNamazLog(updated) {
                    editingNamaz = null
                }
            }
        )
    }

    deletingNamaz?.let { rec ->
        AlertDialog(
            onDismissRequest = { deletingNamaz = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Namaz Log?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${rec.studentName}'s ${rec.prayerName} log from ${rec.date}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteNamazLog(rec.id)
                        deletingNamaz = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deletingNamaz = null }) { Text("Cancel") }
            }
        )
    }

    if (showQaidaDialog && teacherStudents.isNotEmpty()) {
        RecordMadniQaidaLogDialog(
            students = teacherStudents,
            onDismiss = { showQaidaDialog = false },
            onSubmit = { studentId, date, lessonNum, title, page, lines, rating, rev, mistakes, remarks, target ->
                viewModel.recordMadniQaidaLog(
                    studentId, date, lessonNum, title, page, lines, rating, rev, mistakes, remarks, target
                ) {
                    showQaidaDialog = false
                }
            }
        )
    }

    editingQaida?.let { rec ->
        EditMadniQaidaLogDialog(
            record = rec,
            onDismiss = { editingQaida = null },
            onSave = { updated ->
                viewModel.updateMadniQaidaLog(updated) {
                    editingQaida = null
                }
            }
        )
    }

    deletingQaida?.let { rec ->
        AlertDialog(
            onDismissRequest = { deletingQaida = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Madni Qaida Log?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${rec.studentName}'s ${rec.lessonTitle} record from ${rec.date}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteMadniQaidaLog(rec.id)
                        deletingQaida = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { deletingQaida = null }) { Text("Cancel") }
            }
        )
    }

    reviewingLeave?.let { (leave, initialApprove) ->
        ReviewLeaveDialog(
            leave = leave,
            initialApprove = initialApprove,
            onDismiss = { reviewingLeave = null },
            onConfirm = { approved, remarks ->
                viewModel.reviewLeaveRequest(leave.id, approved, remarks) {
                    reviewingLeave = null
                }
            }
        )
    }

    examForMarksUpload?.let { exam ->
        val classStudents = teacherStudents.filter { it.classId == exam.classId }
        val existingMarks = teacherMarksByExam[exam.id].orEmpty()
        UploadBatchExamMarksDialog(
            exam = exam,
            studentsInClass = classStudents,
            existingMarks = existingMarks,
            onDismiss = { examForMarksUpload = null },
            onSaveBatch = { marksPayload, remarksMap ->
                viewModel.saveBatchExamMarks(
                    examId = exam.id,
                    studentMarks = marksPayload,
                    remarksMap = remarksMap
                ) {
                    examForMarksUpload = null
                }
            }
        )
    }

    if (showCreateExamDialog && assignedClasses.isNotEmpty()) {
        CreateOrEditExamDialog(
            classes = if (editingTeacherExam != null) {
                assignedClasses.filter { it.id == editingTeacherExam!!.classId }.ifEmpty { assignedClasses }
            } else {
                assignedClasses
            },
            existingExam = editingTeacherExam,
            onDismiss = {
                showCreateExamDialog = false
                editingTeacherExam = null
            },
            onSave = { title, type, subject, classId, term, date, totalMarks, passingMarks, instructions ->
                viewModel.createOrUpdateExam(
                    existingId = editingTeacherExam?.id,
                    title = title,
                    examType = type,
                    subjectName = subject,
                    classId = classId,
                    academicTerm = term,
                    examDate = date,
                    totalMarks = totalMarks,
                    passingMarks = passingMarks,
                    instructions = instructions
                ) {
                    showCreateExamDialog = false
                    editingTeacherExam = null
                }
            }
        )
    }
}
