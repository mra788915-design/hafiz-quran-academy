package com.example.ui.admin

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.OnlineClassStatus
import com.example.data.models.UserRole
import com.example.ui.AcademyViewModel
import com.example.ui.components.AcademyAnalyticsOverviewCard
import com.example.ui.components.AdminGlobalSearchDialog
import com.example.ui.components.AppSettingsManager
import com.example.ui.components.ChangeOrResetAdminCredentialsDialog
import com.example.ui.components.MetricStatCard
import com.example.ui.components.PortalMenuGridCard
import com.example.ui.components.PortalWelcomeBanner
import com.example.ui.components.PremiumSectionHeader
import com.example.ui.components.StaggeredAnimatedReveal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptivePurpleBg
import com.example.ui.theme.adaptivePurpleFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import java.text.NumberFormat
import java.util.*

@Composable
fun AdminDashboardScreen(
    viewModel: AcademyViewModel,
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val currentUser by viewModel.currentUser.collectAsState()
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val payments by viewModel.payments.collectAsState(initial = emptyList())
    val userAccounts by viewModel.allUserAccounts.collectAsState(initial = emptyList())
    val onlineClasses by viewModel.onlineClasses.collectAsState(initial = emptyList())
    val announcements by viewModel.announcements.collectAsState(initial = emptyList())
    val exams by viewModel.exams.collectAsState(initial = emptyList())
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val allTeachers by viewModel.teachers.collectAsState(initial = emptyList())
    val allClasses by viewModel.classes.collectAsState(initial = emptyList())
    val allChallans by viewModel.challans.collectAsState(initial = emptyList())
    val holidays by viewModel.holidays.collectAsState(initial = emptyList())
    val courses by viewModel.courses.collectAsState(initial = emptyList())
    val branches by viewModel.branches.collectAsState(initial = emptyList())
    val homeworkList by viewModel.digitalHomework.collectAsState(initial = emptyList())
    val recitationsList by viewModel.recitations.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()
    val context = LocalContext.current
    val appSettingsManager = remember(context) { AppSettingsManager.getInstance(context) }
    val academySetupCompleted by appSettingsManager.academySetupCompleted.collectAsStateWithLifecycle()
    val activeAcademyId by viewModel.activeAcademyId.collectAsStateWithLifecycle()
    val isCloudSyncActive by viewModel.isCloudSyncActive.collectAsStateWithLifecycle()
    val isSyncingQueue by viewModel.isSyncingQueue.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var showChangeAdminDialog by remember { mutableStateOf(false) }
    var showGlobalSearchDialog by remember { mutableStateOf(false) }
    var showAcademyPaymentSettingsDialog by remember { mutableStateOf(false) }
    var showAuthorizedAdminsDialog by remember { mutableStateOf(false) }
    val authorizedAdminEmails by appSettingsManager.authorizedAdminEmails.collectAsStateWithLifecycle()
    val isOwnerAccount = remember(viewModel.firebaseEmail) {
        appSettingsManager.isOwnerEmail(viewModel.firebaseEmail)
    }

    val teacherLoginsCount = remember(userAccounts) { userAccounts.count { it.role == UserRole.TEACHER } }
    val parentLoginsCount = remember(userAccounts) { userAccounts.count { it.role == UserRole.PARENT } }
    val liveClassesCount = remember(onlineClasses) { onlineClasses.count { it.status == OnlineClassStatus.LIVE_NOW } }

    val animatedStudents by animateIntAsState(
        targetValue = metrics.activeStudentsCount,
        animationSpec = spring(),
        label = "anim_students"
    )
    val animatedAttPct by animateIntAsState(
        targetValue = metrics.todayAttendancePercent.toInt(),
        animationSpec = spring(),
        label = "anim_att"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        // Modern Welcome Banner
        item {
            StaggeredAnimatedReveal(index = 0) {
                PortalWelcomeBanner(
                    greetingName = "${settings.academyName} • ${currentUser.name.ifBlank { "Principal" }}",
                    contextPillLabel = "Admin Login (@${currentUser.username.ifBlank { "admin" }})",
                    subtitle = "Today Att: $animatedAttPct% (${metrics.todayAttendancePresent}/${metrics.todayAttendanceTotal}) • EP: ${settings.easyPaisaNumber} • JC: ${settings.jazzCashNumber}",
                    gradientColors = if (isDark) listOf(Color(0xFF073234), Color(0xFF0F5655), Color(0xFF136F6B))
                    else listOf(Color(0xFF055A44), Color(0xFF0E7A5F), Color(0xFF149172)),
                    onContextPillClick = { showChangeAdminDialog = true },
                    contextPillTag = "dashboard_change_admin_login_btn"
                )
            }
        }

        // Google Account & Isolated Firebase Backend Sync Card
        item {
            val isPersonalBackend = activeAcademyId != "hqa_main"
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isCloudSyncActive) adaptiveSuccessFg(isDark).copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dashboard_google_sync_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = adaptiveSuccessBg(isDark),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Google Firebase Sync",
                                tint = adaptiveSuccessFg(isDark),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isPersonalBackend) {
                                "Private Google Firebase Backend • $activeAcademyId"
                            } else {
                                "Synced Google Firebase Backend • $activeAcademyId"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        val syncEmail = viewModel.firebaseEmail?.takeIf { it.isNotBlank() } ?: "Google Cloud Account"
                        val syncSummary = "${allStudents.size} Students • ${allTeachers.size} Teachers • ${allClasses.size} Classes • ${allChallans.size} Challans"
                        Text(
                            text = if (pendingSyncCount > 0) {
                                "$syncEmail • $pendingSyncCount pending upload"
                            } else {
                                "$syncEmail • $syncSummary"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { viewModel.triggerManualSync(silentIfEmpty = false) },
                        enabled = !isSyncingQueue,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("dashboard_sync_now_btn")
                    ) {
                        if (isSyncingQueue) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isSyncingQueue) "Syncing" else "Sync Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // First-Time Academy & Payment Setup Card (disappears from Dashboard once saved or moved to Admin Settings)
        if (!academySetupCompleted) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAcademyPaymentSettingsDialog = true }
                        .testTag("dashboard_academy_payment_settings_btn")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "First-Time Academy Setup",
                                tint = EmeraldDeep
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "First-Time Academy & Payment Setup",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${settings.onlineAccountTitle} • EasyPaisa: ${settings.easyPaisaNumber} | JazzCash: ${settings.jazzCashNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { showAcademyPaymentSettingsDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Configure")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "After setup, edit anytime from Top Bar -> Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.markAcademySetupCompletedInSettings(true) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("dashboard_move_setup_to_settings_btn")
                            ) {
                                Text("Move to Settings", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Owner-Only Admin Email Allowlist Manager
        if (isOwnerAccount) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAuthorizedAdminsDialog = true }
                        .testTag("dashboard_manage_admin_emails_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = "Authorized Admin Emails",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Authorized Admin Emails (Owner Control)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${authorizedAdminEmails.size} allowed email${if (authorizedAdminEmails.size == 1) "" else "s"} • Only you can add/remove Admins",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showAuthorizedAdminsDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_manage_admin_emails_btn")
                        ) {
                            Text("Manage", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Instant Global Search Bar
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showGlobalSearchDialog = true }
                    .testTag("admin_dashboard_search_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Instant Academy Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Quick search students, Ustads, exams, challans...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // 2-Column Pastel-Halo Academy Management Suite
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PremiumSectionHeader(
                    titleEn = "Academy Command Modules",
                    titleUr = "اکیڈمی مینیجمنٹ ماڈیولز"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Quran, Qaida & Duas",
                        subtitle = "Word-by-Word Audio",
                        icon = Icons.Default.MenuBook,
                        accentColor = Color(0xFF0EA5E9),
                        badgeText = "AUDIO",
                        onClick = { onNavigateTab(12) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_islamic_library_btn")
                    )
                    PortalMenuGridCard(
                        title = "Online Classes",
                        subtitle = "Live Studio & Camera",
                        icon = Icons.Default.VideoCall,
                        accentColor = Color(0xFF2563EB),
                        badgeText = if (liveClassesCount > 0) "$liveClassesCount LIVE" else "${onlineClasses.size}",
                        showLiveDot = liveClassesCount > 0,
                        onClick = { onNavigateTab(11) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_online_classes_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Exams & Cards",
                        subtitle = "Exams & PDF Reports",
                        icon = Icons.Default.Assessment,
                        accentColor = Color(0xFFEC4899),
                        badgeText = "${exams.size}",
                        onClick = { onNavigateTab(10) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_exams_btn")
                    )
                    PortalMenuGridCard(
                        title = "Att & Holidays",
                        subtitle = "${holidays.size} Holidays • ${metrics.pendingLeavesCount} Leaves",
                        icon = Icons.Default.CalendarMonth,
                        accentColor = Color(0xFF16A34A),
                        badgeText = if (metrics.pendingLeavesCount > 0) "${metrics.pendingLeavesCount}" else null,
                        showLiveDot = metrics.pendingLeavesCount > 0,
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Quran & Tarbiyah",
                        subtitle = "Sabaq & Namaz Logs",
                        icon = Icons.Default.AutoStories,
                        accentColor = Color(0xFF7C3AED),
                        onClick = { onNavigateTab(6) },
                        modifier = Modifier.weight(1f)
                    )
                    PortalMenuGridCard(
                        title = "Notices & Alerts",
                        subtitle = "Mobile Push Alerts",
                        icon = Icons.Default.Campaign,
                        accentColor = Color(0xFFF97316),
                        badgeText = "${announcements.size}",
                        onClick = { onNavigateTab(8) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Teachers (Ustadh)",
                        subtitle = "${metrics.activeTeachersCount} Active Faculty",
                        icon = Icons.Default.School,
                        accentColor = Color(0xFF0F766E),
                        badgeText = "${metrics.activeTeachersCount}",
                        onClick = { onNavigateTab(2) },
                        modifier = Modifier.weight(1f)
                    )
                    PortalMenuGridCard(
                        title = "Classes (Halaqahs)",
                        subtitle = "${metrics.classesCount} Sections",
                        icon = Icons.Default.MeetingRoom,
                        accentColor = Color(0xFFF59E0B),
                        badgeText = "${metrics.classesCount}",
                        onClick = { onNavigateTab(7) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Fee Sabilillah (FS)",
                        subtitle = "${metrics.pendingFsCount} Pending",
                        icon = Icons.Default.VolunteerActivism,
                        accentColor = Color(0xFF9333EA),
                        badgeText = if (metrics.pendingFsCount > 0) "${metrics.pendingFsCount}" else null,
                        onClick = { onNavigateTab(5) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_nav_fs_btn")
                    )
                    PortalMenuGridCard(
                        title = "Credentials Vault",
                        subtitle = "$teacherLoginsCount Ustadh • $parentLoginsCount Parent",
                        icon = Icons.Default.Key,
                        accentColor = Color(0xFF059669),
                        badgeText = "${teacherLoginsCount + parentLoginsCount}",
                        onClick = { onNavigateTab(9) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_credentials_vault_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Courses & Branches",
                        subtitle = "${courses.size} Courses • ${branches.size} Branches",
                        icon = Icons.Default.Apartment,
                        accentColor = Color(0xFF0D9488),
                        badgeText = "${courses.size + branches.size}",
                        onClick = { onNavigateTab(13) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_courses_branches_btn")
                    )
                    PortalMenuGridCard(
                        title = "Hifaz 30-Para",
                        subtitle = "Juz Checklist & Tracker",
                        icon = Icons.Default.TaskAlt,
                        accentColor = Color(0xFF15803D),
                        onClick = { onNavigateTab(14) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_hifaz_tracker_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Class Timetable",
                        subtitle = "Weekly Halaqah Schedule",
                        icon = Icons.Default.Schedule,
                        accentColor = Color(0xFF2563EB),
                        onClick = { onNavigateTab(15) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_timetable_btn")
                    )
                    PortalMenuGridCard(
                        title = "Reports Center",
                        subtitle = "5 Categories • 26 Reports",
                        icon = Icons.Default.Summarize,
                        accentColor = Color(0xFF7C3AED),
                        badgeText = "26",
                        onClick = { onNavigateTab(16) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_reports_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Backup, IDs & Audit",
                        subtitle = "JSON Backup & Holidays",
                        icon = Icons.Default.AdminPanelSettings,
                        accentColor = Color(0xFFB45309),
                        onClick = { onNavigateTab(17) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_enterprise_hub_btn")
                    )
                    PortalMenuGridCard(
                        title = "Homework & Audio",
                        subtitle = "${homeworkList.size} HW • ${recitationsList.size} Audio",
                        icon = Icons.Default.Mic,
                        accentColor = Color(0xFFDB2777),
                        badgeText = "${homeworkList.size + recitationsList.size}",
                        onClick = { onNavigateTab(18) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_homework_recitation_btn")
                    )
                }

                val admissionStore = remember(context) { com.example.data.local.OnlineAdmissionStore.getInstance(context) }
                val onlineApps by admissionStore.applications.collectAsStateWithLifecycle()
                val pendingOnlineApps = onlineApps.count { it.status == com.example.data.local.AdmissionApplicationStatus.PENDING }
                val bannerStore = remember(context) { com.example.data.local.HomeBannerStore.getInstance(context) }
                val homeBanners by bannerStore.banners.collectAsStateWithLifecycle()
                val bannerAutoOn by bannerStore.autoScrollEnabled.collectAsStateWithLifecycle()
                val activeHomeBanners = homeBanners.count { it.isEnabled }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PortalMenuGridCard(
                        title = "Admissions",
                        subtitle = "$pendingOnlineApps Pending • Online Forms",
                        icon = Icons.Default.HowToReg,
                        accentColor = Color(0xFF0F766E),
                        badgeText = if (pendingOnlineApps > 0) "$pendingOnlineApps NEW" else "${onlineApps.size}",
                        showLiveDot = pendingOnlineApps > 0,
                        onClick = { onNavigateTab(19) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_online_admissions_btn")
                    )
                    PortalMenuGridCard(
                        title = "Home Banners",
                        subtitle = "$activeHomeBanners Live / ${homeBanners.size} Total",
                        icon = Icons.Default.ViewCarousel,
                        accentColor = Color(0xFFD97706),
                        badgeText = if (bannerAutoOn) "AUTO" else "MANUAL",
                        showLiveDot = bannerAutoOn && activeHomeBanners > 0,
                        onClick = { onNavigateTab(20) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_home_banners_btn")
                    )
                }
            }
        }

        // Metrics Grid (Row 1 - Students & Attendance)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Total Students",
                    value = "${metrics.totalStudentsCount}",
                    subtitle = "$animatedStudents Active • ${metrics.inactiveStudentsCount} Inactive",
                    icon = Icons.Default.People,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(1) }
                )
                MetricStatCard(
                    title = "Today's Attendance",
                    value = "${metrics.todayAttendancePresent} Present",
                    subtitle = "${metrics.todayAbsentCount} Absent • $animatedAttPct% Rate",
                    icon = Icons.Default.FactCheck,
                    containerColor = adaptiveSuccessBg(isDark),
                    contentColor = adaptiveSuccessFg(isDark),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(3) }
                )
            }
        }

        // Metrics Grid (Row 1B - Faculty, Admissions & Events)
        item {
            val recentAdmissions = remember(allStudents) {
                allStudents.sortedByDescending { it.admissionDate }.take(3)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Teachers & Admissions",
                    value = "${metrics.activeTeachersCount} Teachers",
                    subtitle = "${recentAdmissions.size} Recent • ${announcements.size} Notices",
                    icon = Icons.Default.School,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(2) }
                )
                MetricStatCard(
                    title = "Upcoming Events",
                    value = "${holidays.size} Events",
                    subtitle = "${metrics.pendingLeavesCount} Pending Leaves",
                    icon = Icons.Default.Event,
                    containerColor = adaptivePurpleBg(isDark),
                    contentColor = adaptivePurpleFg(isDark),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(17) }
                )
            }
        }

        // Analytics Rings
        item {
            val feePct = if (metrics.totalFeesBilled > 0.0) {
                ((metrics.totalFeesCollected / metrics.totalFeesBilled) * 100.0).toFloat()
            } else 100f
            AcademyAnalyticsOverviewCard(
                attendancePercent = metrics.todayAttendancePercent.toFloat(),
                attendanceDetail = "${metrics.todayAttendancePresent}/${metrics.todayAttendanceTotal}",
                feeCollectionPercent = feePct,
                feeDetail = "Rs. ${formatter.format(metrics.totalFeesCollected)}",
                liveClassesCount = liveClassesCount,
                onOpenOnlineClasses = { onNavigateTab(11) }
            )
        }

        // Metrics Grid (Row 2 - Financials)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricStatCard(
                    title = "Collected & Month",
                    value = "Rs. ${formatter.format(metrics.totalFeesCollected)}",
                    subtitle = "This Month: Rs. ${formatter.format(metrics.thisMonthIncome)}",
                    icon = Icons.Default.AccountBalanceWallet,
                    containerColor = adaptivePurpleBg(isDark),
                    contentColor = adaptivePurpleFg(isDark),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(4) }
                )
                MetricStatCard(
                    title = "Pending Fees",
                    value = "Rs. ${formatter.format(metrics.totalFeesOutstanding)}",
                    subtitle = "${metrics.unpaidChallansCount} Unpaid Challans",
                    icon = Icons.Default.WarningAmber,
                    containerColor = adaptiveErrorBg(isDark),
                    contentColor = adaptiveErrorFg(isDark),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(4) }
                )
            }
        }

        // Recent Payments Stream
        item {
            Text(
                text = "Recent Fee Collection & QR Receipts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (payments.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No fee payments recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(payments.take(4), key = { it.id }) { payment ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(adaptiveSuccessBg(isDark)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = adaptiveSuccessFg(isDark),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = payment.studentName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${payment.receiptNumber} • ${payment.paymentMethod} • ${payment.paymentDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = adaptiveSuccessBg(isDark)
                        ) {
                            Text(
                                text = "+ Rs. ${formatter.format(payment.amount)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = adaptiveSuccessFg(isDark)
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showChangeAdminDialog) {
        ChangeOrResetAdminCredentialsDialog(
            currentUsername = currentUser.username.ifBlank { "admin" },
            isRecoveryMode = false,
            googleEmail = viewModel.firebaseEmail,
            onDismiss = { showChangeAdminDialog = false },
            onSubmit = { newU, newP, onDone ->
                viewModel.changeAdminOwnCredentials(
                    newUsername = newU,
                    newPassword = newP,
                    displayName = currentUser.name,
                    onResult = onDone
                )
            }
        )
    }

    if (showGlobalSearchDialog) {
        AdminGlobalSearchDialog(
            students = allStudents,
            teachers = allTeachers,
            classes = allClasses,
            exams = exams,
            challans = allChallans,
            onlineClasses = onlineClasses,
            onNavigateTab = onNavigateTab,
            onDismiss = { showGlobalSearchDialog = false }
        )
    }

    if (showAcademyPaymentSettingsDialog) {
        AcademyPaymentSettingsDialog(
            initialSettings = settings,
            onDismiss = { showAcademyPaymentSettingsDialog = false },
            onSave = { updated, onDone ->
                viewModel.saveAcademySettings(updated, onDone)
            }
        )
    }

    if (showAuthorizedAdminsDialog && isOwnerAccount) {
        AuthorizedAdminEmailsDialog(
            ownerEmails = AppSettingsManager.OWNER_ADMIN_EMAILS,
            actingEmail = viewModel.firebaseEmail,
            authorizedEmails = authorizedAdminEmails.toList().sorted(),
            onAddEmail = { email ->
                appSettingsManager.addAuthorizedAdminEmail(email, viewModel.firebaseEmail)
            },
            onRemoveEmail = { email ->
                appSettingsManager.removeAuthorizedAdminEmail(email, viewModel.firebaseEmail)
            },
            onDismiss = { showAuthorizedAdminsDialog = false }
        )
    }
}

@Composable
private fun AuthorizedAdminEmailsDialog(
    ownerEmails: Set<String>,
    actingEmail: String?,
    authorizedEmails: List<String>,
    onAddEmail: (String) -> Result<Set<String>>,
    onRemoveEmail: (String) -> Result<Set<String>>,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var newEmailInput by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Authorized Admin Emails", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only emails in this list can log in to the Admin Portal. Owner emails (${ownerEmails.joinToString(", ")}) are permanently locked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newEmailInput,
                        onValueChange = {
                            newEmailInput = it
                            feedbackMessage = null
                        },
                        label = { Text("Add Admin Gmail") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_add_admin_email_input")
                    )
                    Button(
                        onClick = {
                            val res = onAddEmail(newEmailInput)
                            res.onSuccess {
                                isError = false
                                feedbackMessage = "Added ${newEmailInput.trim().lowercase(Locale.US)}"
                                newEmailInput = ""
                            }.onFailure { err ->
                                isError = true
                                feedbackMessage = err.localizedMessage ?: "Invalid email address."
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("owner_add_admin_email_btn")
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }

                if (feedbackMessage != null) {
                    Text(
                        text = feedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isError) adaptiveErrorFg(isDark) else adaptiveSuccessFg(isDark)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    authorizedEmails.forEach { email ->
                        val isOwner = ownerEmails.any { it.equals(email, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isOwner) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isOwner) "Academy Owner (Locked)" else "Authorized Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isOwner) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Locked Owner Email",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    IconButton(
                                        onClick = {
                                            val res = onRemoveEmail(email)
                                            res.onSuccess {
                                                isError = false
                                                feedbackMessage = "Removed $email"
                                            }.onFailure { err ->
                                                isError = true
                                                feedbackMessage = err.localizedMessage ?: "Unable to remove email."
                                            }
                                        },
                                        modifier = Modifier.testTag("owner_remove_admin_email_${email.lowercase(Locale.US)}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove $email",
                                            tint = adaptiveErrorFg(isDark),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (actingEmail.isNullOrBlank()) {
                    Text(
                        text = "Sign in as Owner to modify this list.",
                        style = MaterialTheme.typography.labelSmall,
                        color = adaptiveErrorFg(isDark)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    )
}

