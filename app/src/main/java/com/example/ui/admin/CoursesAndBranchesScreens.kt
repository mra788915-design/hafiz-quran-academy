package com.example.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.AcademyBranch
import com.example.data.models.AcademyCourse
import com.example.data.models.Student
import com.example.data.models.StudentStatus
import com.example.data.models.Teacher
import com.example.ui.AcademyViewModel
import com.example.ui.components.AcademyEmptyStateCard
import com.example.ui.components.BilingualSectionHeader
import com.example.ui.components.StatusBadgeChip
import com.example.ui.theme.AcademyTeal
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesAndBranchesScreen(
    viewModel: AcademyViewModel,
    initialTab: Int = 0
) {
    val courses by viewModel.courses.collectAsStateWithLifecycle(initialValue = emptyList())
    val branches by viewModel.branches.collectAsStateWithLifecycle(initialValue = emptyList())
    val teachers by viewModel.teachers.collectAsStateWithLifecycle(initialValue = emptyList())
    val students by viewModel.students.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var editingCourse by remember { mutableStateOf<AcademyCourse?>(null) }
    var showAddCourse by remember { mutableStateOf(false) }
    var courseStudentsModal by remember { mutableStateOf<AcademyCourse?>(null) }

    var editingBranch by remember { mutableStateOf<AcademyBranch?>(null) }
    var showAddBranch by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Courses (${courses.size})") },
                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_courses")
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Branches (${branches.size})") },
                leadingIcon = { Icon(Icons.Default.Apartment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("tab_branches")
            )
        }

        if (selectedTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BilingualSectionHeader(
                    englishTitle = "Courses & Curriculum",
                    urduTitle = "کورسز و نصاب"
                )
                FilledTonalButton(
                    onClick = { showAddCourse = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("add_course_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Course")
                }
            }

            if (courses.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    AcademyEmptyStateCard(
                        icon = Icons.Default.MenuBook,
                        title = "No Courses Configured",
                        subtitle = "Create Nazra With Tajweed, Hifaz-ul-Quran, Noorani Qaida, or custom courses with duration and fee."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(courses, key = { it.id }) { course ->
                        val assignedTeacher = teachers.firstOrNull { it.id == course.assignedTeacherId }
                        val enrolledCount = students.count { st ->
                            st.status != StudentStatus.WITHDRAWN &&
                                (st.quranLevel.equals(course.name, ignoreCase = true) ||
                                    st.quranLevel.contains(course.name, ignoreCase = true))
                        }
                        CourseCardItem(
                            course = course,
                            teacherName = assignedTeacher?.fullName ?: "Not Assigned",
                            enrolledCount = enrolledCount,
                            onViewStudents = { courseStudentsModal = course },
                            onEdit = { editingCourse = course },
                            onDelete = { viewModel.deleteCourse(course.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BilingualSectionHeader(
                    englishTitle = "Academy Branches",
                    urduTitle = "اکیڈمی برانچز"
                )
                FilledTonalButton(
                    onClick = { showAddBranch = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("add_branch_btn")
                ) {
                    Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Branch")
                }
            }

            if (branches.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    AcademyEmptyStateCard(
                        icon = Icons.Default.Apartment,
                        title = "No Branches Added",
                        subtitle = "Add main or satellite academy campuses to assign students and track multi-branch operations."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(branches, key = { it.id }) { branch ->
                        val branchStudents = students.count { it.status != StudentStatus.WITHDRAWN && it.branchId == branch.id }
                        BranchCardItem(
                            branch = branch,
                            studentCount = branchStudents,
                            onEdit = { editingBranch = branch },
                            onDelete = { viewModel.deleteBranch(branch.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddCourse || editingCourse != null) {
        CourseEditorDialog(
            initial = editingCourse,
            teachers = teachers,
            onDismiss = {
                showAddCourse = false
                editingCourse = null
            },
            onSave = { name, desc, months, fee, teacherId, isActive ->
                viewModel.saveCourse(
                    existingId = editingCourse?.id,
                    name = name,
                    description = desc,
                    durationMonths = months,
                    courseFee = fee,
                    assignedTeacherId = teacherId,
                    isActive = isActive
                ) {
                    showAddCourse = false
                    editingCourse = null
                }
            }
        )
    }

    courseStudentsModal?.let { course ->
        val enrolledStudents = students.filter { st ->
            st.status != StudentStatus.WITHDRAWN &&
                (st.quranLevel.equals(course.name, ignoreCase = true) ||
                    st.quranLevel.contains(course.name, ignoreCase = true))
        }
        CourseStudentListDialog(
            course = course,
            students = enrolledStudents,
            onDismiss = { courseStudentsModal = null }
        )
    }

    if (showAddBranch || editingBranch != null) {
        BranchEditorDialog(
            initial = editingBranch,
            onDismiss = {
                showAddBranch = false
                editingBranch = null
            },
            onSave = { name, code, address, phone, inCharge, isMain, isActive ->
                viewModel.saveBranch(
                    existingId = editingBranch?.id,
                    name = name,
                    code = code,
                    address = address,
                    phone = phone,
                    inChargeName = inCharge,
                    isMainBranch = isMain,
                    isActive = isActive
                ) {
                    showAddBranch = false
                    editingBranch = null
                }
            }
        )
    }
}

@Composable
private fun CourseCardItem(
    course: AcademyCourse,
    teacherName: String,
    enrolledCount: Int,
    onViewStudents: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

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
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Duration: ${course.durationMonths} Months • Rs. ${course.courseFee.toInt()}/mo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusBadgeChip(
                    text = if (course.isActive) "Active" else "Inactive",
                    containerColor = if (course.isActive) AcademyTeal.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (course.isActive) EmeraldDeep else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (course.description.isNotBlank()) {
                Text(
                    text = course.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ustadh: $teacherName",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$enrolledCount Student(s)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = GoldDark
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewStudents,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Student List ($enrolledCount)")
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Course", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Course", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Course?") },
            text = { Text("Remove ${course.name} from the curriculum catalog? Existing student records will remain intact.") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CourseStudentListDialog(
    course: AcademyCourse,
    students: List<Student>,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(course.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("${students.size} Enrolled Student(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                HorizontalDivider()
                if (students.isEmpty()) {
                    Text(
                        "No active students are currently enrolled in this course.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(students, key = { it.id }) { st ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.fullName, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${st.admissionNumber} • ${st.className.ifBlank { "No Halaqah" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        "Rs. ${st.monthlyFee.toInt()}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseEditorDialog(
    initial: AcademyCourse?,
    teachers: List<Teacher>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Double, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var durationMonths by remember { mutableStateOf((initial?.durationMonths ?: 12).toString()) }
    var feeText by remember { mutableStateOf((initial?.courseFee ?: 3500.0).toInt().toString()) }
    var selectedTeacherId by remember { mutableStateOf(initial?.assignedTeacherId ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var teacherExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "Add New Course" else "Edit Course",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Name (e.g. Nazra With Tajweed) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Curriculum Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationMonths,
                        onValueChange = { durationMonths = it.filter { c -> c.isDigit() } },
                        label = { Text("Duration (Months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Course Fee (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExposedDropdownMenuBox(
                    expanded = teacherExpanded,
                    onExpandedChange = { teacherExpanded = !teacherExpanded }
                ) {
                    val teacherLabel = teachers.firstOrNull { it.id == selectedTeacherId }?.fullName ?: "Select Lead Ustadh (Optional)"
                    OutlinedTextField(
                        value = teacherLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Teacher") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = teacherExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = teacherExpanded, onDismissRequest = { teacherExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("No Assigned Teacher") },
                            onClick = { selectedTeacherId = ""; teacherExpanded = false }
                        )
                        teachers.filter { it.isActive }.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(t.fullName) },
                                onClick = { selectedTeacherId = t.id; teacherExpanded = false }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Course Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            onSave(
                                name.trim(),
                                description.trim(),
                                durationMonths.toIntOrNull()?.coerceAtLeast(1) ?: 12,
                                feeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                selectedTeacherId,
                                isActive
                            )
                        },
                        modifier = Modifier.testTag("save_course_btn")
                    ) { Text("Save Course") }
                }
            }
        }
    }
}

@Composable
private fun BranchCardItem(
    branch: AcademyBranch,
    studentCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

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
                    Text("${branch.name} (${branch.code})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    if (branch.inChargeName.isNotBlank()) {
                        Text("In-Charge: ${branch.inChargeName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (branch.isMainBranch) {
                    StatusBadgeChip("Main Branch", AcademyTeal.copy(alpha = 0.14f), EmeraldDeep)
                }
            }
            if (branch.address.isNotBlank()) {
                Text(branch.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${branch.phone.ifBlank { "No phone" }} • $studentCount Student(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Branch", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Branch", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Branch?") },
            text = { Text("Remove ${branch.name} from branches list?") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun BranchEditorDialog(
    initial: AcademyBranch?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var inCharge by remember { mutableStateOf(initial?.inChargeName ?: "") }
    var isMain by remember { mutableStateOf(initial?.isMainBranch ?: false) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "Add Academy Branch" else "Edit Academy Branch",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Branch Name *") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = inCharge,
                    onValueChange = { inCharge = it },
                    label = { Text("Branch Nazim / In-Charge") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Contact Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Campus Address") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Set as Main Campus")
                    Switch(checked = isMain, onCheckedChange = { isMain = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Branch Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            onSave(
                                name.trim(),
                                code.trim().ifBlank { name.trim().take(4).uppercase() },
                                address.trim(),
                                phone.trim(),
                                inCharge.trim(),
                                isMain,
                                isActive
                            )
                        },
                        modifier = Modifier.testTag("save_branch_btn")
                    ) { Text("Save Branch") }
                }
            }
        }
    }
}
