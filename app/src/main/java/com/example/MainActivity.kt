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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberPromoStart
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.LocalIsDarkTheme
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
import com.example.ui.components.AccountProfileAndPasswordDialog
import com.example.ui.components.AiIslamicQuizScreen
import com.example.ui.components.AppSettingsManager
import com.example.ui.components.AppSettingsSheet
import com.example.ui.components.AsmaUlHusnaScreen
import com.example.ui.components.BoardResultSearchScreen
import com.example.ui.components.HomeworkAndRecitationScreen
import com.example.ui.components.IslamicFlashesScreen
import com.example.ui.components.IslamicHomeScreen
import com.example.ui.components.IslamicLibraryPortalScreen
import com.example.ui.components.IslamicMasailScreen
import com.example.ui.components.NotificationsCenterSheet
import com.example.ui.components.OnlineAdmissionFlowScreen
import com.example.ui.components.OnlineAdmissionsAdminScreen
import com.example.ui.components.OnlineClassesManagementView
import com.example.ui.components.PortalSubScreenBackBar
import com.example.ui.components.PrayerCityAndMethodDialog
import com.example.ui.components.PublicChallanQrVerifierDialog
import com.example.ui.components.QiblaCompassScreen
import com.example.ui.components.RamzanTimetableScreen
import com.example.ui.components.DigitalTasbihScreen
import com.example.ui.parent.IslamicGamesScreen
import com.example.ui.parent.ParentPortalMainScreen
import com.example.ui.student.StudentPortalMainScreen
import com.example.ui.teacher.TeacherPortalMainScreen
import com.example.ui.theme.HafizQuranAcademyTheme
import com.example.util.AcademyNotificationHelper
import com.example.util.AzanAlertScheduler
import com.example.util.configureAppCheck
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
            androidx.compose.runtime.DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = androidx.activity.SystemBarStyle.dark(
                        android.graphics.Color.TRANSPARENT
                    ),
                    navigationBarStyle = if (darkTheme) {
                        androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        androidx.activity.SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
                onDispose {}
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
    val settingsManager = remember(context) { AppSettingsManager.getInstance(context) }

    // Landing destination is Islamic Home Page (Prayer Times, Azan, Tasbih, Qibla)
    var rootDestination by remember { mutableStateOf("HOME") } // HOME, QIBLA, TASBIH, QURAN, AI_QUIZ, GAMES, ASMA_HUSNA, PORTALS
    var showHomeSettings by remember { mutableStateOf(false) }
    var showCityPickerForQibla by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(350L)
        withContext(Dispatchers.IO) {
            runCatching { ResourcesCompat.getFont(context.applicationContext, R.font.jameel_noori_nastaleeq) }
            AzanAlertScheduler.ensureAzanChannel(context.applicationContext)
            AzanAlertScheduler.scheduleAzanAlerts(context.applicationContext, settingsManager)
        }
    }

    if (rootDestination != "PORTALS") {
        AnimatedContent(
            targetState = rootDestination,
            transitionSpec = {
                if (targetState == "HOME") {
                    (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { -it / 6 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { it / 6 })
                } else {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 5 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -it / 8 })
                }
            },
            label = "guest_root_transition"
        ) { dest ->
            when (dest) {
            "QIBLA" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    QiblaCompassScreen(
                        onBackClick = { rootDestination = "HOME" },
                        onOpenCityPicker = { showCityPickerForQibla = true },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "TASBIH" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DigitalTasbihScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "QURAN" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    IslamicLibraryPortalScreen(
                        portalSubtitle = "آف لائن قرآن مجید، مدنی قاعدہ اور مسنون دعائیں",
                        showHeroHeader = true,
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "AI_QUIZ" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AiIslamicQuizScreen(
                        viewModel = null,
                        isAdminOrTeacher = false,
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "GAMES" -> {
                BackHandler { rootDestination = "HOME" }
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) { innerPad ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPad)
                    ) {
                        PortalSubScreenBackBar(
                            title = "اسلامی بچوں کے کھیل • Islamic Games",
                            subtitle = "حروف، وضو، آیت اور قرآنی سوال گیمز",
                            onBack = { rootDestination = "HOME" }
                        )
                        IslamicGamesScreen(
                            selectedChild = null,
                            viewModel = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            "ASMA_HUSNA" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AsmaUlHusnaScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "FLASHES" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    IslamicFlashesScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "MASAIL" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    IslamicMasailScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "ADMISSION" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OnlineAdmissionFlowScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            "RAMZAN" -> {
                BackHandler { rootDestination = "HOME" }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RamzanTimetableScreen(
                        onBackClick = { rootDestination = "HOME" },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }
            }
            else -> {
                IslamicHomeScreen(
                    isGoogleSignedIn = activeFirebaseUser != null,
                    googleEmail = activeFirebaseUser?.email,
                    onOpenAcademyPortals = { rootDestination = "PORTALS" },
                    onOpenQibla = { rootDestination = "QIBLA" },
                    onOpenTasbih = { rootDestination = "TASBIH" },
                    onOpenOfflineQuran = { rootDestination = "QURAN" },
                    onOpenAiQuiz = { rootDestination = "AI_QUIZ" },
                    onOpenGames = { rootDestination = "GAMES" },
                    onOpenAsmaUlHusna = { rootDestination = "ASMA_HUSNA" },
                    onOpenFlashes = { rootDestination = "FLASHES" },
                    onOpenMasail = { rootDestination = "MASAIL" },
                    onOpenAdmissionForm = { rootDestination = "ADMISSION" },
                    onOpenRamzanTimetable = { rootDestination = "RAMZAN" },
                    onOpenSettings = { showHomeSettings = true }
                )
            }
        }
        }
        if (showHomeSettings) {
            AppSettingsSheet(
                onDismiss = { showHomeSettings = false },
                googleEmail = activeFirebaseUser?.email,
                activeAcademyId = null,
                onContinueWithGoogle = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            android.widget.Toast.makeText(
                                context,
                                "Google account synced!",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        onAuthError = { msg ->
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                        }
                    )
                }
            )
        }
        if (showCityPickerForQibla) {
            PrayerCityAndMethodDialog(
                settings = settingsManager,
                onDismiss = {
                    AzanAlertScheduler.scheduleAzanAlerts(context, settingsManager)
                    showCityPickerForQibla = false
                }
            )
        }
        return
    }

    var showGateQrVerifier by remember { mutableStateOf(false) }
    var showGateSettings by remember { mutableStateOf(false) }

    if (activeFirebaseUser == null) {
        BackHandler {
            rootDestination = "HOME"
        }
        GoogleSignInGateScreen(
            onAuthSuccess = {},
            onOpenQrVerifier = { showGateQrVerifier = true },
            onOpenSettings = { showGateSettings = true },
            onOpenIslamicHome = { rootDestination = "HOME" },
            onOpenAdmissionForm = { rootDestination = "ADMISSION" }
        )
        if (showGateQrVerifier) {
            PublicChallanQrVerifierDialog(
                onDismiss = { showGateQrVerifier = false }
            )
        }
        if (showGateSettings) {
            AppSettingsSheet(
                onDismiss = { showGateSettings = false },
                googleEmail = null,
                activeAcademyId = null,
                onContinueWithGoogle = {
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {},
                        onAuthError = { msg ->
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                        }
                    )
                }
            )
        }
    } else {
        LaunchedEffect(activeFirebaseUser.uid) {
            showGateQrVerifier = false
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
            },
            onReturnToIslamicHome = {
                rootDestination = "HOME"
            },
            onOpenAdmissionForm = {
                rootDestination = "ADMISSION"
            }
        )
    }
}

