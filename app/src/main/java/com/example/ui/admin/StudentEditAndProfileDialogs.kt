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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.window.Dialog
import com.example.data.models.AcademyBranch
import com.example.data.models.AcademyClass
import com.example.data.models.AcademySettings
import com.example.data.models.AttendanceRecord
import com.example.data.models.AttendanceStatus
import com.example.data.models.ExamMarkRecord
import com.example.data.models.FeeChallan
import com.example.data.models.QuranProgressRecord
import com.example.data.models.Student
import com.example.data.models.StudentStatus
import com.example.data.models.Teacher
import com.example.data.models.UserAccount
import com.example.ui.components.StatusBadge
import com.example.ui.components.StudentDigitalIdCardDialog
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveErrorBg
import com.example.ui.theme.adaptiveErrorFg
import com.example.ui.theme.adaptiveNeutralChipBg
import com.example.ui.theme.adaptiveNeutralChipFg
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.ui.theme.adaptiveWarningBg
import com.example.ui.theme.adaptiveWarningFg
import com.example.util.ChallanPdfGenerator
import com.example.util.ParentCredentialMessenger
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun StudentProfileDialog(
    student: Student,
    attendanceRecords: List<AttendanceRecord> = emptyList(),
    progressRecords: List<QuranProgressRecord> = emptyList(),
    challans: List<FeeChallan> = emptyList(),
    examMarks: List<ExamMarkRecord> = emptyList(),
    settings: AcademySettings = AcademySettings(),
    linkedParentAccount: UserAccount? = null,
    onDismiss: () -> Unit,
    onEditRequest: () -> Unit,
    onIssueOrViewCertificate: () -> Unit = {},
    onStatusChange: (StudentStatus) -> Unit
) {
    val context = LocalContext.current
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var showWithdrawConfirm by remember { mutableStateOf(false) }
    var showDigitalIdCard by remember { mutableStateOf(false) }
    var selectedHistoryTab by remember { mutableIntStateOf(0) }
    val historyTabs = listOf("Overview", "Attendance", "Quran/Hifaz", "Fees", "Exams & Sanad")

    if (showDigitalIdCard) {
        StudentDigitalIdCardDialog(
            student = student,
            onDismiss = { showDigitalIdCard = false }
        )
    }

    if (showWithdrawConfirm) {
        AlertDialog(
            onDismissRequest = { showWithdrawConfirm = false },
            icon = {
                Icon(
                    Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = Color(0xFFDC2626)
                )
            },
            title = {
                Text(
                    "Withdraw & Remove Permanently?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Withdrawing ${student.fullName} (${student.admissionNumber}) will permanently delete this student's admission record, attendance, progress, fee challans, and unlinked parent access from the academy."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWithdrawConfirm = false
                        onStatusChange(StudentStatus.WITHDRAWN)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_permanent_withdraw_btn")
                ) {
                    Text("Withdraw & Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWithdrawConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = student.fullName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Admission #${student.admissionNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    val isDark = LocalIsDarkTheme.current
                    when (student.status) {
                        StudentStatus.ACTIVE -> StatusBadge("ACTIVE", adaptiveSuccessBg(isDark), adaptiveSuccessFg(isDark))
                        StudentStatus.COMPLETED -> StatusBadge("COMPLETED • SANAD", adaptiveWarningBg(isDark), adaptiveWarningFg(isDark))
                        StudentStatus.INACTIVE -> StatusBadge("INACTIVE", adaptiveNeutralChipBg(isDark), adaptiveNeutralChipFg(isDark))
                        StudentStatus.WITHDRAWN -> StatusBadge("WITHDRAWN", adaptiveErrorBg(isDark), adaptiveErrorFg(isDark))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ScrollableTabRow(selectedTabIndex = selectedHistoryTab, edgePadding = 0.dp) {
                    historyTabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedHistoryTab == idx,
                            onClick = { selectedHistoryTab = idx },
                            text = { Text(title, maxLines = 1) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                when (selectedHistoryTab) {
                    0 -> {
                        ProfileFieldRow("Father/Guardian:", student.guardianName)
                        ProfileFieldRow("Contact Phone:", student.contactNumber)
                        if (student.alternateContact.isNotBlank()) {
                            ProfileFieldRow("Alternate Phone:", student.alternateContact)
                        }
                        ProfileFieldRow("Branch / Campus:", student.branchName.ifBlank { "Main Campus" })
                        ProfileFieldRow("Class / Halaqah:", student.className)
                        ProfileFieldRow("Assigned Teacher:", student.teacherName.ifBlank { "Not assigned" })
                        ProfileFieldRow("Quran Level:", student.quranLevel)
                        ProfileFieldRow("Monthly Tuition:", "Rs. ${formatter.format(student.monthlyFee)}")
                        ProfileFieldRow("Fee Category:", student.feeCategory)
                        ProfileFieldRow("Fee Sabilillah (FS):", if (student.isFsEligible) "Eligible (${student.fsStatus})" else "Regular")
                        ProfileFieldRow("Residential Address:", student.address.ifBlank { "Main Academy Campus" })
                        ProfileFieldRow("Admission Date:", student.admissionDate)
                        if (student.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Notes: ${student.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    1 -> {
                        val presentCnt = attendanceRecords.count { it.status == AttendanceStatus.PRESENT }
                        val absentCnt = attendanceRecords.count { it.status == AttendanceStatus.ABSENT }
                        val leaveCnt = attendanceRecords.count { it.status == AttendanceStatus.LEAVE }
                        ProfileFieldRow("Total Marked Days:", "${attendanceRecords.size}")
                        ProfileFieldRow("Present:", "$presentCnt")
                        ProfileFieldRow("Absent:", "$absentCnt")
                        ProfileFieldRow("Leave:", "$leaveCnt")
                        Spacer(modifier = Modifier.height(6.dp))
                        attendanceRecords.take(8).forEach { rec ->
                            ProfileFieldRow(rec.date, rec.status.name)
                        }
                    }
                    2 -> {
                        val completedParas = student.completedParasCsv.split(",").count { it.trim().isNotBlank() }
                        ProfileFieldRow("Completed Paras:", "$completedParas / 30")
                        if (student.hifazStartDate.isNotBlank()) {
                            ProfileFieldRow("Hifaz Start Date:", student.hifazStartDate)
                        }
                        if (student.hifazCompletionDate.isNotBlank()) {
                            ProfileFieldRow("Hifaz Completion:", student.hifazCompletionDate)
                        }
                        ProfileFieldRow("Total Daily Logs:", "${progressRecords.size}")
                        Spacer(modifier = Modifier.height(6.dp))
                        progressRecords.take(6).forEach { p ->
                            ProfileFieldRow("${p.date} • J${p.juzNumber}", "${p.surahName} (${p.sabaqAyatStart}-${p.sabaqAyatEnd})")
                        }
                    }
                    3 -> {
                        val billed = challans.sumOf { it.totalPayable }
                        val paid = challans.sumOf { it.amountPaid }
                        val due = challans.sumOf { it.remainingBalance }
                        ProfileFieldRow("Total Billed:", "Rs. ${formatter.format(billed)}")
                        ProfileFieldRow("Total Paid:", "Rs. ${formatter.format(paid)}")
                        ProfileFieldRow("Remaining Due:", "Rs. ${formatter.format(due)}")
                        Spacer(modifier = Modifier.height(6.dp))
                        challans.take(6).forEach { ch ->
                            ProfileFieldRow("${ch.billingMonth} ${ch.billingYear}", "${ch.status.name} (Rs. ${ch.totalPayable.toInt()})")
                        }
                    }
                    else -> {
                        ProfileFieldRow("Exams Recorded:", "${examMarks.size}")
                        examMarks.take(6).forEach { m ->
                            ProfileFieldRow(m.examTitle, if (m.isAbsent) "Absent" else "${m.obtainedMarks.toInt()}/${m.totalMarks.toInt()} (${m.grade})")
                        }
                        if (student.status == StudentStatus.COMPLETED || student.certificateNumber.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            ProfileFieldRow("Completed Course:", student.completedCourse.ifBlank { student.quranLevel })
                            ProfileFieldRow("Sanad Serial #:", student.certificateNumber.ifBlank { "Issued" })
                            ProfileFieldRow("Final Grade:", student.finalGrade.ifBlank { "Mumtaz" })
                            ProfileFieldRow("Completion Date:", student.completionDate.ifBlank { "-" })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onIssueOrViewCertificate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_certificate_action_btn")
                ) {
                    Icon(
                        imageVector = if (student.status == StudentStatus.COMPLETED) Icons.Default.Print else Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (student.status == StudentStatus.COMPLETED) {
                            "View & Print Certificate (A4 Sanad)"
                        } else {
                            "Complete Course & Issue Printable Certificate"
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDigitalIdCard = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_digital_id_card_btn")
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("QR ID Card")
                    }
                    OutlinedButton(
                        onClick = {
                            val pdf = ChallanPdfGenerator.generateIdCardPdf(
                                context = context,
                                isTeacher = false,
                                fullName = student.fullName,
                                secondaryLabel = "S/o ${student.guardianName}",
                                idNumber = student.admissionNumber,
                                classOrSubjects = "${student.className} (${student.quranLevel})",
                                phone = student.contactNumber,
                                branchName = student.branchName.ifBlank { "Main Campus" },
                                issuedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                                photoPath = student.photoUri,
                                settings = settings
                            )
                            ChallanPdfGenerator.printOrOpenPdf(context, pdf)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_print_pdf_id_card_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print ID PDF")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onEditRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_edit_student_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Student Details & Class")
                }

                if (linkedParentAccount != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val resendMessage = remember(student, linkedParentAccount, settings.academyName) {
                        ParentCredentialMessenger.buildAdmissionWelcomeMessage(
                            academyName = settings.academyName,
                            student = student,
                            parentUsername = linkedParentAccount.username,
                            parentPassword = linkedParentAccount.password
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ParentCredentialMessenger.launchWhatsAppMessage(
                                    context = context,
                                    rawPhone = student.contactNumber,
                                    message = resendMessage
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_send_whatsapp_btn")
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp Login", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                ParentCredentialMessenger.launchSmsMessage(
                                    context = context,
                                    rawPhone = student.contactNumber,
                                    message = resendMessage
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_send_sms_btn")
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SMS Login", maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Update Enrollment Status",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (student.status != StudentStatus.ACTIVE) {
                        OutlinedButton(
                            onClick = { onStatusChange(StudentStatus.ACTIVE) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Activate")
                        }
                    }
                    if (student.status != StudentStatus.INACTIVE) {
                        OutlinedButton(
                            onClick = { onStatusChange(StudentStatus.INACTIVE) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Deactivate")
                        }
                    }
                    OutlinedButton(
                        onClick = { showWithdrawConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("withdraw_student_btn")
                    ) {
                        Icon(
                            Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Withdraw")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditStudentDialog(
    student: Student,
    classes: List<AcademyClass>,
    teachers: List<Teacher>,
    branches: List<AcademyBranch> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf(student.fullName) }
    var guardianName by remember { mutableStateOf(student.guardianName) }
    var dob by remember { mutableStateOf(student.dateOfBirth) }
    var gender by remember { mutableStateOf(student.gender) }
    var phone by remember { mutableStateOf(student.contactNumber) }
    var altPhone by remember { mutableStateOf(student.alternateContact) }
    var address by remember { mutableStateOf(student.address) }
    var selectedClass by remember {
        mutableStateOf(classes.firstOrNull { it.id == student.classId })
    }
    var selectedBranch by remember {
        mutableStateOf(branches.firstOrNull { it.id == student.branchId || it.name == student.branchName })
    }
    var photoUri by remember { mutableStateOf(student.photoUri) }
    var quranLevel by remember { mutableStateOf(student.quranLevel) }
    var monthlyFeeStr by remember { mutableStateOf(student.monthlyFee.toInt().toString()) }
    var feeCategory by remember { mutableStateOf(student.feeCategory) }
    var isFsEligible by remember { mutableStateOf(student.isFsEligible) }
    var status by remember { mutableStateOf(student.status) }
    var notes by remember { mutableStateOf(student.notes) }

    var classExpanded by remember { mutableStateOf(false) }
    var branchExpanded by remember { mutableStateOf(false) }
    var levelExpanded by remember { mutableStateOf(false) }

    val editPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = runCatching {
                val dir = File(context.filesDir, "student_photos").apply { if (!exists()) mkdirs() }
                val dest = File(dir, "student_${student.id.take(8)}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.absolutePath
            }.getOrNull()
            if (!savedPath.isNullOrBlank()) photoUri = savedPath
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
                    text = "Edit Student Profile",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Admission #${student.admissionNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bmp = remember(photoUri) {
                        photoUri.takeIf { it.isNotBlank() }?.let { path ->
                            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Student Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            editPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Text(if (photoUri.isBlank()) "Add Student Photo" else "Update Photo")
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
                    onValueChange = { guardianName = it },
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
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = { Text("Alt Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("DOB (YYYY-MM-DD)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = gender,
                        onValueChange = { gender = it },
                        label = { Text("Gender") },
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

                Spacer(modifier = Modifier.height(10.dp))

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
                            value = selectedBranch?.name ?: student.branchName.ifBlank { "Main Campus" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Branch / Campus") },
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

                val levels = listOf("Hifz", "Nazra with Tajweed", "Qaida Foundation", "Tarteel & Qira'at")
                ExposedDropdownMenuBox(
                    expanded = levelExpanded,
                    onExpandedChange = { levelExpanded = !levelExpanded }
                ) {
                    OutlinedTextField(
                        value = quranLevel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Quran Learning Level") },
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
                            DropdownMenuItem(
                                text = { Text(lvl) },
                                onClick = {
                                    quranLevel = lvl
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
                        value = feeCategory,
                        onValueChange = { feeCategory = it },
                        label = { Text("Fee Category") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(StudentStatus.ACTIVE, StudentStatus.COMPLETED, StudentStatus.INACTIVE).forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.name) }
                        )
                    }
                }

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

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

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
                            val feeVal = monthlyFeeStr.toDoubleOrNull() ?: student.monthlyFee
                            val cls = selectedClass
                            val assignedTeacher = teachers.firstOrNull { it.id == cls?.assignedTeacherId }
                            onSave(
                                student.copy(
                                    fullName = fullName.trim(),
                                    guardianName = guardianName.trim(),
                                    dateOfBirth = dob.trim(),
                                    gender = gender.ifBlank { "Male" },
                                    contactNumber = phone.trim(),
                                    alternateContact = altPhone.trim(),
                                    address = address.trim(),
                                    classId = cls?.id ?: "unassigned_class",
                                    className = cls?.name ?: "Unassigned",
                                    teacherId = cls?.assignedTeacherId ?: assignedTeacher?.id.orEmpty(),
                                    teacherName = cls?.assignedTeacherName ?: assignedTeacher?.fullName.orEmpty(),
                                    quranLevel = quranLevel,
                                    monthlyFee = feeVal,
                                    feeCategory = feeCategory.ifBlank { "Regular" },
                                    isFsEligible = isFsEligible,
                                    fsStatus = if (!isFsEligible) "None" else student.fsStatus.ifBlank { "Pending" },
                                    status = status,
                                    notes = notes.trim(),
                                    photoUri = photoUri,
                                    branchId = selectedBranch?.id ?: student.branchId,
                                    branchName = selectedBranch?.name ?: student.branchName
                                )
                            )
                        },
                        enabled = fullName.isNotBlank() && guardianName.isNotBlank() && phone.isNotBlank()
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}
