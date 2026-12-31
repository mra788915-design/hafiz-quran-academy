package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.parent.IslamicGamesScreen
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.AmberPromoEnd
import com.example.ui.theme.AmberPromoMid
import com.example.ui.theme.AmberPromoStart
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealSurface
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LightAntiqueGold
import com.example.ui.theme.LightEmeraldHeroAccent
import com.example.ui.theme.LightEmeraldHeroEnd
import com.example.ui.theme.LightEmeraldHeroStart
import com.example.ui.theme.LightHairline
import com.example.ui.theme.LightPrimaryEmerald
import com.example.ui.theme.LightTasbihBgStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.WarmAlabasterBg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.AsrJuristic
import com.example.util.AzanAlertScheduler
import com.example.util.IslamicPrayerEngine
import com.example.util.PrayerCalculationMethod
import com.example.util.PrayerSlotTime
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HomeGridFeature(
    val label: String,
    val urduLabel: String,
    val icon: ImageVector,
    val iconColor: Color,
    val tintColor: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun IslamicHomeScreen(
    isGoogleSignedIn: Boolean,
    googleEmail: String?,
    onOpenAcademyPortals: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenOfflineQuran: () -> Unit,
    onOpenAiQuiz: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenAsmaUlHusna: () -> Unit = {},
    onOpenFlashes: () -> Unit = {},
    onOpenMasail: () -> Unit = {},
    onOpenAdmissionForm: () -> Unit = {},
    onOpenRamzanTimetable: () -> Unit = {},
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = remember(context) { AppSettingsManager.getInstance(context) }

    // 0 = Home, 1 = Flashes, 2 = Quran/Dua, 3 = Masail, 4 = Tasbih
    var activeHomeTab by remember { mutableIntStateOf(0) }
    var showCityDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = activeHomeTab != 0) {
        activeHomeTab = 0
    }

    val isDark = LocalIsDarkTheme.current
    val rootBg = if (isDark) MaterialTheme.colorScheme.background else WarmAlabasterBg

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = rootBg,
        bottomBar = {
            FloatingRoundedHomeBottomBar(
                activeTab = activeHomeTab,
                onSelectTab = { activeHomeTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            AnimatedContent(
                targetState = activeHomeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
                },
                label = "home_tab_anim",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            IslamicFlashesScreen(
                                onBackClick = { activeHomeTab = 0 },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            IslamicLibraryPortalScreen(
                                portalSubtitle = "آف لائن قرآن مجید، مدنی قاعدہ اور مسنون دعائیں",
                                showHeroHeader = true,
                                onBackClick = { activeHomeTab = 0 },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    3 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            IslamicMasailScreen(
                                onBackClick = { activeHomeTab = 0 },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    4 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (isDark) DeepTealHeroStart else LightTasbihBgStart)
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            DigitalTasbihScreen(
                                onBackClick = { activeHomeTab = 0 },
                                showHeaderBar = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    else -> {
                        ReferenceIslamicDashboardTab(
                            settings = settings,
                            isGoogleSignedIn = isGoogleSignedIn,
                            onOpenAcademyPortals = onOpenAcademyPortals,
                            onOpenSettings = onOpenSettings,
                            onOpenCityPicker = { showCityDialog = true },
                            onOpenTasbih = { activeHomeTab = 4 },
                            onOpenMasail = { activeHomeTab = 3 },
                            onOpenQuranAndDua = { activeHomeTab = 2 },
                            onOpenFlashes = { activeHomeTab = 1 },
                            onOpenAsmaUlHusna = onOpenAsmaUlHusna,
                            onOpenQibla = onOpenQibla,
                            onOpenAiQuiz = onOpenAiQuiz,
                            onOpenGames = onOpenGames,
                            onOpenAdmissionForm = onOpenAdmissionForm,
                            onOpenRamzanTimetable = onOpenRamzanTimetable
                        )
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        PrayerCityAndMethodDialog(
            settings = settings,
            onDismiss = {
                AzanAlertScheduler.scheduleAzanAlerts(context, settings)
                showCityDialog = false
            }
        )
    }
}

@Composable
private fun FloatingRoundedHomeBottomBar(
    activeTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = if (isDark) DeepTealSurface else Color.White,
        shadowElevation = if (isDark) 12.dp else 10.dp,
        tonalElevation = if (isDark) 4.dp else 2.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.08f) else LightHairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                Triple(0, "Home", Icons.Default.Home) to "home_nav_prayers",
                Triple(1, "Flashes", Icons.Default.AutoAwesome) to "home_nav_flashes",
                Triple(2, "Quran", Icons.AutoMirrored.Filled.MenuBook) to "home_nav_quran",
                Triple(3, "Masail", Icons.Default.MenuBook) to "home_nav_masail",
                Triple(4, "Tasbih", Icons.Default.TouchApp) to "home_nav_tasbih"
            )
            items.forEach { (meta, tag) ->
                val (idx, label, icon) = meta
                val selected = activeTab == idx
                val pillColor by animateColorAsState(
                    targetValue = if (selected) AmberCounterGlow else Color.Transparent,
                    animationSpec = tween(220),
                    label = "home_nav_pill_$idx"
                )
                val contentTint by animateColorAsState(
                    targetValue = when {
                        selected -> if (isDark) DeepTealHeroStart else LightPrimaryEmerald
                        isDark -> Color.White.copy(alpha = 0.72f)
                        else -> Color(0xFF47605C)
                    },
                    animationSpec = tween(200),
                    label = "home_nav_tint_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillColor)
                        .premiumBounceClickable(
                            pressedScale = 0.92f,
                            haptic = true,
                            rippleColor = AmberCounterGlow,
                            onClick = { onSelectTab(idx) }
                        )
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = contentTint,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            color = contentTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(DeepTealHeroStart.copy(alpha = 0.8f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceIslamicDashboardTab(
    settings: AppSettingsManager,
    isGoogleSignedIn: Boolean,
    onOpenAcademyPortals: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenMasail: () -> Unit,
    onOpenQuranAndDua: () -> Unit,
    onOpenFlashes: () -> Unit,
    onOpenAsmaUlHusna: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAiQuiz: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenAdmissionForm: () -> Unit = {},
    onOpenRamzanTimetable: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val cityName by settings.prayerCityName.collectAsStateWithLifecycle()
    val lat by settings.prayerLatitude.collectAsStateWithLifecycle()
    val lon by settings.prayerLongitude.collectAsStateWithLifecycle()
    val tz by settings.prayerTimezoneHours.collectAsStateWithLifecycle()
    val method by settings.prayerMethod.collectAsStateWithLifecycle()
    val asrJuristic by settings.asrJuristic.collectAsStateWithLifecycle()
    val azanMasterEnabled by settings.azanMasterEnabled.collectAsStateWithLifecycle()
    val autoSilentEnabled by settings.autoSilentEnabled.collectAsStateWithLifecycle()
    val isNamazSilentActive by settings.isNamazSilentActive.collectAsStateWithLifecycle()
    val delayMin by settings.autoSilentDelayMinutes.collectAsStateWithLifecycle()
    val durationMin by settings.autoSilentDurationMinutes.collectAsStateWithLifecycle()
    val isAzanPlaying by AzanAlertScheduler.isAzanPlaying.collectAsStateWithLifecycle()
    val nowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }

    val prayerResult = remember(cityName, lat, lon, tz, method, asrJuristic, nowMillis / 60_000L) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        IslamicPrayerEngine.calculatePrayerTimes(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            latitude = lat,
            longitude = lon,
            timezoneOffsetHours = tz ?: (java.util.TimeZone.getDefault().getOffset(nowMillis) / 3_600_000.0),
            cityName = cityName,
            method = method,
            asrJuristic = asrJuristic
        )
    }

    val nextPrayerKey = remember(prayerResult, nowMillis) {
        val ordered = prayerResult.slots.filter { it.isAzanEligible }
        ordered.firstOrNull { it.timeMillis > nowMillis }?.key ?: ordered.firstOrNull()?.key ?: "FAJR"
    }
    val gregorianDateStr = remember(nowMillis) {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date(nowMillis))
    }

    val bannerStore = remember(context) { com.example.data.local.HomeBannerStore.getInstance(context) }
    val allConfiguredBanners by bannerStore.banners.collectAsStateWithLifecycle()
    val bannerAutoScrollEnabled by bannerStore.autoScrollEnabled.collectAsStateWithLifecycle()
    val bannerAutoScrollSeconds by bannerStore.autoScrollSeconds.collectAsStateWithLifecycle()
    val heroSlides = remember(allConfiguredBanners) {
        allConfiguredBanners.filter { it.isEnabled }.sortedBy { it.sortOrder }
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size.coerceAtLeast(1) })
    LaunchedEffect(heroSlides.size, bannerAutoScrollEnabled, bannerAutoScrollSeconds) {
        if (!bannerAutoScrollEnabled || heroSlides.size <= 1) return@LaunchedEffect
        val intervalMs = bannerAutoScrollSeconds.coerceIn(2, 15) * 1000L
        while (true) {
            delay(intervalMs)
            val count = heroSlides.size
            if (count > 1) {
                val next = (pagerState.currentPage + 1) % count
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val gridFeatures = remember {
        listOf(
            HomeGridFeature("Tasbih", "تسبیح", Icons.Default.TouchApp, Color(0xFFF59E0B), Color(0xFFFEF3C7), "home_open_tasbih_btn", onOpenTasbih),
            HomeGridFeature("Masail", "مسائل", Icons.Default.MenuBook, Color(0xFF10B981), Color(0xFFD1FAE5), "home_open_masail_btn", onOpenMasail),
            HomeGridFeature("Dua", "دعائیں", Icons.Default.VolunteerActivism, Color(0xFF6366F1), Color(0xFFE0E7FF), "home_open_dua_btn", onOpenQuranAndDua),
            HomeGridFeature("Al-Quran", "قرآن", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF0F766E), Color(0xFFCCFBF1), "home_open_quran_btn", onOpenQuranAndDua),
            HomeGridFeature("Flashes", "فلیشز", Icons.Default.AutoAwesome, Color(0xFF0EA5E9), Color(0xFFE0F2FE), "home_open_flashes_btn", onOpenFlashes),
            HomeGridFeature("Asma", "اسماء", Icons.Default.Stars, Color(0xFFD97706), Color(0xFFFFEDD5), "home_open_asma_btn", onOpenAsmaUlHusna)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Curved Deep-Teal Header + Overlapping Amber Hero Banner (Matching Reference Image 1)
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Deep Teal Header Backdrop
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(238.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(DeepTealHeroStart, DeepTealHeroEnd)
                                } else {
                                    listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd)
                                }
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.05f),
                            radius = size.width * 0.45f,
                            center = Offset(size.width * 0.92f, size.height * 0.15f)
                        )
                        drawCircle(
                            color = AmberCounterGlow.copy(alpha = 0.06f),
                            radius = size.width * 0.30f,
                            center = Offset(size.width * 0.08f, size.height * 0.80f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Greeting Bar with NEW Hafiz Quran Academy Logo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0D1F35),
                                border = BorderStroke(1.5.dp, GoldChampagne),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.hafiz_academy_logo),
                                    contentDescription = "Hafiz Quran Academy",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Assalamu Alaikum!",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Hafiz Quran Academy",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = GoldChampagne,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onOpenAcademyPortals() }
                                    .testTag("home_open_portals_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isGoogleSignedIn) Icons.Default.School else Icons.Default.Login,
                                        contentDescription = "Portals",
                                        tint = GoldChampagne,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Portals",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_settings_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    if (heroSlides.isNotEmpty()) {
                        // Swipeable Admin-Managed Hero Banner Carousel with 3D Depth Parallax & Specular Sheen
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_hero_banner_pager")
                        ) { page ->
                            val slide = heroSlides.getOrNull(page) ?: return@HorizontalPager
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                            val cardScale = 1f - (pageOffset * 0.055f).coerceIn(0f, 0.06f)
                            val cardAlpha = 1f - (pageOffset * 0.28f).coerceIn(0f, 0.30f)

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                shadowElevation = 9.dp,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                        alpha = cardAlpha
                                    }
                                    .clip(RoundedCornerShape(24.dp))
                                    .premiumBounceClickable(
                                        pressedScale = 0.97f,
                                        haptic = true,
                                        rippleColor = DeepTealHeroStart,
                                        onClick = {
                                            when (slide.actionType) {
                                                com.example.data.local.BannerActionType.ADMISSION -> onOpenAdmissionForm()
                                                com.example.data.local.BannerActionType.TASBIH -> onOpenTasbih()
                                                com.example.data.local.BannerActionType.FLASHES -> onOpenFlashes()
                                                com.example.data.local.BannerActionType.RAMZAN -> onOpenRamzanTimetable()
                                                com.example.data.local.BannerActionType.MASAIL -> onOpenMasail()
                                                com.example.data.local.BannerActionType.QURAN -> onOpenQuranAndDua()
                                                com.example.data.local.BannerActionType.ASMA -> onOpenAsmaUlHusna()
                                                com.example.data.local.BannerActionType.QIBLA -> onOpenQibla()
                                                com.example.data.local.BannerActionType.QUIZ -> onOpenAiQuiz()
                                                com.example.data.local.BannerActionType.PORTALS -> onOpenAcademyPortals()
                                                com.example.data.local.BannerActionType.WHATSAPP -> {
                                                    val targetDigits = com.example.data.local.OnlineAdmissionStore.formatWhatsappDigits(
                                                        slide.actionTarget.ifBlank { com.example.data.local.OnlineAdmissionStore.DEFAULT_ACADEMY_WHATSAPP }
                                                    )
                                                    val msg = java.net.URLEncoder.encode(
                                                        "Assalamu Alaikum! Inquiry regarding: ${slide.title.replace("\n", " ")}",
                                                        "UTF-8"
                                                    )
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/$targetDigits?text=$msg"))
                                                        )
                                                    }
                                                }
                                                com.example.data.local.BannerActionType.URL -> {
                                                    val rawUrl = slide.actionTarget.trim()
                                                    val safeUrl = when {
                                                        rawUrl.startsWith("https://", ignoreCase = true) ||
                                                            rawUrl.startsWith("http://", ignoreCase = true) -> rawUrl
                                                        rawUrl.isNotBlank() -> "https://$rawUrl"
                                                        else -> ""
                                                    }
                                                    if (safeUrl.isNotBlank()) {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(safeUrl)))
                                                        }
                                                    }
                                                }
                                                com.example.data.local.BannerActionType.NONE -> Unit
                                            }
                                        }
                                    )
                            ) {
                                com.example.ui.admin.HomeBannerVisualCard(banner = slide, showShimmer = true)
                            }
                        }

                        // Smooth Animated Page Indicator Dots
                        if (heroSlides.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(heroSlides.size) { index ->
                                    val selected = pagerState.currentPage == index
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (selected) 22.dp else 6.dp,
                                        animationSpec = tween(260),
                                        label = "hero_dot_w_$index"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = if (selected) DeepTealHeroEnd else Color(0xFFB0BEC5),
                                        animationSpec = tween(260),
                                        label = "hero_dot_c_$index"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .height(5.5.dp)
                                            .width(dotWidth)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Elevated Crisp White 3×2 Feature Grid (Matching Reference Image 1!)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE7EEEE))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    gridFeatures.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { feat ->
                                ReferenceHomeTile(
                                    feature = feat,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Compact Secondary Strip for Qibla, Quizzes, Games, Academy Portals
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        QuickMiniPill("Qibla", Icons.Default.Explore, "home_open_qibla_btn", onOpenQibla)
                        QuickMiniPill("Ramzan", Icons.Default.NightsStay, "home_open_ramzan_btn", onOpenRamzanTimetable)
                        QuickMiniPill("Quiz", Icons.Default.Quiz, "home_open_quiz_btn", onOpenAiQuiz)
                        QuickMiniPill("Games", Icons.Default.SportsEsports, "home_open_games_btn", onOpenGames)
                        QuickMiniPill("Student", Icons.Default.School, "home_open_student_portal_btn", onOpenAcademyPortals)
                    }
                }
            }
        }

        // 2B. Compact Online Admission Banner (Accessible without login)
        item {
            PremiumEntranceContainer(delayMillis = 90) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.1.dp, GoldChampagne.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .premiumBounceClickable(
                            pressedScale = 0.97f,
                            haptic = true,
                            rippleColor = GoldChampagne,
                            onClick = onOpenAdmissionForm
                        )
                        .testTag("home_online_admission_banner")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.horizontalGradient(listOf(DeepTealHeroStart, DeepTealHeroEnd))
                            )
                    ) {
                        PremiumShimmerSheenOverlay(
                            tint = GoldChampagne,
                            maxAlpha = 0.14f,
                            durationMillis = 3900,
                            modifier = Modifier.matchParentSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    AmberCounterGlow.copy(alpha = 0.35f),
                                                    AmberCounterGlow.copy(alpha = 0.12f)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HowToReg,
                                        contentDescription = "Online Admission",
                                        tint = GoldChampagne,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Apply for Online Admission",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "آن لائن داخلہ • Qaida, Nazra, Hifz & Tajweed",
                                        fontFamily = JameelNooriNastaleeqFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = GoldChampagne,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = AmberCounterGlow,
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = "Enroll",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DeepTealHeroStart,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Dark-Teal Hanging-Lantern Namaz Timings Showcase Card (Matching Reference Image 1!)
        item {
            HangingLanternNamazCard(
                cityName = cityName,
                hijriDate = prayerResult.hijriDate,
                gregorianDate = gregorianDateStr,
                slots = prayerResult.slots.filter { it.isAzanEligible },
                sunrise = prayerResult.slotByKey("SUNRISE")?.formattedTime ?: "--:--",
                sunset = prayerResult.slotByKey("MAGHRIB")?.formattedTime ?: "--:--",
                nextPrayerKey = nextPrayerKey,
                azanMasterEnabled = azanMasterEnabled,
                autoSilentEnabled = autoSilentEnabled,
                isNamazSilentActive = isNamazSilentActive,
                isAzanPlaying = isAzanPlaying,
                delayMin = delayMin,
                durationMin = durationMin,
                onOpenCityPicker = onOpenCityPicker,
                onToggleAzan = {
                    val next = !azanMasterEnabled
                    settings.setAzanMasterEnabled(next)
                    if (next) {
                        AzanAlertScheduler.scheduleAzanAlerts(context, settings)
                        Toast.makeText(context, "Azan Alerts ON", Toast.LENGTH_SHORT).show()
                    }
                },
                onToggleAutoSilent = {
                    val hasDnd = AzanAlertScheduler.hasDndPolicyAccess(context)
                    if (!autoSilentEnabled && !hasDnd) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        }
                        Toast.makeText(context, "Allow Do Not Disturb access for Auto-Silent", Toast.LENGTH_LONG).show()
                    } else {
                        val next = !autoSilentEnabled
                        settings.setAutoSilentEnabled(next)
                        AzanAlertScheduler.scheduleAzanAlerts(context, settings)
                        Toast.makeText(
                            context,
                            if (next) "Auto-Silent ON (${delayMin}m after Azan → ${durationMin}m)" else "Auto-Silent OFF",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onTestOrStopAzan = {
                    if (isAzanPlaying) {
                        AzanAlertScheduler.stopAzanChime()
                    } else {
                        AzanAlertScheduler.playAzanCall(context, "FAJR")
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 4. Islam-360-Inspired Islamic Flashes Carousel Strip (Directly on Home Page!)
        item {
            HomeIslamicFlashesStrip(
                onOpenAllFlashes = onOpenFlashes,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // 5. Daily Quranic Verse / Hadith Reflection Card (KFGQPC Uthmanic + Bold Nastaleeq)
        item {
            val dailyReflection = remember(nowMillis / 86_400_000L) {
                IslamicPrayerEngine.getDailyReflection(nowMillis)
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, DeepTealHeroEnd.copy(alpha = 0.14f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PremiumSectionHeader(
                        titleEn = "Daily Reflection",
                        titleUr = "آج کی آیت / نصیحت",
                        accentColor = DeepTealHeroEnd,
                        trailing = {
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${dailyReflection.arabic}\n\n${dailyReflection.urduTranslation}\n${dailyReflection.englishTranslation}\n(${dailyReflection.reference})\n\n— Hafiz Quran Academy"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Daily Verse"))
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = DeepTealHeroEnd, modifier = Modifier.size(19.dp))
                            }
                        }
                    )
                    PremiumGoldAccentRule(height = 1.dp, alpha = 0.45f)
                    Text(
                        text = dailyReflection.arabic,
                        fontFamily = QuranArabicFontFamily,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontSize = 24.sp,
                        lineHeight = 44.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = dailyReflection.urduTranslation,
                        fontFamily = JameelNooriNastaleeqFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 28.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${dailyReflection.englishTranslation} (${dailyReflection.reference})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceHomeTile(
    feature: HomeGridFeature,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .premiumBounceClickable(
                pressedScale = 0.93f,
                haptic = true,
                rippleColor = feature.iconColor,
                onClick = feature.onClick
            )
            .testTag(feature.testTag),
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) DeepTealCard.copy(alpha = 0.55f) else Color(0xFFF9FBFB),
        border = BorderStroke(
            1.dp,
            if (isDark) feature.iconColor.copy(alpha = 0.25f) else feature.iconColor.copy(alpha = 0.14f)
        ),
        shadowElevation = if (isDark) 2.dp else 1.5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = if (isDark) {
                                listOf(feature.iconColor.copy(alpha = 0.34f), feature.iconColor.copy(alpha = 0.12f))
                            } else {
                                listOf(feature.tintColor, feature.tintColor.copy(alpha = 0.55f))
                            }
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = feature.label,
                    tint = feature.iconColor,
                    modifier = Modifier.size(23.dp)
                )
            }
            Text(
                text = feature.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = feature.urduLabel,
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickMiniPill(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .premiumBounceClickable(
                pressedScale = 0.90f,
                haptic = true,
                rippleColor = DeepTealHeroEnd,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = DeepTealHeroEnd,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HangingLanternNamazCard(
    cityName: String,
    hijriDate: String,
    gregorianDate: String,
    slots: List<PrayerSlotTime>,
    sunrise: String,
    sunset: String,
    nextPrayerKey: String,
    azanMasterEnabled: Boolean,
    autoSilentEnabled: Boolean,
    isNamazSilentActive: Boolean,
    isAzanPlaying: Boolean,
    delayMin: Int,
    durationMin: Int,
    onOpenCityPicker: () -> Unit,
    onToggleAzan: () -> Unit,
    onToggleAutoSilent: () -> Unit,
    onTestOrStopAzan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lanternPulse = rememberInfiniteTransition(label = "lantern_glow")
    val lanternGlowAlpha by lanternPulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lantern_glow_alpha"
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.28f)),
        shadowElevation = 9.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (LocalIsDarkTheme.current) {
                            listOf(DeepTealHeroStart, DeepTealHeroEnd, Color(0xFF0A393A))
                        } else {
                            listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd, LightEmeraldHeroAccent)
                        }
                    )
                )
        ) {
            // Subtle Hanging Lanterns Artwork with Warm Animated Glow on Canvas
            Canvas(modifier = Modifier.matchParentSize()) {
                val lanternGold = Color(0xFFFBBF24).copy(alpha = 0.9f)
                val cordColor = Color.White.copy(alpha = 0.28f)
                val leftX = 28.dp.toPx()
                val rightX = size.width - 28.dp.toPx()
                // Ambient radial glow behind lanterns
                drawCircle(
                    color = AmberCounterGlow.copy(alpha = lanternGlowAlpha * 0.45f),
                    radius = 28.dp.toPx(),
                    center = Offset(leftX, 46.dp.toPx())
                )
                drawCircle(
                    color = AmberCounterGlow.copy(alpha = lanternGlowAlpha * 0.45f),
                    radius = 32.dp.toPx(),
                    center = Offset(rightX, 58.dp.toPx())
                )
                drawLine(cordColor, Offset(leftX, 0f), Offset(leftX, 34.dp.toPx()), strokeWidth = 2f)
                drawRoundRect(lanternGold, Offset(leftX - 8.dp.toPx(), 34.dp.toPx()), Size(16.dp.toPx(), 24.dp.toPx()), CornerRadius(6f, 6f))
                drawLine(cordColor, Offset(rightX, 0f), Offset(rightX, 46.dp.toPx()), strokeWidth = 2f)
                drawRoundRect(lanternGold, Offset(rightX - 9.dp.toPx(), 46.dp.toPx()), Size(18.dp.toPx(), 26.dp.toPx()), CornerRadius(6f, 6f))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Clickable City Picker Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOpenCityPicker() }
                        .testTag("home_city_picker_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = AmberCounterGlow, modifier = Modifier.size(15.dp))
                        Text(
                            text = cityName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Namaz Timings • اوقاتِ نماز",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White
                    )
                    Text(
                        text = "$hijriDate  •  $gregorianDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldChampagne,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 5 Bordered Prayer Tiles Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEach { slot ->
                        val isNext = slot.key == nextPrayerKey
                        val parts = slot.formattedTime.split(" ")
                        val timeCore = parts.firstOrNull() ?: slot.formattedTime
                        val amPm = parts.getOrNull(1) ?: ""
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isNext) AmberCounterGlow else Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                width = if (isNext) 1.5.dp else 1.dp,
                                color = if (isNext) Color(0xFFFFE082) else Color.White.copy(alpha = 0.24f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = timeCore,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 12.sp),
                                    color = if (isNext) DeepTealHeroStart else Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = amPm,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (isNext) DeepTealHeroStart.copy(alpha = 0.8f) else GoldChampagne
                                )
                                Icon(
                                    imageVector = prayerIcon(slot.key),
                                    contentDescription = slot.displayName,
                                    tint = if (isNext) DeepTealHeroStart else GoldChampagne,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = slot.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = if (isNext) DeepTealHeroStart else Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Sunrise / Sunset + Quick Azan & Silent Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sunrise $sunrise",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Text(
                        text = "Sunset $sunset",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (azanMasterEnabled) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleAzan() }
                            .testTag("home_azan_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (azanMasterEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (azanMasterEnabled) AmberCounterGlow else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (azanMasterEnabled) "Azan ON" else "Azan OFF",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (autoSilentEnabled || isNamazSilentActive) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleAutoSilent() }
                            .testTag("home_silent_toggle_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (autoSilentEnabled) Icons.Default.DoNotDisturbOn else Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = if (autoSilentEnabled) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isNamazSilentActive) "Silent Now" else if (autoSilentEnabled) "Silent ON" else "Auto-Silent",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAzanPlaying) Color(0xFFDC2626) else AmberCounterGlow,
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTestOrStopAzan() }
                            .testTag("home_test_azan_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isAzanPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = "Test Azan",
                                tint = if (isAzanPlaying) Color.White else DeepTealHeroStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAzanPlaying) "Stop" else "Azan",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isAzanPlaying) Color.White else DeepTealHeroStart
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun prayerIcon(key: String): ImageVector = when (key) {
    "FAJR" -> Icons.Default.WbTwilight
    "DHUHR" -> Icons.Default.WbSunny
    "ASR" -> Icons.Default.LightMode
    "MAGHRIB" -> Icons.Default.NightsStay
    "ISHA" -> Icons.Default.Bedtime
    else -> Icons.Default.Schedule
}

@Suppress("MissingPermission")
private fun readApproxLocationForPrayer(context: Context): Pair<Double, Double>? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val loc = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
    return loc?.let { it.latitude to it.longitude }
}

@Composable
fun PrayerCityAndMethodDialog(
    settings: AppSettingsManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cityName by settings.prayerCityName.collectAsStateWithLifecycle()
    val method by settings.prayerMethod.collectAsStateWithLifecycle()
    val asrJuristic by settings.asrJuristic.collectAsStateWithLifecycle()
    val lat by settings.prayerLatitude.collectAsStateWithLifecycle()
    val lon by settings.prayerLongitude.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCountry by remember { mutableStateOf("All") }
    var showCustomCoords by remember { mutableStateOf(false) }
    var customCityInput by remember { mutableStateOf("") }
    var customLatInput by remember { mutableStateOf(lat.toString()) }
    var customLonInput by remember { mutableStateOf(lon.toString()) }
    var customTzInput by remember { mutableStateOf((settings.prayerTimezoneHours.value ?: 5.0).toString()) }

    val countriesList = remember { listOf("All") + IslamicPrayerEngine.countries() }
    val matchingCities = remember(searchQuery, selectedCountry) {
        IslamicPrayerEngine.searchCities(searchQuery, selectedCountry)
    }

    val gpsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = readApproxLocationForPrayer(context)
            if (loc != null) {
                settings.setDeviceGpsLocation(
                    cityLabel = String.format(Locale.US, "GPS (%.2f°, %.2f°)", loc.first, loc.second),
                    latitude = loc.first,
                    longitude = loc.second
                )
                Toast.makeText(context, "Prayer times updated to GPS location!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Location unavailable; pick a country & city below.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Public, contentDescription = null) },
        title = { Text("Worldwide City & Prayer Setup", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search city or country (e.g. Makkah, London, New York)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayer_city_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(countriesList) { country ->
                        FilterChip(
                            selected = selectedCountry == country,
                            onClick = { selectedCountry = country },
                            label = { Text(country, fontSize = 11.5.sp) },
                            modifier = Modifier.testTag("country_filter_$country")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 165.dp)
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(matchingCities, key = { it.label }) { preset ->
                            val isSelected = cityName == preset.label
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        settings.setCityPreset(preset)
                                        settings.setPrayerMethod(
                                            IslamicPrayerEngine.inferBestMethodForCountry(preset.country)
                                        )
                                    }
                                    .testTag("city_preset_${preset.name.lowercase(Locale.US)}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "UTC${if (preset.timezoneOffsetHours >= 0) "+" else ""}${preset.timezoneOffsetHours}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                val loc = readApproxLocationForPrayer(context)
                                if (loc != null) {
                                    settings.setDeviceGpsLocation(
                                        cityLabel = String.format(Locale.US, "GPS (%.2f°, %.2f°)", loc.first, loc.second),
                                        latitude = loc.first,
                                        longitude = loc.second
                                    )
                                }
                            } else {
                                gpsLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Use GPS", fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = { showCustomCoords = !showCustomCoords },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (showCustomCoords) "Hide Custom" else "Custom Lat/Lon", fontSize = 11.5.sp)
                    }
                }

                if (showCustomCoords) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = customCityInput,
                            onValueChange = { customCityInput = it },
                            label = { Text("City / Country Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = customLatInput,
                                onValueChange = { customLatInput = it },
                                label = { Text("Lat") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customLonInput,
                                onValueChange = { customLonInput = it },
                                label = { Text("Lon") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customTzInput,
                                onValueChange = { customTzInput = it },
                                label = { Text("UTC") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                val parsedLat = customLatInput.toDoubleOrNull()
                                val parsedLon = customLonInput.toDoubleOrNull()
                                val parsedTz = customTzInput.toDoubleOrNull()
                                if (parsedLat != null && parsedLon != null) {
                                    settings.setCustomCityCoordinates(
                                        cityLabel = customCityInput.ifBlank { "Custom (${String.format(Locale.US, "%.2f", parsedLat)}, ${String.format(Locale.US, "%.2f", parsedLon)})" },
                                        latitude = parsedLat.coerceIn(-89.9, 89.9),
                                        longitude = parsedLon.coerceIn(-180.0, 180.0),
                                        timezoneOffsetHours = parsedTz
                                    )
                                    showCustomCoords = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply Custom Coordinates")
                        }
                    }
                }

                Text("Calculation Authority", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PrayerCalculationMethod.entries) { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { settings.setPrayerMethod(m) },
                            label = { Text(m.name.replace("_", " "), fontSize = 11.sp) }
                        )
                    }
                }
                Text("Asr Juristic (Fiqh)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsrJuristic.entries.forEach { jur ->
                        FilterChip(
                            selected = asrJuristic == jur,
                            onClick = { settings.setAsrJuristic(jur) },
                            label = { Text(jur.name, fontSize = 11.5.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.testTag("prayer_config_done_btn")) {
                Text("Save & Apply")
            }
        }
    )
}
