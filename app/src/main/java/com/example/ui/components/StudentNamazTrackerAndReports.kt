package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.DailyPrayerSlot
import com.example.data.models.Student
import com.example.data.models.StudentPrayerCheckIn
import com.example.ui.theme.JameelNooriNastaleeqFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ParentDailyPrayerCheckInSection(
    student: Student,
    todayDate: String,
    checkIns: List<StudentPrayerCheckIn>,
    onConfirmMarkPrayer: (DailyPrayerSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successBg = adaptiveSuccessBg(isDark)
    val successFg = adaptiveSuccessFg(isDark)
    val infoBg = adaptiveInfoBg(isDark)
    val infoFg = adaptiveInfoFg(isDark)

    val studentCheckIns = remember(checkIns, student.id) {
        checkIns.filter { it.studentId == student.id }
    }
    val todayMap = remember(studentCheckIns, todayDate) {
        studentCheckIns.filter { it.date == todayDate }.associateBy { it.prayerKey }
    }
    val todayCount = todayMap.size

    val monthPrefix = todayDate.take(7)
    val dayOfMonth = remember(todayDate) {
        todayDate.split("-").getOrNull(2)?.toIntOrNull()?.coerceIn(1, 31) ?: 1
    }
    val monthPrayed = remember(studentCheckIns, monthPrefix) {
        studentCheckIns.count { it.date.startsWith(monthPrefix) }
    }
    val monthPossible = (dayOfMonth * 5).coerceAtLeast(5)
    val monthPercent = ((monthPrayed * 100.0) / monthPossible).toInt().coerceIn(0, 100)

    val historyByDate = remember(studentCheckIns) {
        studentCheckIns
            .groupBy { it.date }
            .entries
            .sortedByDescending { it.key }
            .take(30)
    }

    var pendingConfirmSlot by remember { mutableStateOf<DailyPrayerSlot?>(null) }

    pendingConfirmSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { pendingConfirmSlot = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Mosque,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = "Confirm ${slot.displayName} (${slot.urduName})?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Mark ${slot.displayName} as prayed today ($todayDate) for ${student.fullName}.\n\nOnce confirmed, this prayer entry locks permanently for today and cannot be unchecked or changed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmSlot = null
                        onConfirmMarkPrayer(slot)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("parent_namaz_confirm_btn")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confirm & Lock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingConfirmSlot = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = successBg),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's 5-Time Namaz Tracker",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = successFg
                            )
                            Text(
                                text = "${student.fullName} • $todayDate",
                                style = MaterialTheme.typography.bodySmall,
                                color = successFg.copy(alpha = 0.88f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "$todayCount / 5 Today",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    AnimatedEmeraldProgressBar(
                        progress = (todayCount / 5f).coerceIn(0f, 1f),
                        trackColor = successFg.copy(alpha = 0.16f),
                        fillColor = MaterialTheme.colorScheme.primary,
                        height = 8.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "This Month: $monthPrayed Prayed",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = successFg
                        )
                        Text(
                            text = "Monthly Rate: $monthPercent%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = successFg
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = infoBg,
                border = BorderStroke(1.dp, infoFg.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = infoFg, modifier = Modifier.size(18.dp))
                    Text(
                        text = "One-Time Selection Rule: Each prayer can only be marked once per day and is locked once submitted.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = infoFg
                    )
                }
            }
        }

        items(DailyPrayerSlot.entries, key = { it.key }) { slot ->
            val markedRecord = todayMap[slot.key]
            val isMarked = markedRecord != null

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isMarked) successBg.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surface,
                tonalElevation = if (isMarked) 0.dp else 2.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isMarked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isMarked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMarked) Icons.Default.Verified else Icons.Default.Mosque,
                                contentDescription = slot.displayName,
                                tint = if (isMarked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = slot.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isMarked) successFg else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = slot.urduName,
                                    fontFamily = JameelNooriNastaleeqFontFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMarked) successFg else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = if (isMarked) {
                                    val timeStr = remember(markedRecord!!.timestamp) {
                                        SimpleDateFormat("hh:mm a", Locale.US).format(Date(markedRecord.timestamp))
                                    }
                                    "Locked for today • Marked at $timeStr"
                                } else {
                                    "Pending today — tap to mark once"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isMarked) successFg.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isMarked) {
                        FilledTonalButton(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("parent_namaz_locked_${slot.key}")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prayed ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { pendingConfirmSlot = slot },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("parent_namaz_mark_${slot.key}")
                        ) {
                            Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Prayed", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Daily Namaz Report (${historyByDate.size} Days Recorded)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (historyByDate.isEmpty()) {
            item {
                EmptyPlaceholderCard(
                    title = "No prayer check-ins recorded yet",
                    subtitle = "Tap 'Mark Prayed' above as your child completes each daily Namaz.",
                    icon = Icons.Default.Mosque
                )
            }
        } else {
            items(historyByDate, key = { it.key }) { (dateStr, dayRecords) ->
                val prayedKeys = dayRecords.map { it.prayerKey }.toSet()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "${prayedKeys.size}/5 Prayers",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DailyPrayerSlot.entries.forEach { slot ->
                                val done = slot.key in prayedKeys
                                Surface(
                                    shape = CircleShape,
                                    color = if (done) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = slot.shortBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (done) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun TeacherStudentNamazReportView(
    students: List<Student>,
    checkIns: List<StudentPrayerCheckIn>,
    todayDate: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val successBg = adaptiveSuccessBg(isDark)
    val successFg = adaptiveSuccessFg(isDark)

    var selectedClassFilter by remember { mutableStateOf("ALL") }
    val classNames = remember(students) {
        students.map { it.className.ifBlank { "General" } }.distinct().sorted()
    }
    val filteredStudents = remember(students, selectedClassFilter) {
        if (selectedClassFilter == "ALL") students
        else students.filter { it.className.ifBlank { "General" } == selectedClassFilter }
    }

    val monthPrefix = todayDate.take(7)
    val dayOfMonth = remember(todayDate) {
        todayDate.split("-").getOrNull(2)?.toIntOrNull()?.coerceIn(1, 31) ?: 1
    }

    val totalFullToday = remember(filteredStudents, checkIns, todayDate) {
        filteredStudents.count { st ->
            checkIns.count { it.studentId == st.id && it.date == todayDate } >= 5
        }
    }
    val avgMonthlyPct = remember(filteredStudents, checkIns, monthPrefix, dayOfMonth) {
        if (filteredStudents.isEmpty()) 0
        else {
            val totalPrayed = filteredStudents.sumOf { st ->
                checkIns.count { it.studentId == st.id && it.date.startsWith(monthPrefix) }
            }
            val possible = filteredStudents.size * dayOfMonth * 5
            ((totalPrayed * 100.0) / possible.coerceAtLeast(1)).toInt().coerceIn(0, 100)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (filteredStudents.isEmpty() && students.isEmpty()) {
            EmptyPlaceholderCard(
                title = "No assigned students yet",
                subtitle = "Student daily 5-prayer check-ins submitted from Parent Portals will appear here.",
                icon = Icons.Default.Mosque
            )
            return
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = successBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Class 5-Time Namaz Report",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = successFg
                            )
                            Text(
                                text = "$todayDate • ${filteredStudents.size} Students • $totalFullToday Completed 5/5 Today",
                                style = MaterialTheme.typography.bodySmall,
                                color = successFg.copy(alpha = 0.88f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "$avgMonthlyPct% Avg",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (classNames.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedClassFilter == "ALL",
                                onClick = { selectedClassFilter = "ALL" },
                                label = { Text("All (${students.size})") }
                            )
                        }
                        items(classNames) { clsName ->
                            FilterChip(
                                selected = selectedClassFilter == clsName,
                                onClick = { selectedClassFilter = clsName },
                                label = { Text(clsName) }
                            )
                        }
                    }
                }
            }

            items(filteredStudents, key = { it.id }) { st ->
                val stCheckIns = checkIns.filter { it.studentId == st.id }
                val todayKeys = stCheckIns.filter { it.date == todayDate }.map { it.prayerKey }.toSet()
                val monthCount = stCheckIns.count { it.date.startsWith(monthPrefix) }
                val stPct = ((monthCount * 100.0) / (dayOfMonth * 5).coerceAtLeast(1)).toInt().coerceIn(0, 100)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.fullName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Adm #${st.admissionNumber} • ${st.className}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                text = "${todayKeys.size}/5 Today • $stPct%",
                                containerColor = if (todayKeys.size >= 4) successBg else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (todayKeys.size >= 4) successFg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DailyPrayerSlot.entries.forEach { slot ->
                                val done = slot.key in todayKeys
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (done) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (done) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = slot.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (done) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(64.dp)) }
        }
    }
}
