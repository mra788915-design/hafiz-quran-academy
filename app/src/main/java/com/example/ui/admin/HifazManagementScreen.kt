package com.example.ui.admin

import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.Student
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
fun HifazManagementScreen(
    viewModel: AcademyViewModel,
    studentScopeOverride: List<Student>? = null,
    canEdit: Boolean = true
) {
    val context = LocalContext.current
    val allStudents by viewModel.students.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by viewModel.academySettings.collectAsStateWithLifecycle()
    val scopedStudents = remember(allStudents, studentScopeOverride) {
        (studentScopeOverride ?: allStudents).filter { it.status != StudentStatus.WITHDRAWN }
    }

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, IN_PROGRESS, COMPLETED
    var editingStudent by remember { mutableStateOf<Student?>(null) }

    val filtered = remember(scopedStudents, searchQuery, filterMode) {
        scopedStudents.filter { st ->
            val q = searchQuery.trim()
            val matchSearch = q.isBlank() ||
                st.fullName.contains(q, ignoreCase = true) ||
                st.admissionNumber.contains(q, ignoreCase = true) ||
                st.className.contains(q, ignoreCase = true)
            val completedCount = parseCompletedParas(st.completedParasCsv).size
            val matchFilter = when (filterMode) {
                "COMPLETED" -> completedCount >= 30 || st.status == StudentStatus.COMPLETED
                "IN_PROGRESS" -> completedCount in 1..29
                else -> true
            }
            matchSearch && matchFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BilingualSectionHeader(
                    englishTitle = "Hifaz 30-Para Progress",
                    urduTitle = "حفظ ۳۰ پارہ ٹریکر"
                )
                OutlinedButton(
                    onClick = {
                        val rows = scopedStudents.map { st ->
                            val cnt = parseCompletedParas(st.completedParasCsv).size
                            listOf(
                                st.admissionNumber,
                                st.fullName,
                                st.className,
                                "$cnt / 30",
                                st.hifazStartDate.ifBlank { "-" },
                                st.hifazCompletionDate.ifBlank { "-" }
                            )
                        }
                        val pdf = ChallanPdfGenerator.generateGeneralReportPdf(
                            context = context,
                            title = "Hifaz Completion Report (30 Paras)",
                            subtitle = "Total Students: ${scopedStudents.size}",
                            headers = listOf("Roll #", "Student", "Halaqah", "Paras", "Start Date", "Completion"),
                            rows = rows,
                            settings = settings
                        )
                        ChallanPdfGenerator.printOrOpenPdf(context, pdf)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("hifaz_report_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF Report")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search student by name, roll # or class...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("All (${scopedStudents.size})") })
                FilterChip(
                    selected = filterMode == "IN_PROGRESS",
                    onClick = { filterMode = "IN_PROGRESS" },
                    label = { Text("Memorizing") }
                )
                FilterChip(
                    selected = filterMode == "COMPLETED",
                    onClick = { filterMode = "COMPLETED" },
                    label = { Text("Huffaz (30/30)") }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                AcademyEmptyStateCard(
                    icon = Icons.Default.AutoStories,
                    title = "No Hifaz Records Found",
                    subtitle = "Students enrolled in Hifaz or Nazra will appear here with 1–30 Para checklists."
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { student ->
                    val completedParas = remember(student.completedParasCsv) {
                        parseCompletedParas(student.completedParasCsv)
                    }
                    HifazStudentCard(
                        student = student,
                        completedParas = completedParas,
                        canEdit = canEdit,
                        onOpenChecklist = { editingStudent = student }
                    )
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    editingStudent?.let { st ->
        HifazParaChecklistDialog(
            student = st,
            canEdit = canEdit,
            onDismiss = { editingStudent = null },
            onSave = { startDate, completionDate, paras ->
                val csv = paras.sorted().joinToString(",")
                viewModel.updateStudentHifaz(
                    studentId = st.id,
                    hifazStartDate = startDate,
                    hifazCompletionDate = completionDate,
                    completedParasCsv = csv
                ) {
                    Toast.makeText(context, "Saved ${paras.size}/30 Paras for ${st.fullName}", Toast.LENGTH_SHORT).show()
                    editingStudent = null
                }
            }
        )
    }
}

@Composable
private fun HifazStudentCard(
    student: Student,
    completedParas: Set<Int>,
    canEdit: Boolean,
    onOpenChecklist: () -> Unit
) {
    val count = completedParas.size
    val progress = (count / 30f).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(student.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "${student.admissionNumber} • ${student.className.ifBlank { student.quranLevel }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadgeChip(
                    text = if (count >= 30) "Hafiz (30/30)" else "$count / 30 Paras",
                    containerColor = if (count >= 30) GoldDark.copy(alpha = 0.16f) else AcademyTeal.copy(alpha = 0.14f),
                    contentColor = if (count >= 30) GoldDark else EmeraldDeep
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append("Start: ${student.hifazStartDate.ifBlank { "Not set" }}")
                        if (student.hifazCompletionDate.isNotBlank()) {
                            append(" • Done: ${student.hifazCompletionDate}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = onOpenChecklist,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_hifaz_checklist_${student.id}")
                ) {
                    Icon(
                        if (canEdit) Icons.Default.Checklist else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (canEdit) "Update Paras" else "View 30 Paras")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HifazParaChecklistDialog(
    student: Student,
    canEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Set<Int>) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var startDate by remember { mutableStateOf(student.hifazStartDate.ifBlank { student.admissionDate }) }
    var completionDate by remember { mutableStateOf(student.hifazCompletionDate) }
    var selectedParas by remember { mutableStateOf(parseCompletedParas(student.completedParasCsv)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(student.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Completed: ${selectedParas.size} / 30 Paras",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }

                if (canEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Hifaz Start (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = completionDate,
                            onValueChange = { completionDate = it },
                            label = { Text("Completion Date") },
                            placeholder = { Text("YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Text(
                        "Start: ${startDate.ifBlank { "-" }} • Completion: ${completionDate.ifBlank { "In Progress" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Tap Para (1–30) to toggle completion:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (para in 1..30) {
                        val isDone = para in selectedParas
                        FilterChip(
                            selected = isDone,
                            onClick = {
                                if (canEdit) {
                                    selectedParas = if (isDone) selectedParas - para else selectedParas + para
                                    if (selectedParas.size == 30 && completionDate.isBlank()) {
                                        completionDate = today
                                    }
                                }
                            },
                            label = { Text("P-$para", fontWeight = if (isDone) FontWeight.Bold else FontWeight.Normal) }
                        )
                    }
                }

                if (canEdit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            selectedParas = (1..30).toSet()
                            if (completionDate.isBlank()) completionDate = today
                        }) { Text("Mark All 30") }
                        Row {
                            TextButton(onClick = onDismiss) { Text("Cancel") }
                            Button(
                                onClick = { onSave(startDate.trim(), completionDate.trim(), selectedParas) },
                                modifier = Modifier.testTag("save_hifaz_paras_btn")
                            ) { Text("Save Progress") }
                        }
                    }
                }
            }
        }
    }
}

fun parseCompletedParas(csv: String): Set<Int> {
    if (csv.isBlank()) return emptySet()
    return csv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..30 }
        .toSet()
}
