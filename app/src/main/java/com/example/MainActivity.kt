package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.models.AppThemeMode
import com.example.data.models.UserRole
import com.example.ui.AcademyViewModel
import com.example.ui.AppPortalState
import com.example.ui.admin.*
import com.example.ui.auth.*
import com.example.ui.components.AcademyTopAppBar
import com.example.ui.components.AppSettingsManager
import com.example.ui.components.AppSettingsSheet
import com.example.ui.components.BoardResultSearchScreen
import com.example.ui.components.IslamicLibraryPortalScreen
import com.example.ui.components.NotificationsCenterSheet
import com.example.ui.components.OnlineClassesManagementView
import com.example.ui.parent.ParentPortalMainScreen
import com.example.ui.teacher.TeacherPortalMainScreen
import com.example.ui.theme.HafizQuranAcademyTheme
import com.example.util.AcademyNotificationHelper
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val settingsManager = remember { AppSettingsManager.getInstance(this) }
            val themeMode by settingsManager.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }
            HafizQuranAcademyTheme(darkTheme = darkTheme) {
                AcademyAuthGatedRoot()
            }
        }
    }
}

@Composable
fun AcademyAuthGatedRoot() {
    val firebaseUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val activeFirebaseUser = firebaseUser
    var showPublicQuranBeforeLogin by remember { mutableStateOf(false) }
    var showGateSettings by remember { mutableStateOf(false) }

    if (activeFirebaseUser == null) {
        if (showPublicQuranBeforeLogin) {
            BackHandler { showPublicQuranBeforeLogin = false }
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                IslamicLibraryPortalScreen(
                    portalSubtitle = "آف لائن قرآن مجید، مدنی قاعدہ اور مسنون دعائیں (بغیر لاگ ان)",
                    showHeroHeader = true,
                    onBackClick = { showPublicQuranBeforeLogin = false },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                )
            }
        } else {
            GoogleSignInGateScreen(
                onAuthSuccess = {},
                onOpenOfflineQuran = { showPublicQuranBeforeLogin = true },
                onOpenSettings = { showGateSettings = true }
            )
        }
        if (showGateSettings) {
            AppSettingsSheet(
                onDismiss = { showGateSettings = false },
                googleEmail = null,
                activeAcademyId = null
            )
        }
    } else {
        LaunchedEffect(activeFirebaseUser.uid) {
            showPublicQuranBeforeLogin = false
            showGateSettings = false
        }
        val academyViewModel: AcademyViewModel = viewModel(
            key = activeFirebaseUser.uid,
            factory = AcademyViewModel.provideFactory(
                firebaseUid = activeFirebaseUser.uid,
                firebaseEmail = activeFirebaseUser.email
            )
        )

        AcademyApp(
            viewModel = academyViewModel,
            onSwitchGoogleAccount = {
                signOutGoogleAndFirebase(
                    credentialManager = credentialManager,
                    scope = scope
                )
            }
        )
    }
}

