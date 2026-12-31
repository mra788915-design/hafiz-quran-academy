package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealCard
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.DeepTealMuted
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LightEmeraldHeroEnd
import com.example.ui.theme.LightEmeraldHeroStart
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.QuranArabicFontFamily
import com.example.util.AzanAlertScheduler
import com.example.util.IslamicPrayerEngine
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class RamzanDayRow(
    val dayNumber: Int,
    val dateMillis: Long,
    val gregorianLabel: String,
    val hijriLabel: String,
    val sehriEnd: String,
    val fajr: String,
    val iftar: String,
    val isToday: Boolean
)

@Composable
fun RamzanTimetableScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = remember(context) { AppSettingsManager.getInstance(context) }

    val cityName by settings.prayerCityName.collectAsStateWithLifecycle()
    val lat by settings.prayerLatitude.collectAsStateWithLifecycle()
    val lon by settings.prayerLongitude.collectAsStateWithLifecycle()
    val tz by settings.prayerTimezoneHours.collectAsStateWithLifecycle()
    val method by settings.prayerMethod.collectAsStateWithLifecycle()
    val juristic by settings.asrJuristic.collectAsStateWithLifecycle()

    val sehriAlertEnabled by settings.ramzanSehriAlertEnabled.collectAsStateWithLifecycle()
    val iftarAlertEnabled by settings.ramzanIftarAlertEnabled.collectAsStateWithLifecycle()
    val leadMinutes by settings.ramzanAlertLeadMinutes.collectAsStateWithLifecycle()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val todayPrayer = remember(nowMillis / 60_000L, lat, lon, tz, cityName, method, juristic) {
        IslamicPrayerEngine.calculateForDate(nowMillis, lat, lon, tz, cityName, method, juristic)
    }
    val tomorrowPrayer = remember(nowMillis / 60_000L, lat, lon, tz, cityName, method, juristic) {
        IslamicPrayerEngine.calculateForDate(nowMillis + 24L * 3600_000L, lat, lon, tz, cityName, method, juristic)
    }

    val todaySehriEndMs = todayPrayer.fajrMillis - 10L * 60_000L
    val todayIftarMs = todayPrayer.maghribMillis
    val nextEvent = remember(nowMillis, todaySehriEndMs, todayIftarMs, tomorrowPrayer) {
        when {
            nowMillis < todaySehriEndMs -> Triple("Sehri Ends • اختتامِ سحری", todaySehriEndMs, true)
            nowMillis < todayIftarMs -> Triple("Iftar Time • وقتِ افطار", todayIftarMs, false)
            else -> Triple("Next Sehri • اگلی سحری", tomorrowPrayer.fajrMillis - 10L * 60_000L, true)
        }
    }
    val remainingText = IslamicPrayerEngine.formatDurationHms((nextEvent.second - nowMillis).coerceAtLeast(0L))
    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val dayFmt = remember { SimpleDateFormat("EEE, dd MMM", Locale.US) }

    val thirtyDayRows = remember(lat, lon, tz, cityName, method, juristic) {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (0 until 30).map { offset ->
            val cal = (baseCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val result = IslamicPrayerEngine.calculateForDate(cal.timeInMillis, lat, lon, tz, cityName, method, juristic)
            val sehriEnd = result.fajrMillis - 10L * 60_000L
            RamzanDayRow(
                dayNumber = offset + 1,
                dateMillis = cal.timeInMillis,
                gregorianLabel = dayFmt.format(cal.time),
                hijriLabel = result.hijriDate,
                sehriEnd = timeFmt.format(Date(sehriEnd)),
                fajr = timeFmt.format(Date(result.fajrMillis)),
                iftar = timeFmt.format(Date(result.maghribMillis)),
                isToday = offset == 0
            )
        }
    }

    val leadOptions = listOf(0 to "At Time", 10 to "10 min", 15 to "15 min", 30 to "30 min")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PortalSubScreenBackBar(
            title = "Ramzan Sehri & Iftar • سحری و افطار",
            subtitle = "30-Day Timetable, Alerts & Duas for $cityName",
            onBack = onBackClick
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Curved Deep-Teal Countdown Hero
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.1.dp, GoldChampagne.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ramzan_hero_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = Brush.verticalGradient(
                                    if (LocalIsDarkTheme.current) listOf(DeepTealHeroStart, DeepTealHeroEnd)
                                    else listOf(LightEmeraldHeroStart, LightEmeraldHeroEnd)
                                )
                            )
                    ) {
                        PremiumShimmerSheenOverlay(
                            tint = GoldChampagne,
                            maxAlpha = 0.12f,
                            durationMillis = 4500,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = GoldChampagne,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$cityName • ${todayPrayer.hijriDate}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }

                            Text(
                                text = nextEvent.first,
                                fontFamily = JameelNooriNastaleeqFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = GoldChampagne,
                                textAlign = TextAlign.Center
                            )

                            PremiumGoldAccentRule(height = 1.dp, alpha = 0.45f)

                            Text(
                                text = remainingText,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 38.sp
                                ),
                                color = AmberCounterGlow
                            )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = DeepTealCard.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, if (nextEvent.third) AmberCounterGlow else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.NightsStay, contentDescription = null, tint = GoldChampagne, modifier = Modifier.size(18.dp))
                                    Text("Sehri Ends • سحری", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                    Text(
                                        text = timeFmt.format(Date(todaySehriEndMs)),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = DeepTealCard.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, if (!nextEvent.third) AmberCounterGlow else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = AmberCounterGlow, modifier = Modifier.size(18.dp))
                                    Text("Iftar • افطار", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                                    Text(
                                        text = timeFmt.format(Date(todayIftarMs)),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }

            // Sehri & Iftar Alert Controls
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, DeepTealHeroEnd.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = DeepTealHeroEnd)
                            Column {
                                Text(
                                    text = "Sehri & Iftar Alerts • سحری و افطار الرٹس",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Schedules daily notifications with Hafiz Academy logo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sehri Alert", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("Notify before Sehri ends", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = sehriAlertEnabled,
                                onCheckedChange = { enabled ->
                                    settings.setRamzanSehriAlertEnabled(enabled)
                                    AzanAlertScheduler.scheduleRamzanAlerts(context, settings)
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Sehri alert scheduled ($leadMinutes min before)" else "Sehri alert turned off",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("ramzan_sehri_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Iftar Alert", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text("Notify before Maghrib / Iftar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = iftarAlertEnabled,
                                onCheckedChange = { enabled ->
                                    settings.setRamzanIftarAlertEnabled(enabled)
                                    AzanAlertScheduler.scheduleRamzanAlerts(context, settings)
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Iftar alert scheduled ($leadMinutes min before)" else "Iftar alert turned off",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("ramzan_iftar_switch")
                            )
                        }

                        Text(
                            text = "Alert Reminder Time",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepTealHeroEnd
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(leadOptions) { (mins, label) ->
                                FilterChip(
                                    selected = leadMinutes == mins,
                                    onClick = {
                                        settings.setRamzanAlertLeadMinutes(mins)
                                        AzanAlertScheduler.scheduleRamzanAlerts(context, settings)
                                    },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.testTag("ramzan_lead_$mins")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                AzanAlertScheduler.showRamzanNotification(
                                    context = context,
                                    isSehri = nextEvent.third,
                                    timeFormatted = timeFmt.format(Date(nextEvent.second)),
                                    leadMinutes = leadMinutes
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ramzan_test_alert_btn")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Preview Notification Alert", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Authentic Sehri & Iftar Duas
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RamzanDuaCard(
                        titleEn = "Sehri Dua (Niyyat)",
                        titleUr = "دعائے سحری (نیتِ روزہ)",
                        arabic = "وَبِصَوْمِ غَدٍ نَّوَيْتُ مِنْ شَهْرِ رَمَضَانَ",
                        urdu = "اور میں نے ماہِ رمضان کے کل کے روزے کی نیت کی۔",
                        english = "I intend to keep the fast for tomorrow in the month of Ramadan."
                    )
                    RamzanDuaCard(
                        titleEn = "Iftar Dua",
                        titleUr = "دعائے افطار",
                        arabic = "اللَّهُمَّ إِنِّي لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَيْكَ تَوَكَّلْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ",
                        urdu = "اے اللہ! میں نے تیرے لیے روزہ رکھا، تجھ پر ایمان لایا، تجھ پر بھروسہ کیا اور تیرے دیے ہوئے رزق سے افطار کیا۔",
                        english = "O Allah! I fasted for You, I believe in You, I put my trust in You, and with Your sustenance I break my fast."
                    )
                }
            }

            // 30-Day Timetable Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "30-Day Ramzan Timetable • 30 روزہ نقشہ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DeepTealHeroStart,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Day", color = GoldChampagne, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
                            Text("Date", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.2f))
                            Text("Sehri", color = GoldChampagne, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                            Text("Fajr", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
                            Text("Iftar", color = AmberCounterGlow, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                        }
                    }
                }
            }

            items(thirtyDayRows, key = { it.dayNumber }) { row ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (row.isToday) DeepTealMuted.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (row.isToday) 1.5.dp else 1.dp,
                        color = if (row.isToday) AmberCounterGlow else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(
                                    if (row.isToday) AmberCounterGlow else DeepTealHeroEnd.copy(alpha = 0.12f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${row.dayNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (row.isToday) Color(0xFF073234) else DeepTealHeroEnd
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(
                                text = if (row.isToday) "${row.gregorianLabel} • Today" else row.gregorianLabel,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = row.hijriLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = row.sehriEnd,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepTealHeroEnd,
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = row.fajr,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = row.iftar,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFB45309),
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.End
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RamzanDuaCard(
    titleEn: String,
    titleUr: String,
    arabic: String,
    urdu: String,
    english: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DeepTealHeroEnd
                )
                Text(
                    text = titleUr,
                    fontFamily = JameelNooriNastaleeqFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFFB45309)
                )
            }
            Text(
                text = arabic,
                fontFamily = QuranArabicFontFamily,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp,
                fontSize = 23.sp,
                lineHeight = 40.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = urdu,
                fontFamily = JameelNooriNastaleeqFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 28.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = english,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
