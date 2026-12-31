package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AcademyClass
import com.example.data.models.DigitalHomework
import com.example.data.models.QuranRecitationSubmission
import com.example.data.models.Student
import com.example.data.models.StudentStatus
import com.example.ui.AcademyViewModel
import com.example.ui.theme.AcademyTeal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDark
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworkAndRecitationScreen(
    viewModel: AcademyViewModel,
    isTeacherOrAdmin: Boolean,
    assignedClassesOverride: List<AcademyClass>? = null,
    studentScopeOverride: List<Student>? = null,
    selectedChild: Student? = null
) {
    val context = LocalContext.current
    val allHomework by viewModel.digitalHomework.collectAsStateWithLifecycle(initialValue = emptyList())
    val allRecitations by viewModel.recitations.collectAsStateWithLifecycle(initialValue = emptyList())
    val classes by viewModel.classes.collectAsStateWithLifecycle(initialValue = emptyList())
    val students by viewModel.students.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Digital Homework, 1 = Audio Tilawat
    var showAssignHomework by remember { mutableStateOf(false) }
    var submittingHomework by remember { mutableStateOf<DigitalHomework?>(null) }
    var showRecordTilawat by remember { mutableStateOf(false) }
    var reviewingRecitation by remember { mutableStateOf<QuranRecitationSubmission?>(null) }

    var playingId by remember { mutableStateOf<String?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activePlayer?.release() }
            activePlayer = null
        }
    }

    val scopedClasses = remember(classes, assignedClassesOverride, selectedChild) {
        when {
            assignedClassesOverride != null -> assignedClassesOverride
            selectedChild != null -> classes.filter { it.id == selectedChild.classId }
            else -> classes
        }
    }
    val scopedClassIds = remember(scopedClasses) { scopedClasses.map { it.id }.toSet() }
    val scopedStudents = remember(students, studentScopeOverride, selectedChild) {
        when {
            selectedChild != null -> listOf(selectedChild)
            studentScopeOverride != null -> studentScopeOverride.filter { it.status != StudentStatus.WITHDRAWN }
            else -> students.filter { it.status != StudentStatus.WITHDRAWN }
        }
    }
    val scopedStudentIds = remember(scopedStudents) { scopedStudents.map { it.id }.toSet() }

    val visibleHomework = remember(allHomework, isTeacherOrAdmin, scopedClassIds, selectedChild) {
        allHomework.filter { hw ->
            if (selectedChild != null) hw.classId == selectedChild.classId || hw.classId.isBlank()
            else if (assignedClassesOverride != null) hw.classId in scopedClassIds
            else true
        }
    }

    val visibleRecitations = remember(allRecitations, scopedStudentIds, selectedChild) {
        allRecitations.filter { rec ->
            if (selectedChild != null) rec.studentId == selectedChild.id
            else if (studentScopeOverride != null) rec.studentId in scopedStudentIds
            else true
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Digital Homework (${visibleHomework.size})") },
                leadingIcon = { Icon(Icons.Default.Assignment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_homework")
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Tilawat Audio (${visibleRecitations.size})") },
                leadingIcon = { Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_recitations")
            )
        }

        if (selectedTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BilingualSectionHeader("Digital Homework", "آن لائن ہوم ورک")
                if (isTeacherOrAdmin) {
                    FilledTonalButton(
                        onClick = { showAssignHomework = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("assign_homework_btn")
                    ) {
                        Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Assign")
                    }
                }
            }
            if (visibleHomework.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    AcademyEmptyStateCard(
                        icon = Icons.Default.AssignmentTurnedIn,
                        title = "No Homework Assigned",
                        subtitle = if (isTeacherOrAdmin) "Assign Sabaq, Sabqi, Manzil, or Dua homework for your Halaqah." else "Assigned homework from Ustadh will appear here."
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleHomework, key = { it.id }) { hw ->
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(hw.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                    StatusBadgeChip(
                                        hw.status,
                                        if (hw.status == "SUBMITTED") AcademyTeal.copy(alpha = 0.14f) else GoldDark.copy(alpha = 0.14f),
                                        if (hw.status == "SUBMITTED") EmeraldDeep else GoldDark
                                    )
                                }
                                Text("${hw.homeworkType} • ${hw.className.ifBlank { "All Classes" }} • Due: ${hw.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                if (hw.description.isNotBlank()) {
                                    Text(hw.description, style = MaterialTheme.typography.bodySmall)
                                }
                                if (hw.parentSubmissionNote.isNotBlank()) {
                                    Text(
                                        "Submission (${hw.submittedByStudentName}): ${hw.parentSubmissionNote}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldDeep
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    if (!isTeacherOrAdmin && selectedChild != null) {
                                        FilledTonalButton(onClick = { submittingHomework = hw }) {
                                            Text(if (hw.status == "SUBMITTED") "Update Submission" else "Submit Note")
                                        }
                                    } else if (isTeacherOrAdmin) {
                                        IconButton(onClick = { viewModel.deleteDigitalHomework(hw.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Homework", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BilingualSectionHeader("Quran Audio Tilawat", "تلاوتِ قرآن آڈیو")
                if (scopedStudents.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = { showRecordTilawat = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("record_tilawat_btn")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Record Tilawat")
                    }
                }
            }
            if (visibleRecitations.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    AcademyEmptyStateCard(
                        icon = Icons.Default.GraphicEq,
                        title = "No Audio Submissions Yet",
                        subtitle = "Record a short Quran Tilawat clip (.m4a) for Ustadh review and Tajweed grading."
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleRecitations, key = { it.id }) { rec ->
                        val isPlayingThis = playingId == rec.id
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.studentName} • ${rec.surahName}", fontWeight = FontWeight.Bold)
                                        Text(
                                            "Para ${rec.juzNumber} • Ayat ${rec.ayatRange} • ${rec.durationSeconds}s",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusBadgeChip(
                                        if (rec.status == "REVIEWED") "Graded ${rec.score.toInt()}/${rec.maxScore.toInt()}" else "Pending Review",
                                        if (rec.status == "REVIEWED") AcademyTeal.copy(alpha = 0.14f) else GoldDark.copy(alpha = 0.14f),
                                        if (rec.status == "REVIEWED") EmeraldDeep else GoldDark
                                    )
                                }
                                if (rec.teacherFeedback.isNotBlank()) {
                                    Text("Ustadh Feedback (${rec.rating}): ${rec.teacherFeedback}", style = MaterialTheme.typography.bodySmall, color = EmeraldDeep)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isPlayingThis) {
                                                runCatching { activePlayer?.stop(); activePlayer?.release() }
                                                activePlayer = null
                                                playingId = null
                                            } else {
                                                runCatching { activePlayer?.release() }
                                                val file = File(rec.localAudioPath)
                                                if (!file.exists()) {
                                                    Toast.makeText(context, "Audio recorded on another device; unavailable locally.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    runCatching {
                                                        val mp = MediaPlayer().apply {
                                                            setDataSource(file.absolutePath)
                                                            prepare()
                                                            setOnCompletionListener { playingId = null; release() }
                                                            start()
                                                        }
                                                        activePlayer = mp
                                                        playingId = rec.id
                                                    }.onFailure {
                                                        Toast.makeText(context, "Playback error: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(if (isPlayingThis) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isPlayingThis) "Stop" else "Play Audio")
                                    }
                                    if (isTeacherOrAdmin) {
                                        FilledTonalButton(onClick = { reviewingRecitation = rec }) {
                                            Text("Grade Tilawat")
                                        }
                                        IconButton(onClick = { viewModel.deleteRecitation(rec.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Recording", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAssignHomework) {
        AssignHomeworkDialog(
            classes = scopedClasses,
            onDismiss = { showAssignHomework = false },
            onSave = { title, desc, hwType, classId, due ->
                viewModel.saveDigitalHomework(
                    title = title,
                    description = desc,
                    homeworkType = hwType,
                    classId = classId,
                    dueDate = due
                ) { showAssignHomework = false }
            }
        )
    }

    submittingHomework?.let { hw ->
        selectedChild?.let { child ->
            SubmitHomeworkNoteDialog(
                homework = hw,
                onDismiss = { submittingHomework = null },
                onSubmit = { note ->
                    viewModel.submitHomeworkAsParent(hw.id, child.id, note) {
                        submittingHomework = null
                    }
                }
            )
        }
    }

    if (showRecordTilawat && scopedStudents.isNotEmpty()) {
        RecordTilawatAudioDialog(
            students = scopedStudents,
            onDismiss = { showRecordTilawat = false },
            onSubmit = { studentId, surah, juz, ayat, seconds, path, notes ->
                viewModel.submitRecitation(studentId, surah, juz, ayat, seconds, path, notes) {
                    showRecordTilawat = false
                }
            }
        )
    }

    reviewingRecitation?.let { rec ->
        ReviewRecitationDialog(
            recitation = rec,
            onDismiss = { reviewingRecitation = null },
            onSave = { score, rating, feedback ->
                viewModel.reviewRecitation(rec.id, score, 100.0, rating, feedback) {
                    reviewingRecitation = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignHomeworkDialog(
    classes: List<AcademyClass>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hwType by remember { mutableStateOf("Sabaq") }
    var selectedClassId by remember { mutableStateOf(classes.firstOrNull()?.id.orEmpty()) }
    var dueDate by remember { mutableStateOf(today) }
    var clsMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Assign Digital Homework", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Homework Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Sabaq", "Sabqi", "Manzil", "Dua/Tajweed").forEach { t ->
                        FilterChip(selected = hwType == t, onClick = { hwType = t }, label = { Text(t) })
                    }
                }
                ExposedDropdownMenuBox(expanded = clsMenu, onExpandedChange = { clsMenu = !clsMenu }) {
                    val clsName = classes.firstOrNull { it.id == selectedClassId }?.name ?: "Select Class"
                    OutlinedTextField(
                        value = clsName, onValueChange = {}, readOnly = true, label = { Text("Halaqah") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(clsMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = clsMenu, onDismissRequest = { clsMenu = false }) {
                        classes.forEach { c ->
                            DropdownMenuItem(text = { Text(c.name) }, onClick = { selectedClassId = c.id; clsMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(enabled = title.isNotBlank() && selectedClassId.isNotBlank(), onClick = {
                        onSave(title.trim(), desc.trim(), hwType, selectedClassId, dueDate.trim())
                    }) { Text("Assign") }
                }
            }
        }
    }
}

@Composable
private fun SubmitHomeworkNoteDialog(
    homework: DigitalHomework,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var note by remember { mutableStateOf(homework.parentSubmissionNote) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Submit Homework: ${homework.title}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Completion Note / Questions *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(enabled = note.isNotBlank(), onClick = { onSubmit(note.trim()) }) { Text("Submit") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordTilawatAudioDialog(
    students: List<Student>,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int, String, Int, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedStudentId by remember { mutableStateOf(students.first().id) }
    var surahName by remember { mutableStateOf("Surah Al-Fatihah") }
    var juzText by remember { mutableStateOf("1") }
    var ayatRange by remember { mutableStateOf("1-7") }
    var notes by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordedFilePath by remember { mutableStateOf("") }
    var recordedSeconds by remember { mutableIntStateOf(0) }
    var recStartMillis by remember { mutableLongStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var studentMenu by remember { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            Toast.makeText(context, "Microphone permission is required to record Quran Tilawat.", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                recorder?.stop()
                recorder?.release()
            }
            recorder = null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Record Quran Tilawat Audio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                if (students.size > 1) {
                    ExposedDropdownMenuBox(expanded = studentMenu, onExpandedChange = { studentMenu = !studentMenu }) {
                        val sName = students.firstOrNull { it.id == selectedStudentId }?.fullName ?: "Select Student"
                        OutlinedTextField(
                            value = sName, onValueChange = {}, readOnly = true, label = { Text("Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(studentMenu) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                            students.forEach { s ->
                                DropdownMenuItem(text = { Text(s.fullName) }, onClick = { selectedStudentId = s.id; studentMenu = false })
                            }
                        }
                    }
                }
                OutlinedTextField(value = surahName, onValueChange = { surahName = it }, label = { Text("Surah Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = juzText, onValueChange = { juzText = it.filter { c -> c.isDigit() } }, label = { Text("Para #") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ayatRange, onValueChange = { ayatRange = it }, label = { Text("Ayat Range") }, singleLine = true, modifier = Modifier.weight(2f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Student / Parent Note") }, modifier = Modifier.fillMaxWidth())

                if (!hasMicPermission) {
                    OutlinedButton(
                        onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.MicOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Allow Microphone Permission")
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            if (!isRecording) {
                                val dir = File(context.filesDir, "recitations").apply { if (!exists()) mkdirs() }
                                val outFile = File(dir, "tilawat_${System.currentTimeMillis()}.m4a")
                                runCatching {
                                    val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        MediaRecorder(context)
                                    } else {
                                        @Suppress("DEPRECATION")
                                        MediaRecorder()
                                    }
                                    mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                                    mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                    mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                    mr.setOutputFile(outFile.absolutePath)
                                    mr.prepare()
                                    mr.start()
                                    recorder = mr
                                    recordedFilePath = outFile.absolutePath
                                    recStartMillis = System.currentTimeMillis()
                                    isRecording = true
                                }.onFailure {
                                    Toast.makeText(context, "Could not start recording: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                runCatching {
                                    recorder?.stop()
                                    recorder?.release()
                                }
                                recorder = null
                                isRecording = false
                                recordedSeconds = ((System.currentTimeMillis() - recStartMillis) / 1000L).toInt().coerceAtLeast(1)
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isRecording) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("toggle_tilawat_recording_btn")
                    ) {
                        Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                isRecording -> "Stop Recording..."
                                recordedFilePath.isNotBlank() -> "Re-record Audio (${recordedSeconds}s ready)"
                                else -> "Start Audio Recording (.m4a)"
                            }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        enabled = !isRecording && recordedFilePath.isNotBlank() && surahName.isNotBlank(),
                        onClick = {
                            onSubmit(
                                selectedStudentId,
                                surahName.trim(),
                                juzText.toIntOrNull()?.coerceIn(1, 30) ?: 1,
                                ayatRange.trim(),
                                recordedSeconds.coerceAtLeast(1),
                                recordedFilePath,
                                notes.trim()
                            )
                        }
                    ) { Text("Submit Tilawat") }
                }
            }
        }
    }
}

@Composable
private fun ReviewRecitationDialog(
    recitation: QuranRecitationSubmission,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit
) {
    var scoreText by remember { mutableStateOf("90") }
    var rating by remember { mutableStateOf("Excellent") }
    var feedback by remember { mutableStateOf(recitation.teacherFeedback.ifBlank { "MashaAllah clear Tajweed and Makharij." }) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Grade Tilawat • ${recitation.studentName}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(value = scoreText, onValueChange = { scoreText = it.filter { c -> c.isDigit() } }, label = { Text("Score (out of 100)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Mumtaz", "Excellent", "Good", "Revise").forEach { r ->
                        FilterChip(selected = rating == r, onClick = { rating = r }, label = { Text(r) })
                    }
                }
                OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("Ustadh Feedback") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = {
                        onSave(scoreText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 85.0, rating, feedback.trim())
                    }) { Text("Save Grade") }
                }
            }
        }
    }
}
