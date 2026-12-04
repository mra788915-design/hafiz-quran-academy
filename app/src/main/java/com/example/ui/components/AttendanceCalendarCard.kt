package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AcademyHoliday
import com.example.data.models.ApprovalStatus
import com.example.data.models.AttendanceRecord
import com.example.data.models.AttendanceStatus
import com.example.data.models.HolidayType
import com.example.data.models.LeaveRequest
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveInfoBg
import com.example.ui.theme.adaptiveInfoFg
import com.example.ui.theme.adaptiveOrangeBg
import com.example.ui.theme.adaptiveOrangeFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import java.text.SimpleDateFormat
import java.util.*

private val DotBlueHoliday = Color(0xFF2563EB)
private val DotOrangeSunday = Color(0xFFF97316)
private val DotGreenPresent = Color(0xFF16A34A)
private val DotRedAbsent = Color(0xFFDC2626)
private val DotYellowLeave = Color(0xFFEAB308)
private val DotAmberLate = Color(0xFFEA580C)

enum class CalendarDateKind(val label: String, val dotColor: Color, val containerColor: Color) {
    HOLIDAY("Academy Holiday", DotBlueHoliday, Color(0xFFDBEAFE)),
    SUNDAY("Sunday (Weekly Off)", DotOrangeSunday, Color(0xFFFFEDD5)),
    PRESENT("Present", DotGreenPresent, Color(0xFFDCFCE7)),
    ABSENT("Absent", DotRedAbsent, Color(0xFFFEE2E2)),
    LATE("Late Arrival", DotAmberLate, Color(0xFFFFEDD5)),
    LEAVE("On Leave", DotYellowLeave, Color(0xFFFEF9C3)),
    UNMARKED("No Record", Color.Transparent, Color(0xFFF3F4F6))
}

