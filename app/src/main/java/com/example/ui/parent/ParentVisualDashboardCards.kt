package com.example.ui.parent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AttendanceRecord
import com.example.data.models.AttendanceStatus
import com.example.data.models.ExamMarkRecord
import com.example.data.models.FeeChallan
import com.example.data.models.QuranProgressRecord
import com.example.data.models.StudentPrayerCheckIn
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusAbsent
import com.example.ui.theme.StatusLate
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusPresent
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive visualized analytics strip shared between the Parent Dashboard and Student Portal.
 * Every visual card is clickable and opens that section's complete detail screen.
 */
@Composable
fun VisualizedPortalDashboardStrip(
    attendanceRecords: List<AttendanceRecord>,
    challans: List<FeeChallan>,
    progressRecords: List<QuranProgressRecord>,
    examMarks: List<ExamMarkRecord>,
    todayPrayerCheckIns: List<StudentPrayerCheckIn>,
    completedParasCount: Int,
    onOpenAttendance: () -> Unit,
    onOpenFees: (() -> Unit)?,
    onOpenQuranProgress: () -> Unit,
    onOpenHifaz: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenNamaz: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val fmt = remember { NumberFormat.getNumberInstance(Locale.US) }

    val present = remember(attendanceRecords) { attendanceRecords.count { it.status == AttendanceStatus.PRESENT } }
    val absent = remember(attendanceRecords) { attendanceRecords.count { it.status == AttendanceStatus.ABSENT } }
    val late = remember(attendanceRecords) { attendanceRecords.count { it.status == AttendanceStatus.LATE } }
    val leave = remember(attendanceRecords) { attendanceRecords.count { it.status == AttendanceStatus.LEAVE } }
    val attTotal = attendanceRecords.size
    val attPct = if (attTotal > 0) ((present + late * 0.8 + leave * 0.5) / attTotal * 100.0).coerceIn(0.0, 100.0).roundToInt() else 100

    val feePaidTotal = remember(challans) { challans.sumOf { it.amountPaid } }
    val feeDueTotal = remember(challans) { challans.sumOf { it.remainingBalance } }
    val feeBilled = (feePaidTotal + feeDueTotal).coerceAtLeast(1.0)
    val feePaidRatio = (feePaidTotal / feeBilled).toFloat().coerceIn(0f, 1f)

    val prayedKeysToday = remember(todayPrayerCheckIns) {
        todayPrayerCheckIns.map { it.prayerKey.uppercase(Locale.US) }.toSet()
    }
    val prayerOrder = remember { listOf("FAJR" to "Fajr", "DHUHR" to "Zuhr", "ASR" to "Asr", "MAGHRIB" to "Magh", "ISHA" to "Isha") }

    val recentMarks = remember(examMarks) {
        examMarks.filter { !it.isAbsent && it.totalMarks > 0 }
            .sortedByDescending { it.timestamp }
            .take(5)
            .reversed()
    }
    val avgScorePct = if (recentMarks.isNotEmpty()) {
        recentMarks.map { (it.obtainedMarks / it.totalMarks) * 100.0 }.average().roundToInt()
    } else 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header label encouraging tap-to-inspect
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Live Progress Snapshot",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tap any card for details",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Row 1: Attendance Donut Chart + 5-Prayer Daily Visual Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAttendance)
                    .testTag("visual_card_attendance"),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Attendance", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepTealHeroEnd)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 7.dp.toPx()
                                drawCircle(
                                    color = Color(0xFFE2E8F0),
                                    style = Stroke(width = sw)
                                )
                                if (attTotal > 0) {
                                    var start = -90f
                                    listOf(
                                        present to StatusPresent,
                                        late to StatusLate,
                                        leave to StatusLeave,
                                        absent to StatusAbsent
                                    ).forEach { (count, col) ->
                                        if (count > 0) {
                                            val sweep = (count.toFloat() / attTotal.toFloat()) * 360f
                                            drawArc(
                                                color = col,
                                                startAngle = start,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = Stroke(width = sw, cap = StrokeCap.Butt)
                                            )
                                            start += sweep
                                        }
                                    }
                                } else {
                                    drawArc(
                                        color = StatusPresent,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = sw)
                                    )
                                }
                            }
                            Text(
                                text = "$attPct%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("P: $present  A: $absent", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = StatusPresent)
                            Text("L: $late  Lv: $leave", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$attTotal Days Logged", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = DeepTealHeroEnd)
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenNamaz)
                    .testTag("visual_card_namaz"),
                shape = RoundedCornerShape(20.dp),
                color = DeepTealHeroStart,
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Today Namaz", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        Text(
                            text = "${prayedKeysToday.size}/5",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AmberCounterGlow
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        prayerOrder.forEach { (key, shortLbl) ->
                            val done = key in prayedKeysToday
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(12.dp)
                                        .height(if (done) 34.dp else 14.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (done) AmberCounterGlow else Color.White.copy(alpha = 0.2f))
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = shortLbl.take(2),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = if (done) GoldChampagne else Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Row 2: Quran/Hifaz Milestone Bar + Exam/Quiz Score Trend Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenHifaz)
                    .testTag("visual_card_quran"),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quran & Hifaz", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepTealHeroEnd)
                    }
                    Text(
                        text = "$completedParasCount / 30 Paras",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeepTealHeroEnd
                    )
                    // 30-Para linear progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFE2E8F0))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((completedParasCount / 30f).coerceIn(0.04f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(DeepTealHeroEnd, Color(0xFF10B981)))
                                )
                        )
                    }
                    val latest = progressRecords.maxByOrNull { it.timestamp }
                    Text(
                        text = latest?.let { "Last: ${it.surahName} (Para ${it.juzNumber})" } ?: "${progressRecords.size} Sabaq logs recorded",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(onClick = onOpenQuranProgress)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenExams)
                    .testTag("visual_card_exams"),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Exam Scores", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = if (recentMarks.isNotEmpty()) "$avgScorePct%" else "--",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = AmberCounterGlow
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (recentMarks.isEmpty()) {
                            repeat(4) { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((10 + idx * 4).dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE2E8F0))
                                )
                            }
                        } else {
                            recentMarks.forEach { rec ->
                                val ratio = (rec.obtainedMarks / rec.totalMarks).toFloat().coerceIn(0.15f, 1f)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((40 * ratio).dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (ratio >= 0.8f) Color(0xFF10B981)
                                            else if (ratio >= 0.5f) AmberCounterGlow
                                            else StatusAbsent
                                        )
                                )
                            }
                        }
                    }
                    Text(
                        text = if (recentMarks.isNotEmpty()) "Tap to view Result Cards" else "No exams uploaded yet",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 3: Full-Width Fee Visual Breakdown Bar (Clickable to Fee Challans!)
        if (onOpenFees != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenFees)
                    .testTag("visual_card_fees"),
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(
                    1.dp,
                    if (feeDueTotal > 0) Color(0xFFF59E0B).copy(alpha = 0.55f)
                    else Color(0xFF10B981).copy(alpha = 0.45f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Fee Summary • فیس کی صورتحال",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${challans.size} Challan(s) • Tap to pay or print PDF",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (feeDueTotal > 0) Color(0xFFFEF3C7) else Color(0xFFD1FAE5)
                        ) {
                            Text(
                                text = if (feeDueTotal > 0) "Due Rs. ${fmt.format(feeDueTotal.roundToInt())}" else "All Clear",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (feeDueTotal > 0) Color(0xFF92400E) else Color(0xFF065F46),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Dual Paid vs Pending Horizontal Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFFEE2E2))
                    ) {
                        if (feePaidRatio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(feePaidRatio.coerceAtLeast(0.01f))
                                    .background(Color(0xFF10B981))
                            )
                        }
                        if (1f - feePaidRatio > 0.01f && feeDueTotal > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight((1f - feePaidRatio).coerceAtLeast(0.01f))
                                    .background(AmberCounterGlow)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Paid: Rs. ${fmt.format(feePaidTotal.roundToInt())}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = StatusPresent
                        )
                        Text(
                            text = "Pending: Rs. ${fmt.format(feeDueTotal.roundToInt())}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (feeDueTotal > 0) Color(0xFFB45309) else StatusPresent
                        )
                    }
                }
            }
        }
    }
}
