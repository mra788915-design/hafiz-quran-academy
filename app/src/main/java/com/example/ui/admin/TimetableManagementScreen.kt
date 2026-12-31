package com.example.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AcademyClass
import com.example.data.models.ScheduleItem
import com.example.data.models.Teacher
import com.example.ui.AcademyViewModel
import com.example.ui.components.AcademyEmptyStateCard
import com.example.ui.components.BilingualSectionHeader
import com.example.ui.components.StatusBadgeChip
import com.example.ui.theme.AcademyTeal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDark

private val WEEK_DAYS = listOf("All", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

@Composable
fun TimetableManagementScreen(
    viewModel: AcademyViewModel,
    canEdit: Boolean = true,
    allowedClassIds: Set<String>? = null
) {
    val allSchedules by viewModel.schedules.collectAsStateWithLifecycle(initialValue = emptyList())
    val classes by viewModel.classes.collectAsStateWithLifecycle(initialValue = emptyList())
    val teachers by viewModel.teachers.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedDay by remember { mutableStateOf("All") }
    var showEditor by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<ScheduleItem?>(null) }

    val scopedClasses = remember(classes, allowedClassIds) {
        if (allowedClassIds == null) classes else classes.filter { it.id in allowedClassIds }
    }

    val visibleSchedules = remember(allSchedules, allowedClassIds, selectedDay) {
        allSchedules.filter { slot ->
            val matchScope = allowedClassIds == null || slot.classId in allowedClassIds
            val matchDay = selectedDay == "All" || slot.dayOfWeek.equals(selectedDay, ignoreCase = true)
            matchScope && matchDay
        }.sortedWith(compareBy({ WEEK_DAYS.indexOf(it.dayOfWeek) }, { it.startTime }))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BilingualSectionHeader(
                englishTitle = "Class Timetable & Rescheduling",
                urduTitle = "ٹائم ٹیبل و کلاس اوقات"
            )
            if (canEdit) {
                FilledTonalButton(
                    onClick = { showEditor = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("add_schedule_btn")
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Slot")
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WEEK_DAYS) { day ->
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(day.take(3)) }
                )
            }
        }

        if (visibleSchedules.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                AcademyEmptyStateCard(
                    icon = Icons.Default.CalendarMonth,
                    title = "No Timetable Slots",
                    subtitle = if (canEdit) "Tap Add Slot to schedule Halaqah timings or reschedule a class." else "No scheduled classes for this day."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleSchedules, key = { it.id }) { slot ->
                    val className = classes.firstOrNull { it.id == slot.classId }?.name ?: "Halaqah"
                    ScheduleSlotCard(
                        slot = slot,
                        className = className,
                        canEdit = canEdit,
                        onEdit = { editingSlot = slot },
                        onDelete = { viewModel.deleteSchedule(slot.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showEditor || editingSlot != null) {
        ScheduleEditorDialog(
            initial = editingSlot,
            classes = scopedClasses,
            teachers = teachers,
            onDismiss = {
                showEditor = false
                editingSlot = null
            },
            onSave = { classId, day, start, end, subject, teacherId, teacherName, isRescheduled, note ->
                viewModel.saveSchedule(
                    existingId = editingSlot?.id,
                    classId = classId,
                    dayOfWeek = day,
                    startTime = start,
                    endTime = end,
                    subjectOrHalaqah = subject,
                    teacherId = teacherId,
                    teacherName = teacherName,
                    isRescheduled = isRescheduled,
                    rescheduleNote = note
                ) {
                    showEditor = false
                    editingSlot = null
                }
            }
        )
    }
}

@Composable
private fun ScheduleSlotCard(
    slot: ScheduleItem,
    className: String,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(slot.subjectOrHalaqah, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text("$className • ${slot.dayOfWeek}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                StatusBadgeChip(
                    text = if (slot.isRescheduled) "Rescheduled" else "${slot.startTime} - ${slot.endTime}",
                    containerColor = if (slot.isRescheduled) GoldDark.copy(alpha = 0.16f) else AcademyTeal.copy(alpha = 0.14f),
                    contentColor = if (slot.isRescheduled) GoldDark else EmeraldDeep
                )
            }
            Text(
                "Timing: ${slot.startTime} – ${slot.endTime}" +
                    if (slot.teacherName.isNotBlank()) " • Ustadh: ${slot.teacherName}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (slot.isRescheduled && slot.rescheduleNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldDark.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Notice: ${slot.rescheduleNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldDark,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            if (canEdit) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onEdit) { Text("Edit / Reschedule") }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Slot", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleItem?,
    classes: List<AcademyClass>,
    teachers: List<Teacher>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, Boolean, String) -> Unit
) {
    var selectedClassId by remember { mutableStateOf(initial?.classId ?: classes.firstOrNull()?.id.orEmpty()) }
    var dayOfWeek by remember { mutableStateOf(initial?.dayOfWeek ?: "Monday") }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "04:00 PM") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "05:30 PM") }
    var subject by remember { mutableStateOf(initial?.subjectOrHalaqah ?: "Quran Nazra & Tajweed") }
    var selectedTeacherId by remember { mutableStateOf(initial?.teacherId ?: "") }
    var isRescheduled by remember { mutableStateOf(initial?.isRescheduled ?: false) }
    var rescheduleNote by remember { mutableStateOf(initial?.rescheduleNote ?: "") }

    var classMenu by remember { mutableStateOf(false) }
    var dayMenu by remember { mutableStateOf(false) }
    var teacherMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "Schedule Timetable Slot" else "Edit / Reschedule Class",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )

                ExposedDropdownMenuBox(expanded = classMenu, onExpandedChange = { classMenu = !classMenu }) {
                    val clsName = classes.firstOrNull { it.id == selectedClassId }?.name ?: "Select Halaqah"
                    OutlinedTextField(
                        value = clsName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Class / Halaqah") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(classMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = classMenu, onDismissRequest = { classMenu = false }) {
                        classes.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = {
                                selectedClassId = c.id
                                if (selectedTeacherId.isBlank() && c.assignedTeacherId.isNotBlank()) {
                                    selectedTeacherId = c.assignedTeacherId
                                }
                                classMenu = false
                            })
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = dayMenu, onExpandedChange = { dayMenu = !dayMenu }) {
                    OutlinedTextField(
                        value = dayOfWeek,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Day of Week") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(dayMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = dayMenu, onDismissRequest = { dayMenu = false }) {
                        WEEK_DAYS.drop(1).forEach { d ->
                            DropdownMenuItem(text = { Text(d) }, onClick = { dayOfWeek = d; dayMenu = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject / Halaqah Activity *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                ExposedDropdownMenuBox(expanded = teacherMenu, onExpandedChange = { teacherMenu = !teacherMenu }) {
                    val tName = teachers.firstOrNull { it.id == selectedTeacherId }?.fullName ?: "Assigned Ustadh"
                    OutlinedTextField(
                        value = tName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Teacher") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(teacherMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = teacherMenu, onDismissRequest = { teacherMenu = false }) {
                        teachers.filter { it.isActive }.forEach { t ->
                            DropdownMenuItem(text = { Text(t.fullName) }, onClick = { selectedTeacherId = t.id; teacherMenu = false })
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mark as Rescheduled", fontWeight = FontWeight.SemiBold)
                        Text("Sends live notice to Parents & Teachers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isRescheduled, onCheckedChange = { isRescheduled = it })
                }

                if (isRescheduled) {
                    OutlinedTextField(
                        value = rescheduleNote,
                        onValueChange = { rescheduleNote = it },
                        label = { Text("Reschedule Reason / Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = selectedClassId.isNotBlank() && subject.isNotBlank(),
                        onClick = {
                            val teacherName = teachers.firstOrNull { it.id == selectedTeacherId }?.fullName.orEmpty()
                            onSave(
                                selectedClassId,
                                dayOfWeek,
                                startTime.trim(),
                                endTime.trim(),
                                subject.trim(),
                                selectedTeacherId,
                                teacherName,
                                isRescheduled,
                                rescheduleNote.trim()
                            )
                        },
                        modifier = Modifier.testTag("save_schedule_btn")
                    ) { Text("Save Timetable") }
                }
            }
        }
    }
}
