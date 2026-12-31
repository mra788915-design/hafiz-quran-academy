package com.example.ui.admin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.HolidayType
import com.example.data.models.StudentStatus
import com.example.ui.AcademyViewModel
import com.example.ui.components.AcademyEmptyStateCard
import com.example.ui.components.BilingualSectionHeader
import com.example.ui.components.StatusBadgeChip
import com.example.ui.theme.AcademyTeal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDark
import com.example.util.ChallanPdfGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AcademyEnterpriseHubScreen(viewModel: AcademyViewModel) {
    val context = LocalContext.current
    val students by viewModel.students.collectAsStateWithLifecycle(initialValue = emptyList())
    val teachers by viewModel.teachers.collectAsStateWithLifecycle(initialValue = emptyList())
    val branches by viewModel.branches.collectAsStateWithLifecycle(initialValue = emptyList())
    val holidays by viewModel.holidays.collectAsStateWithLifecycle(initialValue = emptyList())
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by viewModel.academySettings.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Backup/CSV, 1=ID Cards, 2=Calendar/Events, 3=Audit Logs
    var pendingBackupJson by remember { mutableStateOf<String?>(null) }
    var showAddHoliday by remember { mutableStateOf(false) }

    val backupCreator = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingBackupJson
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }.onSuccess {
                Toast.makeText(context, "Full Academy JSON Backup saved!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Backup save error: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
        pendingBackupJson = null
    }

    val backupRestorer = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val json = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!json.isNullOrBlank()) {
                viewModel.restoreFromBackupJson(json) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val csvImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val csv = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!csv.isNullOrBlank()) {
                viewModel.importStudentsFromCsv(csv) { _, msg ->
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Backup & CSV Import") },
                    leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("ID Cards") },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Events & Holidays (${holidays.size})") },
                    leadingIcon = { Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    label = { Text("Audit Logs (${logs.size})") },
                    leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BilingualSectionHeader("Data Backup, Restore & Import", "ڈیٹا بیک اپ اور ریسٹور")
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Full Academy JSON Backup", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Export all Students, Teachers, Classes, Courses, Branches, Fees, Quran Logs, and Exams into one portable JSON archive.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                            viewModel.exportFullBackupJson { json ->
                                                pendingBackupJson = json
                                                backupCreator.launch("HQA_Backup_$stamp.json")
                                            }
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("export_json_backup_btn")
                                    ) {
                                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export JSON")
                                    }
                                    OutlinedButton(
                                        onClick = { backupRestorer.launch(arrayOf("application/json", "*/*")) },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("restore_json_backup_btn")
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Restore JSON")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Bulk Student CSV Import", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    "Import students from a spreadsheet (.csv) with columns: FullName, FatherName, Phone, Course, MonthlyFee.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { csvImporter.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("import_students_csv_btn")
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Select Student CSV File")
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val activeStudents = students.filter { it.status != StudentStatus.WITHDRAWN }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        BilingualSectionHeader("Printable Student & Teacher ID Cards", "شناختی کارڈز پرنٹنگ")
                    }
                    items(activeStudents, key = { "st_${it.id}" }) { st ->
                        val brName = branches.firstOrNull { it.id == st.branchId }?.name ?: "Main Campus"
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(st.fullName, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${st.admissionNumber} • ${st.className.ifBlank { st.quranLevel }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val file = ChallanPdfGenerator.generateIdCardPdf(
                                            context = context,
                                            isTeacher = false,
                                            fullName = st.fullName,
                                            secondaryLabel = "S/O ${st.guardianName}",
                                            idNumber = st.admissionNumber,
                                            classOrSubjects = st.className.ifBlank { st.quranLevel },
                                            phone = st.contactNumber,
                                            branchName = brName,
                                            issuedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                            photoPath = st.photoUri,
                                            settings = settings
                                        )
                                        ChallanPdfGenerator.printOrOpenPdf(context, file)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Print Card")
                                }
                            }
                        }
                    }
                    items(teachers.filter { it.isActive }, key = { "tr_${it.id}" }) { t ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ustadh ${t.fullName}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "ID-${t.id.take(6).uppercase(Locale.US)} • ${t.assignedClasses}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val file = ChallanPdfGenerator.generateIdCardPdf(
                                            context = context,
                                            isTeacher = true,
                                            fullName = t.fullName,
                                            secondaryLabel = "Faculty / Ustadh",
                                            idNumber = t.id.take(8).uppercase(Locale.US),
                                            classOrSubjects = t.assignedClasses.ifBlank { "Quran Faculty" },
                                            phone = t.contactNumber,
                                            branchName = "Main Campus",
                                            issuedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                            settings = settings
                                        )
                                        ChallanPdfGenerator.printOrOpenPdf(context, file)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Staff Card")
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BilingualSectionHeader("Events & Holidays Calendar", "تقریبات و تعطیلات")
                            FilledTonalButton(
                                onClick = { showAddHoliday = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Event")
                            }
                        }
                    }
                    if (holidays.isEmpty()) {
                        item {
                            AcademyEmptyStateCard(
                                icon = Icons.Default.EventAvailable,
                                title = "No Upcoming Events or Holidays",
                                subtitle = "Add Eid breaks, Annual Jalsa, or exam holidays to notify Teachers and Parents."
                            )
                        }
                    } else {
                        items(holidays, key = { it.id }) { h ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(h.title, fontWeight = FontWeight.Bold)
                                        Text("${h.date} • ${h.holidayType.name.replace("_", " ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        if (h.reason.isNotBlank()) {
                                            Text(h.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteAcademyHoliday(h.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Event", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { BilingualSectionHeader("System Activity Audit Logs", "آڈٹ لاگز") }
                    if (logs.isEmpty()) {
                        item {
                            AcademyEmptyStateCard(
                                icon = Icons.Default.History,
                                title = "No Audit Entries Yet",
                                subtitle = "Admissions, payments, backups, and security updates appear in this timeline."
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { log ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusBadgeChip(log.actionType, AcademyTeal.copy(alpha = 0.14f), EmeraldDeep)
                                            Text(log.targetEntity, fontWeight = FontWeight.Bold)
                                        }
                                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "By: ${log.actorName} (${log.actorRole})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteActivityLog(log.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Log", tint = MaterialTheme.colorScheme.error)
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

    if (showAddHoliday) {
        AddHolidayEventDialog(
            onDismiss = { showAddHoliday = false },
            onSave = { title, date, reason, type ->
                viewModel.saveAcademyHoliday(date = date, title = title, reason = reason, holidayType = type) {
                    showAddHoliday = false
                }
            }
        )
    }
}

@Composable
private fun AddHolidayEventDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, HolidayType) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today) }
    var reason by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(HolidayType.ACADEMY_BREAK) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add Holiday / Academy Event", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event / Holiday Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Details / Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HolidayType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.name.replace("_", " ").take(10)) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        enabled = title.isNotBlank() && date.isNotBlank(),
                        onClick = { onSave(title.trim(), date.trim(), reason.trim(), selectedType) }
                    ) { Text("Publish Event") }
                }
            }
        }
    }
}