@Composable
fun AcademyApp(
    viewModel: AcademyViewModel,
    onSwitchGoogleAccount: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val portalState by viewModel.portalState.collectAsStateWithLifecycle()
    val lockedPortalRole by viewModel.lockedPortalRole.collectAsStateWithLifecycle()
    val isRestoringSession by viewModel.isRestoringCloudSession.collectAsStateWithLifecycle()
    val isCloudSyncActive by viewModel.isCloudSyncActive.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isSyncingQueue by viewModel.isSyncingQueue.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val activeAcademyId by viewModel.activeAcademyId.collectAsStateWithLifecycle()
    val allStudentsForLookup by viewModel.students.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPublicQuranOverlay by remember { mutableStateOf(false) }
    var showHubBoardResult by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(AcademyNotificationHelper.hasPostNotificationPermission(context))
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || AcademyNotificationHelper.hasPostNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        AcademyNotificationHelper.ensureNotificationChannel(context)
    }

    LaunchedEffect(currentUser.isAuthenticated) {
        hasNotificationPermission = AcademyNotificationHelper.hasPostNotificationPermission(context)
        if (currentUser.isAuthenticated &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission &&
            !permissionRequestedOnce
        ) {
            permissionRequestedOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Admin bottom navigation tab state
    var adminActiveTab by remember { mutableStateOf(0) }

    // Back navigation strictly isolated within current dedicated app
    BackHandler(
        enabled = !showPublicQuranOverlay && !showHubBoardResult && when (portalState) {
            AppPortalState.ADMIN_APP -> adminActiveTab != 0
            AppPortalState.ADMIN_LOGIN,
            AppPortalState.TEACHER_LOGIN,
            AppPortalState.PARENT_LOGIN -> lockedPortalRole == null
            else -> false
        }
    ) {
        when (portalState) {
            AppPortalState.ADMIN_APP -> {
                adminActiveTab = 0
            }
            AppPortalState.ADMIN_LOGIN,
            AppPortalState.TEACHER_LOGIN,
            AppPortalState.PARENT_LOGIN -> {
                if (lockedPortalRole == null) {
                    viewModel.openPortal(AppPortalState.HUB, lockToThisPortal = false)
                }
            }
            else -> {}
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.incomingSystemNotification.collect { notif ->
            snackbarHostState.showSnackbar(
                message = "${notif.title}: ${notif.message}",
                duration = SnackbarDuration.Short
            )
        }
    }

    if (isRestoringSession) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Connecting Live Cloud Session...",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (!showPublicQuranOverlay && !showHubBoardResult &&
                portalState in listOf(AppPortalState.ADMIN_APP, AppPortalState.TEACHER_APP, AppPortalState.PARENT_APP)
            ) {
                AcademyTopAppBar(
                    title = when (portalState) {
                        AppPortalState.ADMIN_APP -> "HQA Admin App • نظامت"
                        AppPortalState.TEACHER_APP -> "HQA Teacher App • اساتذہ"
                        AppPortalState.PARENT_APP -> "HQA Parent App • والدین"
                        else -> "Hafiz Quran Academy"
                    },
                    currentRole = currentUser.role,
                    userName = currentUser.name,
                    isCloudSyncActive = isCloudSyncActive,
                    isOnline = isOnline,
                    pendingSyncCount = pendingSyncCount,
                    isSyncingQueue = isSyncingQueue,
                    unreadNotificationsCount = unreadNotificationsCount,
                    onNotificationsClick = { showNotificationsSheet = true },
                    onSettingsClick = { showSettingsSheet = true },
                    onSyncClick = { viewModel.triggerManualSync() },
                    onLogoutClick = {
                        showNotificationsSheet = false
                        adminActiveTab = 0
                        viewModel.logout()
                    }
                )
            }
        },
        bottomBar = {
            if (!showPublicQuranOverlay && !showHubBoardResult &&
                portalState == AppPortalState.ADMIN_APP && currentUser.role == UserRole.ADMIN
            ) {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            NavigationBarItem(
                                selected = adminActiveTab == 0,
                                onClick = { adminActiveTab = 0 },
                                icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                                label = { Text("Dashboard") },
                                modifier = Modifier.testTag("nav_dashboard")
                            )
                            NavigationBarItem(
                                selected = adminActiveTab == 1,
                                onClick = { adminActiveTab = 1 },
                                icon = { Icon(Icons.Default.People, contentDescription = "Admissions") },
                                label = { Text("Admissions") },
                                modifier = Modifier.testTag("nav_admissions")
                            )
                            NavigationBarItem(
                                selected = adminActiveTab == 4,
                                onClick = { adminActiveTab = 4 },
                                icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Challans") },
                                label = { Text("Challans") },
                                modifier = Modifier.testTag("nav_fees")
                            )
                            NavigationBarItem(
                                selected = adminActiveTab == 5,
                                onClick = { adminActiveTab = 5 },
                                icon = { Icon(Icons.Default.VolunteerActivism, contentDescription = "FS") },
                                label = { Text("FS") },
                                modifier = Modifier.testTag("nav_fs")
                            )
                            NavigationBarItem(
                                selected = adminActiveTab == 9,
                                onClick = { adminActiveTab = 9 },
                                icon = { Icon(Icons.Default.Key, contentDescription = "Logins") },
                                label = { Text("Logins") },
                                modifier = Modifier.testTag("nav_credentials")
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = portalState,
                transitionSpec = {
                    fadeIn(animationSpec = tween(140))
                        .togetherWith(fadeOut(animationSpec = tween(110)))
                },
                label = "portal_transition"
            ) { currentPortal ->
                when (currentPortal) {
                    AppPortalState.HUB -> {
                        PortalSelectionHubScreen(
                            viewModel = viewModel,
                            onSelectPortal = { chosenState, lockToSinglePortal ->
                                viewModel.openPortal(chosenState, lockToSinglePortal)
                            },
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onOpenOfflineQuran = { showPublicQuranOverlay = true },
                            onOpenBoardResultSearch = {
                                viewModel.resetBoardResultLookup()
                                showHubBoardResult = true
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }

                    AppPortalState.ADMIN_LOGIN -> {
                        AdminLoginScreen(
                            viewModel = viewModel,
                            allowPortalModeSwitch = true,
                            onChangePortalModeWhenUnlocked = {
                                viewModel.unlockPortalSelectionWhenLoggedOut()
                            },
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onOpenBoardResultSearch = {
                                viewModel.resetBoardResultLookup()
                                showHubBoardResult = true
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }

                    AppPortalState.TEACHER_LOGIN -> {
                        TeacherLoginScreen(
                            viewModel = viewModel,
                            allowPortalModeSwitch = true,
                            onChangePortalModeWhenUnlocked = {
                                viewModel.unlockPortalSelectionWhenLoggedOut()
                            },
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onOpenBoardResultSearch = {
                                viewModel.resetBoardResultLookup()
                                showHubBoardResult = true
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }

                    AppPortalState.PARENT_LOGIN -> {
                        ParentLoginScreen(
                            viewModel = viewModel,
                            allowPortalModeSwitch = true,
                            onChangePortalModeWhenUnlocked = {
                                viewModel.unlockPortalSelectionWhenLoggedOut()
                            },
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onOpenBoardResultSearch = {
                                viewModel.resetBoardResultLookup()
                                showHubBoardResult = true
                            },
                            onOpenSettings = { showSettingsSheet = true }
                        )
                    }

                    AppPortalState.ADMIN_APP -> {
                        if (currentUser.isAuthenticated && currentUser.role == UserRole.ADMIN) {
                            BackHandler(enabled = adminActiveTab != 0 && !showPublicQuranOverlay && !showHubBoardResult) {
                                adminActiveTab = 0
                            }
                            AnimatedContent(
                                targetState = adminActiveTab,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(130))
                                        .togetherWith(fadeOut(animationSpec = tween(100)))
                                },
                                label = "admin_tab_transition"
                            ) { activeTab ->
                                when (activeTab) {
                                    0 -> AdminDashboardScreen(
                                        viewModel = viewModel,
                                        onNavigateTab = { tabIndex -> adminActiveTab = tabIndex }
                                    )
                                    1 -> StudentAdmissionScreen(viewModel = viewModel)
                                    2 -> TeachersScreen(viewModel = viewModel)
                                    3 -> AttendanceManagementScreen(viewModel = viewModel)
                                    4 -> FeeChallanManagementScreen(viewModel = viewModel)
                                    5 -> FeeSabilillahScreen(viewModel = viewModel)
                                    6 -> QuranProgressReportsScreen(viewModel = viewModel)
                                    7 -> ClassesScreen(viewModel = viewModel)
                                    8 -> AnnouncementsScreen(viewModel = viewModel)
                                    9 -> PortalCredentialsScreen(viewModel = viewModel)
                                    10 -> ExamsManagementScreen(viewModel = viewModel)
                                    11 -> OnlineClassesManagementView(viewModel = viewModel)
                                    12 -> IslamicLibraryPortalScreen(
                                        portalSubtitle = "114 Surahs, 30 Paras, 22 Madni Qaida Lessons & Masnoon Duas",
                                        showHeroHeader = true,
                                        onBackClick = { adminActiveTab = 0 }
                                    )
                                    else -> AdminDashboardScreen(
                                        viewModel = viewModel,
                                        onNavigateTab = { tabIndex -> adminActiveTab = tabIndex }
                                    )
                                }
                            }
                        }
                    }

                    AppPortalState.TEACHER_APP -> {
                        if (currentUser.isAuthenticated && currentUser.role == UserRole.TEACHER) {
                            TeacherPortalMainScreen(viewModel = viewModel)
                        }
                    }

                    AppPortalState.PARENT_APP -> {
                        if (currentUser.isAuthenticated && currentUser.role == UserRole.PARENT) {
                            ParentPortalMainScreen(viewModel = viewModel)
                        }
                    }
                }
            }

            if (showPublicQuranOverlay) {
                BackHandler { showPublicQuranOverlay = false }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    IslamicLibraryPortalScreen(
                        portalSubtitle = "آف لائن قرآن مجید، مدنی قاعدہ اور مسنون دعائیں",
                        showHeroHeader = true,
                        onBackClick = { showPublicQuranOverlay = false }
                    )
                }
            } else if (showHubBoardResult) {
                BackHandler { showHubBoardResult = false }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BoardResultSearchScreen(
                        viewModel = viewModel,
                        onBackClick = { showHubBoardResult = false },
                        suggestedStudents = if (currentUser.isAuthenticated) allStudentsForLookup else emptyList()
                    )
                }
            }
        }

        if (showNotificationsSheet && currentUser.isAuthenticated) {
            NotificationsCenterSheet(
                notifications = notifications,
                unreadCount = unreadNotificationsCount,
                hasSystemNotificationPermission = hasNotificationPermission,
                onRequestSystemNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onMarkAsRead = { viewModel.markNotificationRead(it) },
                onMarkAllRead = { viewModel.markAllNotificationsRead() },
                onDismiss = { showNotificationsSheet = false },
                onTestNotificationClick = { viewModel.sendTestMobileNotification() }
            )
        }

        if (showSettingsSheet) {
            AppSettingsSheet(
                onDismiss = { showSettingsSheet = false },
                googleEmail = viewModel.firebaseEmail,
                activeAcademyId = activeAcademyId,
                onSwitchGoogleAccount = {
                    showSettingsSheet = false
                    onSwitchGoogleAccount()
                }
            )
        }
    }
}
