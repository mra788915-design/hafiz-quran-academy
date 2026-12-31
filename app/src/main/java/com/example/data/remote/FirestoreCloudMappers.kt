package com.example.data.remote

import com.example.data.models.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import java.security.MessageDigest
import java.util.Locale

data class CloudUserProfile(
    val userId: String = "",
    val displayName: String = "",
    val role: UserRole = UserRole.PARENT,
    val ticketHash: String = "",
    val academyId: String = FirestoreCloudMappers.ACADEMY_ID,
    val teacherId: String = "",
    val assignedClassIds: List<String> = emptyList(),
    val linkedStudentIds: List<String> = emptyList()
)

object FirestoreCloudMappers {
    const val ACADEMY_ID = "hqa_main"

    fun computeTicketHash(username: String, password: String): String {
        val canonical = "${username.trim().lowercase(Locale.US)}:${password.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeScopedTicketHash(academyId: String, username: String, password: String): String {
        val canonical = "${sanitizeId(academyId)}|${username.trim().lowercase(Locale.US)}:${password.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "id_${System.currentTimeMillis()}" }
    }

    fun parseIdList(csv: String): List<String> =
        csv.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { sanitizeId(it) }
            .distinct()

    @Suppress("UNCHECKED_CAST")
    fun DocumentSnapshot.getStringList(field: String): List<String> =
        (get(field) as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    private fun DocumentSnapshot.getEpochMillis(field: String): Long =
        getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
            ?: System.currentTimeMillis()

    // --- Firestore DocumentSnapshot -> Local Room Domain Models ---

    fun DocumentSnapshot.toCloudUserProfile(): CloudUserProfile? {
        if (!exists()) return null
        val roleStr = getString("role") ?: return null
        val role = runCatching { UserRole.valueOf(roleStr) }.getOrNull() ?: return null
        return CloudUserProfile(
            userId = id,
            displayName = getString("displayName") ?: "",
            role = role,
            ticketHash = getString("ticketHash") ?: "",
            academyId = getString("academyId") ?: ACADEMY_ID,
            teacherId = getString("teacherId") ?: "",
            assignedClassIds = getStringList("assignedClassIds"),
            linkedStudentIds = getStringList("linkedStudentIds")
        )
    }

    fun DocumentSnapshot.toUserAccount(): UserAccount? {
        if (!exists()) return null
        val roleStr = getString("role") ?: return null
        val role = runCatching { UserRole.valueOf(roleStr) }.getOrNull() ?: return null
        return UserAccount(
            id = getString("accountId") ?: id,
            name = getString("name") ?: "",
            username = getString("username") ?: "",
            password = getString("password") ?: "",
            email = getString("email") ?: "",
            role = role,
            phone = getString("phone") ?: "",
            teacherId = getString("teacherId") ?: "",
            assignedClassIds = getString("assignedClassIds") ?: "",
            linkedStudentIds = getString("linkedStudentIds") ?: "",
            isActive = getBoolean("isActive") ?: true,
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toAcademyClass(): AcademyClass? {
        if (!exists()) return null
        return AcademyClass(
            id = getString("classId") ?: id,
            name = getString("name") ?: "",
            section = getString("section") ?: "Morning",
            roomNumber = getString("roomNumber") ?: "Room A",
            capacity = (getLong("capacity") ?: 20L).toInt(),
            assignedTeacherId = getString("assignedTeacherId") ?: "",
            assignedTeacherName = getString("assignedTeacherName") ?: "",
            scheduleInfo = getString("scheduleInfo") ?: "",
            isActive = getBoolean("isActive") ?: true
        )
    }

    fun DocumentSnapshot.toTeacher(): Teacher? {
        if (!exists()) return null
        return Teacher(
            id = getString("teacherId") ?: id,
            fullName = getString("fullName") ?: "",
            contactNumber = getString("contactNumber") ?: "",
            email = getString("email") ?: "",
            address = getString("address") ?: "",
            assignedClasses = getString("assignedClasses") ?: "",
            assignedClassIds = getString("assignedClassIds") ?: "",
            joiningDate = getString("joiningDate") ?: "",
            isActive = getBoolean("isActive") ?: true,
            notes = getString("notes") ?: ""
        )
    }

    fun DocumentSnapshot.toStudent(): Student? {
        if (!exists()) return null
        val statusStr = getString("status") ?: "ACTIVE"
        val status = runCatching { StudentStatus.valueOf(statusStr) }.getOrDefault(StudentStatus.ACTIVE)
        return Student(
            id = getString("studentId") ?: id,
            admissionNumber = getString("admissionNumber") ?: "",
            fullName = getString("fullName") ?: "",
            guardianName = getString("guardianName") ?: "",
            dateOfBirth = getString("dateOfBirth") ?: "",
            admissionDate = getString("admissionDate") ?: "",
            gender = getString("gender") ?: "Male",
            contactNumber = getString("contactNumber") ?: "",
            alternateContact = getString("alternateContact") ?: "",
            address = getString("address") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            quranLevel = getString("quranLevel") ?: "Hifz",
            monthlyFee = getDouble("monthlyFee") ?: 0.0,
            feeCategory = getString("feeCategory") ?: "Regular",
            isFsEligible = getBoolean("isFsEligible") ?: false,
            fsStatus = getString("fsStatus") ?: "None",
            status = status,
            notes = getString("notes") ?: "",
            completedCourse = getString("completedCourse") ?: "",
            completionDate = getString("completionDate") ?: "",
            certificateNumber = getString("certificateNumber") ?: "",
            finalGrade = getString("finalGrade") ?: "",
            certificateRemarks = getString("certificateRemarks") ?: "",
            photoUri = getString("photoUri") ?: "",
            branchId = getString("branchId") ?: "",
            branchName = getString("branchName") ?: "Main Campus",
            hifazStartDate = getString("hifazStartDate") ?: "",
            hifazCompletionDate = getString("hifazCompletionDate") ?: "",
            completedParasCsv = getString("completedParasCsv") ?: "",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toAttendanceRecord(): AttendanceRecord? {
        if (!exists()) return null
        val status = runCatching {
            AttendanceStatus.valueOf(getString("status") ?: "PRESENT")
        }.getOrDefault(AttendanceStatus.PRESENT)
        return AttendanceRecord(
            id = getString("attendanceId") ?: id,
            date = getString("date") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            status = status,
            remarks = getString("remarks") ?: "",
            markedByTeacherId = getString("markedByTeacherId") ?: "",
            timestamp = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toQuranProgressRecord(): QuranProgressRecord? {
        if (!exists()) return null
        val rating = runCatching {
            QuranProgressRating.valueOf(getString("sabaqRating") ?: "GOOD")
        }.getOrDefault(QuranProgressRating.GOOD)
        return QuranProgressRecord(
            id = getString("progressId") ?: id,
            date = getString("date") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            surahName = getString("surahName") ?: "",
            surahNumber = (getLong("surahNumber") ?: 1L).toInt(),
            juzNumber = (getLong("juzNumber") ?: 1L).toInt(),
            sabaqAyatStart = (getLong("sabaqAyatStart") ?: 1L).toInt(),
            sabaqAyatEnd = (getLong("sabaqAyatEnd") ?: 10L).toInt(),
            sabaqRating = rating,
            sabqiSummary = getString("sabqiSummary") ?: "",
            manzilSummary = getString("manzilSummary") ?: "",
            mistakesCount = (getLong("mistakesCount") ?: 0L).toInt(),
            teacherRemarks = getString("teacherRemarks") ?: "",
            nextTarget = getString("nextTarget") ?: "",
            isLessonCompleted = getBoolean("isLessonCompleted") ?: true,
            timestamp = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toNamazLogRecord(): NamazLogRecord? {
        if (!exists()) return null
        val rating = runCatching {
            NamazProgressRating.valueOf(getString("rating") ?: "PRACTICED_GOOD")
        }.getOrDefault(NamazProgressRating.PRACTICED_GOOD)
        return NamazLogRecord(
            id = getString("logId") ?: id,
            date = getString("date") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            prayerName = getString("prayerName") ?: "5 Prayers Check",
            duaOrSurahTopic = getString("duaOrSurahTopic") ?: "",
            rating = rating,
            wuduAndPostureNotes = getString("wuduAndPostureNotes") ?: "",
            teacherRemarks = getString("teacherRemarks") ?: "",
            nextTarget = getString("nextTarget") ?: "",
            timestamp = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toMadniQaidaLogRecord(): MadniQaidaLogRecord? {
        if (!exists()) return null
        val rating = runCatching {
            QuranProgressRating.valueOf(getString("rating") ?: "GOOD")
        }.getOrDefault(QuranProgressRating.GOOD)
        return MadniQaidaLogRecord(
            id = getString("logId") ?: id,
            date = getString("date") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            lessonNumber = (getLong("lessonNumber") ?: 1L).toInt(),
            lessonTitle = getString("lessonTitle") ?: "Lesson 1: Huroof-e-Mufridat",
            pageNumber = (getLong("pageNumber") ?: 1L).toInt(),
            linesCovered = getString("linesCovered") ?: "Lines 1-6",
            rating = rating,
            revisionSummary = getString("revisionSummary") ?: "",
            mistakesCount = (getLong("mistakesCount") ?: 0L).toInt(),
            teacherRemarks = getString("teacherRemarks") ?: "",
            nextTarget = getString("nextTarget") ?: "",
            timestamp = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toLeaveRequest(): LeaveRequest? {
        if (!exists()) return null
        val status = runCatching {
            ApprovalStatus.valueOf(getString("status") ?: "PENDING")
        }.getOrDefault(ApprovalStatus.PENDING)
        return LeaveRequest(
            id = getString("leaveId") ?: id,
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            teacherId = getString("teacherId") ?: "",
            parentUid = getString("parentUid") ?: "",
            parentName = getString("parentName") ?: "",
            leaveType = getString("leaveType") ?: "Sick / Medical",
            fromDate = getString("fromDate") ?: "",
            toDate = getString("toDate") ?: "",
            reason = getString("reason") ?: "",
            status = status,
            reviewerName = getString("reviewerName") ?: "",
            reviewerRole = getString("reviewerRole") ?: "",
            reviewedDate = getString("reviewedDate") ?: "",
            reviewerRemarks = getString("reviewerRemarks") ?: "",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toFeeChallan(): FeeChallan? {
        if (!exists()) return null
        val status = runCatching {
            ChallanStatus.valueOf(getString("status") ?: "UNPAID")
        }.getOrDefault(ChallanStatus.UNPAID)
        return FeeChallan(
            id = getString("challanId") ?: id,
            challanNumber = getString("challanNumber") ?: "",
            studentId = getString("studentId") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            studentName = getString("studentName") ?: "",
            guardianName = getString("guardianName") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            billingMonth = getString("billingMonth") ?: "",
            billingYear = (getLong("billingYear") ?: 2026L).toInt(),
            issueDate = getString("issueDate") ?: "",
            dueDate = getString("dueDate") ?: "",
            monthlyTuitionFee = getDouble("monthlyTuitionFee") ?: 0.0,
            admissionFee = getDouble("admissionFee") ?: 0.0,
            additionalCharges = getDouble("additionalCharges") ?: 0.0,
            discountAmount = getDouble("discountAmount") ?: 0.0,
            fsAssistanceAmount = getDouble("fsAssistanceAmount") ?: 0.0,
            previousBalance = getDouble("previousBalance") ?: 0.0,
            totalPayable = getDouble("totalPayable") ?: 0.0,
            amountPaid = getDouble("amountPaid") ?: 0.0,
            remainingBalance = getDouble("remainingBalance") ?: 0.0,
            status = status,
            paymentDate = getString("paymentDate") ?: "",
            paymentMethod = getString("paymentMethod") ?: "",
            transactionRef = getString("transactionRef") ?: "",
            remarks = getString("remarks") ?: "",
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toFeePayment(): FeePayment? {
        if (!exists()) return null
        return FeePayment(
            id = getString("paymentId") ?: id,
            challanId = getString("challanId") ?: "",
            challanNumber = getString("challanNumber") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            amount = getDouble("amount") ?: 0.0,
            paymentDate = getString("paymentDate") ?: "",
            paymentMethod = getString("paymentMethod") ?: "",
            receiptNumber = getString("receiptNumber") ?: "",
            receivedBy = getString("receivedBy") ?: "",
            remarks = getString("remarks") ?: "",
            timestamp = getEpochMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toFsRecord(): FeeSabilillahRecord? {
        if (!exists()) return null
        val assistanceType = runCatching {
            AssistanceType.valueOf(getString("assistanceType") ?: "FULL")
        }.getOrDefault(AssistanceType.FULL)
        val approvalStatus = runCatching {
            ApprovalStatus.valueOf(getString("approvalStatus") ?: "PENDING")
        }.getOrDefault(ApprovalStatus.PENDING)
        return FeeSabilillahRecord(
            id = getString("fsId") ?: id,
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            className = getString("className") ?: "",
            category = getString("category") ?: "Deserving",
            assistanceType = assistanceType,
            approvedAmount = getDouble("approvedAmount") ?: 0.0,
            effectiveStartDate = getString("effectiveStartDate") ?: "",
            effectiveEndDate = getString("effectiveEndDate") ?: "",
            approvalStatus = approvalStatus,
            approverName = getString("approverName") ?: "",
            approvalDate = getString("approvalDate") ?: "",
            confidentialRemarks = getString("confidentialRemarks") ?: "",
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toAnnouncement(): Announcement? {
        if (!exists()) return null
        return Announcement(
            id = getString("announcementId") ?: id,
            title = getString("title") ?: "",
            content = getString("content") ?: "",
            targetRole = getString("targetRole") ?: "All",
            date = getString("date") ?: "",
            priority = getString("priority") ?: "Normal",
            authorName = getString("authorName") ?: "Hafiz Quran Academy",
            timestamp = getEpochMillis("createdAt")
        )
    }

    fun DocumentSnapshot.toAcademyExam(): AcademyExam? {
        if (!exists()) return null
        val type = runCatching {
            ExamType.valueOf(getString("examType") ?: "TEST")
        }.getOrDefault(ExamType.TEST)
        return AcademyExam(
            id = getString("examId") ?: id,
            title = getString("title") ?: "",
            examType = type,
            subjectName = getString("subjectName") ?: "Hifz / Nazra & Tajweed",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            academicTerm = getString("academicTerm") ?: "2026-2027",
            examDate = getString("examDate") ?: "",
            totalMarks = getDouble("totalMarks") ?: 100.0,
            passingMarks = getDouble("passingMarks") ?: 40.0,
            instructions = getString("instructions") ?: "",
            createdByAdminName = getString("createdByAdminName") ?: "Administration",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun DocumentSnapshot.toExamMarkRecord(): ExamMarkRecord? {
        if (!exists()) return null
        val type = runCatching {
            ExamType.valueOf(getString("examType") ?: "TEST")
        }.getOrDefault(ExamType.TEST)
        return ExamMarkRecord(
            id = getString("markId") ?: id,
            examId = getString("examId") ?: "",
            examTitle = getString("examTitle") ?: "",
            examType = type,
            subjectName = getString("subjectName") ?: "",
            examDate = getString("examDate") ?: "",
            academicTerm = getString("academicTerm") ?: "2026-2027",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            obtainedMarks = getDouble("obtainedMarks") ?: 0.0,
            totalMarks = getDouble("totalMarks") ?: 100.0,
            passingMarks = getDouble("passingMarks") ?: 40.0,
            grade = getString("grade") ?: "",
            isAbsent = getBoolean("isAbsent") ?: false,
            remarks = getString("remarks") ?: "",
            gradedByTeacherId = getString("gradedByTeacherId") ?: "",
            gradedByTeacherName = getString("gradedByTeacherName") ?: "",
            timestamp = getEpochMillis("updatedAt")
        )
    }

    // --- Domain Models -> Validated Firestore Write Payloads ---

    fun buildAuthTicketPayload(
        account: UserAccount,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID,
        explicitTicketHash: String? = null
    ): Pair<String, Map<String, Any>> {
        val cleanAcademyId = sanitizeId(academyId)
        val ticketHash = explicitTicketHash?.takeIf { it.length == 64 }
            ?: computeTicketHash(account.username, account.password)
        val map = mapOf<String, Any>(
            "ticketHash" to ticketHash,
            "accountId" to sanitizeId(account.id),
            "academyId" to cleanAcademyId,
            "adminUid" to adminUid,
            "displayName" to account.name.take(120).ifBlank { "Portal User" },
            "role" to account.role.name,
            "teacherId" to account.teacherId.take(128),
            "assignedClassIds" to parseIdList(account.assignedClassIds).take(20),
            "linkedStudentIds" to parseIdList(account.linkedStudentIds).take(20),
            "isActive" to account.isActive,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return ticketHash to map
    }

    fun buildVaultPayload(
        account: UserAccount,
        adminUid: String,
        ticketHash: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "accountId" to sanitizeId(account.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "name" to account.name.take(120).ifBlank { "Portal User" },
        "username" to account.username.trim().take(60),
        "password" to account.password.trim().take(80),
        "email" to account.email.trim().take(120),
        "phone" to account.phone.trim().take(40),
        "role" to account.role.name,
        "teacherId" to account.teacherId.trim().take(128),
        "assignedClassIds" to account.assignedClassIds.trim().take(500),
        "linkedStudentIds" to account.linkedStudentIds.trim().take(500),
        "ticketHash" to ticketHash,
        "isActive" to account.isActive,
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildClassPayload(
        c: AcademyClass,
        adminUid: String,
        studentIds: List<String>,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "classId" to sanitizeId(c.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "name" to c.name.take(120).ifBlank { "Halaqah" },
        "section" to c.section.take(60).ifBlank { "Morning" },
        "roomNumber" to c.roomNumber.take(60).ifBlank { "Room A" },
        "capacity" to c.capacity.coerceIn(1, 200),
        "assignedTeacherId" to c.assignedTeacherId.take(128),
        "assignedTeacherName" to c.assignedTeacherName.take(120),
        "scheduleInfo" to c.scheduleInfo.take(200),
        "isActive" to c.isActive,
        "studentIds" to studentIds.map { sanitizeId(it) }.distinct().take(60),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildTeacherPayload(
        t: Teacher,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "teacherId" to sanitizeId(t.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "fullName" to t.fullName.take(120).ifBlank { "Teacher" },
        "contactNumber" to t.contactNumber.take(40).ifBlank { "0000000000" },
        "email" to t.email.take(120),
        "address" to t.address.take(250),
        "assignedClasses" to t.assignedClasses.take(300),
        "assignedClassIds" to t.assignedClassIds.take(300),
        "joiningDate" to t.joiningDate.take(30).ifBlank { "2025-01-01" },
        "isActive" to t.isActive,
        "notes" to t.notes.take(400),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildStudentPayload(
        s: Student,
        adminUid: String,
        recentAttIds: List<String> = emptyList(),
        recentProgIds: List<String> = emptyList(),
        recentNamazIds: List<String> = emptyList(),
        recentQaidaIds: List<String> = emptyList(),
        recentLeaveIds: List<String> = emptyList(),
        recentChallanIds: List<String> = emptyList(),
        recentPaymentIds: List<String> = emptyList(),
        recentExamMarkIds: List<String> = emptyList(),
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "studentId" to sanitizeId(s.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "admissionNumber" to s.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "fullName" to s.fullName.take(120).ifBlank { "Student" },
        "guardianName" to s.guardianName.take(120).ifBlank { "Guardian" },
        "dateOfBirth" to s.dateOfBirth.take(30),
        "admissionDate" to s.admissionDate.take(30).ifBlank { "2026-01-01" },
        "gender" to s.gender.take(20).ifBlank { "Male" },
        "contactNumber" to s.contactNumber.take(40).ifBlank { "0000000000" },
        "alternateContact" to s.alternateContact.take(40),
        "address" to s.address.take(250),
        "classId" to sanitizeId(s.classId),
        "className" to s.className.take(120).ifBlank { "Halaqah" },
        "teacherId" to s.teacherId.take(128),
        "teacherName" to s.teacherName.take(120),
        "quranLevel" to s.quranLevel.take(120).ifBlank { "Hifz" },
        "monthlyFee" to s.monthlyFee.coerceIn(0.0, 1000000.0),
        "feeCategory" to s.feeCategory.take(60).ifBlank { "Regular" },
        "isFsEligible" to s.isFsEligible,
        "fsStatus" to s.fsStatus.take(40).ifBlank { "None" },
        "status" to s.status.name,
        "notes" to s.notes.take(400),
        "completedCourse" to s.completedCourse.take(120),
        "completionDate" to s.completionDate.take(30),
        "certificateNumber" to s.certificateNumber.take(60),
        "finalGrade" to s.finalGrade.take(80),
        "certificateRemarks" to s.certificateRemarks.take(350),
        "photoUri" to s.photoUri.take(500),
        "branchId" to s.branchId.take(128),
        "branchName" to s.branchName.take(120).ifBlank { "Main Campus" },
        "hifazStartDate" to s.hifazStartDate.take(30),
        "hifazCompletionDate" to s.hifazCompletionDate.take(30),
        "completedParasCsv" to s.completedParasCsv.take(250),
        "recentAttendanceIds" to recentAttIds.map { sanitizeId(it) }.distinct().take(40),
        "recentProgressIds" to recentProgIds.map { sanitizeId(it) }.distinct().take(30),
        "recentNamazIds" to recentNamazIds.map { sanitizeId(it) }.distinct().take(30),
        "recentQaidaIds" to recentQaidaIds.map { sanitizeId(it) }.distinct().take(30),
        "recentLeaveIds" to recentLeaveIds.map { sanitizeId(it) }.distinct().take(24),
        "recentChallanIds" to recentChallanIds.map { sanitizeId(it) }.distinct().take(24),
        "recentPaymentIds" to recentPaymentIds.map { sanitizeId(it) }.distinct().take(24),
        "recentExamMarkIds" to recentExamMarkIds.map { sanitizeId(it) }.distinct().take(60),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildAttendancePayload(
        a: AttendanceRecord,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "attendanceId" to sanitizeId(a.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "date" to a.date.take(20).ifBlank { "2026-01-01" },
        "classId" to sanitizeId(a.classId),
        "className" to a.className.take(120).ifBlank { "Halaqah" },
        "studentId" to sanitizeId(a.studentId),
        "studentName" to a.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to a.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "status" to a.status.name,
        "remarks" to a.remarks.take(250),
        "markedByTeacherId" to a.markedByTeacherId.take(128).ifBlank { "Admin" },
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildProgressPayload(
        p: QuranProgressRecord,
        classId: String,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "progressId" to sanitizeId(p.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "date" to p.date.take(20).ifBlank { "2026-01-01" },
        "classId" to sanitizeId(classId),
        "studentId" to sanitizeId(p.studentId),
        "studentName" to p.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to p.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "teacherId" to p.teacherId.take(128).ifBlank { "Teacher" },
        "teacherName" to p.teacherName.take(120).ifBlank { "Academy Qari" },
        "surahName" to p.surahName.take(80).ifBlank { "Surah Al-Fatihah" },
        "surahNumber" to p.surahNumber.coerceIn(1, 114),
        "juzNumber" to p.juzNumber.coerceIn(1, 30),
        "sabaqAyatStart" to p.sabaqAyatStart.coerceIn(1, 300),
        "sabaqAyatEnd" to p.sabaqAyatEnd.coerceIn(1, 300),
        "sabaqRating" to p.sabaqRating.name,
        "sabqiSummary" to p.sabqiSummary.take(200),
        "manzilSummary" to p.manzilSummary.take(200),
        "mistakesCount" to p.mistakesCount.coerceIn(0, 200),
        "teacherRemarks" to p.teacherRemarks.take(350),
        "nextTarget" to p.nextTarget.take(200),
        "isLessonCompleted" to p.isLessonCompleted,
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildNamazLogPayload(
        n: NamazLogRecord,
        classId: String,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "logId" to sanitizeId(n.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "date" to n.date.take(20).ifBlank { "2026-01-01" },
        "classId" to sanitizeId(classId),
        "studentId" to sanitizeId(n.studentId),
        "studentName" to n.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to n.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "teacherId" to n.teacherId.take(128).ifBlank { "Teacher" },
        "teacherName" to n.teacherName.take(120).ifBlank { "Academy Ustad" },
        "prayerName" to n.prayerName.take(80).ifBlank { "5 Prayers Check" },
        "duaOrSurahTopic" to n.duaOrSurahTopic.take(150),
        "rating" to n.rating.name,
        "wuduAndPostureNotes" to n.wuduAndPostureNotes.take(200),
        "teacherRemarks" to n.teacherRemarks.take(350),
        "nextTarget" to n.nextTarget.take(200),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildMadniQaidaLogPayload(
        q: MadniQaidaLogRecord,
        classId: String,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "logId" to sanitizeId(q.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "date" to q.date.take(20).ifBlank { "2026-01-01" },
        "classId" to sanitizeId(classId),
        "studentId" to sanitizeId(q.studentId),
        "studentName" to q.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to q.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "teacherId" to q.teacherId.take(128).ifBlank { "Teacher" },
        "teacherName" to q.teacherName.take(120).ifBlank { "Academy Ustad" },
        "lessonNumber" to q.lessonNumber.coerceIn(1, 30),
        "lessonTitle" to q.lessonTitle.take(120).ifBlank { "Lesson 1: Huroof-e-Mufridat" },
        "pageNumber" to q.pageNumber.coerceIn(1, 150),
        "linesCovered" to q.linesCovered.take(80),
        "rating" to q.rating.name,
        "revisionSummary" to q.revisionSummary.take(200),
        "mistakesCount" to q.mistakesCount.coerceIn(0, 200),
        "teacherRemarks" to q.teacherRemarks.take(350),
        "nextTarget" to q.nextTarget.take(200),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildLeaveRequestPayload(
        l: LeaveRequest,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "leaveId" to sanitizeId(l.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "studentId" to sanitizeId(l.studentId),
        "studentName" to l.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to l.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "classId" to sanitizeId(l.classId.ifBlank { "unassigned_class" }),
        "className" to l.className.take(120).ifBlank { "Halaqah" },
        "teacherId" to l.teacherId.take(128),
        "parentUid" to l.parentUid.take(128),
        "parentName" to l.parentName.take(120),
        "leaveType" to l.leaveType.take(60).ifBlank { "Sick / Medical" },
        "fromDate" to l.fromDate.take(20).ifBlank { "2026-01-01" },
        "toDate" to l.toDate.take(20).ifBlank { l.fromDate.take(20).ifBlank { "2026-01-01" } },
        "reason" to l.reason.trim().take(500).let { if (it.length < 2) "Leave requested" else it },
        "status" to l.status.name,
        "reviewerName" to l.reviewerName.take(120),
        "reviewerRole" to l.reviewerRole.take(30),
        "reviewedDate" to l.reviewedDate.take(25),
        "reviewerRemarks" to l.reviewerRemarks.take(350),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildChallanPayload(
        ch: FeeChallan,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "challanId" to sanitizeId(ch.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "challanNumber" to ch.challanNumber.take(60).ifBlank { "HQA-CH-001" },
        "studentId" to sanitizeId(ch.studentId),
        "admissionNumber" to ch.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "studentName" to ch.studentName.take(120).ifBlank { "Student" },
        "guardianName" to ch.guardianName.take(120),
        "classId" to sanitizeId(ch.classId),
        "className" to ch.className.take(120).ifBlank { "Halaqah" },
        "billingMonth" to ch.billingMonth.take(30).ifBlank { "October" },
        "billingYear" to ch.billingYear.coerceIn(2020, 2100),
        "issueDate" to ch.issueDate.take(25).ifBlank { "2026-10-01" },
        "dueDate" to ch.dueDate.take(25).ifBlank { "2026-10-10" },
        "monthlyTuitionFee" to ch.monthlyTuitionFee.coerceIn(0.0, 1000000.0),
        "admissionFee" to ch.admissionFee.coerceIn(0.0, 1000000.0),
        "additionalCharges" to ch.additionalCharges.coerceIn(0.0, 1000000.0),
        "discountAmount" to ch.discountAmount.coerceIn(0.0, 1000000.0),
        "fsAssistanceAmount" to ch.fsAssistanceAmount.coerceIn(0.0, 1000000.0),
        "previousBalance" to ch.previousBalance.coerceIn(0.0, 5000000.0),
        "totalPayable" to ch.totalPayable.coerceIn(0.0, 5000000.0),
        "amountPaid" to ch.amountPaid.coerceIn(0.0, 5000000.0),
        "remainingBalance" to ch.remainingBalance.coerceIn(0.0, 5000000.0),
        "status" to ch.status.name,
        "paymentDate" to ch.paymentDate.take(35),
        "paymentMethod" to ch.paymentMethod.take(80),
        "transactionRef" to ch.transactionRef.take(80),
        "remarks" to ch.remarks.take(250),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildPaymentPayload(
        p: FeePayment,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "paymentId" to sanitizeId(p.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "challanId" to sanitizeId(p.challanId),
        "challanNumber" to p.challanNumber.take(60).ifBlank { "HQA-CH-001" },
        "studentId" to sanitizeId(p.studentId),
        "studentName" to p.studentName.take(120).ifBlank { "Student" },
        "amount" to p.amount.coerceIn(1.0, 5000000.0),
        "paymentDate" to p.paymentDate.take(35).ifBlank { "2026-10-01 10:00" },
        "paymentMethod" to p.paymentMethod.take(80).ifBlank { "Online QR" },
        "receiptNumber" to p.receiptNumber.take(80).ifBlank { "REC-00001" },
        "receivedBy" to p.receivedBy.take(120).ifBlank { "Academy Office" },
        "remarks" to p.remarks.take(250),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildFsPayload(
        fs: FeeSabilillahRecord,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "fsId" to sanitizeId(fs.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "studentId" to sanitizeId(fs.studentId),
        "studentName" to fs.studentName.take(120).ifBlank { "Student" },
        "admissionNumber" to fs.admissionNumber.take(40).ifBlank { "HQA-0001" },
        "className" to fs.className.take(120).ifBlank { "Halaqah" },
        "category" to fs.category.take(80).ifBlank { "Deserving" },
        "assistanceType" to fs.assistanceType.name,
        "approvedAmount" to fs.approvedAmount.coerceIn(0.0, 1000000.0),
        "effectiveStartDate" to fs.effectiveStartDate.take(25).ifBlank { "2026-01-01" },
        "effectiveEndDate" to fs.effectiveEndDate.take(25),
        "approvalStatus" to fs.approvalStatus.name,
        "approverName" to fs.approverName.take(120),
        "approvalDate" to fs.approvalDate.take(25),
        "confidentialRemarks" to fs.confidentialRemarks.take(400),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun buildAnnouncementPayload(
        a: Announcement,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val validTarget = if (a.targetRole in listOf("All", "Teachers", "Parents")) a.targetRole else "All"
        val validPriority = if (a.priority in listOf("Normal", "High", "Urgent")) a.priority else "Normal"
        return mapOf(
            "announcementId" to sanitizeId(a.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "title" to a.title.take(150).ifBlank { "Academy Notice" },
            "content" to a.content.take(1500).ifBlank { "Notice" },
            "targetRole" to validTarget,
            "date" to a.date.take(25).ifBlank { "2026-01-01" },
            "priority" to validPriority,
            "authorName" to a.authorName.take(120).ifBlank { "Hafiz Quran Academy" },
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildExamPayload(
        exam: AcademyExam,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val total = exam.totalMarks.coerceIn(1.0, 1000.0)
        val passing = exam.passingMarks.coerceIn(0.0, total)
        return mapOf(
            "examId" to sanitizeId(exam.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "title" to exam.title.trim().take(150).ifBlank { "Academy Assessment" },
            "examType" to exam.examType.name,
            "subjectName" to exam.subjectName.trim().take(120).ifBlank { "Hifz / Nazra & Tajweed" },
            "classId" to sanitizeId(exam.classId),
            "className" to exam.className.take(120).ifBlank { "Halaqah" },
            "academicTerm" to exam.academicTerm.trim().take(40).ifBlank { "2026-2027" },
            "examDate" to exam.examDate.trim().take(25).ifBlank { "2026-10-01" },
            "totalMarks" to total,
            "passingMarks" to passing,
            "instructions" to exam.instructions.trim().take(400),
            "createdByAdminName" to exam.createdByAdminName.take(120).ifBlank { "Administration" },
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun buildExamMarkPayload(
        m: ExamMarkRecord,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val total = m.totalMarks.coerceIn(1.0, 1000.0)
        val passing = m.passingMarks.coerceIn(0.0, total)
        val obtained = if (m.isAbsent) 0.0 else m.obtainedMarks.coerceIn(0.0, total)
        val computedGrade = m.grade.ifBlank {
            ExamGradeHelper.computeGrade(obtained, total, passing, m.isAbsent)
        }
        return mapOf(
            "markId" to sanitizeId(m.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "examId" to sanitizeId(m.examId),
            "examTitle" to m.examTitle.take(150).ifBlank { "Academy Assessment" },
            "examType" to m.examType.name,
            "subjectName" to m.subjectName.take(120),
            "examDate" to m.examDate.take(25).ifBlank { "2026-10-01" },
            "academicTerm" to m.academicTerm.take(40).ifBlank { "2026-2027" },
            "classId" to sanitizeId(m.classId),
            "className" to m.className.take(120).ifBlank { "Halaqah" },
            "studentId" to sanitizeId(m.studentId),
            "studentName" to m.studentName.take(120).ifBlank { "Student" },
            "admissionNumber" to m.admissionNumber.take(40).ifBlank { "HQA-0001" },
            "obtainedMarks" to obtained,
            "totalMarks" to total,
            "passingMarks" to passing,
            "grade" to computedGrade.take(40),
            "isAbsent" to m.isAbsent,
            "remarks" to m.remarks.trim().take(300),
            "gradedByTeacherId" to m.gradedByTeacherId.take(128).ifBlank { "Teacher" },
            "gradedByTeacherName" to m.gradedByTeacherName.take(120).ifBlank { "Academy Ustad" },
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toAcademyNotification(): AcademyNotification? {
        if (!exists()) return null
        val categoryStr = getString("category") ?: "GENERAL"
        val category = runCatching {
            NotificationCategory.valueOf(categoryStr)
        }.getOrDefault(NotificationCategory.GENERAL)
        val rolesList = getStringList("targetRoles")
            .filter { it in listOf("ADMIN", "TEACHER", "PARENT") }
            .distinct()
        return AcademyNotification(
            id = getString("notificationId") ?: id,
            title = getString("title") ?: "Academy Notification",
            message = getString("message") ?: "",
            category = category,
            targetRoles = if (rolesList.isNotEmpty()) rolesList.joinToString(",") else "ADMIN",
            targetStudentId = getString("targetStudentId") ?: "",
            targetClassId = getString("targetClassId") ?: "",
            targetTeacherId = getString("targetTeacherId") ?: "",
            actorRole = getString("actorRole") ?: "ADMIN",
            actorName = getString("actorName") ?: "",
            actorUid = getString("actorUid") ?: "",
            isRead = false,
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildNotificationRecipientScopes(
        rolesList: List<String>,
        targetStudentId: String,
        targetClassId: String,
        targetTeacherId: String,
        academyId: String = ACADEMY_ID
    ): List<String> {
        val cleanAcad = sanitizeId(academyId)
        val cleanSid = targetStudentId.trim()
        val cleanCid = targetClassId.trim()
        val cleanTid = targetTeacherId.trim()
        val isBroadcast = cleanSid.isBlank() && cleanCid.isBlank() && cleanTid.isBlank()
        val scopes = linkedSetOf("${cleanAcad}_ADMIN")
        if ("TEACHER" in rolesList) {
            if (cleanTid.isNotBlank()) scopes.add("${cleanAcad}_TEACHER_${sanitizeId(cleanTid)}")
            if (cleanCid.isNotBlank()) scopes.add("${cleanAcad}_TEACHER_CLASS_${sanitizeId(cleanCid)}")
            if (isBroadcast) scopes.add("${cleanAcad}_BROADCAST_TEACHER")
        }
        if ("PARENT" in rolesList) {
            if (cleanSid.isNotBlank()) scopes.add("${cleanAcad}_STUDENT_${sanitizeId(cleanSid)}")
            if (isBroadcast) scopes.add("${cleanAcad}_BROADCAST_PARENT")
        }
        return scopes.toList().take(10)
    }

    fun buildNotificationPayload(
        n: AcademyNotification,
        adminUid: String,
        actorUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val cleanAcad = sanitizeId(academyId)
        val rolesList = n.targetRoles.split(",")
            .map { it.trim().uppercase(Locale.US) }
            .filter { it in listOf("ADMIN", "TEACHER", "PARENT") }
            .distinct()
            .ifEmpty { listOf("ADMIN") }
        val safeActorRole = n.actorRole.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "ADMIN"
        }
        val cleanSid = n.targetStudentId.trim().take(128)
        val cleanCid = n.targetClassId.trim().take(128)
        val cleanTid = n.targetTeacherId.trim().take(128)
        val scopes = buildNotificationRecipientScopes(
            rolesList = rolesList,
            targetStudentId = cleanSid,
            targetClassId = cleanCid,
            targetTeacherId = cleanTid,
            academyId = cleanAcad
        )
        return mapOf(
            "notificationId" to sanitizeId(n.id),
            "academyId" to cleanAcad,
            "adminUid" to adminUid,
            "title" to n.title.trim().take(150).ifBlank { "Academy Notification" },
            "message" to n.message.trim().take(600).ifBlank { "Update posted" },
            "category" to n.category.name,
            "targetRoles" to rolesList,
            "targetStudentId" to cleanSid,
            "targetClassId" to cleanCid,
            "targetTeacherId" to cleanTid,
            "recipientScopes" to scopes,
            "actorRole" to safeActorRole,
            "actorName" to n.actorName.trim().take(120),
            "actorUid" to actorUid.ifBlank { adminUid }.take(128),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toOnlineClassSession(): OnlineClassSession? {
        if (!exists()) return null
        val platform = runCatching {
            OnlineClassPlatform.valueOf(getString("platform") ?: "GOOGLE_MEET")
        }.getOrDefault(OnlineClassPlatform.GOOGLE_MEET)
        val status = runCatching {
            OnlineClassStatus.valueOf(getString("status") ?: "SCHEDULED")
        }.getOrDefault(OnlineClassStatus.SCHEDULED)
        return OnlineClassSession(
            id = getString("sessionId") ?: id,
            title = getString("title") ?: "Online Quran Class",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "Halaqah",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            platform = platform,
            meetingLink = getString("meetingLink") ?: "",
            meetingCode = getString("meetingCode") ?: "",
            scheduledDate = getString("scheduledDate") ?: "",
            startTime = getString("startTime") ?: "",
            endTime = getString("endTime") ?: "",
            topicDescription = getString("topicDescription") ?: "",
            status = status,
            createdByRole = getString("createdByRole") ?: "ADMIN",
            createdByName = getString("createdByName") ?: "",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildOnlineClassPayload(
        s: OnlineClassSession,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val sid = sanitizeId(s.id)
        val safeTitle = s.title.trim().take(150).let { if (it.length < 2) "Online Halaqah" else it }
        val fallbackLink = if (s.platform == OnlineClassPlatform.IN_APP_LIVE) {
            "https://live.hafizquranacademy.edu/room/$sid"
        } else {
            "https://meet.google.com/"
        }
        val safeLink = s.meetingLink.trim().take(600).let { if (it.length < 5) fallbackLink else it }
        val safeCode = s.meetingCode.trim().take(80).ifBlank {
            if (s.platform == OnlineClassPlatform.IN_APP_LIVE) {
                "HQA-${sid.takeLast(6).uppercase(Locale.US)}"
            } else {
                ""
            }
        }
        val safeDate = s.scheduledDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it }
        val safeStart = s.startTime.trim().take(40).let { if (it.length < 2) "04:00 PM" else it }
        val safeCreatorRole = s.createdByRole.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER")) it else "ADMIN"
        }
        return mapOf(
            "sessionId" to sid,
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "title" to safeTitle,
            "classId" to sanitizeId(s.classId),
            "className" to s.className.trim().take(120).ifBlank { "Halaqah" },
            "teacherId" to s.teacherId.trim().take(128),
            "teacherName" to s.teacherName.trim().take(120),
            "platform" to s.platform.name,
            "meetingLink" to safeLink,
            "meetingCode" to safeCode,
            "scheduledDate" to safeDate,
            "startTime" to safeStart,
            "endTime" to s.endTime.trim().take(40),
            "topicDescription" to s.topicDescription.trim().take(400),
            "status" to s.status.name,
            "createdByRole" to safeCreatorRole,
            "createdByName" to s.createdByName.trim().take(120),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toClassroomRoomState(): ClassroomRoomState? {
        if (!exists()) return null
        val mode = runCatching {
            ClassroomRecitationMode.valueOf(getString("recitationMode") ?: "SABAQ")
        }.getOrDefault(ClassroomRecitationMode.SABAQ)
        return ClassroomRoomState(
            sessionId = getString("sessionId") ?: "",
            classId = getString("classId") ?: "",
            sabaqTitle = getString("sabaqTitle") ?: "",
            sabaqFocusText = getString("sabaqFocusText") ?: "",
            recitationMode = mode,
            activeSpeakerUid = getString("activeSpeakerUid") ?: "",
            activeSpeakerName = getString("activeSpeakerName") ?: "",
            teacherMuteEpoch = getLong("teacherMuteEpoch") ?: 0L,
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildClassroomRoomStatePayload(
        state: ClassroomRoomState,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        return mapOf(
            "sessionId" to sanitizeId(state.sessionId),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "classId" to sanitizeId(state.classId),
            "sabaqTitle" to state.sabaqTitle.trim().take(160),
            "sabaqFocusText" to state.sabaqFocusText.trim().take(800),
            "recitationMode" to state.recitationMode.name,
            "activeSpeakerUid" to state.activeSpeakerUid.trim().take(128),
            "activeSpeakerName" to state.activeSpeakerName.trim().take(120),
            "teacherMuteEpoch" to state.teacherMuteEpoch.coerceAtLeast(0L),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toClassroomParticipant(): ClassroomParticipant? {
        if (!exists()) return null
        return ClassroomParticipant(
            uid = getString("participantUid") ?: id,
            sessionId = getString("sessionId") ?: "",
            classId = getString("classId") ?: "",
            displayName = getString("displayName") ?: "Member",
            role = getString("role") ?: "PARENT",
            linkedStudentIds = getStringList("linkedStudentIds"),
            isMicOn = getBoolean("isMicOn") ?: false,
            isCamOn = getBoolean("isCamOn") ?: false,
            isHandRaised = getBoolean("isHandRaised") ?: false,
            isPresentInRoom = getBoolean("isPresentInRoom") ?: true,
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildClassroomParticipantPayload(
        p: ClassroomParticipant,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeRole = p.role.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "PARENT"
        }
        return mapOf(
            "participantUid" to sanitizeId(p.uid),
            "sessionId" to sanitizeId(p.sessionId),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "classId" to sanitizeId(p.classId),
            "displayName" to p.displayName.trim().take(120).ifBlank { "Member" },
            "role" to safeRole,
            "linkedStudentIds" to p.linkedStudentIds.map { sanitizeId(it) }.distinct().take(10),
            "isMicOn" to p.isMicOn,
            "isCamOn" to p.isCamOn,
            "isHandRaised" to p.isHandRaised,
            "isPresentInRoom" to p.isPresentInRoom,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toClassroomMessage(): ClassroomMessage? {
        if (!exists()) return null
        val type = runCatching {
            ClassroomMessageType.valueOf(getString("messageType") ?: "CHAT")
        }.getOrDefault(ClassroomMessageType.CHAT)
        return ClassroomMessage(
            id = getString("msgId") ?: id,
            sessionId = getString("sessionId") ?: "",
            classId = getString("classId") ?: "",
            senderUid = getString("senderUid") ?: "",
            senderName = getString("senderName") ?: "Member",
            senderRole = getString("senderRole") ?: "PARENT",
            messageText = getString("messageText") ?: "",
            messageType = type,
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildClassroomMessagePayload(
        m: ClassroomMessage,
        adminUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeRole = m.senderRole.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "PARENT"
        }
        return mapOf(
            "msgId" to sanitizeId(m.id),
            "sessionId" to sanitizeId(m.sessionId),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "classId" to sanitizeId(m.classId),
            "senderUid" to sanitizeId(m.senderUid),
            "senderName" to m.senderName.trim().take(120).ifBlank { "Member" },
            "senderRole" to safeRole,
            "messageText" to m.messageText.trim().take(500).ifBlank { "•" },
            "messageType" to m.messageType.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toClassroomStroke(): ClassroomStroke? {
        if (!exists()) return null
        return ClassroomStroke(
            id = getString("strokeId") ?: id,
            sessionId = getString("sessionId") ?: "",
            classId = getString("classId") ?: "",
            authorUid = getString("authorUid") ?: "",
            colorHex = getString("colorHex") ?: "#FDE68A",
            strokeWidth = (getDouble("strokeWidth") ?: 6.0).toFloat(),
            points = getString("points") ?: "",
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildClassroomStrokePayload(
        st: ClassroomStroke,
        adminUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeColor = st.colorHex.trim().take(16).let { if (it.length < 4) "#FDE68A" else it }
        val safePoints = st.points.trim().take(3500).let { if (it.length < 3) "0,0" else it }
        return mapOf(
            "strokeId" to sanitizeId(st.id),
            "sessionId" to sanitizeId(st.sessionId),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "classId" to sanitizeId(st.classId),
            "authorUid" to sanitizeId(st.authorUid),
            "colorHex" to safeColor,
            "strokeWidth" to st.strokeWidth.toDouble().coerceIn(1.0, 24.0),
            "points" to safePoints,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toClassroomSignal(): ClassroomSignal? {
        if (!exists()) return null
        return ClassroomSignal(
            id = getString("signalId") ?: id,
            sessionId = getString("sessionId") ?: "",
            classId = getString("classId") ?: "",
            fromUid = getString("fromUid") ?: "",
            toUid = getString("toUid") ?: "",
            signalType = getString("signalType") ?: "OFFER",
            sdp = getString("sdp") ?: "",
            sdpMid = getString("sdpMid") ?: "",
            sdpMLineIndex = (getLong("sdpMLineIndex") ?: -1L).toInt(),
            candidate = getString("candidate") ?: "",
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildClassroomSignalPayload(
        sig: ClassroomSignal,
        adminUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeType = sig.signalType.trim().uppercase(Locale.US).let {
            if (it in listOf("OFFER", "ANSWER", "ICE")) it else "OFFER"
        }
        return mapOf(
            "signalId" to sanitizeId(sig.id),
            "sessionId" to sanitizeId(sig.sessionId),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "classId" to sanitizeId(sig.classId),
            "fromUid" to sanitizeId(sig.fromUid),
            "toUid" to sanitizeId(sig.toUid),
            "signalType" to safeType,
            "sdp" to sig.sdp.take(14000),
            "sdpMid" to sig.sdpMid.take(64),
            "sdpMLineIndex" to sig.sdpMLineIndex.coerceIn(-1, 64),
            "candidate" to sig.candidate.take(2000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toAcademyHoliday(): AcademyHoliday? {
        if (!exists()) return null
        val type = runCatching {
            HolidayType.valueOf(getString("holidayType") ?: "ACADEMY_BREAK")
        }.getOrDefault(HolidayType.ACADEMY_BREAK)
        return AcademyHoliday(
            id = getString("holidayId") ?: id,
            date = getString("date") ?: "",
            title = getString("title") ?: "Academy Holiday",
            reason = getString("reason") ?: "",
            holidayType = type,
            createdByName = getString("createdByName") ?: "Administration",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildHolidayPayload(
        h: AcademyHoliday,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val hid = sanitizeId(h.id)
        val safeTitle = h.title.trim().take(150).let { if (it.length < 2) "Academy Holiday" else it }
        val safeReason = h.reason.trim().take(400).let { if (it.length < 2) "Scheduled Academy Closure" else it }
        val safeDate = h.date.trim().take(25).let { if (it.length < 8) "2026-01-01" else it }
        return mapOf(
            "holidayId" to hid,
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "date" to safeDate,
            "title" to safeTitle,
            "reason" to safeReason,
            "holidayType" to h.holidayType.name,
            "createdByName" to h.createdByName.trim().take(120),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toAiQuizAttempt(): AiQuizAttempt? {
        if (!exists()) return null
        return AiQuizAttempt(
            id = getString("attemptId") ?: id,
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "Student",
            admissionNumber = getString("admissionNumber") ?: "HQA",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            topic = getString("topic") ?: "",
            difficulty = getString("difficulty") ?: "MEDIUM",
            totalQuestions = (getLong("totalQuestions") ?: 5L).toInt(),
            correctAnswers = (getLong("correctAnswers") ?: 0L).toInt(),
            obtainedMarks = getDouble("obtainedMarks") ?: 0.0,
            totalMarks = getDouble("totalMarks") ?: 50.0,
            grade = getString("grade") ?: "D (Pass)",
            quizTitle = getString("quizTitle") ?: "AI Islamic Quiz",
            examId = getString("examId") ?: "none",
            markId = getString("markId") ?: "none",
            submittedByRole = getString("submittedByRole") ?: "PARENT",
            submittedByName = getString("submittedByName") ?: "User",
            submittedByUid = getString("submittedByUid") ?: "",
            isGeneratedByAi = getBoolean("isGeneratedByAi") ?: true,
            attemptedDate = getString("attemptedDate") ?: "",
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildAiQuizAttemptPayload(
        a: AiQuizAttempt,
        adminUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val aid = sanitizeId(a.id)
        val safeRole = a.submittedByRole.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "PARENT"
        }
        val safeDiff = a.difficulty.trim().uppercase(Locale.US).let {
            if (it in listOf("EASY", "MEDIUM", "HARD")) it else "MEDIUM"
        }
        val safeTotalQ = a.totalQuestions.coerceIn(1, 20)
        val safeCorrect = a.correctAnswers.coerceIn(0, safeTotalQ)
        val safeTotalMarks = a.totalMarks.coerceIn(1.0, 1000.0)
        val safeObtainedMarks = a.obtainedMarks.coerceIn(0.0, safeTotalMarks)
        return mapOf(
            "attemptId" to aid,
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "studentId" to sanitizeId(a.studentId),
            "studentName" to a.studentName.trim().take(120).ifBlank { "Student" },
            "admissionNumber" to a.admissionNumber.trim().take(40).ifBlank { "HQA" },
            "classId" to sanitizeId(a.classId),
            "className" to a.className.trim().take(120).ifBlank { "Class" },
            "topic" to a.topic.trim().take(80).ifBlank { "Islamic Quiz" },
            "difficulty" to safeDiff,
            "totalQuestions" to safeTotalQ,
            "correctAnswers" to safeCorrect,
            "obtainedMarks" to safeObtainedMarks,
            "totalMarks" to safeTotalMarks,
            "grade" to a.grade.trim().take(40).ifBlank { "D (Pass)" },
            "quizTitle" to a.quizTitle.trim().take(160).ifBlank { "AI Islamic Quiz" },
            "examId" to sanitizeId(a.examId),
            "markId" to sanitizeId(a.markId),
            "submittedByRole" to safeRole,
            "submittedByName" to a.submittedByName.trim().take(120).ifBlank { "User" },
            "submittedByUid" to a.submittedByUid.trim().take(128).ifBlank { adminUid },
            "isGeneratedByAi" to a.isGeneratedByAi,
            "attemptedDate" to a.attemptedDate.trim().take(25).ifBlank { "2026-12-01" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun boardResultDocId(academyId: String, rollNumber: String): String {
        val cleanAcad = sanitizeId(academyId)
        val cleanRoll = sanitizeId(rollNumber.trim().uppercase(Locale.US))
        return sanitizeId("res_${cleanAcad}_${cleanRoll}")
    }

    fun DocumentSnapshot.toBoardResultSummary(): BoardResultSummary? {
        if (!exists()) return null
        val jsonStr = getString("subjectEntriesJson") ?: "[]"
        val entries = mutableListOf<BoardResultSubjectEntry>()
        runCatching {
            val arr = org.json.JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                entries.add(
                    BoardResultSubjectEntry(
                        examId = obj.optString("examId"),
                        examTitle = obj.optString("examTitle"),
                        subjectName = obj.optString("subjectName"),
                        examType = obj.optString("examType", "TEST"),
                        examDate = obj.optString("examDate"),
                        obtainedMarks = obj.optDouble("obtainedMarks", 0.0),
                        totalMarks = obj.optDouble("totalMarks", 100.0),
                        passingMarks = obj.optDouble("passingMarks", 40.0),
                        grade = obj.optString("grade"),
                        isAbsent = obj.optBoolean("isAbsent", false)
                    )
                )
            }
        }
        return BoardResultSummary(
            resultId = getString("resultId") ?: id,
            academyId = getString("academyId") ?: ACADEMY_ID,
            academyName = getString("academyName") ?: "Hafiz Quran Academy",
            rollNumber = getString("rollNumber") ?: "",
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            guardianName = getString("guardianName") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            quranLevel = getString("quranLevel") ?: "",
            academicTerm = getString("academicTerm") ?: "2026-2027",
            totalObtained = getDouble("totalObtained") ?: 0.0,
            totalMax = getDouble("totalMax") ?: 0.0,
            percentage = getDouble("percentage") ?: 0.0,
            overallGrade = getString("overallGrade") ?: "",
            resultStatus = getString("resultStatus") ?: "PASS",
            subjects = entries,
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildBoardResultPayload(
        summary: BoardResultSummary,
        adminUid: String,
        existingCreatedAt: Timestamp? = null
    ): Map<String, Any> {
        val cleanAcad = sanitizeId(summary.academyId.ifBlank { ACADEMY_ID })
        val cleanRoll = summary.rollNumber.trim().uppercase(Locale.US).take(40).ifBlank { "HQA-0001" }
        val docId = boardResultDocId(cleanAcad, cleanRoll)
        val arr = org.json.JSONArray()
        summary.subjects.take(80).forEach { s ->
            arr.put(
                org.json.JSONObject()
                    .put("examId", s.examId.take(120))
                    .put("examTitle", s.examTitle.take(120))
                    .put("subjectName", s.subjectName.take(100))
                    .put("examType", s.examType.take(30))
                    .put("examDate", s.examDate.take(25))
                    .put("obtainedMarks", s.obtainedMarks)
                    .put("totalMarks", s.totalMarks)
                    .put("passingMarks", s.passingMarks)
                    .put("grade", s.grade.take(40))
                    .put("isAbsent", s.isAbsent)
            )
        }
        val safeJson = arr.toString().take(12000)
        return mapOf(
            "resultId" to docId,
            "academyId" to cleanAcad,
            "adminUid" to adminUid,
            "academyName" to summary.academyName.trim().take(120).ifBlank { "Hafiz Quran Academy" },
            "rollNumber" to cleanRoll,
            "studentId" to sanitizeId(summary.studentId),
            "studentName" to summary.studentName.trim().take(120).ifBlank { "Student" },
            "guardianName" to summary.guardianName.trim().take(120).ifBlank { "Guardian" },
            "classId" to sanitizeId(summary.classId.ifBlank { "unassigned_class" }),
            "className" to summary.className.trim().take(120).ifBlank { "Halaqah" },
            "quranLevel" to summary.quranLevel.trim().take(120).ifBlank { "Hifz" },
            "academicTerm" to summary.academicTerm.trim().take(40).ifBlank { "2026-2027" },
            "totalObtained" to summary.totalObtained.coerceIn(0.0, 50000.0),
            "totalMax" to summary.totalMax.coerceIn(0.0, 50000.0),
            "percentage" to summary.percentage.coerceIn(0.0, 100.0),
            "overallGrade" to summary.overallGrade.trim().take(40).ifBlank { "D (Pass)" },
            "resultStatus" to summary.resultStatus.trim().uppercase(Locale.US).take(30).ifBlank { "PASS" },
            "subjectEntriesJson" to safeJson,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toAcademySettings(): AcademySettings? {
        if (!exists()) return null
        val docAcademyId = getString("academyId") ?: id
        val isMainHqa = docAcademyId == ACADEMY_ID
        val defaults = AcademySettings()
        val acadName = getString("academyName")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.academyName else "My Quran Academy"
        val epNum = getString("easyPaisaNumber")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.easyPaisaNumber else "Not Set"
        val jcNum = getString("jazzCashNumber")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.jazzCashNumber else "Not Set"
        val accountTitle = getString("onlineAccountTitle")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.onlineAccountTitle else acadName
        val iban = getString("easyPaisaIban")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.easyPaisaIban else "PK00HQA0000000000000000"
        val raastPayload = getString("easyPaisaRaastQrPayload")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.easyPaisaRaastQrPayload else ""
        val tagline = getString("tagline")
            ?: if (isMainHqa) defaults.tagline else "Excellence in Quran Memorization, Tajweed & Tarbiyah"
        val phone = getString("phone")
            ?: if (isMainHqa) defaults.phone else listOf(epNum, jcNum).filter { it.isNotBlank() && it != "Not Set" }.distinct().joinToString(" / ")
        val email = getString("email")
            ?: if (isMainHqa) defaults.email else ""
        val address = getString("address")
            ?: if (isMainHqa) defaults.address else ""
        val bankTitle = getString("bankAccountTitle")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.bankAccountTitle else accountTitle
        val bankName = getString("bankName")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.bankName else "EasyPaisa / JazzCash / Bank"
        val derivedBankAcc = buildString {
            if (epNum.isNotBlank() && epNum != "Not Set") append("EP: $epNum")
            if (jcNum.isNotBlank() && jcNum != "Not Set") {
                if (isNotEmpty()) append(" | ")
                append("JC: $jcNum")
            }
        }
        val bankAccNum = getString("bankAccountNumber")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.bankAccountNumber else derivedBankAcc
        val payInstr = getString("paymentInstructions")?.takeIf { it.isNotBlank() }
            ?: if (isMainHqa) defaults.paymentInstructions
            else "Transfer fee to $acadName ($accountTitle) via EasyPaisa ($epNum), JazzCash ($jcNum), or Bank Transfer."
        val signatory = getString("authorizedSignatory")?.takeIf { it.isNotBlank() }
            ?: defaults.authorizedSignatory
        val logoFilePath = getString("logoFilePath") ?: ""
        val academicSession = getString("academicSession")?.takeIf { it.isNotBlank() } ?: defaults.academicSession
        val challanDueDay = (getLong("challanDueDay") ?: defaults.challanDueDay.toLong()).toInt().coerceIn(1, 28)
        val defaultAdmissionFee = (getDouble("defaultAdmissionFee") ?: defaults.defaultAdmissionFee).coerceIn(0.0, 500000.0)
        val challanPrefix = getString("challanPrefix")?.takeIf { it.isNotBlank() } ?: defaults.challanPrefix
        val certificateHeaderNote = getString("certificateHeaderNote")?.takeIf { it.isNotBlank() } ?: defaults.certificateHeaderNote
        val teacherSignatureLabel = getString("teacherSignatureLabel")?.takeIf { it.isNotBlank() } ?: defaults.teacherSignatureLabel
        val languageCode = getString("languageCode")?.takeIf { it in listOf("EN", "UR", "BI") } ?: defaults.languageCode

        return AcademySettings(
            academyName = acadName,
            tagline = tagline,
            phone = phone,
            email = email,
            address = address,
            currencyCode = "PKR",
            jazzCashNumber = jcNum,
            easyPaisaNumber = epNum,
            easyPaisaIban = iban,
            easyPaisaRaastQrPayload = raastPayload,
            onlineAccountTitle = accountTitle,
            bankAccountTitle = bankTitle,
            bankName = bankName,
            bankAccountNumber = bankAccNum,
            paymentInstructions = payInstr,
            authorizedSignatory = signatory,
            logoFilePath = logoFilePath,
            academicSession = academicSession,
            challanDueDay = challanDueDay,
            defaultAdmissionFee = defaultAdmissionFee,
            challanPrefix = challanPrefix,
            certificateHeaderNote = certificateHeaderNote,
            teacherSignatureLabel = teacherSignatureLabel,
            languageCode = languageCode
        )
    }

    fun buildAcademySettingsUpdatePayload(
        settings: AcademySettings,
        computedRaastPayload: String
    ): Map<String, Any> {
        val cleanName = settings.academyName.trim().take(120).ifBlank { "My Quran Academy" }
        val cleanEp = settings.easyPaisaNumber.trim().take(30).ifBlank { "Not Set" }
        val cleanJc = settings.jazzCashNumber.trim().take(30).ifBlank { "Not Set" }
        val cleanTitle = settings.onlineAccountTitle.trim().take(120).ifBlank { cleanName }
        val cleanIban = settings.easyPaisaIban.trim().uppercase(Locale.US).take(40).ifBlank { "PK00HQA0000000000000000" }
        val safeLang = settings.languageCode.trim().uppercase(Locale.US).let {
            if (it in listOf("EN", "UR", "BI")) it else "BI"
        }
        return mapOf(
            "academyName" to cleanName,
            "easyPaisaNumber" to cleanEp,
            "jazzCashNumber" to cleanJc,
            "onlineAccountTitle" to cleanTitle,
            "easyPaisaIban" to cleanIban,
            "tagline" to settings.tagline.trim().take(200),
            "phone" to settings.phone.trim().take(40),
            "email" to settings.email.trim().take(120),
            "address" to settings.address.trim().take(250),
            "bankAccountTitle" to settings.bankAccountTitle.trim().take(140),
            "bankName" to settings.bankName.trim().take(120),
            "bankAccountNumber" to settings.bankAccountNumber.trim().take(120),
            "paymentInstructions" to settings.paymentInstructions.trim().take(500),
            "authorizedSignatory" to settings.authorizedSignatory.trim().take(120),
            "easyPaisaRaastQrPayload" to computedRaastPayload.trim().take(500),
            "logoFilePath" to settings.logoFilePath.trim().take(400),
            "academicSession" to settings.academicSession.trim().take(60),
            "challanDueDay" to settings.challanDueDay.coerceIn(1, 28),
            "defaultAdmissionFee" to settings.defaultAdmissionFee.coerceIn(0.0, 500000.0),
            "challanPrefix" to settings.challanPrefix.trim().take(20),
            "certificateHeaderNote" to settings.certificateHeaderNote.trim().take(200),
            "teacherSignatureLabel" to settings.teacherSignatureLabel.trim().take(100),
            "languageCode" to safeLang,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    // --- 7 New Collection Mappers & Strict Builders ---

    fun DocumentSnapshot.toAcademyCourse(): AcademyCourse? {
        if (!exists()) return null
        return AcademyCourse(
            id = getString("courseId") ?: id,
            name = getString("name") ?: "",
            description = getString("description") ?: "",
            durationMonths = (getLong("durationMonths") ?: 12L).toInt(),
            courseFee = getDouble("courseFee") ?: 0.0,
            assignedTeacherId = getString("assignedTeacherId") ?: "",
            assignedTeacherName = getString("assignedTeacherName") ?: "",
            isActive = getBoolean("isActive") ?: true,
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildCoursePayload(
        c: AcademyCourse,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "courseId" to sanitizeId(c.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "name" to c.name.trim().take(120).ifBlank { "Quran Course" },
        "description" to c.description.trim().take(500),
        "durationMonths" to c.durationMonths.coerceIn(1, 120),
        "courseFee" to c.courseFee.coerceIn(0.0, 500000.0),
        "assignedTeacherId" to c.assignedTeacherId.trim().take(128),
        "assignedTeacherName" to c.assignedTeacherName.trim().take(120),
        "isActive" to c.isActive,
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toAcademyBranch(): AcademyBranch? {
        if (!exists()) return null
        return AcademyBranch(
            id = getString("branchId") ?: id,
            name = getString("name") ?: "Main Campus",
            code = getString("code") ?: "MAIN",
            address = getString("address") ?: "",
            phone = getString("phone") ?: "",
            inChargeName = getString("inChargeName") ?: "",
            isMainBranch = getBoolean("isMainBranch") ?: false,
            isActive = getBoolean("isActive") ?: true,
            createdAt = getEpochMillis("createdAt")
        )
    }

    fun buildBranchPayload(
        b: AcademyBranch,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "branchId" to sanitizeId(b.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "name" to b.name.trim().take(120).ifBlank { "Main Campus" },
        "code" to b.code.trim().take(30).ifBlank { "MAIN" },
        "address" to b.address.trim().take(250),
        "phone" to b.phone.trim().take(40),
        "inChargeName" to b.inChargeName.trim().take(120),
        "isMainBranch" to b.isMainBranch,
        "isActive" to b.isActive,
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toScheduleItem(): ScheduleItem? {
        if (!exists()) return null
        return ScheduleItem(
            id = getString("scheduleId") ?: id,
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            dayOfWeek = getString("dayOfWeek") ?: "Monday",
            startTime = getString("startTime") ?: "07:30 AM",
            endTime = getString("endTime") ?: "09:30 AM",
            subjectOrHalaqah = getString("subjectOrHalaqah") ?: "Sabaq & Tajweed",
            teacherName = getString("teacherName") ?: "",
            teacherId = getString("teacherId") ?: "",
            isRescheduled = getBoolean("isRescheduled") ?: false,
            rescheduleNote = getString("rescheduleNote") ?: "",
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildSchedulePayload(
        s: ScheduleItem,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "scheduleId" to sanitizeId(s.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "classId" to sanitizeId(s.classId),
        "className" to s.className.trim().take(120).ifBlank { "Halaqah" },
        "dayOfWeek" to s.dayOfWeek.trim().take(30).let { if (it.length < 2) "Monday" else it },
        "startTime" to s.startTime.trim().take(30).let { if (it.length < 2) "07:30 AM" else it },
        "endTime" to s.endTime.trim().take(30).let { if (it.length < 2) "09:30 AM" else it },
        "subjectOrHalaqah" to s.subjectOrHalaqah.trim().take(120).ifBlank { "Quran Halaqah" },
        "teacherName" to s.teacherName.trim().take(120),
        "teacherId" to s.teacherId.trim().take(128),
        "isRescheduled" to s.isRescheduled,
        "rescheduleNote" to s.rescheduleNote.trim().take(250),
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toTeacherAttendanceRecord(): TeacherAttendanceRecord? {
        if (!exists()) return null
        val status = runCatching {
            AttendanceStatus.valueOf(getString("status") ?: "PRESENT")
        }.getOrDefault(AttendanceStatus.PRESENT)
        return TeacherAttendanceRecord(
            id = getString("recordId") ?: id,
            date = getString("date") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            status = status,
            remarks = getString("remarks") ?: "",
            markedByName = getString("markedByName") ?: "Administration",
            timestamp = getEpochMillis("updatedAt")
        )
    }

    fun buildTeacherAttendancePayload(
        r: TeacherAttendanceRecord,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> = mapOf(
        "recordId" to sanitizeId(r.id),
        "academyId" to sanitizeId(academyId),
        "adminUid" to adminUid,
        "date" to r.date.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
        "teacherId" to sanitizeId(r.teacherId),
        "teacherName" to r.teacherName.trim().take(120).ifBlank { "Teacher" },
        "status" to r.status.name,
        "remarks" to r.remarks.trim().take(250),
        "markedByName" to r.markedByName.trim().take(120).ifBlank { "Administration" },
        "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun DocumentSnapshot.toDigitalHomework(): DigitalHomework? {
        if (!exists()) return null
        return DigitalHomework(
            id = getString("homeworkId") ?: id,
            title = getString("title") ?: "",
            description = getString("description") ?: "",
            homeworkType = getString("homeworkType") ?: "Quran Sabaq / Tajweed",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            teacherId = getString("teacherId") ?: "",
            teacherName = getString("teacherName") ?: "",
            dueDate = getString("dueDate") ?: "",
            assignedDate = getString("assignedDate") ?: "",
            status = getString("status") ?: "ASSIGNED",
            parentSubmitted = getBoolean("parentSubmitted") ?: false,
            parentSubmissionNote = getString("parentSubmissionNote") ?: "",
            submittedByStudentId = getString("submittedByStudentId") ?: "",
            submittedByStudentName = getString("submittedByStudentName") ?: "",
            teacherFeedback = getString("teacherFeedback") ?: "",
            createdAt = getEpochMillis("createdAt"),
            updatedAt = getEpochMillis("updatedAt")
        )
    }

    fun buildDigitalHomeworkPayload(
        hw: DigitalHomework,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeStatus = hw.status.trim().uppercase(Locale.US).let {
            if (it in listOf("ASSIGNED", "SUBMITTED", "GRADED")) it else "ASSIGNED"
        }
        return mapOf(
            "homeworkId" to sanitizeId(hw.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "title" to hw.title.trim().take(160).ifBlank { "Quran Homework" },
            "description" to hw.description.trim().take(1000).ifBlank { "Complete assigned Sabaq and Tajweed practice." },
            "homeworkType" to hw.homeworkType.trim().take(80).ifBlank { "Quran Sabaq / Tajweed" },
            "classId" to sanitizeId(hw.classId),
            "className" to hw.className.trim().take(120).ifBlank { "Halaqah" },
            "teacherId" to hw.teacherId.trim().take(128),
            "teacherName" to hw.teacherName.trim().take(120),
            "dueDate" to hw.dueDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
            "assignedDate" to hw.assignedDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
            "status" to safeStatus,
            "parentSubmitted" to hw.parentSubmitted,
            "parentSubmissionNote" to hw.parentSubmissionNote.trim().take(500),
            "submittedByStudentId" to hw.submittedByStudentId.trim().take(128),
            "submittedByStudentName" to hw.submittedByStudentName.trim().take(120),
            "teacherFeedback" to hw.teacherFeedback.trim().take(500),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toQuranRecitationSubmission(): QuranRecitationSubmission? {
        if (!exists()) return null
        return QuranRecitationSubmission(
            id = getString("recitationId") ?: id,
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "",
            admissionNumber = getString("admissionNumber") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            surahName = getString("surahName") ?: "Surah Al-Fatihah",
            juzNumber = (getLong("juzNumber") ?: 1L).toInt(),
            ayatRange = getString("ayatRange") ?: "1-10",
            durationSeconds = (getLong("durationSeconds") ?: 0L).toInt(),
            localAudioPath = getString("localAudioPath") ?: "",
            notes = getString("notes") ?: "",
            status = getString("status") ?: "SUBMITTED",
            score = getDouble("score") ?: 0.0,
            maxScore = getDouble("maxScore") ?: 10.0,
            rating = getString("rating") ?: "GOOD",
            teacherFeedback = getString("teacherFeedback") ?: "",
            reviewedByName = getString("reviewedByName") ?: "",
            submittedDate = getString("submittedDate") ?: "",
            submittedAt = getLong("submittedAt") ?: getEpochMillis("createdAt"),
            reviewedAt = getLong("reviewedAt") ?: 0L
        )
    }

    fun buildRecitationPayload(
        r: QuranRecitationSubmission,
        adminUid: String,
        existingCreatedAt: Timestamp? = null,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeStatus = r.status.trim().uppercase(Locale.US).let {
            if (it in listOf("SUBMITTED", "REVIEWED")) it else "SUBMITTED"
        }
        val safeRating = r.rating.trim().uppercase(Locale.US).let {
            if (it in listOf("EXCELLENT", "VERY_GOOD", "GOOD", "AVERAGE", "NEEDS_REVISION")) it else "GOOD"
        }
        return mapOf(
            "recitationId" to sanitizeId(r.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "studentId" to sanitizeId(r.studentId),
            "studentName" to r.studentName.trim().take(120).ifBlank { "Student" },
            "admissionNumber" to r.admissionNumber.trim().take(40).ifBlank { "HQA-0001" },
            "classId" to sanitizeId(r.classId),
            "className" to r.className.trim().take(120).ifBlank { "Halaqah" },
            "surahName" to r.surahName.trim().take(100).ifBlank { "Surah Al-Fatihah" },
            "juzNumber" to r.juzNumber.coerceIn(1, 30),
            "ayatRange" to r.ayatRange.trim().take(60).ifBlank { "1-7" },
            "durationSeconds" to r.durationSeconds.coerceIn(0, 3600),
            "localAudioPath" to r.localAudioPath.trim().take(400),
            "notes" to r.notes.trim().take(400),
            "status" to safeStatus,
            "score" to r.score.coerceIn(0.0, 100.0),
            "maxScore" to r.maxScore.coerceIn(1.0, 100.0),
            "rating" to safeRating,
            "teacherFeedback" to r.teacherFeedback.trim().take(500),
            "reviewedByName" to r.reviewedByName.trim().take(120),
            "submittedDate" to r.submittedDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
            "submittedAt" to r.submittedAt.coerceAtLeast(0L),
            "reviewedAt" to r.reviewedAt.coerceAtLeast(0L),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toActivityLogRecord(): ActivityLogRecord? {
        if (!exists()) return null
        return ActivityLogRecord(
            id = getString("logId") ?: id,
            actorName = getString("actorName") ?: "Portal User",
            actorRole = getString("actorRole") ?: "ADMIN",
            actionType = getString("actionType") ?: "UPDATE",
            targetEntity = getString("targetEntity") ?: "ACADEMY",
            details = getString("details") ?: "",
            timestamp = getEpochMillis("createdAt")
        )
    }

    fun buildActivityLogPayload(
        log: ActivityLogRecord,
        adminUid: String,
        actorUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safeRole = log.actorRole.trim().uppercase(Locale.US).let {
            if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "ADMIN"
        }
        return mapOf(
            "logId" to sanitizeId(log.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "actorUid" to actorUid.ifBlank { adminUid }.take(128),
            "actorName" to log.actorName.trim().take(120).ifBlank { "Portal User" },
            "actorRole" to safeRole,
            "actionType" to log.actionType.trim().take(60).ifBlank { "UPDATE" },
            "targetEntity" to log.targetEntity.trim().take(120).ifBlank { "ACADEMY" },
            "details" to log.details.trim().take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun DocumentSnapshot.toStudentPrayerCheckIn(): StudentPrayerCheckIn? {
        if (!exists()) return null
        val prayerKey = (getString("prayerKey") ?: "").trim().uppercase(Locale.US)
        if (prayerKey !in listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")) return null
        return StudentPrayerCheckIn(
            id = getString("checkInId") ?: id,
            studentId = getString("studentId") ?: "",
            studentName = getString("studentName") ?: "Student",
            admissionNumber = getString("admissionNumber") ?: "",
            classId = getString("classId") ?: "",
            className = getString("className") ?: "",
            date = getString("date") ?: "",
            prayerKey = prayerKey,
            status = getString("status") ?: "PRAYED",
            markedByUid = getString("markedByUid") ?: "",
            markedByName = getString("markedByName") ?: "",
            timestamp = getLong("timestamp") ?: getEpochMillis("createdAt")
        )
    }

    fun buildStudentPrayerCheckInPayload(
        rec: StudentPrayerCheckIn,
        adminUid: String,
        academyId: String = ACADEMY_ID
    ): Map<String, Any> {
        val safePrayer = rec.prayerKey.trim().uppercase(Locale.US).let {
            if (it in listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")) it else "FAJR"
        }
        val cleanDate = rec.date.trim().take(20).let { if (it.length < 8) "2026-01-01" else it }
        return mapOf(
            "checkInId" to sanitizeId(rec.id),
            "academyId" to sanitizeId(academyId),
            "adminUid" to adminUid,
            "studentId" to sanitizeId(rec.studentId),
            "studentName" to rec.studentName.trim().take(120).ifBlank { "Student" },
            "admissionNumber" to rec.admissionNumber.trim().take(40).ifBlank { "HQA-0001" },
            "classId" to sanitizeId(rec.classId.ifBlank { "unassigned_class" }),
            "className" to rec.className.trim().take(120).ifBlank { "Halaqah" },
            "date" to cleanDate,
            "prayerKey" to safePrayer,
            "status" to "PRAYED",
            "markedByUid" to rec.markedByUid.trim().take(128).ifBlank { adminUid },
            "markedByName" to rec.markedByName.trim().take(120).ifBlank { "Parent" },
            "timestamp" to rec.timestamp.coerceAtLeast(1L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

