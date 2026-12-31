package com.example.ui.admin

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.File
import java.io.FileOutputStream
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.components.CertificatePreviewAndPrintDialog
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.IssueCourseCertificateDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveAccentInk
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveNeutralChipBg
import com.example.ui.theme.adaptiveNeutralChipFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.CredentialDispatchChannel
import com.example.util.ParentCredentialMessenger
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private data class AdmittedWelcomeBundle(
    val student: Student,
    val parentUsername: String,
    val parentPassword: String,
    val preferredChannel: CredentialDispatchChannel
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAdmissionScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allStudents by viewModel.students.collectAsState(initial = emptyList())
    val classes by viewModel.classes.collectAsState(initial = emptyList())
    val courses by viewModel.courses.collectAsState(initial = emptyList())
    val branches by viewModel.branches.collectAsState(initial = emptyList())
    val allAttendance by viewModel.allAttendance.collectAsState(initial = emptyList())
    val quranProgress by viewModel.quranProgressList.collectAsState(initial = emptyList())
    val challans by viewModel.challans.collectAsState(initial = emptyList())
    val examMarks by viewModel.examMarks.collectAsState(initial = emptyList())
    val userAccounts by viewModel.allUserAccounts.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()
    val teachers by viewModel.teachers.collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedClassFilter by remember { mutableStateOf<String?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<StudentStatus?>(null) }

    var showAdmissionDialog by remember { mutableStateOf(false) }
    var admittedWelcomeBundle by remember { mutableStateOf<AdmittedWelcomeBundle?>(null) }
    var selectedStudentForDetail by remember { mutableStateOf<Student?>(null) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var studentPendingWithdraw by remember { mutableStateOf<Student?>(null) }
    var studentForIssueSanad by remember { mutableStateOf<Student?>(null) }
    var studentForSanadPreview by remember { mutableStateOf<Student?>(null) }
    var issuedCertificateType by remember { mutableStateOf<String?>(null) }
    var issuedCertificateFromDate by remember { mutableStateOf<String?>(null) }

    val filteredStudents = remember(allStudents, searchQuery, selectedClassFilter, selectedStatusFilter) {
        allStudents.filter { student ->
            val matchesQuery = student.fullName.contains(searchQuery, ignoreCase = true) ||
                    student.admissionNumber.contains(searchQuery, ignoreCase = true) ||
                    student.guardianName.contains(searchQuery, ignoreCase = true)
            val matchesClass = selectedClassFilter == null || student.classId == selectedClassFilter
            val matchesStatus = selectedStatusFilter == null || student.status == selectedStatusFilter
            matchesQuery && matchesClass && matchesStatus
        }
    }

    val hasUnassigned = remember(allStudents) { allStudents.any { it.classId == "unassigned_class" } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdmissionDialog = true },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("New Admission") },
                modifier = Modifier.testTag("new_admission_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_search_input"),
                placeholder = { Text("Search by student name, admission #, guardian...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedClassFilter == null && selectedStatusFilter == null,
                        onClick = {
                            selectedClassFilter = null
                            selectedStatusFilter = null
                        },
                        label = { Text("All (${allStudents.size})") }
                    )
                }
                items(classes) { cls ->
                    FilterChip(
                        selected = selectedClassFilter == cls.id,
                        onClick = {
                            selectedClassFilter = if (selectedClassFilter == cls.id) null else cls.id
                        },
                        label = { Text(cls.name) }
                    )
                }
                if (hasUnassigned) {
                    item {
                        FilterChip(
                            selected = selectedClassFilter == "unassigned_class",
                            onClick = {
                                selectedClassFilter = if (selectedClassFilter == "unassigned_class") null else "unassigned_class"
                            },
                            label = { Text("Unassigned") }
                        )
                    }
                }
                item {
                    FilterChip(
                        selected = selectedStatusFilter == StudentStatus.ACTIVE,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == StudentStatus.ACTIVE) null else StudentStatus.ACTIVE
                        },
                        label = { Text("Active") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatusFilter == StudentStatus.COMPLETED,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == StudentStatus.COMPLETED) null else StudentStatus.COMPLETED
                        },
                        label = { Text("Completed / Sanad") },
                        modifier = Modifier.testTag("filter_completed_students_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatusFilter == StudentStatus.INACTIVE,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == StudentStatus.INACTIVE) null else StudentStatus.INACTIVE
                        },
                        label = { Text("Inactive") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredStudents.isEmpty()) {
                EmptyPlaceholderCard(
                    title = "No students found",
                    subtitle = if (searchQuery.isNotEmpty()) "Try adjusting your search criteria" else "Tap 'New Admission' to enroll students.",
                    icon = Icons.Default.School
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredStudents, key = { it.id }) { student ->
                        StudentItemCard(
                            student = student,
                            onClick = { selectedStudentForDetail = student },
                            onEditClick = { editingStudent = student },
                            onRemoveClick = { studentPendingWithdraw = student },
                            onCompleteCourseClick = { studentForIssueSanad = student },
                            onPrintSanadClick = { studentForSanadPreview = student }
                        )
                    }
                }
            }
        }
    }

    if (showAdmissionDialog) {
        StudentAdmissionDialog(
            classes = classes,
            teachers = teachers,
            courses = courses,
            branches = branches,
            defaultAdmissionFee = settings.defaultAdmissionFee,
            onDismiss = { showAdmissionDialog = false },
            onSubmit = { name, guardian, dob, admDate, gender, phone, altPhone, addr, clsId, clsName, tId, tName, qLevel, fee, feeCat, isFs, notes, pUsername, pPassword, photoUri, branchId, branchName, admFee, collectNow, dispatchChannel ->
                val effectiveParentUsername = pUsername.trim().ifBlank {
                    ParentCredentialMessenger.buildAutoParentUsername(guardian, name)
                }
                val effectiveParentPassword = pPassword.trim().ifBlank {
                    "Prnt@" + (1000..9999).random()
                }
                viewModel.admitStudent(
                    fullName = name,
                    guardianName = guardian,
                    dateOfBirth = dob,
                    admissionDate = admDate,
                    gender = gender,
                    contactNumber = phone,
                    alternateContact = altPhone,
                    address = addr,
                    classId = clsId,
                    className = clsName,
                    teacherId = tId,
                    teacherName = tName,
                    quranLevel = qLevel,
                    monthlyFee = fee,
                    feeCategory = feeCat,
                    isFsEligible = isFs,
                    notes = notes,
                    parentUsername = effectiveParentUsername,
                    parentPassword = effectiveParentPassword,
                    photoUri = photoUri,
                    branchId = branchId,
                    branchName = branchName,
                    admissionFee = admFee,
                    collectAdmissionFeeNow = collectNow
                ) { createdStudent ->
                    showAdmissionDialog = false
                    val welcomeText = ParentCredentialMessenger.buildAdmissionWelcomeMessage(
                        academyName = settings.academyName,
                        student = createdStudent,
                        parentUsername = effectiveParentUsername,
                        parentPassword = effectiveParentPassword
                    )
                    when (dispatchChannel) {
                        CredentialDispatchChannel.WHATSAPP -> {
                            val opened = ParentCredentialMessenger.launchWhatsAppMessage(
                                context = context,
                                rawPhone = createdStudent.contactNumber,
                                message = welcomeText
                            )
                            if (!opened) {
                                ParentCredentialMessenger.launchSmsMessage(context, createdStudent.contactNumber, welcomeText)
                            }
                        }
                        CredentialDispatchChannel.SMS -> {
                            ParentCredentialMessenger.launchSmsMessage(
                                context = context,
                                rawPhone = createdStudent.contactNumber,
                                message = welcomeText
                            )
                        }
                        CredentialDispatchChannel.CHOOSE -> Unit
                    }
                    admittedWelcomeBundle = AdmittedWelcomeBundle(
                        student = createdStudent,
                        parentUsername = effectiveParentUsername,
                        parentPassword = effectiveParentPassword,
                        preferredChannel = dispatchChannel
                    )
                }
            }
        )
    }

    admittedWelcomeBundle?.let { bundle ->
        val welcomeMsg = remember(bundle, settings.academyName) {
            ParentCredentialMessenger.buildAdmissionWelcomeMessage(
                academyName = settings.academyName,
                student = bundle.student,
                parentUsername = bundle.parentUsername,
                parentPassword = bundle.parentPassword
            )
        }
        AlertDialog(
            onDismissRequest = { admittedWelcomeBundle = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.MarkChatRead,
                    contentDescription = null,
                    tint = Color(0xFF15803D)
                )
            },
            title = {
                Text(
                    text = "Admission Saved • Welcome Msg",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${bundle.student.fullName} (Roll No: ${bundle.student.admissionNumber}) enrolled in ${bundle.student.className}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Phone: ${bundle.student.contactNumber}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("Parent Username: ${bundle.parentUsername}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("Parent Password: ${bundle.parentPassword}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                ParentCredentialMessenger.launchWhatsAppMessage(
                                    context = context,
                                    rawPhone = bundle.student.contactNumber,
                                    message = welcomeMsg
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admission_send_whatsapp_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                ParentCredentialMessenger.launchSmsMessage(
                                    context = context,
                                    rawPhone = bundle.student.contactNumber,
                                    message = welcomeMsg
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admission_send_sms_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SMS", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ParentCredentialMessenger.copyToClipboard(context, "Admission Login", welcomeMsg)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                ParentCredentialMessenger.shareViaChooser(context, "Admission Confirmed", welcomeMsg)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { admittedWelcomeBundle = null },
                    modifier = Modifier.testTag("admission_welcome_done_btn")
                ) {
                    Text("Done")
                }
            }
        )
    }

    selectedStudentForDetail?.let { student ->
        val linkedParentAccount = remember(student.id, userAccounts) {
            userAccounts.firstOrNull { acc ->
                acc.role == UserRole.PARENT &&
                    acc.linkedStudentIds.split(",").any { it.trim() == student.id }
            }
        }
        StudentProfileDialog(
            student = student,
            attendanceRecords = allAttendance.filter { it.studentId == student.id },
            progressRecords = quranProgress.filter { it.studentId == student.id },
            challans = challans.filter { it.studentId == student.id },
            examMarks = examMarks.filter { it.studentId == student.id },
            settings = settings,
            linkedParentAccount = linkedParentAccount,
            onDismiss = { selectedStudentForDetail = null },
            onEditRequest = {
                selectedStudentForDetail = null
                editingStudent = student
            },
            onIssueOrViewCertificate = {
                selectedStudentForDetail = null
                if (student.status == StudentStatus.COMPLETED) {
                    issuedCertificateType = null
                    issuedCertificateFromDate = null
                    studentForSanadPreview = student
                } else {
                    studentForIssueSanad = student
                }
            },
            onStatusChange = { newStatus ->
                viewModel.setStudentStatus(student.id, newStatus)
                selectedStudentForDetail = null
            }
        )
    }

    studentForIssueSanad?.let { student ->
        IssueCourseCertificateDialog(
            student = student,
            onDismiss = { studentForIssueSanad = null },
            onConfirmIssueDetailed = { course, date, serialNo, grade, ustadh, remarks, certType, fromDate ->
                if (fromDate.isNotBlank() && fromDate != student.hifazStartDate) {
                    viewModel.updateStudentHifaz(
                        studentId = student.id,
                        hifazStartDate = fromDate,
                        hifazCompletionDate = if (certType == "Quran Hifaz") date else student.hifazCompletionDate,
                        completedParasCsv = student.completedParasCsv
                    )
                }
                viewModel.completeStudentCourseAndIssueCertificate(
                    studentId = student.id,
                    completedCourse = course,
                    completionDate = date,
                    certificateNumber = serialNo,
                    finalGrade = grade,
                    teacherNameOverride = ustadh,
                    certificateRemarks = remarks
                ) { updatedStudent ->
                    issuedCertificateType = certType
                    issuedCertificateFromDate = fromDate
                    studentForIssueSanad = null
                    studentForSanadPreview = updatedStudent
                }
            }
        )
    }

    studentForSanadPreview?.let { student ->
        val defaultType = issuedCertificateType ?: if (student.completedCourse.contains("Hifz", ignoreCase = true) ||
            student.quranLevel.contains("Hifz", ignoreCase = true)
        ) {
            "Quran Hifaz"
        } else {
            "Course Completion"
        }
        val defaultFrom = issuedCertificateFromDate ?: student.hifazStartDate.ifBlank { student.admissionDate }
        CertificatePreviewAndPrintDialog(
            student = student,
            settings = settings,
            certificateType = defaultType,
            fromDate = defaultFrom,
            onEditDetails = {
                val target = student
                studentForSanadPreview = null
                studentForIssueSanad = target
            },
            onDismiss = { studentForSanadPreview = null }
        )
    }

    editingStudent?.let { student ->
        EditStudentDialog(
            student = student,
            classes = classes,
            teachers = teachers,
            branches = branches,
            onDismiss = { editingStudent = null },
            onSave = { updated ->
                viewModel.updateStudent(updated) {
                    editingStudent = null
                }
            }
        )
    }

    studentPendingWithdraw?.let { student ->
        AlertDialog(
            onDismissRequest = { studentPendingWithdraw = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Withdraw & Remove Permanently?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Withdrawing ${student.fullName} (${student.admissionNumber}) will permanently delete this student's admission record, attendance, progress, fee challans, and unlinked parent access from Cloud."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.withdrawStudentPermanently(student.id)
                        studentPendingWithdraw = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_card_withdraw_btn")
                ) {
                    Text("Withdraw & Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { studentPendingWithdraw = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StudentItemCard(
    student: Student,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onCompleteCourseClick: () -> Unit = {},
    onPrintSanadClick: () -> Unit = {}
) {
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    val isDark = LocalIsDarkTheme.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val photoBitmap = remember(student.photoUri) {
                    student.photoUri.takeIf { it.isNotBlank() }?.let { path ->
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap,
                            contentDescription = "${student.fullName} Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = student.fullName.take(1).uppercase(Locale.US),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = student.fullName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (student.isFsEligible) {
                            StatusBadge("FS", adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Adm #${student.admissionNumber} • S/o ${student.guardianName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${student.className} • ${student.quranLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Rs. ${formatter.format(student.monthlyFee)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    when (student.status) {
                        StudentStatus.ACTIVE -> StatusBadge("ACTIVE", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
                        StudentStatus.COMPLETED -> StatusBadge("COMPLETED • SANAD", adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
                        StudentStatus.INACTIVE -> StatusBadge("INACTIVE", adaptiveNeutralChipBg(isDark), adaptiveNeutralChipFg(isDark))
                        StudentStatus.WITHDRAWN -> StatusBadge("WITHDRAWN", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (student.status == StudentStatus.COMPLETED) {
                    Button(
                        onClick = onPrintSanadClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("print_sanad_${student.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print Certificate", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print Sanad", fontSize = 12.sp)
                    }
                } else if (student.status == StudentStatus.ACTIVE) {
                    OutlinedButton(
                        onClick = onCompleteCourseClick,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = adaptiveAccentInk(isDark, Color(0xFFB45309), Color(0xFFFCD34D))
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("complete_course_${student.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = "Complete Course & Sanad", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Complete & Sanad", fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("edit_student_${student.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Student", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onRemoveClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = adaptiveAccentInk(isDark, Color(0xFFDC2626), Color(0xFFFCA5A5))
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("remove_student_${student.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Student", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAdmissionDialog(
    classes: List<AcademyClass>,
    teachers: List<Teacher>,
    courses: List<AcademyCourse> = emptyList(),
    branches: List<AcademyBranch> = emptyList(),
    defaultAdmissionFee: Double = 0.0,
    onDismiss: () -> Unit,
    onSubmit: (
        fullName: String,
        guardianName: String,
        dob: String,
        admDate: String,
        gender: String,
        phone: String,
        altPhone: String,
        address: String,
        classId: String,
        className: String,
        teacherId: String,
        teacherName: String,
        quranLevel: String,
        monthlyFee: Double,
        feeCategory: String,
        isFsEligible: Boolean,
        notes: String,
        parentUsername: String,
        parentPassword: String,
        photoUri: String,
        branchId: String,
        branchName: String,
        admissionFee: Double,
        collectAdmissionFeeNow: Boolean,
        dispatchChannel: CredentialDispatchChannel
    ) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var admDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var gender by remember { mutableStateOf("Male") }
    var phone by remember { mutableStateOf("") }
    var altPhone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    var selectedClass by remember { mutableStateOf(classes.firstOrNull()) }
    var selectedBranch by remember { mutableStateOf(branches.firstOrNull { it.isMainBranch } ?: branches.firstOrNull()) }
    var selectedCourse by remember { mutableStateOf(courses.firstOrNull()) }
    var quranLevel by remember { mutableStateOf(courses.firstOrNull()?.name ?: "Hifz") }
    var monthlyFeeStr by remember {
        mutableStateOf((courses.firstOrNull()?.courseFee?.toInt() ?: 4500).toString())
    }
    var admissionFeeStr by remember {
        mutableStateOf(if (defaultAdmissionFee > 0) defaultAdmissionFee.toInt().toString() else "0")
    }
    var collectAdmissionNow by remember { mutableStateOf(defaultAdmissionFee > 0) }
    var photoPath by remember { mutableStateOf("") }

    var feeCategory by remember { mutableStateOf("Regular") }
    var isFsEligible by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var parentUsername by remember { mutableStateOf("") }
    var parentPassword by remember { mutableStateOf("Prnt@" + (1000..9999).random()) }
    var dispatchChannel by remember { mutableStateOf(CredentialDispatchChannel.WHATSAPP) }

    var classExpanded by remember { mutableStateOf(false) }
    var branchExpanded by remember { mutableStateOf(false) }
    var courseExpanded by remember { mutableStateOf(false) }
    var levelExpanded by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "student_photos").apply { if (!exists()) mkdirs() }
                val dest = File(dir, "student_${UUID.randomUUID().toString().take(8)}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.absolutePath
            }.getOrNull()
            if (!savedPath.isNullOrBlank()) photoPath = savedPath
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "New Student Admission",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Enroll student and issue Admin-managed Parent Portal credentials",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val bmp = remember(photoPath) {
                        photoPath.takeIf { it.isNotBlank() }?.let { path ->
                            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Selected Student Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.AddAPhoto, contentDescription = "Pick Photo", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("admission_pick_photo_btn")
                    ) {
                        Text(if (photoPath.isBlank()) "Upload Student Photo" else "Change Photo")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Student Full Name *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = guardianName,
                    onValueChange = {
                        guardianName = it
                        if (parentUsername.isBlank() && it.length >= 3) {
                            parentUsername = "p." + it.lowercase(Locale.US).replace("[^a-z0-9]".toRegex(), "").take(8)
                        }
                    },
                    label = { Text("Father / Guardian Name *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Primary Phone *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("DOB (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Residential Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedClass?.name ?: "Unassigned",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Class / Halaqah") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Unassigned") },
                            onClick = {
                                selectedClass = null
                                classExpanded = false
                            }
                        )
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

                Spacer(modifier = Modifier.height(8.dp))

                if (branches.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = branchExpanded,
                        onExpandedChange = { branchExpanded = !branchExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedBranch?.name ?: "Main Campus",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Campus / Branch") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = branchExpanded,
                            onDismissRequest = { branchExpanded = false }
                        ) {
                            branches.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.name) },
                                    onClick = {
                                        selectedBranch = b
                                        branchExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (courses.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = courseExpanded,
                        onExpandedChange = { courseExpanded = !courseExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCourse?.name ?: "Custom Course",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Enroll Course (Auto-fills Fee)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = courseExpanded,
                            onDismissRequest = { courseExpanded = false }
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = { Text("${course.name} (Rs. ${course.courseFee.toInt()}/mo)") },
                                    onClick = {
                                        selectedCourse = course
                                        quranLevel = course.name
                                        if (course.courseFee > 0) {
                                            monthlyFeeStr = course.courseFee.toInt().toString()
                                        }
                                        courseExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val admissionContext = androidx.compose.ui.platform.LocalContext.current
                val admissionStore = remember(admissionContext) {
                    com.example.data.local.OnlineAdmissionStore.getInstance(admissionContext)
                }
                val liveAdmissionCatalog by admissionStore.courseCatalog.collectAsStateWithLifecycle()
                val catalogLevels = liveAdmissionCatalog.map { it.name }
                val levels = (courses.map { it.name } + catalogLevels).distinct()
                ExposedDropdownMenuBox(
                    expanded = levelExpanded,
                    onExpandedChange = { levelExpanded = !levelExpanded }
                ) {
                    OutlinedTextField(
                        value = quranLevel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Quran Course / Level") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = levelExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = levelExpanded,
                        onDismissRequest = { levelExpanded = false }
                    ) {
                        levels.forEach { lvl ->
                            val matchingCatalog = liveAdmissionCatalog.find {
                                it.name.equals(lvl, ignoreCase = true) ||
                                    it.name == com.example.data.local.OnlineAdmissionStore.canonicalCourseName(lvl)
                            }
                            val stdFee = (matchingCatalog?.monthlyFee ?: admissionStore.getCourseFee(lvl)).toInt()
                            val comingSoon = com.example.data.local.OnlineAdmissionStore.isComingSoonCourse(lvl)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (comingSoon) "$lvl (Rs. $stdFee/mo • Coming Soon)"
                                        else "$lvl (Rs. $stdFee/mo)"
                                    )
                                },
                                onClick = {
                                    quranLevel = lvl
                                    monthlyFeeStr = stdFee.toString()
                                    levelExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyFeeStr,
                        onValueChange = { monthlyFeeStr = it },
                        label = { Text("Monthly Fee (PKR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = admissionFeeStr,
                        onValueChange = { admissionFeeStr = it },
                        label = { Text("Admission Fee") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                if ((admissionFeeStr.toDoubleOrNull() ?: 0.0) > 0.0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { collectAdmissionNow = !collectAdmissionNow }
                    ) {
                        Checkbox(
                            checked = collectAdmissionNow,
                            onCheckedChange = { collectAdmissionNow = it }
                        )
                        Text(
                            text = "Generate & Collect Admission Challan Immediately",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isFsEligible = !isFsEligible }
                ) {
                    Checkbox(
                        checked = isFsEligible,
                        onCheckedChange = { isFsEligible = it }
                    )
                    Text(
                        text = "Candidate for Fee Sabilillah (FS) Assistance",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Parent Portal Login (Issued Exclusively by Admin)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = parentUsername,
                        onValueChange = { parentUsername = it },
                        label = { Text("Parent Username") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = parentPassword,
                        onValueChange = { parentPassword = it },
                        label = { Text("Parent Password") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Auto-Send Login Message on Admission",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CredentialDispatchChannel.entries.forEach { channel ->
                        FilterChip(
                            selected = dispatchChannel == channel,
                            onClick = { dispatchChannel = channel },
                            label = { Text(channel.label, fontSize = 11.5.sp) },
                            modifier = Modifier.testTag("admission_dispatch_${channel.name.lowercase(Locale.US)}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val feeVal = monthlyFeeStr.toDoubleOrNull() ?: 4500.0
                            val admFeeVal = admissionFeeStr.toDoubleOrNull() ?: 0.0
                            val cls = selectedClass
                            val assignedTeacher = teachers.firstOrNull { it.id == cls?.assignedTeacherId }
                            onSubmit(
                                fullName,
                                guardianName,
                                dob,
                                admDate,
                                gender,
                                phone,
                                altPhone,
                                address,
                                cls?.id ?: "unassigned_class",
                                cls?.name ?: "Unassigned",
                                assignedTeacher?.id ?: cls?.assignedTeacherId.orEmpty(),
                                assignedTeacher?.fullName ?: cls?.assignedTeacherName.orEmpty(),
                                quranLevel,
                                feeVal,
                                feeCategory,
                                isFsEligible,
                                notes,
                                parentUsername,
                                parentPassword,
                                photoPath,
                                selectedBranch?.id.orEmpty(),
                                selectedBranch?.name ?: "Main Campus",
                                admFeeVal,
                                collectAdmissionNow && admFeeVal > 0.0,
                                dispatchChannel
                            )
                        },
                        enabled = fullName.isNotBlank() && guardianName.isNotBlank() && phone.isNotBlank(),
                        modifier = Modifier.testTag("confirm_admit_student_btn")
                    ) {
                        Text("Admit Student")
                    }
                }
            }
        }
    }
}
