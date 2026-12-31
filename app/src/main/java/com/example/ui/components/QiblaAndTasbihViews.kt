package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.DeepTealSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LightAntiqueGold
import com.example.ui.theme.LightHairline
import com.example.ui.theme.LightInkDeep
import com.example.ui.theme.LightInkMuted
import com.example.ui.theme.LightPrimaryEmerald
import com.example.ui.theme.LightSurfaceTint
import com.example.ui.theme.LightTasbihBgEnd
import com.example.ui.theme.LightTasbihBgStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.ui.theme.QuranGold
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.util.IslamicPrayerEngine
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassScreen(
    onBackClick: () -> Unit,
    onOpenCityPicker: () -> Unit,
    showHeaderBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = remember(context) { AppSettingsManager.getInstance(context) }
    val cityName by settings.prayerCityName.collectAsStateWithLifecycle()
    val lat by settings.prayerLatitude.collectAsStateWithLifecycle()
    val lon by settings.prayerLongitude.collectAsStateWithLifecycle()
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(lat, lon) {
        IslamicPrayerEngine.computeQiblaBearing(lat, lon)
    }
    val distanceKm = remember(lat, lon) {
        IslamicPrayerEngine.distanceToKaabaKm(lat, lon)
    }
    val directionLabel = remember(qiblaBearing) {
        IslamicPrayerEngine.compassDirectionLabel(qiblaBearing)
    }

    var sensorAvailable by remember { mutableStateOf(true) }
    var deviceAzimuthDeg by remember { mutableFloatStateOf(0f) }
    var gpsStatusNote by remember { mutableStateOf<String?>(null) }

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loc = readCoarseLocation(context)
            if (loc != null) {
                settings.setDeviceGpsLocation(
                    cityLabel = String.format(Locale.US, "GPS (%.2f°, %.2f°)", loc.first, loc.second),
                    latitude = loc.first,
                    longitude = loc.second
                )
                gpsStatusNote = "Updated from approximate device location"
            } else {
                gpsStatusNote = "Network location unavailable; select a city preset."
            }
        } else {
            gpsStatusNote = "Location permission denied; using $cityName."
        }
    }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sensorManager == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
            sensorAvailable = false
            onDispose {}
        } else {
            sensorAvailable = true
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasMag = false
            val rotMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            var smoothedAzimuth = 0f

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                            SensorManager.getOrientation(rotMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                            smoothedAzimuth = smoothAngle(smoothedAzimuth, deg)
                            deviceAzimuthDeg = smoothedAzimuth
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasMag = true
                        }
                    }
                    if (rotationSensor == null && hasGravity && hasMag) {
                        if (SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotMatrix, orientation)
                            val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                            smoothedAzimuth = smoothAngle(smoothedAzimuth, deg)
                            deviceAzimuthDeg = smoothedAzimuth
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    val targetNeedleAngle = if (sensorAvailable) {
        ((qiblaBearing.toFloat() - deviceAzimuthDeg) + 360f) % 360f
    } else {
        qiblaBearing.toFloat()
    }
    val deltaFromPhoneTop = abs(((targetNeedleAngle + 180f) % 360f) - 180f)
    val isAligned = sensorAvailable && deltaFromPhoneTop <= 6f

    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val animatedDialAngle by animateFloatAsState(
        targetValue = if (sensorAvailable) -deviceAzimuthDeg else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "dial_rot"
    )
    val animatedQiblaAngle by animateFloatAsState(
        targetValue = targetNeedleAngle,
        animationSpec = tween(durationMillis = 120),
        label = "qibla_rot"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showHeaderBar) {
            PortalSubScreenBackBar(
                title = "Qibla Direction • قبلہ رخ کمپس",
                subtitle = "$cityName • Kaaba Alignment",
                onBack = onBackClick
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isAligned) adaptiveSuccessBg(isDark) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isAligned) 2.dp else 1.dp,
                    color = if (isAligned) adaptiveSuccessFg(isDark) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isAligned) "خانہ کعبہ کی سمت درست ہے • Aligned with Qibla"
                        else if (sensorAvailable) "Rotate your device until the Gold Kaaba Needle points straight UP"
                        else "Compass sensor not active on this device — True North Qibla angle shown below",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isAligned) adaptiveSuccessFg(isDark) else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Qibla: ${qiblaBearing.roundToInt()}° $directionLabel  •  Distance to Makkah: ${distanceKm.roundToInt()} km",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Live Qibla Compass Canvas
            Box(
                modifier = Modifier
                    .size(290.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                val ringColor = if (isAligned) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                val bgSurface = MaterialTheme.colorScheme.surface
                val tickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer Halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ringColor.copy(alpha = if (isAligned) 0.25f else 0.10f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )

                    drawCircle(
                        color = bgSurface,
                        radius = radius * 0.90f,
                        center = center
                    )
                    drawCircle(
                        color = ringColor,
                        radius = radius * 0.90f,
                        center = center,
                        style = Stroke(width = if (isAligned) 8f else 5f)
                    )

                    // Rotating degree dial
                    rotate(degrees = animatedDialAngle, pivot = center) {
                        for (deg in 0 until 360 step 15) {
                            val rad = Math.toRadians(deg.toDouble() - 90.0)
                            val innerR = if (deg % 90 == 0) radius * 0.74f else if (deg % 45 == 0) radius * 0.78f else radius * 0.82f
                            val outerR = radius * 0.88f
                            drawLine(
                                color = if (deg == 0) Color(0xFFDC2626) else tickColor,
                                start = Offset(
                                    center.x + (innerR * cos(rad)).toFloat(),
                                    center.y + (innerR * sin(rad)).toFloat()
                                ),
                                end = Offset(
                                    center.x + (outerR * cos(rad)).toFloat(),
                                    center.y + (outerR * sin(rad)).toFloat()
                                ),
                                strokeWidth = if (deg % 90 == 0) 4f else 2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Gold Kaaba Needle
                    rotate(degrees = animatedQiblaAngle, pivot = center) {
                        val tipY = center.y - radius * 0.72f
                        val tailY = center.y + radius * 0.25f
                        val needlePath = Path().apply {
                            moveTo(center.x, tipY)
                            lineTo(center.x - 16f, center.y)
                            lineTo(center.x, tailY)
                            lineTo(center.x + 16f, center.y)
                            close()
                        }
                        drawPath(
                            path = needlePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(QuranGold, GoldChampagne, Color(0xFFB45309))
                            )
                        )
                        // Small Kaaba square badge near tip
                        drawCircle(
                            color = Color(0xFF111827),
                            radius = 16f,
                            center = Offset(center.x, tipY + 26f)
                        )
                        drawCircle(
                            color = GoldChampagne,
                            radius = 16f,
                            center = Offset(center.x, tipY + 26f),
                            style = Stroke(width = 3f)
                        )
                    }

                    // Center pivot
                    drawCircle(
                        color = ringColor,
                        radius = 11f,
                        center = center
                    )
                }
            }

            // Location / GPS Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCityPicker,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("qibla_change_city_btn")
                ) {
                    Icon(Icons.Default.LocationCity, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change City", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            val loc = readCoarseLocation(context)
                            if (loc != null) {
                                settings.setDeviceGpsLocation(
                                    cityLabel = String.format(Locale.US, "GPS (%.2f°, %.2f°)", loc.first, loc.second),
                                    latitude = loc.first,
                                    longitude = loc.second
                                )
                                gpsStatusNote = "Updated from approximate device location"
                            } else {
                                gpsStatusNote = "Network location unavailable; choose a city preset."
                            }
                        } else {
                            coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("qibla_use_gps_btn")
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Use GPS", fontWeight = FontWeight.SemiBold)
                }
            }

            if (gpsStatusNote != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = adaptiveInfoBg(isDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = gpsStatusNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = adaptiveInfoFg(isDark),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DigitalTasbihScreen(
    onBackClick: () -> Unit,
    showHeaderBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = remember(context) { AppSettingsManager.getInstance(context) }
    val dhikrIndex by settings.tasbihDhikrIndex.collectAsStateWithLifecycle()
    val target by settings.tasbihTarget.collectAsStateWithLifecycle()
    val currentCount by settings.tasbihCurrentCount.collectAsStateWithLifecycle()
    val todayCount by settings.tasbihTodayCount.collectAsStateWithLifecycle()
    val lifetimeCount by settings.tasbihLifetimeCount.collectAsStateWithLifecycle()
    val completedSets by settings.tasbihCompletedSets.collectAsStateWithLifecycle()
    val historyByDate by settings.tasbihHistoryByDate.collectAsStateWithLifecycle()
    val totalsByDhikr by settings.tasbihTotalsByDhikr.collectAsStateWithLifecycle()
    val vibrateEnabled by settings.tasbihVibrationEnabled.collectAsStateWithLifecycle()
    val soundEnabled by settings.soundEnabled.collectAsStateWithLifecycle()

    val activeDhikr = IslamicPrayerEngine.DHIKR_PRESETS.getOrElse(dhikrIndex) {
        IslamicPrayerEngine.DHIKR_PRESETS.first()
    }
    var justCompletedCycle by remember { mutableStateOf(false) }
    var showSummaryView by remember { mutableStateOf(false) }
    var summaryPeriod by remember { mutableStateOf("Week") } // Day, Week, Month, Year
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }

    val timerText = remember(elapsedSeconds) {
        val h = elapsedSeconds / 3600
        val m = (elapsedSeconds % 3600) / 60
        val s = elapsedSeconds % 60
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    val handleTasbihTap = {
        isTimerRunning = true
        if (target > 0 && currentCount >= target) {
            settings.resetTasbihSession()
            justCompletedCycle = false
        } else {
            val completed = settings.incrementTasbih()
            justCompletedCycle = completed
            if (vibrateEnabled) {
                triggerTasbihVibration(context, isCompletion = completed)
            }
            if (soundEnabled) {
                playTasbihTick(isCompletion = completed)
            }
        }
    }

    val isDark = LocalIsDarkTheme.current
    val fgPrimary = if (isDark) Color.White else LightInkDeep
    val fgMuted = if (isDark) Color.White.copy(alpha = 0.78f) else LightInkMuted
    val goldAccent = if (isDark) AmberCounterGlow else LightAntiqueGold
    val urduAccent = if (isDark) GoldChampagne else LightPrimaryEmerald

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(DeepTealHeroStart, Color(0xFF0A3234), Color(0xFF072325))
                    } else {
                        listOf(LightTasbihBgStart, LightTasbihBgEnd, Color(0xFFD9EDE5))
                    }
                )
            )
    ) {
        // Subtle geometric lattice ornament in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 68.dp.toPx()
            val c = if (isDark) Color.White.copy(alpha = 0.03f) else LightPrimaryEmerald.copy(alpha = 0.045f)
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawCircle(color = c, radius = step * 0.36f, center = Offset(x, y), style = Stroke(width = 1.2f))
                    x += step
                }
                y += step
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Adaptive Top Bar
            if (showHeaderBar || showSummaryView) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (showSummaryView) showSummaryView = false else onBackClick()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBackIosNew,
                            contentDescription = "Back",
                            tint = fgPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (showSummaryView) "Counter Summary" else "Tasbih Counter",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = fgPrimary
                    )
                    IconButton(
                        onClick = { showSummaryView = !showSummaryView },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tasbih_toggle_summary_btn")
                    ) {
                        Icon(
                            imageVector = if (showSummaryView) Icons.Default.TouchApp else Icons.Default.BarChart,
                            contentDescription = "Summary",
                            tint = AmberCounterGlow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (showSummaryView) {
                TasbihCounterSummaryPanel(
                    summaryPeriod = summaryPeriod,
                    onSelectPeriod = { summaryPeriod = it },
                    historyByDate = historyByDate,
                    totalsByDhikr = totalsByDhikr,
                    todayCount = todayCount,
                    lifetimeCount = lifetimeCount,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Set & Range Row
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Set: ${completedSets + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = fgMuted
                            )
                            Text(
                                text = "Range: ${if (target > 0) target else "∞"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = fgMuted
                            )
                        }

                        // Dhikr Selector Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(IslamicPrayerEngine.DHIKR_PRESETS) { index, item ->
                                val selected = index == dhikrIndex
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        selected && isDark -> AmberCounterGlow
                                        selected -> LightPrimaryEmerald
                                        isDark -> DeepTealCard.copy(alpha = 0.72f)
                                        else -> Color.White
                                    },
                                    shadowElevation = if (!isDark) 2.dp else 0.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            selected && isDark -> AmberCounterGlow
                                            selected -> LightPrimaryEmerald
                                            isDark -> Color.White.copy(alpha = 0.14f)
                                            else -> LightHairline
                                        }
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            justCompletedCycle = false
                                            settings.setTasbihDhikrIndex(index)
                                        }
                                        .testTag("tasbih_dhikr_chip_$index")
                                ) {
                                    Text(
                                        text = item.transliteration,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            selected && isDark -> Color(0xFF0A2A2B)
                                            selected -> Color.White
                                            isDark -> Color.White
                                            else -> LightInkDeep
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Center Focal Calligraphy + Timer + Glowing Amber Count
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 18.dp)
                    ) {
                        Text(
                            text = activeDhikr.arabic,
                            fontFamily = QuranArabicFontFamily,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            fontSize = 42.sp,
                            lineHeight = 64.sp,
                            color = fgPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = activeDhikr.urduMeaning,
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            lineHeight = 28.sp,
                            color = urduAccent,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White,
                            border = BorderStroke(0.8.dp, if (isDark) Color.White.copy(alpha = 0.16f) else LightHairline)
                        ) {
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp
                                ),
                                color = if (isDark) Color.White.copy(alpha = 0.9f) else LightInkDeep,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Tasbih Counter",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = fgMuted
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            val haloPulse = rememberInfiniteTransition(label = "tasbih_halo")
                            val haloAlpha by haloPulse.animateFloat(
                                initialValue = 0.14f,
                                targetValue = 0.30f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "tasbih_halo_alpha"
                            )
                            val haloColor = if (justCompletedCycle) {
                                if (isDark) Color(0xFF34D399) else LightPrimaryEmerald
                            } else {
                                goldAccent
                            }
                            Canvas(modifier = Modifier.size(164.dp)) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            haloColor.copy(alpha = haloAlpha),
                                            Color.Transparent
                                        )
                                    )
                                )
                            }
                            Text(
                                text = currentCount.toString().padStart(3, '0'),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 74.sp,
                                    letterSpacing = 2.sp
                                ),
                                color = haloColor
                            )
                        }

                        if (justCompletedCycle) {
                            Text(
                                text = "ماشاءاللہ! Cycle of $target complete — Tap to start next round",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = adaptiveSuccessFg(isDark),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Bottom Tactile Amber-Orb Pill Tap Control + Dark Toolbar
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        val progressFraction = if (target > 0) (currentCount.toFloat() / target.toFloat()).coerceIn(0f, 1f) else ((currentCount % 33) / 33f)
                        val animatedProgress by animateFloatAsState(
                            targetValue = progressFraction,
                            animationSpec = tween(160),
                            label = "tasbih_pill_prog"
                        )

                        // Sleek Wide Pill Tap Slider Button matching Reference Screen 2
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(86.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (isDark) DeepTealCard.copy(alpha = 0.88f) else Color.White)
                                .clickable { handleTasbihTap() }
                                .testTag("tasbih_tap_btn"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // Ambient glow track
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(max(0.28f, animatedProgress))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color.Transparent, AmberCounterGlow.copy(alpha = if (isDark) 0.28f else 0.20f))
                                        )
                                    )
                            )
                            Text(
                                text = if (target > 0 && currentCount >= target) "NEW SET" else "TAP TO COUNT",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = if (isDark) Color.White.copy(alpha = 0.58f) else LightPrimaryEmerald.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 24.dp)
                            )
                            // Glowing Amber Orb on Right
                            Surface(
                                shape = CircleShape,
                                shadowElevation = 10.dp,
                                color = AmberCounterGlow,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 9.dp)
                                    .size(68.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(Color(0xFFFFD54F), AmberCounterGlow, Color(0xFFD97706))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+1",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFF0A2A2B)
                                    )
                                }
                            }
                        }

                        // Target Pills Row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(33 to "33", 99 to "99", 100 to "100", 0 to "∞").forEach { (tgt, lbl) ->
                                val active = target == tgt
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = when {
                                        active && isDark -> Color.White
                                        active -> LightPrimaryEmerald
                                        isDark -> Color.White.copy(alpha = 0.1f)
                                        else -> Color.White
                                    },
                                    border = if (!isDark && !active) BorderStroke(1.dp, LightHairline) else null,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            justCompletedCycle = false
                                            settings.setTasbihTarget(tgt)
                                        }
                                        .testTag("tasbih_target_$tgt")
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            active && isDark -> DeepTealHeroStart
                                            active -> Color.White
                                            isDark -> Color.White
                                            else -> LightInkDeep
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Adaptive Rounded Bottom Utility Toolbar
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = if (isDark) DeepTealSurface.copy(alpha = 0.92f) else Color.White,
                            shadowElevation = if (isDark) 0.dp else 4.dp,
                            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else LightHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        justCompletedCycle = false
                                        elapsedSeconds = 0
                                        isTimerRunning = false
                                        settings.resetTasbihSession()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("tasbih_reset_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = fgPrimary)
                                }
                                IconButton(
                                    onClick = { showSummaryView = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.BarChart, contentDescription = "Counter Summary", tint = goldAccent)
                                }
                                IconButton(
                                    onClick = { settings.setTasbihVibrationEnabled(!vibrateEnabled) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (vibrateEnabled) Icons.Default.Vibration else Icons.Default.NotificationsOff,
                                        contentDescription = "Vibration",
                                        tint = if (vibrateEnabled) fgPrimary else fgMuted.copy(alpha = 0.45f)
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text("Today", style = MaterialTheme.typography.labelSmall, color = fgMuted)
                                    Text("$todayCount", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = goldAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasbihCounterSummaryPanel(
    summaryPeriod: String,
    onSelectPeriod: (String) -> Unit,
    historyByDate: Map<String, Int>,
    totalsByDhikr: Map<Int, Int>,
    todayCount: Int,
    lifetimeCount: Long,
    modifier: Modifier = Modifier
) {
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayLblFmt = remember { SimpleDateFormat("EEE", Locale.US) }
    val bars: List<Pair<String, Int>> = remember(summaryPeriod, historyByDate, todayCount) {
        val cal = Calendar.getInstance()
        when (summaryPeriod) {
            "Day" -> listOf("Today" to todayCount)
            "Month" -> (0 until 4).reversed().map { weekOffset ->
                val endCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -weekOffset * 7) }
                var sum = 0
                for (d in 0 until 7) {
                    val key = isoFmt.format(endCal.time)
                    sum += historyByDate[key] ?: 0
                    endCal.add(Calendar.DAY_OF_YEAR, -1)
                }
                "W${4 - weekOffset}" to sum
            }
            "Year" -> {
                val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
                val shortM = SimpleDateFormat("MMM", Locale.US)
                (0 until 6).reversed().map { mOff ->
                    val mCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -mOff) }
                    val prefix = monthFmt.format(mCal.time)
                    val sum = historyByDate.entries.filter { it.key.startsWith(prefix) }.sumOf { it.value }
                    shortM.format(mCal.time) to sum
                }
            }
            else -> (0 until 7).reversed().map { offset ->
                val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
                val key = isoFmt.format(dCal.time)
                dayLblFmt.format(dCal.time) to (historyByDate[key] ?: 0)
            }
        }
    }
    val maxVal = max(1, bars.maxOfOrNull { it.second } ?: 1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val isDark = LocalIsDarkTheme.current
        val sumFg = if (isDark) Color.White else LightInkDeep
        val sumMuted = if (isDark) Color.White.copy(alpha = 0.72f) else LightInkMuted
        val sumGold = if (isDark) AmberCounterGlow else LightAntiqueGold
        // Glassy Summary Card with Pill Period Tabs + Bar Chart
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) DeepTealCard.copy(alpha = 0.85f) else Color.White,
            shadowElevation = if (isDark) 0.dp else 4.dp,
            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else LightHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Day", "Week", "Month", "Year").forEach { period ->
                        val active = summaryPeriod == period
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                active && isDark -> AmberCounterGlow
                                active -> LightPrimaryEmerald
                                isDark -> Color.White
                                else -> LightSurfaceTint
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectPeriod(period) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = period,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active && !isDark) Color.White else if (isDark) DeepTealHeroStart else LightInkDeep
                                )
                            }
                        }
                    }
                }

                // Rounded Vertical Bars Chart
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    bars.forEach { (label, value) ->
                        val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (value > 0) {
                                Text(
                                    text = value.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (isDark) GoldChampagne else LightPrimaryEmerald
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height((104 * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        when {
                                            value == maxVal && value > 0 -> sumGold
                                            isDark -> Color.White
                                            else -> LightPrimaryEmerald.copy(alpha = 0.78f)
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = sumMuted
                            )
                        }
                    }
                }

                // Total Counts & Daily Counts Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Counts", style = MaterialTheme.typography.labelMedium, color = sumMuted)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = lifetimeCount.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = sumGold
                            )
                            Text("Count", style = MaterialTheme.typography.labelSmall, color = sumMuted)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Daily Counts", style = MaterialTheme.typography.labelMedium, color = sumMuted)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = todayCount.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = sumGold
                            )
                            Text("Count", style = MaterialTheme.typography.labelSmall, color = sumMuted)
                        }
                    }
                }
            }
        }

        // Per-Dhikr Breakdown List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IslamicPrayerEngine.DHIKR_PRESETS.forEachIndexed { idx, item ->
                val count = totalsByDhikr[idx] ?: 0
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) DeepTealMuted.copy(alpha = 0.68f) else Color.White,
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else LightHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.14f) else LightSurfaceTint,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = if (isDark) GoldChampagne else LightAntiqueGold, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column {
                                Text(
                                    text = item.transliteration,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = sumFg
                                )
                                Text(
                                    text = item.urduMeaning,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = sumMuted
                                )
                            }
                        }
                        Text(
                            text = "$count Count",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (count > 0) sumGold else sumMuted
                        )
                    }
                }
            }
        }
    }
}

private fun smoothAngle(current: Float, target: Float): Float {
    var diff = target - current
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return (current + 0.25f * diff + 360f) % 360f
}

@Suppress("MissingPermission")
private fun readCoarseLocation(context: Context): Pair<Double, Double>? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val loc = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        ?: runCatching { lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
    return loc?.let { it.latitude to it.longitude }
}

private fun triggerTasbihVibration(context: Context, isCompletion: Boolean) {
    runCatching {
        val duration = if (isCompletion) 130L else 28L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v?.vibrate(duration)
            }
        }
    }
}

private fun playTasbihTick(isCompletion: Boolean) {
    runCatching {
        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
        tg.startTone(
            if (isCompletion) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP,
            if (isCompletion) 160 else 35
        )
    }
}
