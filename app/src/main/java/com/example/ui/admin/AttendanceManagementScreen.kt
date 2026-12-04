package com.example.ui.admin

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.components.AddOrEditHolidayDialog
import com.example.ui.components.AnimatedPillTabRow
import com.example.ui.components.AttendanceCalendarCard
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.LeaveRequestCardItem
import com.example.ui.components.PortalTabSpec
import com.example.ui.components.ReviewLeaveDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveAccentInk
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
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceManagementScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val classes by viewModel.classes.collectAsState(initial = emptyList())
    val allLeaves by viewModel.leaveRequestsList.collectAsState(initial = emptyList())
    val holidays by viewModel.holidays.collectAsState(initial = emptyList())
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val allAttendance by viewModel.allAttendance.collectAsState(initial = emptyList())

    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Daily Attendance, 1 = Leave Requests, 2 = Calendar & Holidays
    var leaveToReview by remember { mutableStateOf<Pair<LeaveRequest, Boolean>?>(null) }
    var leaveToDelete by remember { mutableStateOf<LeaveRequest?>(null) }

    var showHolidayDialog by remember { mutableStateOf(false) }
    var editingHoliday by remember { mutableStateOf<AcademyHoliday?>(null) }
    var holidayDialogInitialDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var deletingHoliday by remember { mutableStateOf<AcademyHoliday?>(null) }

    var selectedClass by remember { mutableStateOf<AcademyClass?>(null) }
    var selectedDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var showClearDateConfirm by remember { mutableStateOf(false) }

    var selectedCalendarStudent by remember { mutableStateOf<Student?>(null) }
    var calendarStudentExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(allStudents) {
        if (selectedCalendarStudent == null || allStudents.none { it.id == selectedCalendarStudent?.id }) {
            selectedCalendarStudent = allStudents.firstOrNull()
        }
    }

    val sortedLeaves = remember(allLeaves) {
        allLeaves.sortedWith(compareBy<LeaveRequest> { it.status != ApprovalStatus.PENDING }.thenByDescending { it.createdAt })
    }
    val pendingLeavesCount = remember(allLeaves) { allLeaves.count { it.status == ApprovalStatus.PENDING } }

    LaunchedEffect(classes) {
        if (selectedClass == null || classes.none { it.id == selectedClass?.id }) {
            selectedClass = classes.firstOrNull()
        }
    }

    val studentsInClass by remember(selectedClass) {
        if (selectedClass != null) {
            viewModel.repository.getStudentsByClass(selectedClass!!.id)
        } else {
            flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    val existingAttendance by remember(selectedClass, selectedDate) {
        if (selectedClass != null) {
            viewModel.repository.getAttendanceByClassAndDate(selectedClass!!.id, selectedDate)
        } else {
            flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    val existingByStudentId = remember(existingAttendance) {
        existingAttendance.associateBy { it.studentId }
    }

    val attendanceMap = remember { mutableStateMapOf<String, AttendanceStatus>() }
    val remarksMap = remember { mutableStateMapOf<String, String>() }

    LaunchedEffect(studentsInClass, existingAttendance) {
        attendanceMap.clear()
        remarksMap.clear()
        studentsInClass.forEach { student ->
            val rec = existingByStudentId[student.id]
            attendanceMap[student.id] = rec?.status ?: AttendanceStatus.PRESENT
            if (rec != null && rec.remarks.isNotBlank()) {
                remarksMap[student.id] = rec.remarks
            }
        }
    }

    var classExpanded by remember { mutableStateOf(false) }

    val presentCount = attendanceMap.values.count { it == AttendanceStatus.PRESENT }
    val absentCount = attendanceMap.values.count { it == AttendanceStatus.ABSENT }
    val lateCount = attendanceMap.values.count { it == AttendanceStatus.LATE }
    val leaveCount = attendanceMap.values.count { it == AttendanceStatus.LEAVE }

    val selectedDateHoliday = remember(holidays, selectedDate) {
        holidays.firstOrNull { it.date.trim() == selectedDate.trim() }
    }
    val isSelectedDateSunday = remember(selectedDate) {
        runCatching {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate.trim())
            if (d != null) {
                Calendar.getInstance().apply { time = d }.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            } else false
        }.getOrDefault(false)
    }

    if (showClearDateConfirm && selectedClass != null) {
        AlertDialog(
            onDismissRequest = { showClearDateConfirm = false },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Clear Attendance for $selectedDate?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove all ${existingAttendance.size} saved attendance records for ${selectedClass!!.name} on $selectedDate?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearClassAttendanceForDate(selectedClass!!.id, selectedDate)
                        showClearDateConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_clear_attendance_date_btn")
                ) {
                    Text("Clear Records")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDateConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (selectedSubTab == 0 && studentsInClass.isNotEmpty()) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "$presentCount / ${studentsInClass.size} Present",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (existingAttendance.isNotEmpty()) "Saved (${existingAttendance.size}) • Tap Save to Update"
                                else if (absentCount > 0) "$absentCount Absent"
                                else "Not saved yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (absentCount > 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (existingAttendance.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showClearDateConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                                    modifier = Modifier.testTag("clear_attendance_date_btn")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Date", fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    val cls = selectedClass ?: return@Button
                                    viewModel.saveAttendance(
                                        classId = cls.id,
                                        className = cls.name,
                                        date = selectedDate,
                                        records = attendanceMap.toMap(),
                                        remarks = remarksMap.toMap()
                                    ) {}
                                },
                                modifier = Modifier.testTag("save_attendance_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (existingAttendance.isNotEmpty()) "Update" else "Save")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AnimatedPillTabRow(
                tabs = listOf(
                    PortalTabSpec(
                        label = "Daily Mark",
                        icon = Icons.Default.FactCheck,
                        testTag = "admin_tab_daily_attendance"
                    ),
                    PortalTabSpec(
                        label = "Leaves",
                        icon = Icons.Default.EventNote,
                        testTag = "admin_tab_leave_requests",
                        badgeCount = if (pendingLeavesCount > 0) pendingLeavesCount else allLeaves.size,
                        showLiveDot = pendingLeavesCount > 0
                    ),
                    PortalTabSpec(
                        label = "Calendar & Holidays",
                        icon = Icons.Default.CalendarMonth,
                        testTag = "admin_tab_calendar_holidays",
                        badgeCount = holidays.size
                    )
                ),
                selectedIndex = selectedSubTab,
                onSelectTab = { selectedSubTab = it }
            )

            when (selectedSubTab) {
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Student Leave Applications",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Approving a leave request automatically marks LEAVE in the Attendance Register & Calendar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (sortedLeaves.isEmpty()) {
                            EmptyPlaceholderCard(
                                title = "No leave requests yet",
                                subtitle = "Leave applications submitted from Parent Portals will appear here for Admin & Teacher approval.",
                                icon = Icons.Default.EventBusy
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(sortedLeaves, key = { it.id }) { leave ->
                                    LeaveRequestCardItem(
                                        leave = leave,
                                        showReviewerActions = true,
                                        showCancelOrDeleteAction = true,
                                        deleteLabel = "Delete",
                                        onApprove = { leaveToReview = leave to true },
                                        onReject = { leaveToReview = leave to false },
                                        onDelete = { leaveToDelete = leave }
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val calStudent = selectedCalendarStudent
                    val calStudentAtt = remember(allAttendance, calStudent) {
                        if (calStudent == null) emptyList()
                        else allAttendance.filter { it.studentId == calStudent.id }
                    }
                    val calStudentLeaves = remember(allLeaves, calStudent) {
                        if (calStudent == null) emptyList()
                        else allLeaves.filter { it.studentId == calStudent.id }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Button(
                                onClick = {
                                    editingHoliday = null
                                    holidayDialogInitialDate = selectedDate
                                    showHolidayDialog = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_declare_holiday_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Declare Academy Holiday (Notify Everyone)", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (allStudents.isNotEmpty()) {
                            item {
                                ExposedDropdownMenuBox(
                                    expanded = calendarStudentExpanded,
                                    onExpandedChange = { calendarStudentExpanded = !calendarStudentExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = calStudent?.let { "${it.fullName} (${it.className})" } ?: "Select Student",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Inspect Student Monthly Calendar") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = calendarStudentExpanded) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                        singleLine = true
                                    )
                                    ExposedDropdownMenu(
                                        expanded = calendarStudentExpanded,
                                        onDismissRequest = { calendarStudentExpanded = false }
                                    ) {
                                        allStudents.forEach { st ->
                                            DropdownMenuItem(
                                                text = { Text("${st.fullName} • ${st.className}") },
                                                onClick = {
                                                    selectedCalendarStudent = st
                                                    calendarStudentExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                AttendanceCalendarCard(
                                    studentName = calStudent?.fullName ?: "Academy Schedule",
                                    attendanceRecords = calStudentAtt,
                                    holidays = holidays,
                                    leaveRequests = calStudentLeaves,
                                    isAdmin = true,
                                    onAddOrEditHolidayClick = { clickedDate, existing ->
                                        editingHoliday = existing
                                        holidayDialogInitialDate = clickedDate
                                        showHolidayDialog = true
                                    }
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Declared Academy Holidays (${holidays.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (holidays.isEmpty()) {
                            item {
                                EmptyPlaceholderCard(
                                    title = "No Academy Holidays Declared",
                                    subtitle = "Tap 'Declare Academy Holiday' above or '+ Holiday' on any calendar date to announce a break with reason.",
                                    icon = Icons.Default.EventAvailable
                                )
                            }
                        } else {
                            items(holidays, key = { it.id }) { holiday ->
                                val isDark = LocalIsDarkTheme.current
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = adaptiveInfoBg(isDark),
                                    border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                StatusBadge(holiday.date, Color(0xFF2563EB), Color.White)
                                                StatusBadge(
                                                    holiday.holidayType.displayLabel,
                                                    MaterialTheme.colorScheme.surface,
                                                    adaptiveInfoFg(isDark)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = holiday.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = adaptiveInfoFg(isDark)
                                            )
                                            Text(
                                                text = holiday.reason,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = adaptiveInfoFg(isDark).copy(alpha = 0.9f)
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    editingHoliday = holiday
                                                    holidayDialogInitialDate = holiday.date
                                                    showHolidayDialog = true
                                                }
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit Holiday", tint = adaptiveInfoFg(isDark))
                                            }
                                            IconButton(onClick = { deletingHoliday = holiday }) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete Holiday",
                                                    tint = adaptiveAccentInk(isDark, Color(0xFFDC2626), Color(0xFFFCA5A5))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = classExpanded,
                                onExpandedChange = { classExpanded = !classExpanded },
                                modifier = Modifier.weight(1.3f)
                            ) {
                                OutlinedTextField(
                                    value = selectedClass?.name ?: "Select Class",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Halaqah / Class") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                    singleLine = true
                                )
                                ExposedDropdownMenu(
                                    expanded = classExpanded,
                                    onDismissRequest = { classExpanded = false }
                                ) {
                                    classes.forEach { cls ->
                                        DropdownMenuItem(
                                            text = { Text(cls.name) },
                                            onClick = {
                                                selectedClass = cls
                                                classExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = selectedDate,
                                onValueChange = { selectedDate = it },
                                label = { Text("Date (YYYY-MM-DD)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        val isDark = LocalIsDarkTheme.current
                        if (selectedDateHoliday != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = adaptiveInfoBg(isDark),
                                border = BorderStroke(1.dp, adaptiveInfoFg(isDark).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.EventAvailable, contentDescription = null, tint = adaptiveInfoFg(isDark), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Academy Holiday: ${selectedDateHoliday.title} — ${selectedDateHoliday.reason}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = adaptiveInfoFg(isDark)
                                    )
                                }
                            }
                        } else if (isSelectedDateSunday) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = adaptiveOrangeBg(isDark),
                                border = BorderStroke(1.dp, adaptiveOrangeFg(isDark).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Weekend, contentDescription = null, tint = adaptiveOrangeFg(isDark), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Sunday Weekly Off — Calendar shows an orange weekly off dot for $selectedDate.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = adaptiveOrangeFg(isDark)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatPill("Present: $presentCount", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark), Modifier.weight(1f))
                            StatPill("Absent: $absentCount", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark), Modifier.weight(1f))
                            StatPill("Late: $lateCount", adaptiveWarningBg(isDark), adaptiveWarningFg(isDark), Modifier.weight(1f))
                            StatPill("Leave: $leaveCount", adaptiveInfoBg(isDark), adaptiveInfoFg(isDark), Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (studentsInClass.isEmpty()) {
                            EmptyPlaceholderCard(
                                title = "No students in this class",
                                subtitle = "Assign students to this class in the Admissions tab to mark daily attendance.",
                                icon = Icons.Default.FactCheck
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(studentsInClass, key = { it.id }) { student ->
                                    val currentStatus = attendanceMap[student.id] ?: AttendanceStatus.PRESENT
                                    val savedRecord = existingByStudentId[student.id]
                                    AttendanceStudentRow(
                                        student = student,
                                        status = currentStatus,
                                        remark = remarksMap[student.id] ?: "",
                                        isSavedInCloud = savedRecord != null,
                                        onStatusChange = { newStatus ->
                                            attendanceMap[student.id] = newStatus
                                        },
                                        onRemarkChange = { newRemark ->
                                            remarksMap[student.id] = newRemark
                                        },
                                        onDeleteRecord = savedRecord?.let { rec ->
                                            { viewModel.deleteAttendanceRecord(rec.id) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHolidayDialog) {
        AddOrEditHolidayDialog(
            initialDate = holidayDialogInitialDate,
            existingHoliday = editingHoliday,
            onDismiss = {
                showHolidayDialog = false
                editingHoliday = null
            },
            onSave = { date, title, reason, type ->
                viewModel.saveAcademyHoliday(
                    existingId = editingHoliday?.id,
                    date = date,
                    title = title,
                    reason = reason,
                    holidayType = type
                ) {
                    showHolidayDialog = false
                    editingHoliday = null
                }
            }
        )
    }

    deletingHoliday?.let { holiday ->
        AlertDialog(
            onDismissRequest = { deletingHoliday = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Academy Holiday?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${holiday.title}' (${holiday.date}) from the Academy Calendar?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAcademyHoliday(holiday.id)
                        deletingHoliday = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingHoliday = null }) { Text("Cancel") }
            }
        )
    }

    leaveToReview?.let { (leave, approve) ->
        ReviewLeaveDialog(
            leave = leave,
            initialApprove = approve,
            onDismiss = { leaveToReview = null },
            onConfirm = { approvedChoice, remarks ->
                viewModel.reviewLeaveRequest(leave.id, approvedChoice, remarks) {
                    leaveToReview = null
                }
            }
        )
    }

    leaveToDelete?.let { leave ->
        AlertDialog(
            onDismissRequest = { leaveToDelete = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Delete Leave Request?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove leave request for ${leave.studentName} (${leave.fromDate} to ${leave.toDate})?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteLeaveRequest(leave.id)
                        leaveToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { leaveToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AttendanceStudentRow(
    student: Student,
    status: AttendanceStatus,
    remark: String,
    isSavedInCloud: Boolean = false,
    onStatusChange: (AttendanceStatus) -> Unit,
    onRemarkChange: (String) -> Unit,
    onDeleteRecord: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = student.fullName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (isSavedInCloud) {
                            val isDark = LocalIsDarkTheme.current
                            StatusBadge("SAVED", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
                        }
                    }
                    Text(
                        text = "Adm #${student.admissionNumber} • S/o ${student.guardianName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusButton("P", AttendanceStatus.PRESENT, status == AttendanceStatus.PRESENT, Color(0xFF15803D)) {
                        onStatusChange(AttendanceStatus.PRESENT)
                    }
                    StatusButton("A", AttendanceStatus.ABSENT, status == AttendanceStatus.ABSENT, Color(0xFFDC2626)) {
                        onStatusChange(AttendanceStatus.ABSENT)
                    }
                    StatusButton("L", AttendanceStatus.LATE, status == AttendanceStatus.LATE, Color(0xFFD97706)) {
                        onStatusChange(AttendanceStatus.LATE)
                    }
                    StatusButton("Lv", AttendanceStatus.LEAVE, status == AttendanceStatus.LEAVE, Color(0xFF2563EB)) {
                        onStatusChange(AttendanceStatus.LEAVE)
                    }
                    if (onDeleteRecord != null) {
                        IconButton(
                            onClick = onDeleteRecord,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("delete_attendance_${student.id}")
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "Remove Attendance Record",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (status != AttendanceStatus.PRESENT || remark.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = remark,
                    onValueChange = onRemarkChange,
                    placeholder = { Text("Reason / remark (optional)", fontSize = 11.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun StatusButton(
    label: String,
    status: AttendanceStatus,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) activeColor else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
fun StatPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(vertical = 6.dp),
            textAlign = TextAlign.Center
        )
    }
}