@Composable
@ReadOnlyComposable
private fun CalendarDateKind.adaptiveBg(isDark: Boolean): Color = when (this) {
    CalendarDateKind.HOLIDAY -> adaptiveInfoBg(isDark)
    CalendarDateKind.SUNDAY -> adaptiveOrangeBg(isDark)
    CalendarDateKind.PRESENT -> adaptiveSuccessBg(isDark)
    CalendarDateKind.ABSENT -> adaptiveErrorBg(isDark)
    CalendarDateKind.LATE -> adaptiveOrangeBg(isDark)
    CalendarDateKind.LEAVE -> adaptiveWarningBg(isDark)
    CalendarDateKind.UNMARKED -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
@ReadOnlyComposable
private fun CalendarDateKind.adaptiveTitleFg(isDark: Boolean): Color = when (this) {
    CalendarDateKind.HOLIDAY -> adaptiveInfoFg(isDark)
    CalendarDateKind.SUNDAY -> adaptiveOrangeFg(isDark)
    CalendarDateKind.PRESENT -> adaptiveSuccessFg(isDark)
    CalendarDateKind.ABSENT -> adaptiveErrorFg(isDark)
    CalendarDateKind.LATE -> adaptiveOrangeFg(isDark)
    CalendarDateKind.LEAVE -> adaptiveWarningFg(isDark)
    CalendarDateKind.UNMARKED -> MaterialTheme.colorScheme.onSurface
}

private data class ResolvedDateState(
    val dateStr: String,
    val kind: CalendarDateKind,
    val title: String,
    val reason: String,
    val holiday: AcademyHoliday? = null,
    val attendance: AttendanceRecord? = null,
    val leave: LeaveRequest? = null
)

private fun resolveDateState(
    dateStr: String,
    dayOfWeek: Int,
    holidaysByDate: Map<String, AcademyHoliday>,
    attendanceByDate: Map<String, AttendanceRecord>,
    approvedLeaves: List<LeaveRequest>
): ResolvedDateState {
    val holiday = holidaysByDate[dateStr]
    val att = attendanceByDate[dateStr]
    val matchingLeave = approvedLeaves.firstOrNull { lv ->
        lv.status == ApprovalStatus.APPROVED && dateStr >= lv.fromDate && dateStr <= lv.toDate
    }

    if (holiday != null) {
        return ResolvedDateState(
            dateStr = dateStr,
            kind = CalendarDateKind.HOLIDAY,
            title = "Academy Holiday: ${holiday.title}",
            reason = holiday.reason.ifBlank { "Scheduled Academy Closure (${holiday.holidayType.displayLabel})." },
            holiday = holiday,
            attendance = att,
            leave = matchingLeave
        )
    }

    if (att != null) {
        return when (att.status) {
            AttendanceStatus.PRESENT -> ResolvedDateState(
                dateStr = dateStr,
                kind = CalendarDateKind.PRESENT,
                title = "Present in Academy",
                reason = att.remarks.ifBlank { "Student attended class on schedule." },
                attendance = att
            )
            AttendanceStatus.ABSENT -> ResolvedDateState(
                dateStr = dateStr,
                kind = CalendarDateKind.ABSENT,
                title = "Absent",
                reason = att.remarks.ifBlank { "Marked Absent by ${att.markedByTeacherId.ifBlank { "Ustadh / Admin" }}." },
                attendance = att
            )
            AttendanceStatus.LATE -> ResolvedDateState(
                dateStr = dateStr,
                kind = CalendarDateKind.LATE,
                title = "Late Arrival",
                reason = att.remarks.ifBlank { "Student arrived late to class." },
                attendance = att
            )
            AttendanceStatus.LEAVE -> {
                val leaveReason = buildString {
                    if (matchingLeave != null) {
                        append("${matchingLeave.leaveType}: ${matchingLeave.reason}")
                        if (matchingLeave.reviewerRemarks.isNotBlank()) {
                            append(" (${matchingLeave.reviewerRemarks})")
                        }
                    } else if (att.remarks.isNotBlank()) {
                        append(att.remarks)
                    } else {
                        append("Approved student leave.")
                    }
                }
                ResolvedDateState(
                    dateStr = dateStr,
                    kind = CalendarDateKind.LEAVE,
                    title = matchingLeave?.let { "Leave (${it.leaveType})" } ?: "Student Leave",
                    reason = leaveReason,
                    attendance = att,
                    leave = matchingLeave
                )
            }
        }
    }

    if (matchingLeave != null) {
        return ResolvedDateState(
            dateStr = dateStr,
            kind = CalendarDateKind.LEAVE,
            title = "Approved Leave (${matchingLeave.leaveType})",
            reason = matchingLeave.reason.ifBlank { "Approved leave from ${matchingLeave.fromDate} to ${matchingLeave.toDate}." },
            leave = matchingLeave
        )
    }

    if (dayOfWeek == Calendar.SUNDAY) {
        return ResolvedDateState(
            dateStr = dateStr,
            kind = CalendarDateKind.SUNDAY,
            title = "Sunday Weekly Off",
            reason = "Regular weekly Sunday holiday — no Academy classes."
        )
    }

    return ResolvedDateState(
        dateStr = dateStr,
        kind = CalendarDateKind.UNMARKED,
        title = "No Attendance Recorded",
        reason = "No attendance or holiday entry has been saved for $dateStr."
    )
}

/**
 * Interactive Monthly Attendance Calendar with color-coded bottom indicator dots:
 * - Blue: Academy Holiday (tap to inspect reason why Academy declared chuti)
 * - Orange: Sunday Weekly Off
 * - Green: Present
 * - Red: Absent (Orange-Amber for Late)
 * - Yellow: Leave (tap to inspect leave type & reason)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceCalendarCard(
    studentName: String,
    attendanceRecords: List<AttendanceRecord>,
    holidays: List<AcademyHoliday>,
    leaveRequests: List<LeaveRequest> = emptyList(),
    isAdmin: Boolean = false,
    onAddOrEditHolidayClick: ((dateStr: String, existing: AcademyHoliday?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val todayCal = remember { Calendar.getInstance() }
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time) }
    var displayedYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) } // 0..11
    var selectedDateStr by remember { mutableStateOf(todayStr) }

    val monthTitle = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    val holidaysByDate = remember(holidays) { holidays.associateBy { it.date.trim() } }
    val attendanceByDate = remember(attendanceRecords) { attendanceRecords.associateBy { it.date.trim() } }
    val approvedLeaves = remember(leaveRequests) {
        leaveRequests.filter { it.status == ApprovalStatus.APPROVED }
    }

    val daysInMonth = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val firstDayOffset = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday = 0 .. Saturday = 6
    }

    val cells = remember(displayedYear, displayedMonth, daysInMonth, firstDayOffset) {
        val list = mutableListOf<Int?>()
        repeat(firstDayOffset) { list.add(null) }
        for (d in 1..daysInMonth) list.add(d)
        while (list.size % 7 != 0) list.add(null)
        list.chunked(7)
    }

    val selectedDayState = remember(selectedDateStr, holidaysByDate, attendanceByDate, approvedLeaves) {
        val parsedCal = runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            Calendar.getInstance().apply { time = sdf.parse(selectedDateStr) ?: Date() }
        }.getOrElse { Calendar.getInstance() }
        resolveDateState(
            dateStr = selectedDateStr,
            dayOfWeek = parsedCal.get(Calendar.DAY_OF_WEEK),
            holidaysByDate = holidaysByDate,
            attendanceByDate = attendanceByDate,
            approvedLeaves = approvedLeaves
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_calendar_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Month Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Attendance Calendar",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "$studentName • Tap any date for reason",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("calendar_prev_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                    }
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("calendar_next_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                    }
                }
            }

            // Weekday Header Row (Sun - Sat)
            val weekLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            Row(modifier = Modifier.fillMaxWidth()) {
                weekLabels.forEachIndexed { idx, lbl ->
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (idx == 0) DotOrangeSunday else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Grid Rows
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEachIndexed { colIndex, day ->
                            if (day == null) {
                                Box(modifier = Modifier.weight(1f).height(46.dp))
                            } else {
                                val dateStr = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    displayedYear,
                                    displayedMonth + 1,
                                    day
                                )
                                val dayOfWeek = colIndex + 1 // Calendar.SUNDAY = 1
                                val state = resolveDateState(
                                    dateStr = dateStr,
                                    dayOfWeek = dayOfWeek,
                                    holidaysByDate = holidaysByDate,
                                    attendanceByDate = attendanceByDate,
                                    approvedLeaves = approvedLeaves
                                )
                                val isSelected = selectedDateStr == dateStr
                                val isToday = todayStr == dateStr

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                state.kind != CalendarDateKind.UNMARKED -> state.kind.adaptiveBg(isDark).copy(alpha = if (isDark) 0.55f else 0.5f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                            } else if (isToday) {
                                                Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedDateStr = dateStr }
                                        .testTag("calendar_day_$dateStr"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = if (dayOfWeek == Calendar.SUNDAY) adaptiveOrangeFg(isDark) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(state.kind.dotColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Color Dot Legend
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalendarLegendDot("Holiday", DotBlueHoliday)
                CalendarLegendDot("Sunday", DotOrangeSunday)
                CalendarLegendDot("Present", DotGreenPresent)
                CalendarLegendDot("Absent", DotRedAbsent)
                CalendarLegendDot("Leave", DotYellowLeave)
            }

            // Tap-for-Reason Detail Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = selectedDayState.kind.adaptiveBg(isDark),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedDayState.kind == CalendarDateKind.UNMARKED) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        selectedDayState.kind.dotColor.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_selected_reason_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selectedDayState.kind == CalendarDateKind.UNMARKED) MaterialTheme.colorScheme.outline
                                        else selectedDayState.kind.dotColor
                                    )
                            )
                            Text(
                                text = "${selectedDayState.dateStr} • ${selectedDayState.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = selectedDayState.kind.adaptiveTitleFg(isDark)
                            )
                        }
                        if (isAdmin && onAddOrEditHolidayClick != null) {
                            TextButton(
                                onClick = { onAddOrEditHolidayClick(selectedDayState.dateStr, selectedDayState.holiday) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("calendar_admin_holiday_action_btn")
                            ) {
                                Text(
                                    text = if (selectedDayState.holiday != null) "Edit Holiday" else "+ Holiday",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = selectedDayState.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = selectedDayState.kind.adaptiveTitleFg(isDark).copy(alpha = 0.88f)
                    )
                    if (selectedDayState.holiday != null) {
                        Text(
                            text = "Declared by ${selectedDayState.holiday.createdByName} (${selectedDayState.holiday.holidayType.displayLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptiveInfoFg(isDark)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditHolidayDialog(
    initialDate: String,
    existingHoliday: AcademyHoliday? = null,
    onDismiss: () -> Unit,
    onSave: (date: String, title: String, reason: String, type: HolidayType) -> Unit
) {
    var date by remember(existingHoliday, initialDate) {
        mutableStateOf(existingHoliday?.date ?: initialDate)
    }
    var title by remember(existingHoliday) {
        mutableStateOf(existingHoliday?.title ?: "")
    }
    var reason by remember(existingHoliday) {
        mutableStateOf(existingHoliday?.reason ?: "")
    }
    var holidayType by remember(existingHoliday) {
        mutableStateOf(existingHoliday?.holidayType ?: HolidayType.ACADEMY_BREAK)
    }
    var typeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.EventAvailable, contentDescription = null, tint = DotBlueHoliday) },
        title = {
            Text(
                text = if (existingHoliday == null) "Declare Academy Holiday" else "Edit Academy Holiday",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Holiday Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_date_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Holiday Title (e.g. Eid Holiday)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_title_input")
                )
                ExposedDropdownMenuBox(
                    expanded = typeExpanded,
                    onExpandedChange = { typeExpanded = !typeExpanded }
                ) {
                    OutlinedTextField(
                        value = holidayType.displayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Holiday Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        HolidayType.entries.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.displayLabel) },
                                onClick = {
                                    holidayType = t
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (Academy ne kis waja se chuti di hai)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holiday_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(date, title, reason, holidayType) },
                enabled = date.trim().length >= 8 && title.trim().length >= 2 && reason.trim().length >= 2,
                modifier = Modifier.testTag("save_holiday_confirm_btn")
            ) {
                Text(if (existingHoliday == null) "Announce Holiday" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
