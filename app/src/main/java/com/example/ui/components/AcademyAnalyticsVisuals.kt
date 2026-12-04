package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.models.*
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.formatBilingualUrduText
import com.example.util.QrCodeGenerator
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AnimatedRadialGauge(
    percent: Float,
    label: String,
    subtitle: String,
    ringColor: Color,
    trackColor: Color = ringColor.copy(alpha = 0.16f),
    size: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0f, 100f)
    val animatedSweep by animateFloatAsState(
        targetValue = (clamped / 100f) * 360f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "radial_sweep_$label"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val strokeWidth = 9.dp.toPx()
                val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${clamped.toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AcademyAnalyticsOverviewCard(
    attendancePercent: Float,
    attendanceDetail: String,
    feeCollectionPercent: Float,
    feeDetail: String,
    liveClassesCount: Int,
    onOpenOnlineClasses: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Insights,
                        contentDescription = null,
                        tint = EmeraldPrimary
                    )
                    Text(
                        text = formatBilingualUrduText("Academy Live Analytics • کارکردگی", urduSizeMultiplier = 1.18f),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp
                        )
                    )
                }
                if (liveClassesCount > 0) {
                    val isDark = LocalIsDarkTheme.current
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = adaptiveSuccessBg(isDark),
                        modifier = Modifier.clickable(onClick = onOpenOnlineClasses)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LivePulsingDot(color = Color(0xFFDC2626), size = 5.dp)
                            Text(
                                text = "$liveClassesCount Live",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = adaptiveSuccessFg(isDark)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AnimatedRadialGauge(
                    percent = attendancePercent,
                    label = "Attendance Rate",
                    subtitle = attendanceDetail,
                    ringColor = Color(0xFF059669)
                )
                AnimatedRadialGauge(
                    percent = feeCollectionPercent,
                    label = "Fee Collection",
                    subtitle = feeDetail,
                    ringColor = Color(0xFFD97706)
                )
            }
        }
    }
}

@Composable
fun StudentDigitalIdCardDialog(
    student: Student,
    onDismiss: () -> Unit
) {
    val qrBitmap: Bitmap? = remember(student.id, student.admissionNumber) {
        val qrPayload = "HQA-ID|${student.admissionNumber}|${student.fullName}|${student.className}"
        runCatching {
            QrCodeGenerator.generateQrBitmap(
                content = qrPayload,
                sizePx = 220,
                foregroundColor = 0xFF064E3B.toInt(),
                backgroundColor = 0xFFFFFFFF.toInt()
            )
        }.getOrNull()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = EmeraldDeep,
            border = BorderStroke(2.dp, GoldChampagne),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_digital_id_card_dialog")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IslamicGeometricBackdrop(
                    modifier = Modifier.matchParentSize(),
                    lineColor = Color.White.copy(alpha = 0.08f),
                    accentColor = GoldChampagne.copy(alpha = 0.16f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "حفظ قرآن اکیڈمی",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JameelNooriNastaleeqFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GoldChampagne
                    )
                    Text(
                        text = "STUDENT DIGITAL IDENTITY CARD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = Color(0xFFD1FAE5)
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = student.fullName.trim().take(1).uppercase(Locale.US),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldChampagne
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "S/o ${student.guardianName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD1FAE5)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IdCardField("Admission #", student.admissionNumber)
                            IdCardField("Halaqah", student.className)
                            IdCardField("Ustad", student.teacherName.ifBlank { "Academy Faculty" })
                            IdCardField("Program", student.quranLevel)
                            IdCardField("Campus", "Ali Pur Sharqi Post, Gujrat")
                        }
                    }

                    if (qrBitmap != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, GoldChampagne)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Student Verification QR Code",
                                modifier = Modifier
                                    .size(120.dp)
                                    .padding(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Scan to verify enrollment • ${student.admissionNumber}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = GoldChampagne
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldChampagne,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close ID Card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun IdCardField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFA7F3D0)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

private data class GlobalSearchResult(
    val title: String,
    val subtitle: String,
    val badge: String,
    val targetTab: Int
)

@Composable
fun AdminGlobalSearchDialog(
    students: List<Student>,
    teachers: List<Teacher>,
    classes: List<AcademyClass>,
    exams: List<AcademyExam>,
    challans: List<FeeChallan>,
    onlineClasses: List<OnlineClassSession>,
    onNavigateTab: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    val results = remember(query, students, teachers, classes, exams, challans, onlineClasses) {
        val q = query.trim().lowercase(Locale.US)
        val out = mutableListOf<GlobalSearchResult>()
        students.filter {
            q.isBlank() ||
                it.fullName.lowercase(Locale.US).contains(q) ||
                it.admissionNumber.lowercase(Locale.US).contains(q) ||
                it.guardianName.lowercase(Locale.US).contains(q)
        }.take(6).forEach {
            out += GlobalSearchResult(
                title = it.fullName,
                subtitle = "${it.admissionNumber} • ${it.className} • S/o ${it.guardianName}",
                badge = "Student",
                targetTab = 1
            )
        }
        teachers.filter {
            q.isNotBlank() && it.fullName.lowercase(Locale.US).contains(q)
        }.take(4).forEach {
            out += GlobalSearchResult(
                title = it.fullName,
                subtitle = "${it.contactNumber} • ${it.assignedClasses}",
                badge = "Ustad",
                targetTab = 2
            )
        }
        classes.filter {
            q.isNotBlank() && it.name.lowercase(Locale.US).contains(q)
        }.take(4).forEach {
            out += GlobalSearchResult(
                title = it.name,
                subtitle = "Ustad: ${it.assignedTeacherName} • ${it.scheduleInfo}",
                badge = "Halaqah",
                targetTab = 7
            )
        }
        exams.filter {
            q.isNotBlank() && (it.title.lowercase(Locale.US).contains(q) || it.className.lowercase(Locale.US).contains(q))
        }.take(4).forEach {
            out += GlobalSearchResult(
                title = it.title,
                subtitle = "${it.examType.shortLabel} • ${it.className} • ${it.examDate}",
                badge = "Exam",
                targetTab = 10
            )
        }
        challans.filter {
            q.isNotBlank() && (it.studentName.lowercase(Locale.US).contains(q) || it.challanNumber.lowercase(Locale.US).contains(q))
        }.take(4).forEach {
            out += GlobalSearchResult(
                title = "${it.studentName} (${it.challanNumber})",
                subtitle = "${it.billingMonth} • Due Rs. ${formatter.format(it.remainingBalance)}",
                badge = "Fee",
                targetTab = 4
            )
        }
        onlineClasses.filter {
            q.isNotBlank() && (it.title.lowercase(Locale.US).contains(q) || it.className.lowercase(Locale.US).contains(q))
        }.take(4).forEach {
            out += GlobalSearchResult(
                title = it.title,
                subtitle = "${it.platform.displayLabel} • ${it.className} • ${it.startTime}",
                badge = "Live Class",
                targetTab = 11
            )
        }
        out
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .testTag("admin_global_search_dialog")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Instant Academy Search",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Search")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search student, Ustad, exam, challan, class...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_global_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(results) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onDismiss()
                                    onNavigateTab(item.targetTab)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val isDark = LocalIsDarkTheme.current
                                StatusBadge(
                                    text = item.badge,
                                    containerColor = adaptiveSuccessBg(isDark),
                                    contentColor = adaptiveSuccessFg(isDark)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