@Composable
fun AcademyApp(
    viewModel: AcademyViewModel,
    onSwitchGoogleAccount: () -> Unit = {},
    onReturnToIslamicHome: () -> Unit = {},
    onOpenAdmissionForm: () -> Unit = {}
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
    val academySettingsState by viewModel.academySettings.collectAsStateWithLifecycle()
    val allStudentsForLookup by viewModel.students.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val settingsManager = remember(context) { AppSettingsManager.getInstance(context) }
    val authorizedAdminEmails by settingsManager.authorizedAdminEmails.collectAsStateWithLifecycle()

    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAdminAcademyProfileDialog by remember { mutableStateOf(false) }
    var showAccountProfileDialog by remember { mutableStateOf(false) }
    var showHubQrVerifier by remember { mutableStateOf(false) }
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
        enabled = !showHubBoardResult && when (portalState) {
            AppPortalState.ADMIN_APP -> adminActiveTab != 0
            AppPortalState.ADMIN_LOGIN,
            AppPortalState.TEACHER_LOGIN,
            AppPortalState.PARENT_LOGIN,
            AppPortalState.STUDENT_LOGIN -> lockedPortalRole == null
            else -> false
        }
    ) {
        when (portalState) {
            AppPortalState.ADMIN_APP -> {
                adminActiveTab = 0
            }
            AppPortalState.ADMIN_LOGIN,
            AppPortalState.TEACHER_LOGIN,
            AppPortalState.PARENT_LOGIN,
            AppPortalState.STUDENT_LOGIN -> {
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
            if (!showHubBoardResult &&
                portalState in listOf(
                    AppPortalState.ADMIN_APP,
                    AppPortalState.TEACHER_APP,
                    AppPortalState.PARENT_APP,
                    AppPortalState.STUDENT_APP
                )
            ) {
                AcademyTopAppBar(
                    title = when (portalState) {
                        AppPortalState.ADMIN_APP -> "HQA Admin App • نظامت"
                        AppPortalState.TEACHER_APP -> "HQA Teacher App • اساتذہ"
                        AppPortalState.PARENT_APP -> "HQA Parent App • والدین"
                        AppPortalState.STUDENT_APP -> "HQA Student App • طلباء"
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
                    onProfileClick = { showAccountProfileDialog = true },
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
            if (!showHubBoardResult &&
                portalState == AppPortalState.ADMIN_APP && currentUser.role == UserRole.ADMIN
            ) {
                val isDarkBar = LocalIsDarkTheme.current
                val navItems = listOf(
                    Triple(0, "Home", Icons.Default.Dashboard to "nav_dashboard"),
                    Triple(1, "Students", Icons.Default.People to "nav_admissions"),
                    Triple(20, "Banners", Icons.Default.ViewCarousel to "nav_banners"),
                    Triple(4, "Challans", Icons.AutoMirrored.Filled.ReceiptLong to "nav_fees"),
                    Triple(5, "FS", Icons.Default.VolunteerActivism to "nav_fs"),
                    Triple(9, "Logins", Icons.Default.Key to "nav_credentials")
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = if (isDarkBar) DeepTealCard else Color.White,
                        shadowElevation = 10.dp,
                        border = BorderStroke(
                            1.dp,
                            if (isDarkBar) DeepTealMuted else Color(0xFFD5E3E3)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navItems.forEach { (tabId, label, iconAndTag) ->
                                val (icon, tag) = iconAndTag
                                val isSelected = adminActiveTab == tabId
                                val pillBg = if (isSelected) {
                                    if (isDarkBar) AmberPromoStart else DeepTealHeroEnd
                                } else Color.Transparent
                                val tint = if (isSelected) {
                                    if (isDarkBar) DeepTealHeroStart else Color.White
                                } else {
                                    if (isDarkBar) Color(0xFF9AC0BE) else Color(0xFF557070)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(pillBg)
                                        .clickable { adminActiveTab = tabId }
                                        .padding(vertical = 7.dp, horizontal = 4.dp)
                                        .testTag(tag),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 9.5.sp
                                        ),
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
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
                        BackHandler(enabled = !showHubBoardResult) {
                            onReturnToIslamicHome()
                        }
                        PortalSelectionHubScreen(
                            viewModel = viewModel,
                            onSelectPortal = { chosenState, lockToSinglePortal ->
                                viewModel.openPortal(chosenState, lockToSinglePortal)
                            },
                            onSwitchGoogleAccount = onSwitchGoogleAccount,
                            onOpenQrVerifier = { showHubQrVerifier = true },
                            onOpenBoardResultSearch = {
                                viewModel.resetBoardResultLookup()
                                showHubBoardResult = true
                            },
                            onOpenSettings = { showSettingsSheet = true },
                            onOpenIslamicHome = onReturnToIslamicHome,
                            onOpenAdmissionForm = onOpenAdmissionForm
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

                    AppPortalState.STUDENT_LOGIN -> {
                        StudentLoginScreen(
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
                        val isAdminEmailAllowed = remember(viewModel.firebaseEmail, authorizedAdminEmails) {
                            settingsManager.isAuthorizedAdminEmail(viewModel.firebaseEmail)
                        }
                        if (currentUser.isAuthenticated && currentUser.role == UserRole.ADMIN && isAdminEmailAllowed) {
                            BackHandler(enabled = adminActiveTab != 0 && !showHubBoardResult) {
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
                                    13 -> CoursesAndBranchesScreen(viewModel = viewModel)
                                    14 -> HifazManagementScreen(viewModel = viewModel)
                                    15 -> TimetableManagementScreen(viewModel = viewModel)
                                    16 -> ReportsAndAnalyticsScreen(viewModel = viewModel)
                                    17 -> AcademyEnterpriseHubScreen(viewModel = viewModel)
                                    18 -> HomeworkAndRecitationScreen(
                                        viewModel = viewModel,
                                        isTeacherOrAdmin = true
                                    )
                                    19 -> OnlineAdmissionsAdminScreen(
                                        viewModel = viewModel
                                    )
                                    20 -> com.example.ui.admin.HomeBannerAdminScreen()
                                    else -> AdminDashboardScreen(
                                        viewModel = viewModel,
                                        onNavigateTab = { tabIndex -> adminActiveTab = tabIndex }
                                    )
                                }
                            }
                        } else if (!isAdminEmailAllowed) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GppBad,
                                            contentDescription = "Access Denied",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "Admin Access Denied",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Only emails approved by the Academy Owner can access the Admin Portal.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = onSwitchGoogleAccount,
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Switch Account", fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { viewModel.logout() },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Back to Portals", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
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

                    AppPortalState.STUDENT_APP -> {
                        if (currentUser.isAuthenticated && currentUser.role == UserRole.STUDENT) {
                            StudentPortalMainScreen(viewModel = viewModel)
                        }
                    }
                }
            }

            if (showHubBoardResult) {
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

        if (showHubQrVerifier) {
            PublicChallanQrVerifierDialog(
                onDismiss = { showHubQrVerifier = false }
            )
        }

        if (showAccountProfileDialog && currentUser.isAuthenticated) {
            AccountProfileAndPasswordDialog(
                currentUser = currentUser,
                googleEmail = viewModel.firebaseEmail,
                activeAcademyId = activeAcademyId,
                onChangeOwnPassword = { currentPwd, newPwd, onResult ->
                    viewModel.changeOwnPassword(currentPwd, newPwd, onResult)
                },
                onDismiss = { showAccountProfileDialog = false }
            )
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
            val canEditAcademyProfile = currentUser.isAuthenticated && currentUser.role == UserRole.ADMIN
            AppSettingsSheet(
                onDismiss = { showSettingsSheet = false },
                googleEmail = viewModel.firebaseEmail,
                activeAcademyId = activeAcademyId,
                isAdmin = canEditAcademyProfile,
                onOpenAcademyProfileSettings = if (canEditAcademyProfile) {
                    { showAdminAcademyProfileDialog = true }
                } else null,
                onSwitchGoogleAccount = {
                    showSettingsSheet = false
                    onSwitchGoogleAccount()
                }
            )
        }

        if (showAdminAcademyProfileDialog && currentUser.isAuthenticated && currentUser.role == UserRole.ADMIN) {
            AcademyPaymentSettingsDialog(
                initialSettings = academySettingsState,
                onDismiss = { showAdminAcademyProfileDialog = false },
                onSave = { updated, onDone ->
                    viewModel.saveAcademySettings(updated) { ok, err ->
                        onDone(ok, err)
                        if (ok) showAdminAcademyProfileDialog = false
                    }
                }
            )
        }
    }
}
