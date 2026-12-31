package com.example.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.admin.HifazManagementScreen
import com.example.ui.admin.MadniQaidaLogCardItem
import com.example.ui.admin.NamazLogCardItem
import com.example.ui.admin.QuranProgressCardItem
import com.example.ui.admin.StudentExamMarkRowCard
import com.example.ui.admin.StudentOverallPerformanceSummaryCard
import com.example.ui.admin.TimetableManagementScreen
import com.example.ui.components.AiIslamicQuizScreen
import com.example.ui.components.AttendanceCalendarCard
import com.example.ui.components.ChallanStatusBadge
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.HomeworkAndRecitationScreen
import com.example.ui.components.IslamicFlashesScreen
import com.example.ui.components.IslamicLibraryPortalScreen
import com.example.ui.components.IslamicMasailScreen
import com.example.ui.components.ParentDailyPrayerCheckInSection
import com.example.ui.components.ParentOnlineClassesView
import com.example.ui.components.PortalMenuGridCard
import com.example.ui.components.PortalSubScreenBackBar
import com.example.ui.components.StudentDigitalIdCardDialog
import com.example.ui.parent.IslamicGamesScreen
import com.example.ui.parent.VisualizedPortalDashboardStrip
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AppSettingsManager
import com.example.ui.theme.AmberPromoEnd
import com.example.ui.theme.AmberPromoMid
import com.example.ui.theme.AmberPromoStart
import com.example.util.ExamReportPdfGenerator
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StudentPortalMainScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val currentUser by viewModel.currentUser.collectAsState()
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val announcements by viewModel.announcements.collectAsState(initial = emptyList())
    val allOnlineClasses by viewModel.onlineClasses.collectAsState(initial = emptyList())
    val holidays by viewModel.holidays.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()
    val allPrayerCheckIns by viewModel.studentPrayerCheckIns.collectAsState(initial = emptyList())

    val linkedStudent = remember(allStudents, currentUser) {
        val linked = currentUser.linkedStudentIds.toSet()
        allStudents.firstOrNull { it.id in linked }
    }

    var selectedSection by remember { mutableStateOf<Int?>(null) }
    var selectedLogSubTab by remember { mutableIntStateOf(0) }
    var showDigitalIdDialog by remember { mutableStateOf(false) }

    val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    val appSettingsManager = remember(context) { AppSettingsManager.getInstance(context) }
    val quizStreak by appSettingsManager.dailyQuizStreak.collectAsStateWithLifecycle()
    val quizTotalXp by appSettingsManager.dailyQuizTotalXp.collectAsStateWithLifecycle()
    val quizLastDoneDate by appSettingsManager.dailyQuizLastCompletedDate.collectAsStateWithLifecycle()
    val isDailyQuizDoneToday = quizLastDoneDate == todayDateStr

    BackHandler(enabled = selectedSection != null) {
        selectedSection = null
    }

    val myProgress by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getProgressByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myNamazLogs by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getNamazLogsByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myQaidaLogs by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getQaidaLogsByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myAttendance by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getAttendanceByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myChallans by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getChallansByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myExamMarks by remember(linkedStudent) {
        if (linkedStudent != null) viewModel.repository.getMarksByStudent(linkedStudent.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val myOnlineClasses = remember(allOnlineClasses, linkedStudent) {
        val cid = linkedStudent?.classId
        if (cid.isNullOrBlank()) emptyList() else allOnlineClasses.filter { it.classId == cid }
    }
    val hasLiveClass = remember(myOnlineClasses) {
        myOnlineClasses.any { it.status == OnlineClassStatus.LIVE_NOW }
    }
    val uploadedMarks = remember(myExamMarks) {
        myExamMarks.filter { it.gradedByTeacherId != "ai_quiz_bot" }
    }
    val aiPracticeMarks = remember(myExamMarks) {
        myExamMarks.filter { it.gradedByTeacherId == "ai_quiz_bot" }
    }
    val todayPrayersForStudent = remember(allPrayerCheckIns, linkedStudent, todayDateStr) {
        val sid = linkedStudent?.id ?: return@remember emptyList()
        allPrayerCheckIns.filter { it.studentId == sid && it.date == todayDateStr }
    }
    val completedParasCount = remember(linkedStudent) {
        linkedStudent?.completedParasCsv
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.distinct()
            ?.size ?: 0
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (linkedStudent == null) {
            Box(modifier = Modifier.padding(16.dp)) {
                StudentHeroBanner(
                    studentName = currentUser.name,
                    subtitle = "طالب علم پورٹل • Waiting for Admin to link Roll No.",
                    rollNo = null,
                    className = null,
                    onOpenQrId = null
                )
            }
            EmptyPlaceholderCard(
                title = "No Student Profile Linked Yet",
                subtitle = "Ask your Academy Admin to link your admission profile in Logins Vault so your Sabaq, Attendance, Namaz & Results sync here.",
                icon = Icons.Default.School
            )
            return@Column
        }

        if (selectedSection != null) {
            val sectionTitle = when (selectedSection) {
                0 -> "5-Time Namaz Check-In"
                1 -> "Daily Quran Sabaq & Logs"
                2 -> "Attendance & Holidays"
                3 -> "Online Live Classes"
                4 -> "Class Timetable"
                5 -> "Homework & Tilawat Audio"
                6 -> "Exam Results & PDF Card"
                7 -> "30-Para Hifaz Tracker"
                8 -> "Offline Quran & Duas"
                9 -> "Islamic Flashes"
                10 -> "Islamic Masail ka Hal"
                11 -> "AI Islamic Quiz Studio"
                12 -> "Islamic Kids Games"
                13 -> "Fee Status & Challans"
                14 -> "Daily Quranic & Tajweed Quiz"
                else -> "Academy Notices"
            }
            PortalSubScreenBackBar(
                title = sectionTitle,
                subtitle = "${linkedStudent.fullName} • ${linkedStudent.className}",
                onBack = { selectedSection = null }
            )
        }

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = {
                fadeIn(animationSpec = tween(140)).togetherWith(fadeOut(animationSpec = tween(110)))
            },
            label = "student_portal_anim"
        ) { activeTab ->
            when (activeTab) {
                null -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            StudentHeroBanner(
                                studentName = linkedStudent.fullName,
                                subtitle = "${linkedStudent.quranLevel} • Ustadh: ${linkedStudent.teacherName.ifBlank { "Academy Faculty" }}",
                                rollNo = linkedStudent.admissionNumber,
                                className = linkedStudent.className,
                                onOpenQrId = { showDigitalIdDialog = true }
                            )
                        }

                        // Strict once-per-day Namaz highlight bar
                        item {
                            val prayed = todayPrayersForStudent.size
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (prayed >= 5) adaptiveSuccessBg(isDark) else adaptiveWarningBg(isDark),
                                border = BorderStroke(
                                    1.dp,
                                    (if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)).copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedSection = 0 }
                                    .testTag("student_namaz_quick_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(
                                                (if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)).copy(alpha = 0.16f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Mosque,
                                            contentDescription = null,
                                            tint = if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "آج کی 5 وقت کی نماز حاضری",
                                            fontFamily = JameelNooriNastaleeqFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            lineHeight = 25.sp,
                                            color = if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)
                                        )
                                        Text(
                                            text = "$prayed/5 marked today • Each prayer can be selected once per day",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = (if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)).copy(alpha = 0.85f)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (prayed >= 5) adaptiveSuccessFg(isDark) else adaptiveWarningFg(isDark)
                                    ) {
                                        Text(
                                            text = "$prayed/5",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Golden Amber Daily Quranic & Tajweed Quiz Promo Card (Matches Home Banner)
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                shadowElevation = 5.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { selectedSection = 14 }
                                    .testTag("student_daily_quiz_banner")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(AmberPromoStart, AmberPromoMid, AmberPromoEnd)
                                            )
                                        )
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(DeepTealHeroStart.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Quiz,
                                                contentDescription = null,
                                                tint = DeepTealHeroStart,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "روزانہ قرآنی اور تجوید کوئز",
                                                fontFamily = JameelNooriNastaleeqFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 19.sp,
                                                lineHeight = 26.sp,
                                                color = DeepTealHeroStart
                                            )
                                            Text(
                                                text = if (isDailyQuizDoneToday) {
                                                    "Done Today • ${quizStreak}d Streak • $quizTotalXp XP"
                                                } else {
                                                    "Challenge Ready • ${quizStreak}d Streak • $quizTotalXp XP"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = DeepTealHeroStart.copy(alpha = 0.85f)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = DeepTealHeroStart
                                        ) {
                                            Text(
                                                text = if (isDailyQuizDoneToday) "Practice" else "Start",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = GoldChampagne,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Visualized clickable dashboard charts (same rich cards as Parent Portal)
                        item {
                            VisualizedPortalDashboardStrip(
                                attendanceRecords = myAttendance,
                                challans = myChallans,
                                progressRecords = myProgress,
                                examMarks = uploadedMarks,
                                todayPrayerCheckIns = todayPrayersForStudent,
                                completedParasCount = completedParasCount,
                                onOpenAttendance = { selectedSection = 2 },
                                onOpenFees = { selectedSection = 13 },
                                onOpenQuranProgress = { selectedSection = 1 },
                                onOpenHifaz = { selectedSection = 7 },
                                onOpenExams = { selectedSection = 6 },
                                onOpenNamaz = { selectedSection = 0 }
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "5-Time Namaz",
                                    subtitle = "${todayPrayersForStudent.size}/5 Prayed Today",
                                    icon = Icons.Default.Mosque,
                                    accentColor = Color(0xFF0F766E),
                                    badgeText = "${todayPrayersForStudent.size}/5",
                                    showLiveDot = todayPrayersForStudent.size < 5,
                                    onClick = { selectedSection = 0 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_namaz")
                                )
                                PortalMenuGridCard(
                                    title = "Daily Sabaq",
                                    subtitle = "Quran, Namaz, Qaida",
                                    icon = Icons.Default.AutoStories,
                                    accentColor = Color(0xFF0EA5E9),
                                    badgeText = "${myProgress.size + myNamazLogs.size + myQaidaLogs.size}",
                                    onClick = { selectedSection = 1 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_sabaq")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Live Classes",
                                    subtitle = if (hasLiveClass) "Session Live Now" else "Online Classrooms",
                                    icon = Icons.Default.VideoCall,
                                    accentColor = Color(0xFF7C3AED),
                                    badgeText = if (hasLiveClass) "LIVE" else "${myOnlineClasses.size}",
                                    showLiveDot = hasLiveClass,
                                    onClick = { selectedSection = 3 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_online")
                                )
                                PortalMenuGridCard(
                                    title = "Homework",
                                    subtitle = "Tasks & Tilawat Audio",
                                    icon = Icons.Default.Mic,
                                    accentColor = Color(0xFF9333EA),
                                    badgeText = "SUBMIT",
                                    onClick = { selectedSection = 5 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_homework")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Attendance",
                                    subtitle = "Calendar & Holidays",
                                    icon = Icons.Default.CalendarMonth,
                                    accentColor = Color(0xFF2563EB),
                                    badgeText = if (holidays.isNotEmpty()) "${holidays.size} Hol" else null,
                                    onClick = { selectedSection = 2 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_attendance")
                                )
                                PortalMenuGridCard(
                                    title = "Timetable",
                                    subtitle = "Weekly Schedule",
                                    icon = Icons.Default.Schedule,
                                    accentColor = Color(0xFF0284C7),
                                    onClick = { selectedSection = 4 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_timetable")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Exam Results",
                                    subtitle = "Marks & PDF Card",
                                    icon = Icons.Default.Assessment,
                                    accentColor = Color(0xFFF59E0B),
                                    badgeText = "${uploadedMarks.size}",
                                    onClick = { selectedSection = 6 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_exams")
                                )
                                PortalMenuGridCard(
                                    title = "30-Para Hifaz",
                                    subtitle = "$completedParasCount/30 Paras Done",
                                    icon = Icons.Default.MenuBook,
                                    accentColor = Color(0xFF0B4F32),
                                    badgeText = "HIFAZ",
                                    onClick = { selectedSection = 7 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_hifaz")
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
                                    subtitle = "Offline Reader & Qari",
                                    icon = Icons.Default.AutoAwesome,
                                    accentColor = Color(0xFF059669),
                                    badgeText = "AUDIO",
                                    onClick = { selectedSection = 8 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_quran")
                                )
                                PortalMenuGridCard(
                                    title = "Islamic Flashes",
                                    subtitle = "Share Branded Cards",
                                    icon = Icons.Default.Collections,
                                    accentColor = Color(0xFFD97706),
                                    badgeText = "20",
                                    onClick = { selectedSection = 9 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_flashes")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Masail ka Hal",
                                    subtitle = "Wudu, Namaz, Roza",
                                    icon = Icons.Default.Gavel,
                                    accentColor = Color(0xFF1E3A8A),
                                    badgeText = "FIQH",
                                    onClick = { selectedSection = 10 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_masail")
                                )
                                PortalMenuGridCard(
                                    title = "AI Quiz",
                                    subtitle = "Practice & Score",
                                    icon = Icons.Default.Quiz,
                                    accentColor = Color(0xFF6D28D9),
                                    badgeText = "QUIZ",
                                    showLiveDot = true,
                                    onClick = { selectedSection = 11 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_quiz")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Daily Quiz",
                                    subtitle = "Tajweed & Hifaz Drill",
                                    icon = Icons.Default.EmojiEvents,
                                    accentColor = Color(0xFFF59E0B),
                                    badgeText = if (isDailyQuizDoneToday) "DONE" else "NEW",
                                    showLiveDot = !isDailyQuizDoneToday,
                                    onClick = { selectedSection = 14 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_daily_quiz")
                                )
                                PortalMenuGridCard(
                                    title = "Islamic Games",
                                    subtitle = "Huroof, Wudu & Ayah",
                                    icon = Icons.Default.Extension,
                                    accentColor = Color(0xFF0D9488),
                                    badgeText = "4 GAMES",
                                    onClick = { selectedSection = 12 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_games")
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PortalMenuGridCard(
                                    title = "Fee & Notices",
                                    subtitle = "${myChallans.count { it.remainingBalance > 0 }} Due • ${announcements.size} Alerts",
                                    icon = Icons.Default.ReceiptLong,
                                    accentColor = Color(0xFFEC4899),
                                    onClick = { selectedSection = 13 },
                                    modifier = Modifier.weight(1f).testTag("student_tab_fees")
                                )
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                0 -> {
                    ParentDailyPrayerCheckInSection(
                        student = linkedStudent,
                        todayDate = todayDateStr,
                        checkIns = allPrayerCheckIns,
                        onConfirmMarkPrayer = { slot ->
                            viewModel.markStudentPrayerOnce(linkedStudent.id, slot, todayDateStr)
                        }
                    )
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 0,
                                    onClick = { selectedLogSubTab = 0 },
                                    label = { Text("Quran (${myProgress.size})") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 1,
                                    onClick = { selectedLogSubTab = 1 },
                                    label = { Text("Namaz (${myNamazLogs.size})") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = selectedLogSubTab == 2,
                                    onClick = { selectedLogSubTab = 2 },
                                    label = { Text("Qaida (${myQaidaLogs.size})") }
                                )
                            }
                        }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            when (selectedLogSubTab) {
                                0 -> if (myProgress.isEmpty()) {
                                    item {
                                        EmptyPlaceholderCard(
                                            title = "No Quran logs yet",
                                            subtitle = "Your daily Sabaq, Sabqi, and Manzil remarks will appear here.",
                                            icon = Icons.Default.AutoStories
                                        )
                                    }
                                } else {
                                    items(myProgress, key = { it.id }) { p ->
                                        QuranProgressCardItem(record = p, onDelete = null)
                                    }
                                }
                                1 -> if (myNamazLogs.isEmpty()) {
                                    item {
                                        EmptyPlaceholderCard(
                                            title = "No Namaz logs yet",
                                            subtitle = "Teacher Namaz feedback will appear here.",
                                            icon = Icons.Default.Mosque
                                        )
                                    }
                                } else {
                                    items(myNamazLogs, key = { it.id }) { n ->
                                        NamazLogCardItem(record = n, onDelete = null)
                                    }
                                }
                                else -> if (myQaidaLogs.isEmpty()) {
                                    item {
                                        EmptyPlaceholderCard(
                                            title = "No Qaida logs yet",
                                            subtitle = "Teacher Madni Qaida remarks will appear here.",
                                            icon = Icons.Default.MenuBook
                                        )
                                    }
                                } else {
                                    items(myQaidaLogs, key = { it.id }) { q ->
                                        MadniQaidaLogCardItem(record = q, onDelete = null)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            AttendanceCalendarCard(
                                studentName = linkedStudent.fullName,
                                attendanceRecords = myAttendance,
                                holidays = holidays
                            )
                        }
                        if (holidays.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Academy Holidays (${holidays.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            items(holidays, key = { it.id }) { hol ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(hol.title, fontWeight = FontWeight.Bold)
                                        Text("${hol.date} • ${hol.holidayType.name.replace("_", " ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        if (hol.reason.isNotBlank()) {
                                            Text(hol.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> ParentOnlineClassesView(
                    sessions = myOnlineClasses,
                    childName = linkedStudent.fullName,
                    className = linkedStudent.className,
                    viewModel = viewModel,
                    linkedStudentIds = listOf(linkedStudent.id)
                )

                4 -> TimetableManagementScreen(
                    viewModel = viewModel,
                    canEdit = false,
                    allowedClassIds = linkedStudent.classId.takeIf { it.isNotBlank() }?.let { setOf(it) } ?: emptySet()
                )

                5 -> HomeworkAndRecitationScreen(
                    viewModel = viewModel,
                    isTeacherOrAdmin = false,
                    selectedChild = linkedStudent
                )

                6 -> {
                    if (uploadedMarks.isEmpty() && aiPracticeMarks.isEmpty()) {
                        EmptyPlaceholderCard(
                            title = "No exam marks uploaded yet",
                            subtitle = "Once your Ustadh uploads test or exam marks, your result card will appear here.",
                            icon = Icons.Default.Assessment
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (uploadedMarks.isNotEmpty()) {
                                item {
                                    StudentOverallPerformanceSummaryCard(
                                        student = linkedStudent,
                                        marks = uploadedMarks,
                                        onPrintResultCard = {
                                            ExamReportPdfGenerator.printStudentResultCard(
                                                context = context,
                                                student = linkedStudent,
                                                marks = uploadedMarks,
                                                filterTitle = "All Exams",
                                                settings = settings
                                            )
                                        },
                                        onShareResultCard = {
                                            ExamReportPdfGenerator.shareStudentResultCardPdf(
                                                context = context,
                                                student = linkedStudent,
                                                marks = uploadedMarks,
                                                filterTitle = "All Exams",
                                                settings = settings
                                            )
                                        },
                                        printButtonTag = "student_print_result_btn",
                                        shareButtonTag = "student_share_result_btn"
                                    )
                                }
                                items(uploadedMarks, key = { it.id }) { mark ->
                                    StudentExamMarkRowCard(mark = mark, onDelete = null)
                                }
                            }
                            if (aiPracticeMarks.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "AI Quiz & Games Scores (${aiPracticeMarks.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(aiPracticeMarks, key = { it.id }) { mark ->
                                    StudentExamMarkRowCard(mark = mark, onDelete = null)
                                }
                            }
                        }
                    }
                }

                7 -> HifazManagementScreen(
                    viewModel = viewModel,
                    studentScopeOverride = listOf(linkedStudent),
                    canEdit = false
                )

                8 -> IslamicLibraryPortalScreen(
                    portalSubtitle = "Offline Quran Majeed, Madni Qaida & Masnoon Duas",
                    showHeroHeader = false
                )

                9 -> IslamicFlashesScreen(onBackClick = null)

                10 -> IslamicMasailScreen(onBackClick = null)

                11 -> AiIslamicQuizScreen(
                    viewModel = viewModel,
                    isAdminOrTeacher = false,
                    preselectedStudentId = linkedStudent.id,
                    allowedStudentsOverride = listOf(linkedStudent),
                    onOpenExamPortal = { selectedSection = 6 }
                )

                12 -> IslamicGamesScreen(
                    selectedChild = linkedStudent,
                    viewModel = viewModel,
                    onOpenExamPortal = { selectedSection = 6 }
                )

                13 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = "Fee Challan Status (Read-Only)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (myChallans.isEmpty()) {
                            item {
                                Text(
                                    "No challans issued yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(myChallans, key = { it.id }) { ch ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("${ch.billingMonth} ${ch.billingYear}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Rs. ${formatter.format(ch.totalPayable)} • Due: ${ch.dueDate}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ChallanStatusBadge(ch.status)
                                    }
                                }
                            }
                        }

                        if (announcements.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Academy Notices (${announcements.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            items(announcements, key = { it.id }) { ann ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(ann.title, fontWeight = FontWeight.Bold)
                                        Text(ann.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                14 -> DailyQuranicQuizScreen(
                    viewModel = viewModel,
                    student = linkedStudent
                )
            }
        }
    }

    if (showDigitalIdDialog) {
        linkedStudent?.let { st ->
            StudentDigitalIdCardDialog(
                student = st,
                onDismiss = { showDigitalIdDialog = false }
            )
        }
    }
}

@Composable
private fun StudentHeroBanner(
    studentName: String,
    subtitle: String,
    rollNo: String?,
    className: String?,
    onOpenQrId: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF0F766E))
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.5.dp, GoldChampagne),
                modifier = Modifier.size(54.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hafiz_academy_logo),
                    contentDescription = "Hafiz Quran Academy Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "السلام علیکم، $studentName",
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                if (!rollNo.isNullOrBlank() || !className.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GoldChampagne.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = listOfNotNull(
                                rollNo?.let { "Roll #$it" },
                                className?.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GoldChampagne,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (onOpenQrId != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenQrId)
                        .testTag("student_digital_id_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = "QR ID", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("ID", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}
