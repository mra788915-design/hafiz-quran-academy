package com.example.ui.parent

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.AnimatedEmeraldProgressBar
import com.example.ui.components.AttendanceCalendarCard
import com.example.ui.components.BoardResultSearchScreen
import com.example.ui.components.CertificatePreviewAndPrintDialog
import com.example.ui.components.ChallanStatusBadge
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.HomeworkAndRecitationScreen
import com.example.ui.components.IslamicLibraryPortalScreen
import com.example.ui.components.LeaveRequestCardItem
import com.example.ui.components.OnlinePaymentQrDialog
import com.example.ui.components.ParentDailyPrayerCheckInSection
import com.example.ui.components.ParentOnlineClassesView
import com.example.ui.components.PortalMenuGridCard
import com.example.ui.components.PortalSubScreenBackBar
import com.example.ui.components.PortalWelcomeBanner
import com.example.ui.components.StudentDigitalIdCardDialog
import com.example.ui.components.SubmitLeaveRequestDialog
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.ChallanPdfGenerator
import com.example.util.ExamReportPdfGenerator
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ParentPortalMainScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val announcements by viewModel.announcements.collectAsState(initial = emptyList())
    val allOnlineClasses by viewModel.onlineClasses.collectAsState(initial = emptyList())
    val holidays by viewModel.holidays.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()
    val claimedRollNumbers by viewModel.claimedParentRollNumbers.collectAsState()

    // STRICT PARENT PRIVACY ISOLATION: Only show students explicitly linked by Admin
    val myChildren = remember(allStudents, currentUser) {
        val linked = currentUser.linkedStudentIds.toSet()
        allStudents.filter { it.id in linked }
    }

    var selectedChild by remember(myChildren) {
        mutableStateOf(myChildren.firstOrNull())
    }

    var selectedSection by remember { mutableStateOf<Int?>(null) } // null = 2-Column Home Grid
    var showBoardResultSearch by remember { mutableStateOf(false) }
    var showChildSwitcherDialog by remember { mutableStateOf(false) }
    var selectedLogSubTab by remember { mutableStateOf(0) } // 0: Quran, 1: Namaz, 2: Madni Qaida
    var showSubmitLeaveDialog by remember { mutableStateOf(false) }
    var challanForOnlineQrPay by remember { mutableStateOf<FeeChallan?>(null) }
    var showChildCertificatePreview by remember { mutableStateOf(false) }
    var showChildDigitalIdCard by remember { mutableStateOf(false) }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    BackHandler(enabled = selectedSection != null && !showBoardResultSearch) {
        selectedSection = null
    }

    if (showBoardResultSearch) {
        BackHandler { showBoardResultSearch = false }
        BoardResultSearchScreen(
            viewModel = viewModel,
            onBackClick = { showBoardResultSearch = false },
            suggestedStudents = emptyList(),
            initialRollNumber = "",
            modifier = modifier
        )
        return
    }

    val childProgress by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getProgressByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val childNamazLogs by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getNamazLogsByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val childQaidaLogs by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getQaidaLogsByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val childAttendance by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getAttendanceByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val childLeaves by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getLeavesByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val childChallans by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getChallansByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    val allPayments by viewModel.payments.collectAsState(initial = emptyList())
    val childPayments = remember(allPayments, selectedChild) {
        val cid = selectedChild?.id
        if (cid.isNullOrBlank()) emptyList() else allPayments.filter { it.studentId == cid }
    }

    val childExamMarks by remember(selectedChild) {
        if (selectedChild != null) viewModel.repository.getMarksByStudent(selectedChild!!.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())
    val childOnlineClasses = remember(allOnlineClasses, selectedChild) {
        val cid = selectedChild?.classId
        if (cid.isNullOrBlank()) emptyList()
        else allOnlineClasses.filter { it.classId == cid }
    }
    val hasLiveOnlineClass = remember(childOnlineClasses) {
        childOnlineClasses.any { it.status == OnlineClassStatus.LIVE_NOW }
    }
    val unpaidChallansCount = remember(childChallans) {
        childChallans.count { it.remainingBalance > 0 }
    }
    val uploadedChildMarks = remember(childExamMarks) {
        childExamMarks.filter { it.gradedByTeacherId != "ai_quiz_bot" }
    }
    val aiPracticeMarks = remember(childExamMarks) {
        childExamMarks.filter { it.gradedByTeacherId == "ai_quiz_bot" }
    }
    val activeChildNormalizedRoll = selectedChild?.admissionNumber?.trim()?.uppercase(Locale.US).orEmpty()
    val isChildResultClaimed = activeChildNormalizedRoll.isNotBlank() && activeChildNormalizedRoll in claimedRollNumbers
    var parentExamFilter by remember { mutableStateOf<ExamType?>(null) }
    val allPrayerCheckIns by viewModel.studentPrayerCheckIns.collectAsState(initial = emptyList())
    val todayDateStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val childTodayPrayedCount = remember(allPrayerCheckIns, selectedChild, todayDateStr) {
        val cid = selectedChild?.id ?: return@remember 0
        allPrayerCheckIns.count { it.studentId == cid && it.date == todayDateStr }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (myChildren.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                PortalWelcomeBanner(
                    greetingName = currentUser.name,
                    contextPillLabel = "Family Portal • والدین و سرپرست",
                    subtitle = "No linked student record yet",
                    gradientColors = if (com.example.ui.theme.LocalIsDarkTheme.current) listOf(Color(0xFF073234), Color(0xFF0F5655), Color(0xFF136F6B))
                    else listOf(Color(0xFF055A44), Color(0xFF0E7A5F), Color(0xFF149172))
                )
            }
            EmptyPlaceholderCard(
                title = "No linked student records",
                subtitle = "Please contact Academy Administration to link your child's admission profile to your Parent login.",
                icon = Icons.Default.FamilyRestroom
            )
            return@Column
        }

        if (selectedSection != null) {
            val sectionTitle = when (selectedSection) {
                0 -> "Daily Sabaq & Tarbiyah"
                1 -> "Attendance Calendar & Leaves"
                2 -> "Fee Challans & Online Pay"
                3 -> "Academy Notices & Alerts"
                4 -> "Exam Results & PDF Card"
                5 -> "Online Live Classes"
                6 -> "Quran, Qaida & Duas"
                7 -> "AI Islamic Quiz Studio"
                8 -> "Islamic Kids Games"
                9 -> "Homework & Tilawat Audio"
                10 -> "30-Para Hifaz Tracker"
                11 -> "Class Timetable"
                else -> "5-Time Namaz Check-In"
            }
            PortalSubScreenBackBar(
                title = sectionTitle,
                subtitle = selectedChild?.let { "${it.fullName} • ${it.className}" },
                onBack = { selectedSection = null }
            )
        }

        if (showChildCertificatePreview && selectedChild != null) {
            CertificatePreviewAndPrintDialog(
                student = selectedChild!!,
                settings = settings,
                onEditDetails = null,
                onDismiss = { showChildCertificatePreview = false }
            )
        }

        AnimatedContent(
            targetState = selectedSection,
            transitionSpec = {
                fadeIn(animationSpec = tween(140)).togetherWith(fadeOut(animationSpec = tween(110)))
            },
            label = "parent_tab_anim"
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
                            contextPillLabel = selectedChild?.let { "${it.fullName} • ${it.className}" } ?: "Family Portal",
                            subtitle = selectedChild?.let { "Adm #${it.admissionNumber} • ${it.quranLevel}" } ?: "والدین و سرپرست",
                            gradientColors = if (com.example.ui.theme.LocalIsDarkTheme.current) listOf(Color(0xFF073234), Color(0xFF0F5655), Color(0xFF136F6B))
                            else listOf(Color(0xFF055A44), Color(0xFF0E7A5F), Color(0xFF149172)),
                            onContextPillClick = if (myChildren.size > 1) {
                                { showChildSwitcherDialog = true }
                            } else null,
                            contextPillTag = "parent_child_switcher_pill",
                            trailingActionContent = {
                                if (selectedChild != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White.copy(alpha = 0.22f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showChildDigitalIdCard = true }
                                            .testTag("parent_digital_id_card_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Badge, contentDescription = "QR ID", tint = Color.White, modifier = Modifier.size(15.dp))
                                            Text("QR ID", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                        }
                                    }
                                }
                            }
                        )
                    }

                    if (selectedChild?.status == StudentStatus.COMPLETED) {
                        item {
                            val isDark = LocalIsDarkTheme.current
                            val certBg = adaptiveWarningBg(isDark)
                            val certFg = adaptiveWarningFg(isDark)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = certBg)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = certFg,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "MashaAllah! Course Completed",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = certFg
                                            )
                                            Text(
                                                text = selectedChild?.completedCourse?.ifBlank { selectedChild?.quranLevel ?: "" } ?: "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = certFg.copy(alpha = 0.88f)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { showChildCertificatePreview = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("parent_view_certificate_btn")
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Sanad PDF", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val todayPrayersForChild = remember(allPrayerCheckIns, selectedChild, todayDateStr) {
                            val cid = selectedChild?.id ?: return@remember emptyList()
                            allPrayerCheckIns.filter { it.studentId == cid && it.date == todayDateStr }
                        }
                        val parasDone = remember(selectedChild) {
                            selectedChild?.completedParasCsv
                                ?.split(",")
                                ?.mapNotNull { it.trim().toIntOrNull() }
                                ?.distinct()
                                ?.size ?: 0
                        }
                        VisualizedPortalDashboardStrip(
                            attendanceRecords = childAttendance,
                            challans = childChallans,
                            progressRecords = childProgress,
                            examMarks = uploadedChildMarks,
                            todayPrayerCheckIns = todayPrayersForChild,
                            completedParasCount = parasDone,
                            onOpenAttendance = { selectedSection = 1 },
                            onOpenFees = { selectedSection = 2 },
                            onOpenQuranProgress = { selectedSection = 0 },
                            onOpenHifaz = { selectedSection = 10 },
                            onOpenExams = { selectedSection = 4 },
                            onOpenNamaz = { selectedSection = 12 }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortalMenuGridCard(
                                title = "Daily Logs",
                                subtitle = "Quran, Namaz, Qaida",
                                icon = Icons.Default.AutoStories,
                                accentColor = Color(0xFF0EA5E9),
                                badgeText = "${childProgress.size + childNamazLogs.size + childQaidaLogs.size}",
                                onClick = { selectedSection = 0 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_logs")
                            )
                            PortalMenuGridCard(
                                title = "Att & Calendar",
                                subtitle = "Dots & Holidays",
                                icon = Icons.Default.CalendarMonth,
                                accentColor = Color(0xFF2563EB),
                                badgeText = if (holidays.isNotEmpty()) "${holidays.size} Hol" else null,
                                onClick = { selectedSection = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_att_leave")
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortalMenuGridCard(
                                title = "Fee Challan",
                                subtitle = if (unpaidChallansCount > 0) "$unpaidChallansCount Due" else "All Clear",
                                icon = Icons.Default.ReceiptLong,
                                accentColor = Color(0xFFEC4899),
                                badgeText = if (unpaidChallansCount > 0) "$unpaidChallansCount DUE" else "${childChallans.size}",
                                showLiveDot = unpaidChallansCount > 0,
                                onClick = { selectedSection = 2 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_challan")
                            )
                            PortalMenuGridCard(
                                title = "Notices & Alerts",
                                subtitle = "Last-Date & Circulars",
                                icon = Icons.Default.Campaign,
                                accentColor = Color(0xFF16A34A),
                                badgeText = "${announcements.size}",
                                onClick = { selectedSection = 3 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_notices")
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
                                subtitle = when {
                                    isChildResultClaimed && uploadedChildMarks.isNotEmpty() -> "Marks & Result Card"
                                    uploadedChildMarks.isNotEmpty() -> "Search Roll No. to Unlock"
                                    else -> "Pending Upload / Search"
                                },
                                icon = Icons.Default.Assessment,
                                accentColor = Color(0xFFF59E0B),
                                badgeText = if (isChildResultClaimed && uploadedChildMarks.isNotEmpty()) "${uploadedChildMarks.size}" else "Roll #",
                                onClick = { selectedSection = 4 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_exams")
                            )
                            PortalMenuGridCard(
                                title = "Online Classes",
                                subtitle = "Live Join & Study",
                                icon = Icons.Default.VideoCall,
                                accentColor = Color(0xFF7C3AED),
                                badgeText = if (hasLiveOnlineClass) "LIVE" else "${childOnlineClasses.size}",
                                showLiveDot = hasLiveOnlineClass,
                                onClick = { selectedSection = 5 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_online")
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
                                    .testTag("parent_tab_learn")
                            )
                            PortalMenuGridCard(
                                title = "Apply Leave",
                                subtitle = "Chutti Application",
                                icon = Icons.Default.EventBusy,
                                accentColor = Color(0xFFF97316),
                                badgeText = if (childLeaves.isNotEmpty()) "${childLeaves.size}" else null,
                                onClick = { showSubmitLeaveDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_home_apply_leave_btn")
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortalMenuGridCard(
                                title = "AI Islamic Quiz",
                                subtitle = "Gemini & Offline Marks",
                                icon = Icons.Default.AutoAwesome,
                                accentColor = Color(0xFF6D28D9),
                                badgeText = "AI QUIZ",
                                showLiveDot = true,
                                onClick = { selectedSection = 7 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_ai_quiz")
                            )
                            PortalMenuGridCard(
                                title = "Islamic Games",
                                subtitle = "Huroof, Wudu & Ayah",
                                icon = Icons.Default.Extension,
                                accentColor = Color(0xFF0D9488),
                                badgeText = "4 GAMES",
                                onClick = { selectedSection = 8 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_islamic_games")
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
                                subtitle = "Submit Task & Tilawat",
                                icon = Icons.Default.Mic,
                                accentColor = Color(0xFF9333EA),
                                badgeText = "SUBMIT",
                                onClick = { selectedSection = 9 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_homework_audio")
                            )
                            PortalMenuGridCard(
                                title = "30-Para Hifaz",
                                subtitle = "Para Progress Grid",
                                icon = Icons.Default.AutoStories,
                                accentColor = Color(0xFF0B4F32),
                                badgeText = "HIFAZ",
                                onClick = { selectedSection = 10 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_hifaz")
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PortalMenuGridCard(
                                title = "Class Timetable",
                                subtitle = "Weekly Schedule",
                                icon = Icons.Default.Schedule,
                                accentColor = Color(0xFF0284C7),
                                onClick = { selectedSection = 11 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_timetable")
                            )
                            PortalMenuGridCard(
                                title = "5-Time Namaz",
                                subtitle = "$childTodayPrayedCount/5 Prayed Today",
                                icon = Icons.Default.Mosque,
                                accentColor = Color(0xFF0F766E),
                                badgeText = "$childTodayPrayedCount/5",
                                showLiveDot = childTodayPrayedCount < 5,
                                onClick = { selectedSection = 12 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("parent_tab_daily_namaz")
                            )
                        }
                    }
                }
            }

            0 -> {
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
                                label = { Text("Quran (${childProgress.size})", fontSize = 12.sp) },
                                modifier = Modifier.testTag("parent_subtab_quran")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedLogSubTab == 1,
                                onClick = { selectedLogSubTab = 1 },
                                leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Namaz (${childNamazLogs.size})", fontSize = 12.sp) },
                                modifier = Modifier.testTag("parent_subtab_namaz")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedLogSubTab == 2,
                                onClick = { selectedLogSubTab = 2 },
                                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Madni Qaida (${childQaidaLogs.size})", fontSize = 12.sp) },
                                modifier = Modifier.testTag("parent_subtab_qaida")
                            )
                        }
                    }

                    when (selectedLogSubTab) {
                        0 -> {
                            if (childProgress.isEmpty()) {
                                EmptyPlaceholderCard(
                                    title = "No Quran recitation records yet",
                                    subtitle = "Today's lesson update will be posted by the Halaqah teacher.",
                                    icon = Icons.Default.AutoStories
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        val latest = childProgress.first()
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "Current Quran / Hifz Status",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Juz (Para) ${latest.juzNumber} • ${latest.surahName}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Last Sabaq: Ayat ${latest.sabaqAyatStart} - ${latest.sabaqAyatEnd}",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                if (latest.nextTarget.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Next Target: ${latest.nextTarget}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    items(childProgress, key = { it.id }) { rec ->
                                        QuranProgressCardItem(rec)
                                    }
                                }
                            }
                        }
                        1 -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedSection = 12 }
                                        .testTag("parent_subtab_open_daily_namaz_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column {
                                                Text("Daily 5-Namaz One-Time Check-In", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                                Text("$childTodayPrayedCount/5 Prayers Marked Today • Tap to Open", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                                    }
                                }
                                if (childNamazLogs.isEmpty()) {
                                    EmptyPlaceholderCard(
                                        title = "No Teacher Namaz & Dua logs yet",
                                        subtitle = "Daily Salah, Wudu, and Masnoon Duas updates from the Teacher will appear here.",
                                        icon = Icons.Default.Mosque
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                    item {
                                        val isDark = LocalIsDarkTheme.current
                                        val cardBg = adaptiveSuccessBg(isDark)
                                        val cardFg = adaptiveSuccessFg(isDark)
                                        val latest = childNamazLogs.first()
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = cardBg)
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "Latest Namaz & Tarbiyah Update",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = cardFg
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "${latest.prayerName} • ${latest.date}",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = cardFg
                                                )
                                                if (latest.duaOrSurahTopic.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Topic: ${latest.duaOrSurahTopic}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = cardFg
                                                    )
                                                }
                                                if (latest.nextTarget.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Next Target: ${latest.nextTarget}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = cardFg
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    items(childNamazLogs, key = { it.id }) { rec ->
                                        NamazLogCardItem(rec)
                                    }
                                }
                            }
                            }
                        }
                        else -> {
                            if (childQaidaLogs.isEmpty()) {
                                EmptyPlaceholderCard(
                                    title = "No Madni Qaida logs yet",
                                    subtitle = "Madni Qaida Sabaq, Page, and Tajweed progress updates will appear here.",
                                    icon = Icons.Default.MenuBook
                                )
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    item {
                                        val latest = childQaidaLogs.first()
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "Current Madni Qaida Progress",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = latest.lessonTitle,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Sabaq #${latest.lessonNumber} • Page ${latest.pageNumber} (${latest.linesCovered})",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                if (latest.nextTarget.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = "Next Target: ${latest.nextTarget}",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    items(childQaidaLogs, key = { it.id }) { rec ->
                                        MadniQaidaLogCardItem(rec)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val totalAtt = childAttendance.size
                val presentAtt = childAttendance.count { it.status == AttendanceStatus.PRESENT }
                val percent = if (totalAtt > 0) (presentAtt.toDouble() / totalAtt) * 100.0 else 100.0

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Button(
                            onClick = { showSubmitLeaveDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("parent_apply_leave_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.EventBusy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request Student Leave (Chutti Application)", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    item {
                        val isDark = LocalIsDarkTheme.current
                        val attBg = adaptiveSuccessBg(isDark)
                        val attFg = adaptiveSuccessFg(isDark)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = attBg)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Overall Attendance Rate", style = MaterialTheme.typography.labelMedium, color = attFg)
                                        Text(String.format(Locale.US, "%.0f%%", percent), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = attFg)
                                        Text("$presentAtt Present of $totalAtt Days", style = MaterialTheme.typography.bodySmall, color = attFg)
                                    }
                                    Icon(Icons.Default.FactCheck, contentDescription = null, tint = attFg, modifier = Modifier.size(36.dp))
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                AnimatedEmeraldProgressBar(
                                    progress = (percent / 100.0).toFloat(),
                                    trackColor = attFg.copy(alpha = 0.16f),
                                    fillColor = MaterialTheme.colorScheme.primary,
                                    height = 8.dp
                                )
                            }
                        }
                    }

                    item {
                        AttendanceCalendarCard(
                            studentName = selectedChild?.fullName ?: "Student",
                            attendanceRecords = childAttendance,
                            holidays = holidays,
                            leaveRequests = childLeaves,
                            isAdmin = false
                        )
                    }

                    item {
                        Text(
                            text = "Leave Applications (${childLeaves.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    if (childLeaves.isEmpty()) {
                        item {
                            Text(
                                text = "No leave requests submitted yet. Tap 'Request Student Leave' above if your child cannot attend academy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(childLeaves, key = { it.id }) { leave ->
                            LeaveRequestCardItem(
                                leave = leave,
                                showReviewerActions = false,
                                showCancelOrDeleteAction = leave.status == ApprovalStatus.PENDING,
                                deleteLabel = "Cancel Request",
                                onDelete = { viewModel.deleteLeaveRequest(leave.id) }
                            )
                        }
                    }
                }
            }
            2 -> {
                if (childChallans.isEmpty()) {
                    EmptyPlaceholderCard(
                        title = "No fee challans found",
                        subtitle = "Challans issued by the academy will appear here.",
                        icon = Icons.Default.ReceiptLong
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            val isDark = LocalIsDarkTheme.current
                            val qrBg = adaptiveSuccessBg(isDark)
                            val qrFg = adaptiveSuccessFg(isDark)
                            // Online Payment Accounts Info Card
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = qrBg)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = qrFg)
                                        Text(
                                            text = "Online Fee Payment (JazzCash & EasyPaisa)",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = qrFg
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                     Text(
                                         text = buildString {
                                             append("EasyPaisa: ${settings.easyPaisaNumber}")
                                             append(" (${settings.onlineAccountTitle})")
                                             append("\nJazzCash: ${settings.jazzCashNumber}")
                                             if (settings.bankName.isNotBlank() && settings.bankAccountNumber.isNotBlank()) {
                                                 append("\nBank (${settings.bankName}): ${settings.bankAccountNumber}")
                                             }
                                         },
                                         style = MaterialTheme.typography.bodySmall.copy(
                                             fontWeight = FontWeight.Bold,
                                             fontFamily = FontFamily.Monospace
                                         ),
                                         color = qrFg
                                     )
                                     Spacer(modifier = Modifier.height(4.dp))
                                     Text(
                                         text = settings.paymentInstructions.ifBlank {
                                             "Printed 3-copy PDF challans include scannable QR codes for JazzCash, EasyPaisa, and Banking Apps."
                                         },
                                         style = MaterialTheme.typography.bodySmall,
                                         color = qrFg.copy(alpha = 0.85f)
                                     )
                                }
                            }
                        }

                        items(childChallans) { challan ->
                            val isDark = LocalIsDarkTheme.current
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "${challan.billingMonth} ${challan.billingYear}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "Challan #${challan.challanNumber}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ChallanStatusBadge(challan.status)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider()
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Monthly Tuition:", style = MaterialTheme.typography.bodySmall)
                                        Text("Rs. ${formatter.format(challan.monthlyTuitionFee)}", style = MaterialTheme.typography.bodySmall)
                                    }

                                    if (challan.fsAssistanceAmount > 0) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Fee Sabilillah (FS) Waiver:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            Text("- Rs. ${formatter.format(challan.fsAssistanceAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    if (challan.discountAmount > 0) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Discount:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            Text("- Rs. ${formatter.format(challan.discountAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    if (challan.previousBalance > 0) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Previous Arrears:", style = MaterialTheme.typography.bodySmall)
                                            Text("Rs. ${formatter.format(challan.previousBalance)}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Payable:", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text("Rs. ${formatter.format(challan.totalPayable)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Amount Paid:", style = MaterialTheme.typography.bodySmall)
                                        Text("Rs. ${formatter.format(challan.amountPaid)}", style = MaterialTheme.typography.bodySmall)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Remaining Due:", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "Rs. ${formatter.format(challan.remainingBalance)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (challan.remainingBalance > 0) adaptiveErrorFg(isDark) else adaptiveSuccessFg(isDark)
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Due Date: ${challan.dueDate}", style = MaterialTheme.typography.bodySmall, color = adaptiveErrorFg(isDark))
                                    if (challan.transactionRef.isNotBlank()) {
                                        Text(
                                            "Payment Ref: ${challan.transactionRef} (${challan.paymentMethod})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = adaptiveSuccessFg(isDark)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    if (challan.remainingBalance > 0) {
                                        Button(
                                            onClick = { challanForOnlineQrPay = challan },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parent_online_qr_pay_btn")
                                        ) {
                                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Pay Online via JazzCash / EasyPaisa QR")
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val file = ChallanPdfGenerator.generateThreeCopyChallanPdf(
                                                context,
                                                challan,
                                                settings
                                            )
                                            ChallanPdfGenerator.printOrOpenPdf(context, file)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("parent_print_qr_challan_btn")
                                    ) {
                                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Download / Print 3-Copy QR Challan PDF")
                                    }

                                    if (challan.amountPaid > 0) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        FilledTonalButton(
                                            onClick = {
                                                val matchedPayment = childPayments.firstOrNull { it.challanId == challan.id }
                                                    ?: FeePayment(
                                                        challanId = challan.id,
                                                        challanNumber = challan.challanNumber,
                                                        studentId = challan.studentId,
                                                        studentName = challan.studentName,
                                                        amount = challan.amountPaid,
                                                        paymentDate = challan.paymentDate.ifBlank { challan.issueDate },
                                                        paymentMethod = challan.paymentMethod.ifBlank { "Academy Office" },
                                                        receiptNumber = challan.transactionRef.ifBlank { "RCPT-${challan.challanNumber}" },
                                                        receivedBy = "Academy Office",
                                                        remarks = "Digital Fee Receipt (${challan.billingMonth} ${challan.billingYear})"
                                                    )
                                                val file = ChallanPdfGenerator.generatePaymentReceiptPdf(
                                                    context = context,
                                                    payment = matchedPayment,
                                                    challan = challan,
                                                    settings = settings
                                                )
                                                ChallanPdfGenerator.printOrOpenPdf(context, file)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("parent_download_receipt_btn_${challan.id}")
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Download Digital Fee Receipt PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(announcements) { ann ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(ann.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(ann.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            4 -> {
                val activeChild = selectedChild
                if (activeChild == null) {
                    EmptyPlaceholderCard(
                        title = "Select a child",
                        subtitle = "Choose your child above to view their Quizzes, Mid Exams, Final Exams & Result Card.",
                        icon = Icons.Default.Assessment
                    )
                } else {
                    val filteredMarks = remember(uploadedChildMarks, parentExamFilter) {
                        if (parentExamFilter == null) uploadedChildMarks
                        else uploadedChildMarks.filter { it.examType == parentExamFilter }
                    }
                    val filterLabel = parentExamFilter?.displayLabel ?: "All Quizzes, Mid & Final Exams"
                    val isDark = LocalIsDarkTheme.current

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            FilledTonalButton(
                                onClick = {
                                    viewModel.resetBoardResultLookup()
                                    showBoardResultSearch = true
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_board_result_btn")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("رول نمبر سرچ کر کے رزلٹ دیکھیں • Search Roll No.", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (uploadedChildMarks.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = adaptiveWarningBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveWarningFg(isDark).copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("parent_result_pending_upload_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.HourglassEmpty,
                                            contentDescription = null,
                                            tint = adaptiveWarningFg(isDark),
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "رزلٹ ابھی اپلوڈ نہیں ہوا • Results Pending",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = adaptiveWarningFg(isDark)
                                        )
                                        Text(
                                            text = "جب تک ایڈمن یا استاد ${activeChild.fullName} کے امتحانی نمبر اپلوڈ نہیں کرتے، رزلٹ پیرنٹس پورٹل میں ظاہر نہیں ہو گا۔ اپلوڈ ہونے کے بعد رول نمبر سرچ کر کے شامل کریں۔",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = adaptiveWarningFg(isDark),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else if (!isChildResultClaimed) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("parent_result_claim_required_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Text(
                                            text = "رزلٹ اپلوڈ ہو چکا ہے — رول نمبر سرچ کر کے شامل کریں",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Text(
                                            text = "Admin / Ustadh has uploaded exam results. Please tap below and search student Roll No. (${activeChild.admissionNumber}) to view the official BISE result card and unlock it in your Parent Portal.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Button(
                                            onClick = {
                                                viewModel.resetBoardResultLookup()
                                                showBoardResultSearch = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("claim_result_via_search_btn")
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Search Roll No. & Add Result", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = adaptiveSuccessBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveSuccessFg(isDark).copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = adaptiveSuccessFg(isDark),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Verified Result Added via Roll No. ${activeChild.admissionNumber} ✓",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = adaptiveSuccessFg(isDark)
                                        )
                                    }
                                }
                            }

                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = parentExamFilter == null,
                                            onClick = { parentExamFilter = null },
                                            label = { Text("All (${uploadedChildMarks.size})") }
                                        )
                                    }
                                    items(ExamType.values()) { t ->
                                        val cnt = uploadedChildMarks.count { it.examType == t }
                                        FilterChip(
                                            selected = parentExamFilter == t,
                                            onClick = { parentExamFilter = t },
                                            label = { Text("${t.shortLabel} ($cnt)") }
                                        )
                                    }
                                }
                            }

                            item {
                                StudentOverallPerformanceSummaryCard(
                                    student = activeChild,
                                    marks = filteredMarks,
                                    onPrintResultCard = {
                                        ExamReportPdfGenerator.printStudentResultCard(
                                            context = context,
                                            student = activeChild,
                                            marks = filteredMarks,
                                            filterTitle = filterLabel,
                                            settings = settings
                                        )
                                    },
                                    onShareResultCard = {
                                        ExamReportPdfGenerator.shareStudentResultCardPdf(
                                            context = context,
                                            student = activeChild,
                                            marks = filteredMarks,
                                            filterTitle = filterLabel,
                                            settings = settings
                                        )
                                    },
                                    printButtonTag = "parent_print_result_card_btn",
                                    shareButtonTag = "parent_share_result_card_btn"
                                )
                            }

                            items(filteredMarks, key = { it.id }) { mark ->
                                StudentExamMarkRowCard(mark = mark, onDelete = null)
                            }
                        }

                        if (aiPracticeMarks.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "AI Quiz & Games Practice Scores (${aiPracticeMarks.size})",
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

            5 -> {
                val activeChild = selectedChild
                if (activeChild != null) {
                    ParentOnlineClassesView(
                        sessions = childOnlineClasses,
                        childName = activeChild.fullName,
                        className = activeChild.className,
                        viewModel = viewModel,
                        linkedStudentIds = listOf(activeChild.id)
                    )
                }
            }

            6 -> {
                IslamicLibraryPortalScreen(
                    portalSubtitle = "Learn Quran, Madni Qaida, Namaz & Masnoon Duas Together",
                    showHeroHeader = false
                )
            }

            7 -> {
                AiIslamicQuizScreen(
                    viewModel = viewModel,
                    isAdminOrTeacher = false,
                    preselectedStudentId = selectedChild?.id,
                    allowedStudentsOverride = myChildren,
                    onOpenExamPortal = { selectedSection = 4 }
                )
            }

            8 -> {
                IslamicGamesScreen(
                    selectedChild = selectedChild,
                    viewModel = viewModel,
                    onOpenExamPortal = { selectedSection = 4 }
                )
            }

            9 -> {
                HomeworkAndRecitationScreen(
                    viewModel = viewModel,
                    isTeacherOrAdmin = false,
                    selectedChild = selectedChild
                )
            }

            10 -> {
                HifazManagementScreen(
                    viewModel = viewModel,
                    studentScopeOverride = selectedChild?.let { listOf(it) } ?: emptyList(),
                    canEdit = false
                )
            }

            11 -> {
                TimetableManagementScreen(
                    viewModel = viewModel,
                    canEdit = false,
                    allowedClassIds = selectedChild?.classId?.let { setOf(it) } ?: emptySet()
                )
            }

            12 -> {
                selectedChild?.let { child ->
                    ParentDailyPrayerCheckInSection(
                        student = child,
                        todayDate = todayDateStr,
                        checkIns = allPrayerCheckIns,
                        onConfirmMarkPrayer = { slot ->
                            viewModel.markStudentPrayerOnce(child.id, slot, todayDateStr)
                        }
                    )
                }
            }
        }
        }
    }

    if (showChildDigitalIdCard && selectedChild != null) {
        StudentDigitalIdCardDialog(
            student = selectedChild!!,
            onDismiss = { showChildDigitalIdCard = false }
        )
    }

    challanForOnlineQrPay?.let { ch ->
        OnlinePaymentQrDialog(
            challan = ch,
            settings = settings,
            allowSubmitPayment = true,
            onDismiss = { challanForOnlineQrPay = null },
            onSubmitOnlinePayment = { amount, method, tid, remarks ->
                viewModel.recordPayment(ch.id, amount, method, remarks, tid) {
                    challanForOnlineQrPay = null
                }
            }
        )
    }

    if (showSubmitLeaveDialog && myChildren.isNotEmpty()) {
        SubmitLeaveRequestDialog(
            children = myChildren,
            initialChild = selectedChild,
            onDismiss = { showSubmitLeaveDialog = false },
            onSubmit = { studentId, leaveType, fromDate, toDate, reason ->
                viewModel.submitLeaveRequest(studentId, leaveType, fromDate, toDate, reason) {
                    showSubmitLeaveDialog = false
                }
            }
        )
    }

    if (showChildSwitcherDialog && myChildren.size > 1) {
        AlertDialog(
            onDismissRequest = { showChildSwitcherDialog = false },
            icon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null) },
            title = { Text("Select Linked Child", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    myChildren.forEach { child ->
                        val isChosen = selectedChild?.id == child.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedChild = child
                                    showChildSwitcherDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(child.fullName, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "Adm #${child.admissionNumber} • ${child.className}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isChosen) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChildSwitcherDialog = false }) { Text("Close") }
            }
        )
    }
}
