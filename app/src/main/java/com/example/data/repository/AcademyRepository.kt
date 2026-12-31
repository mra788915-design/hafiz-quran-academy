package com.example.data.repository

import android.util.Log
import com.example.data.local.AcademyDatabase
import com.example.data.models.*
import com.example.data.remote.FirestoreCloudMappers
import com.example.data.remote.FirestoreCloudRepository
import com.example.util.AcademyNetworkMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class AcademyRepository(
    private val database: AcademyDatabase,
    private val cloudRepo: FirestoreCloudRepository? = null,
    private val networkMonitor: AcademyNetworkMonitor? = null
) {

    var activeCloudUid: String? = null
    var activePortalRole: UserRole = UserRole.ADMIN
    var activeActorName: String = "Academy Administration"

    private val studentDao = database.studentDao()
    private val teacherDao = database.teacherDao()
    private val classDao = database.classDao()
    private val attendanceDao = database.attendanceDao()
    private val quranProgressDao = database.quranProgressDao()
    private val namazLogDao = database.namazLogDao()
    private val madniQaidaLogDao = database.madniQaidaLogDao()
    private val leaveRequestDao = database.leaveRequestDao()
    private val feeChallanDao = database.feeChallanDao()
    private val feePaymentDao = database.feePaymentDao()
    private val feeSabilillahDao = database.feeSabilillahDao()
    private val announcementDao = database.announcementDao()
    private val scheduleDao = database.scheduleDao()
    private val examDao = database.examDao()
    private val examMarkDao = database.examMarkDao()
    private val notificationDao = database.notificationDao()
    private val onlineClassDao = database.onlineClassDao()
    private val holidayDao = database.holidayDao()
    private val userDao = database.userDao()
    private val aiQuizAttemptDao = database.aiQuizAttemptDao()
    private val cachedAiQuizDao = database.cachedAiQuizDao()
    private val pendingSyncDao = database.pendingSyncDao()
    private val courseDao = database.courseDao()
    private val branchDao = database.branchDao()
    private val teacherAttendanceDao = database.teacherAttendanceDao()
    private val digitalHomeworkDao = database.digitalHomeworkDao()
    private val recitationSubmissionDao = database.recitationSubmissionDao()
    private val activityLogDao = database.activityLogDao()
    private val studentPrayerCheckInDao = database.studentPrayerCheckInDao()

    var onLocalNotificationEmitted: ((AcademyNotification) -> Unit)? = null
    val locallyEmittedNotificationIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val _settingsFlow = MutableStateFlow(AcademySettings())
    val settingsFlow: StateFlow<AcademySettings> = _settingsFlow.asStateFlow()

    var settings: AcademySettings
        get() = _settingsFlow.value
        set(value) {
            _settingsFlow.value = value
        }

    fun updateSettingsLocal(newSettings: AcademySettings) {
        _settingsFlow.value = newSettings
    }

    suspend fun saveAcademySettings(newSettings: AcademySettings): Result<AcademySettings> = withContext(Dispatchers.IO) {
        val cloud = cloudRepo
        val cleanName = newSettings.academyName.trim()
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid Academy Name."))
        }
        val cleanIban = newSettings.easyPaisaIban.trim().uppercase(Locale.US)
        if (cleanIban.isNotBlank() && cleanIban != com.example.util.QrCodeGenerator.PLACEHOLDER_IBAN &&
            (!cleanIban.startsWith("PK") || cleanIban.length < 16)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Raast IBAN must start with PK and be at least 16 characters (or leave blank)."))
        }
        val qrPayload = when {
            cleanIban == com.example.util.QrCodeGenerator.DEFAULT_EASYPAISA_IBAN ->
                com.example.util.QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR
            cleanIban.startsWith("PK") && cleanIban.length >= 16 && cleanIban != com.example.util.QrCodeGenerator.PLACEHOLDER_IBAN ->
                com.example.util.QrCodeGenerator.buildRaastStaticIbanQr(cleanIban)
            else -> ""
        }
        val normalized = newSettings.copy(
            academyName = cleanName,
            easyPaisaNumber = newSettings.easyPaisaNumber.trim().ifBlank { "Not Set" },
            jazzCashNumber = newSettings.jazzCashNumber.trim().ifBlank { "Not Set" },
            onlineAccountTitle = newSettings.onlineAccountTitle.trim().ifBlank { cleanName },
            easyPaisaIban = cleanIban.ifBlank { com.example.util.QrCodeGenerator.PLACEHOLDER_IBAN },
            easyPaisaRaastQrPayload = qrPayload
        )
        if (cloud == null || !isCloudNetworkAvailable()) {
            return@withContext Result.failure(
                IllegalStateException("Internet connection is required to save Academy & Payment settings.")
            )
        }
        val result = cloud.updateAcademySettingsCloud(currentAcademyId(), normalized)
        result.onSuccess { saved ->
            _settingsFlow.value = saved
        }
        result
    }

    // --- Flows ---
    val allStudents: Flow<List<Student>> = studentDao.getAllStudentsFlow()
    val activeStudents: Flow<List<Student>> = studentDao.getActiveStudentsFlow()
    val allTeachers: Flow<List<Teacher>> = teacherDao.getAllTeachersFlow()
    val allClasses: Flow<List<AcademyClass>> = classDao.getAllClassesFlow()
    val allChallans: Flow<List<FeeChallan>> = feeChallanDao.getAllChallansFlow()
    val allPayments: Flow<List<FeePayment>> = feePaymentDao.getAllPaymentsFlow()
    val allFsRecords: Flow<List<FeeSabilillahRecord>> = feeSabilillahDao.getAllFsRecordsFlow()
    val allAnnouncements: Flow<List<Announcement>> = announcementDao.getAllAnnouncementsFlow()
    val allProgress: Flow<List<QuranProgressRecord>> = quranProgressDao.getAllProgressFlow()
    val allNamazLogs: Flow<List<NamazLogRecord>> = namazLogDao.getAllNamazLogsFlow()
    val allMadniQaidaLogs: Flow<List<MadniQaidaLogRecord>> = madniQaidaLogDao.getAllQaidaLogsFlow()
    val allLeaveRequests: Flow<List<LeaveRequest>> = leaveRequestDao.getAllLeaveRequestsFlow()
    val allExams: Flow<List<AcademyExam>> = examDao.getAllExamsFlow()
    val allExamMarks: Flow<List<ExamMarkRecord>> = examMarkDao.getAllMarksFlow()
    val allNotifications: Flow<List<AcademyNotification>> = notificationDao.getAllNotificationsFlow()
    val allOnlineClasses: Flow<List<OnlineClassSession>> = onlineClassDao.getAllOnlineClassesFlow()
    val allAttendance: Flow<List<AttendanceRecord>> = attendanceDao.getAllAttendanceFlow()
    val allHolidays: Flow<List<AcademyHoliday>> = holidayDao.getAllHolidaysFlow()
    val allUsers: Flow<List<UserAccount>> = userDao.getAllUsersFlow()
    val allAiQuizAttempts: Flow<List<AiQuizAttempt>> = aiQuizAttemptDao.getAllAttemptsFlow()
    val pendingSyncCount: Flow<Int> = pendingSyncDao.getPendingCountFlow()
    val allCourses: Flow<List<AcademyCourse>> = courseDao.getAllCoursesFlow()
    val allBranches: Flow<List<AcademyBranch>> = branchDao.getAllBranchesFlow()
    val allSchedules: Flow<List<ScheduleItem>> = scheduleDao.getAllSchedulesFlow()
    val allTeacherAttendance: Flow<List<TeacherAttendanceRecord>> = teacherAttendanceDao.getAllTeacherAttendanceFlow()
    val allDigitalHomework: Flow<List<DigitalHomework>> = digitalHomeworkDao.getAllHomeworkFlow()
    val allRecitations: Flow<List<QuranRecitationSubmission>> = recitationSubmissionDao.getAllRecitationsFlow()
    val allActivityLogs: Flow<List<ActivityLogRecord>> = activityLogDao.getAllLogsFlow()
    val allStudentPrayerCheckIns: Flow<List<StudentPrayerCheckIn>> = studentPrayerCheckInDao.getAllCheckInsFlow()

    fun getStudentsByClass(classId: String): Flow<List<Student>> = studentDao.getStudentsByClassFlow(classId)
    fun getStudentsByTeacher(teacherId: String): Flow<List<Student>> = studentDao.getStudentsByTeacherFlow(teacherId)
    fun getAttendanceByClassAndDate(classId: String, date: String): Flow<List<AttendanceRecord>> =
        attendanceDao.getAttendanceByClassAndDateFlow(classId, date)
    fun getAttendanceByStudent(studentId: String): Flow<List<AttendanceRecord>> =
        attendanceDao.getAttendanceByStudentFlow(studentId)
    fun getProgressByStudent(studentId: String): Flow<List<QuranProgressRecord>> =
        quranProgressDao.getProgressByStudentFlow(studentId)
    fun getNamazLogsByStudent(studentId: String): Flow<List<NamazLogRecord>> =
        namazLogDao.getNamazLogsByStudentFlow(studentId)
    fun getQaidaLogsByStudent(studentId: String): Flow<List<MadniQaidaLogRecord>> =
        madniQaidaLogDao.getQaidaLogsByStudentFlow(studentId)
    fun getLeavesByStudent(studentId: String): Flow<List<LeaveRequest>> =
        leaveRequestDao.getLeavesByStudentFlow(studentId)
    fun getExamsByClass(classId: String): Flow<List<AcademyExam>> =
        examDao.getExamsByClassFlow(classId)
    fun getMarksByExam(examId: String): Flow<List<ExamMarkRecord>> =
        examMarkDao.getMarksByExamFlow(examId)
    fun getMarksByStudent(studentId: String): Flow<List<ExamMarkRecord>> =
        examMarkDao.getMarksByStudentFlow(studentId)
    fun getChallansByStudent(studentId: String): Flow<List<FeeChallan>> =
        feeChallanDao.getChallansByStudentFlow(studentId)
    fun getPaymentsByChallan(challanId: String): Flow<List<FeePayment>> =
        feePaymentDao.getPaymentsByChallanFlow(challanId)
    fun getScheduleByClass(classId: String): Flow<List<ScheduleItem>> =
        scheduleDao.getScheduleByClassFlow(classId)
    fun getOnlineClassesByClass(classId: String): Flow<List<OnlineClassSession>> =
        onlineClassDao.getOnlineClassesByClassFlow(classId)
    fun getAiQuizAttemptsByStudent(studentId: String): Flow<List<AiQuizAttempt>> =
        aiQuizAttemptDao.getAttemptsByStudentFlow(studentId)
    fun getStudentPrayerCheckInsByStudent(studentId: String): Flow<List<StudentPrayerCheckIn>> =
        studentPrayerCheckInDao.getCheckInsByStudentFlow(studentId)

    private fun currentAcademyId(): String =
        cloudRepo?.currentAcademyId?.ifBlank { FirestoreCloudMappers.ACADEMY_ID } ?: FirestoreCloudMappers.ACADEMY_ID

    private fun currentAdminVaultDocId(): String {
        val acad = currentAcademyId()
        return if (acad == FirestoreCloudMappers.ACADEMY_ID) "acc_admin_main"
        else FirestoreCloudMappers.sanitizeId("acc_admin_${FirestoreCloudMappers.sanitizeId(acad)}")
    }

    suspend fun clearAllLocalDataForAcademySwitch() = withContext(Dispatchers.IO) {
        val cleanup = database.syncCleanupDao()
        cleanup.clearAllStudents()
        cleanup.clearAllTeachers()
        cleanup.clearAllClasses()
        cleanup.clearAllAttendance()
        cleanup.clearAllProgress()
        cleanup.clearAllChallans()
        cleanup.clearAllPayments()
        cleanup.clearAllFsRecords()
        cleanup.clearAllAnnouncements()
        cleanup.clearAllNamazLogs()
        cleanup.clearAllQaidaLogs()
        cleanup.clearAllLeaveRequests()
        cleanup.clearAllExams()
        cleanup.clearAllExamMarks()
        cleanup.clearAllNotifications()
        cleanup.clearAllOnlineClasses()
        cleanup.clearAllHolidays()
        cleanup.clearAllSchedules()
        cleanup.clearAllAiQuizAttempts()
        cleanup.clearAllCourses()
        cleanup.clearAllBranches()
        cleanup.clearAllTeacherAttendance()
        cleanup.clearAllDigitalHomework()
        cleanup.clearAllRecitations()
        cleanup.clearAllActivityLogs()
        cleanup.clearAllStudentPrayerCheckIns()
        userDao.clearAllUsers()
        pendingSyncDao.clearAllPendingOps()
        _settingsFlow.value = AcademySettings()
    }

    private fun currentCloudUid(): String? =
        activeCloudUid?.takeIf { it.isNotBlank() && it != "offline_local" && cloudRepo != null }

    private fun isCloudNetworkAvailable(): Boolean = networkMonitor?.refreshNow() ?: true

    private suspend fun resolveAdminUidOrNull(): String? {
        val uid = currentCloudUid() ?: return null
        if (!isCloudNetworkAvailable()) return uid
        return runCatching { cloudRepo?.resolveAcademyAdminUid(uid) }.getOrNull() ?: uid
    }

    private fun isTransientCloudException(e: Exception): Boolean {
        if (e is SecurityException || e is IllegalArgumentException || e is IllegalStateException) {
            return false
        }
        var cause: Throwable? = e
        while (cause != null) {
            if (cause is IOException) return true
            if (cause is FirebaseFirestoreException) {
                return when (cause.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED,
                    FirebaseFirestoreException.Code.INVALID_ARGUMENT,
                    FirebaseFirestoreException.Code.FAILED_PRECONDITION,
                    FirebaseFirestoreException.Code.ALREADY_EXISTS,
                    FirebaseFirestoreException.Code.UNAUTHENTICATED,
                    FirebaseFirestoreException.Code.OUT_OF_RANGE,
                    FirebaseFirestoreException.Code.UNIMPLEMENTED -> false
                    else -> true
                }
            }
            cause = cause.cause
        }
        return false
    }

    private suspend fun enqueuePendingOp(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String = "",
        lastError: String = ""
    ) {
        val cleanId = FirestoreCloudMappers.sanitizeId(entityId)
        val opKey = "$entityType:$cleanId"
        val existing = pendingSyncDao.getAllPendingOps().firstOrNull { it.opKey == opKey }
        pendingSyncDao.upsertPendingOp(
            PendingSyncEntity(
                opKey = opKey,
                entityType = entityType,
                entityId = cleanId,
                operation = operation,
                payloadJson = payloadJson,
                retryCount = existing?.retryCount ?: 0,
                lastError = lastError.take(250),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    private suspend fun clearPendingOpIfAny(entityType: String, entityId: String) {
        val cleanId = FirestoreCloudMappers.sanitizeId(entityId)
        pendingSyncDao.deletePendingOp("$entityType:$cleanId")
    }

    private suspend inline fun runCloudMutationOrQueue(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String = "",
        crossinline cloudBlock: suspend (String) -> Unit
    ) {
        val uid = currentCloudUid()
        if (uid == null) {
            if (cloudRepo != null) {
                enqueuePendingOp(entityType, entityId, operation, payloadJson, "Offline local session")
            }
            return
        }
        if (!isCloudNetworkAvailable()) {
            enqueuePendingOp(entityType, entityId, operation, payloadJson, "Device offline")
            return
        }
        try {
            cloudBlock(uid)
            clearPendingOpIfAny(entityType, entityId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isTransientCloudException(e)) {
                Log.w("AcademyRepository", "Queued $entityType:$entityId offline: ${e.localizedMessage}")
                enqueuePendingOp(entityType, entityId, operation, payloadJson, e.localizedMessage ?: "Network error")
            } else {
                throw e
            }
        }
    }

    suspend fun markNotificationAsRead(notificationId: String) = withContext(Dispatchers.IO) {
        notificationDao.markAsRead(notificationId)
    }

    suspend fun markAllNotificationsAsRead() = withContext(Dispatchers.IO) {
        notificationDao.markAllAsRead()
    }

    private suspend fun emitNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        targetRoles: String,
        targetStudentId: String = "",
        targetClassId: String = "",
        targetTeacherId: String = "",
        actorRoleOverride: UserRole = activePortalRole,
        actorNameOverride: String = activeActorName
    ) {
        val uid = currentCloudUid()
        val notification = AcademyNotification(
            id = FirestoreCloudMappers.sanitizeId("notif_${UUID.randomUUID().toString().take(12)}"),
            title = title.trim().take(150).ifBlank { category.displayLabel },
            message = message.trim().take(600).ifBlank { "Academy update" },
            category = category,
            targetRoles = targetRoles,
            targetStudentId = targetStudentId.trim(),
            targetClassId = targetClassId.trim(),
            targetTeacherId = targetTeacherId.trim(),
            actorRole = actorRoleOverride.name,
            actorName = actorNameOverride.trim().ifBlank { actorRoleOverride.name },
            actorUid = uid ?: "offline_local",
            isRead = false,
            createdAt = System.currentTimeMillis()
        )
        locallyEmittedNotificationIds.add(notification.id)
        onLocalNotificationEmitted?.invoke(notification)
        runCatching { notificationDao.insertNotification(notification) }
        runCatching {
            runCloudMutationOrQueue("NOTIFICATION", notification.id, "UPSERT") { callerUid ->
                cloudRepo?.publishNotificationCloud(notification, callerUid)
            }
        }
    }

    // --- Strict Role-Isolated Portal Authentication (Local / Offline Fallback & Unit Tests) ---
    suspend fun authenticatePortalUser(
        loginInput: String,
        passwordInput: String,
        requiredRole: UserRole?
    ): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            if (cloudRepo == null) {
                seedInitialDataIfEmpty()
                ensureOfflineFallbackAccounts()
            }

            val trimmedLogin = loginInput.trim()
            if (trimmedLogin.isBlank() || passwordInput.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Please enter both username and password."))
            }

            val user = userDao.getUserByLoginId(trimmedLogin)
                ?: return@withContext Result.failure(
                    IllegalArgumentException(
                        "Account '$trimmedLogin' not cached offline. Use default login (Admin: admin / Admin@123) or connect internet once to sync."
                    )
                )

            // Enforce strict single-portal role boundary when required
            if (requiredRole != null && user.role != requiredRole) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: This login belongs to ${user.role.name} and cannot sign into ${requiredRole.name} Portal.")
                )
            }

            if (!user.isActive) {
                return@withContext Result.failure(
                    SecurityException("This account has been deactivated by Academy Administration.")
                )
            }

            if (user.password.trim() != passwordInput.trim()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid username or password."))
            }

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cacheVerifiedOnlineAccount(
        usernameInput: String,
        passwordInput: String,
        profile: com.example.data.remote.CloudUserProfile
    ) = withContext(Dispatchers.IO) {
        val cleanUser = usernameInput.trim()
        val cleanPass = passwordInput.trim()
        if (cleanUser.isBlank() || cleanPass.isBlank()) return@withContext

        val adminDocId = currentAdminVaultDocId()
        val existing = userDao.getUserByUsername(cleanUser)
            ?: if (profile.role == UserRole.ADMIN) {
                userDao.getUserById(adminDocId)
                    ?: userDao.getAllUsers().firstOrNull { it.role == UserRole.ADMIN }
            } else null

        val cached = UserAccount(
            id = existing?.id ?: if (profile.role == UserRole.ADMIN) adminDocId else "cached_${profile.role.name.lowercase(Locale.US)}_${FirestoreCloudMappers.sanitizeId(cleanUser)}",
            name = profile.displayName.ifBlank { existing?.name ?: cleanUser },
            username = cleanUser,
            password = cleanPass,
            email = existing?.email ?: "",
            role = profile.role,
            phone = existing?.phone ?: "",
            teacherId = profile.teacherId.ifBlank { existing?.teacherId ?: "" },
            assignedClassIds = profile.assignedClassIds.joinToString(",").ifBlank { existing?.assignedClassIds ?: "" },
            linkedStudentIds = profile.linkedStudentIds.joinToString(",").ifBlank { existing?.linkedStudentIds ?: "" },
            isActive = true,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        userDao.insertUser(cached)
    }

    suspend fun ensureOfflineFallbackAccounts() = withContext(Dispatchers.IO) {
        val existingUsers = userDao.getAllUsers()
        val missingAccounts = mutableListOf<UserAccount>()

        if (existingUsers.none { it.role == UserRole.ADMIN } ||
            existingUsers.none { it.role == UserRole.TEACHER } ||
            existingUsers.none { it.role == UserRole.PARENT }
        ) {
            val allClasses = classDao.getAllClasses()
            val teachers = teacherDao.getAllTeachers()
            val students = studentDao.getAllStudents()
            val firstTeacher = teachers.firstOrNull()
            val secondTeacher = teachers.getOrNull(1)
            val allClassIds = allClasses.joinToString(",") { it.id }

            if (existingUsers.none { it.role == UserRole.ADMIN }) {
                missingAccounts.add(
                    UserAccount(
                        id = "acc_admin_main",
                        name = "Nazim-e-Aala (Admin)",
                        username = "admin",
                        password = "Admin@123",
                        email = "admin@hafizquranacademy.edu",
                        role = UserRole.ADMIN,
                        phone = "03707304820"
                    )
                )
            }
            if (existingUsers.none { it.role == UserRole.TEACHER }) {
                missingAccounts.add(
                    UserAccount(
                        name = firstTeacher?.fullName ?: "Qari Muhammad Abdullah",
                        username = "qari.abdullah",
                        password = "Tchr@101",
                        email = firstTeacher?.email ?: "abdullah@hafizquranacademy.edu",
                        role = UserRole.TEACHER,
                        phone = firstTeacher?.contactNumber ?: "+92 301 2345678",
                        teacherId = firstTeacher?.id ?: "",
                        assignedClassIds = firstTeacher?.assignedClassIds?.ifBlank { allClassIds } ?: allClassIds
                    )
                )
                missingAccounts.add(
                    UserAccount(
                        name = secondTeacher?.fullName ?: "Hafiz Usman Tariq",
                        username = "hafiz.usman",
                        password = "Tchr@102",
                        email = secondTeacher?.email ?: "usman@hafizquranacademy.edu",
                        role = UserRole.TEACHER,
                        phone = secondTeacher?.contactNumber ?: "+92 302 3456789",
                        teacherId = secondTeacher?.id ?: "",
                        assignedClassIds = secondTeacher?.assignedClassIds ?: ""
                    )
                )
            }
            if (existingUsers.none { it.role == UserRole.PARENT }) {
                val firstStudent = students.firstOrNull()
                val secondStudent = students.getOrNull(1)
                missingAccounts.add(
                    UserAccount(
                        name = firstStudent?.guardianName?.let { "$it (Parent)" } ?: "Farooq Ahmed (Parent)",
                        username = "p.farooq",
                        password = "Prnt@101",
                        role = UserRole.PARENT,
                        phone = firstStudent?.contactNumber ?: "03004455667",
                        linkedStudentIds = students.take(2).joinToString(",") { it.id }
                    )
                )
                missingAccounts.add(
                    UserAccount(
                        name = secondStudent?.guardianName?.let { "$it (Parent)" } ?: "Asadullah Khan (Parent)",
                        username = "p.asad",
                        password = "Prnt@102",
                        role = UserRole.PARENT,
                        phone = secondStudent?.contactNumber ?: "03128899001",
                        linkedStudentIds = secondStudent?.id ?: ""
                    )
                )
            }
        }

        if (missingAccounts.isNotEmpty()) {
            userDao.insertUsers(missingAccounts)
        }
    }

    suspend fun getUserAccountById(userId: String): UserAccount? = withContext(Dispatchers.IO) {
        if (cloudRepo == null) {
            seedInitialDataIfEmpty()
        }
        userDao.getUserById(userId)
    }

    // --- Admin-Only Credential Vault Operations (Cloud + Local Cache) ---
    suspend fun savePortalCredentials(
        existingId: String? = null,
        name: String,
        username: String,
        password: String,
        role: UserRole,
        phone: String = "",
        email: String = "",
        teacherId: String = "",
        assignedClassIds: String = "",
        linkedStudentIds: String = "",
        isActive: Boolean = true
    ): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            val cleanUsername = username.trim()
            val cleanPassword = password.trim()
            val cleanName = name.trim()

            if (cleanName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Account holder name is required."))
            }
            if (cleanUsername.length < 3) {
                return@withContext Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
            }
            if (cleanPassword.length < 4) {
                return@withContext Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
            }

            val adminDocId = currentAdminVaultDocId()
            val existing = existingId?.let { userDao.getUserById(it) }
                ?: if (role == UserRole.ADMIN) {
                    userDao.getUserById(adminDocId)
                        ?: userDao.getAllUsers().firstOrNull { it.role == UserRole.ADMIN }
                        ?: cloudRepo?.getAdminVaultAccount(adminDocId)?.getOrNull()
                } else null

            val conflict = userDao.getUserByUsername(cleanUsername)
            if (conflict != null && conflict.id != existing?.id) {
                return@withContext Result.failure(IllegalStateException("Username '$cleanUsername' is already assigned to another account."))
            }

            val cleanTeacherId = teacherId.trim()
            val linkedTeacher = if (role == UserRole.TEACHER && cleanTeacherId.isNotBlank()) {
                teacherDao.getTeacherById(cleanTeacherId)
            } else null

            val effectiveAssignedClassIds = if (role == UserRole.TEACHER) {
                val rawIds = assignedClassIds.trim().ifBlank { linkedTeacher?.assignedClassIds ?: "" }
                FirestoreCloudMappers.parseIdList(rawIds).joinToString(",")
            } else {
                ""
            }

            val defaultId = if (role == UserRole.ADMIN) adminDocId else UUID.randomUUID().toString()
            val accountId = FirestoreCloudMappers.sanitizeId(existing?.id ?: defaultId)
            val account = UserAccount(
                id = accountId,
                name = cleanName,
                username = cleanUsername,
                password = cleanPassword,
                email = email.trim(),
                role = role,
                phone = phone.trim(),
                teacherId = cleanTeacherId,
                assignedClassIds = effectiveAssignedClassIds,
                linkedStudentIds = linkedStudentIds.trim(),
                isActive = isActive,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )

            runCloudMutationOrQueue("USER_ACCOUNT", account.id, "UPSERT") { uid ->
                val resolvedAdmin = resolveAdminUidOrNull() ?: uid
                cloudRepo?.upsertVaultAndTicket(
                    account = account,
                    adminUid = resolvedAdmin,
                    activeCallerUid = if (role == UserRole.ADMIN) uid else null
                )
            }
            userDao.insertUser(account)

            if (role == UserRole.TEACHER && linkedTeacher != null && linkedTeacher.assignedClassIds != effectiveAssignedClassIds) {
                syncTeacherClassLinksInternal(
                    teacher = linkedTeacher,
                    requestedClassIdsCsv = effectiveAssignedClassIds,
                    fallbackClassNames = linkedTeacher.assignedClasses,
                    adminUid = resolveAdminUidOrNull(),
                    syncAccount = false
                )
            }

            Result.success(account)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changeAdminOwnCredentials(
        newUsername: String,
        newPassword: String,
        displayName: String = "Nazim-e-Aala (Admin)"
    ): Result<Pair<UserAccount, com.example.data.remote.CloudUserProfile?>> = withContext(Dispatchers.IO) {
        try {
            val cleanUser = newUsername.trim()
            val cleanPass = newPassword.trim()
            if (cleanUser.length < 3) {
                return@withContext Result.failure(IllegalArgumentException("Admin username kam az kam 3 characters ka hona chahiye."))
            }
            if (cleanPass.length < 4) {
                return@withContext Result.failure(IllegalArgumentException("Admin password kam az kam 4 characters ka hona chahiye."))
            }

            val adminDocId = currentAdminVaultDocId()
            val existingAdmin = userDao.getUserById(adminDocId)
                ?: userDao.getAllUsers().firstOrNull { it.role == UserRole.ADMIN }
                ?: cloudRepo?.getAdminVaultAccount(adminDocId)?.getOrNull()

            val conflict = userDao.getUserByUsername(cleanUser)
            if (conflict != null && conflict.role != UserRole.ADMIN && conflict.id != existingAdmin?.id) {
                return@withContext Result.failure(IllegalStateException("Username '$cleanUser' kisi Teacher ya Parent ko pehle se mila hua hai."))
            }

            val updatedAdmin = UserAccount(
                id = FirestoreCloudMappers.sanitizeId(existingAdmin?.id ?: adminDocId),
                name = displayName.trim().ifBlank { existingAdmin?.name?.ifBlank { "Nazim-e-Aala (Admin)" } ?: "Nazim-e-Aala (Admin)" },
                username = cleanUser,
                password = cleanPass,
                email = existingAdmin?.email?.ifBlank { "admin@hafizquranacademy.edu" } ?: "admin@hafizquranacademy.edu",
                role = UserRole.ADMIN,
                phone = existingAdmin?.phone?.ifBlank { "03707304820" } ?: "03707304820",
                isActive = true,
                createdAt = existingAdmin?.createdAt ?: System.currentTimeMillis()
            )

            var updatedCloudProfile: com.example.data.remote.CloudUserProfile? = null
            runCloudMutationOrQueue("USER_ACCOUNT", updatedAdmin.id, "UPSERT") { uid ->
                val resolvedAdmin = resolveAdminUidOrNull() ?: uid
                updatedCloudProfile = cloudRepo?.upsertVaultAndTicket(
                    account = updatedAdmin,
                    adminUid = resolvedAdmin,
                    activeCallerUid = uid
                )
            }

            userDao.insertUser(updatedAdmin)
            Result.success(updatedAdmin to updatedCloudProfile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleUserAccountActive(userId: String, isActive: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val user = userDao.getUserById(userId)
                ?: return@withContext Result.failure(IllegalArgumentException("Account not found."))
            if (user.role == UserRole.ADMIN && !isActive) {
                val activeAdmins = userDao.getAllUsers().count { it.role == UserRole.ADMIN && it.isActive }
                if (activeAdmins <= 1) {
                    return@withContext Result.failure(IllegalStateException("Cannot deactivate the primary Admin account."))
                }
            }
            val updated = user.copy(isActive = isActive)
            runCloudMutationOrQueue("USER_ACCOUNT", updated.id, "UPSERT") { uid ->
                val resolvedAdmin = resolveAdminUidOrNull() ?: uid
                cloudRepo?.upsertVaultAndTicket(updated, resolvedAdmin)
            }
            userDao.updateUser(updated)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccount(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val user = userDao.getUserById(userId)
                ?: return@withContext Result.failure(IllegalArgumentException("Account not found."))
            if (user.role == UserRole.ADMIN) {
                val admins = userDao.getAllUsers().count { it.role == UserRole.ADMIN }
                if (admins <= 1) {
                    return@withContext Result.failure(IllegalStateException("Cannot delete the primary Admin account."))
                }
            }
            runCloudMutationOrQueue("USER_ACCOUNT", user.id, "DELETE") {
                cloudRepo?.deleteVaultAndTicket(user.id)
            }
            userDao.deleteUser(user)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Internal Bidirectional Teacher <-> Class <-> Student <-> AuthTicket Sync ---
    private suspend fun syncTeacherClassLinksInternal(
        teacher: Teacher,
        requestedClassIdsCsv: String,
        fallbackClassNames: String,
        adminUid: String?,
        syncAccount: Boolean = true
    ): Teacher {
        val allClasses = classDao.getAllClasses()
        val parsedIds = FirestoreCloudMappers.parseIdList(requestedClassIdsCsv).toMutableSet()
        if (parsedIds.isEmpty() && fallbackClassNames.isNotBlank()) {
            val nameTokens = fallbackClassNames.split(",").map { it.trim() }.filter { it.isNotBlank() }
            allClasses.forEach { cls ->
                if (nameTokens.any { it.equals(cls.name, ignoreCase = true) }) {
                    parsedIds.add(cls.id)
                }
            }
        }

        val validClassIds = allClasses.filter { it.id in parsedIds }.map { it.id }
        val validClassIdSet = validClassIds.toSet()
        val resolvedClassNames = if (validClassIds.isNotEmpty()) {
            allClasses.filter { it.id in validClassIdSet }.joinToString(", ") { it.name }
        } else {
            ""
        }
        val resolvedIdsCsv = validClassIds.joinToString(",")

        val syncedTeacher = teacher.copy(
            assignedClassIds = resolvedIdsCsv,
            assignedClasses = resolvedClassNames
        )
        runCloudMutationOrQueue("TEACHER", syncedTeacher.id, "UPSERT") { uid ->
            val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
            cloudRepo?.createOrUpdateTeacherCloud(syncedTeacher, resolvedAdmin)
        }
        teacherDao.insertTeacher(syncedTeacher)

        val allStudents = studentDao.getAllStudents()
        for (cls in allClasses) {
            if (cls.id in validClassIdSet) {
                val prevTeacherId = cls.assignedTeacherId
                if (prevTeacherId.isNotBlank() && prevTeacherId != syncedTeacher.id) {
                    removeClassFromTeacherInternal(prevTeacherId, cls.id, adminUid)
                }
                if (cls.assignedTeacherId != syncedTeacher.id || cls.assignedTeacherName != syncedTeacher.fullName) {
                    val updatedCls = cls.copy(
                        assignedTeacherId = syncedTeacher.id,
                        assignedTeacherName = syncedTeacher.fullName
                    )
                    val classStudentIds = allStudents
                        .filter { it.classId == cls.id && it.status != StudentStatus.WITHDRAWN }
                        .map { it.id }
                    runCloudMutationOrQueue("CLASS", updatedCls.id, "UPSERT") { uid ->
                        val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                        cloudRepo?.createOrUpdateClassCloud(updatedCls, resolvedAdmin, classStudentIds)
                    }
                    classDao.updateClass(updatedCls)
                }
                allStudents.filter { it.classId == cls.id }.forEach { stud ->
                    if (stud.teacherId != syncedTeacher.id || stud.teacherName != syncedTeacher.fullName) {
                        val updatedStud = stud.copy(
                            teacherId = syncedTeacher.id,
                            teacherName = syncedTeacher.fullName,
                            updatedAt = System.currentTimeMillis()
                        )
                        runCloudMutationOrQueue("STUDENT", updatedStud.id, "UPSERT") { uid ->
                            val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                            cloudRepo?.createOrUpdateStudentCloud(updatedStud, resolvedAdmin)
                        }
                        studentDao.updateStudent(updatedStud)
                    }
                }
            } else if (cls.assignedTeacherId == syncedTeacher.id) {
                val clearedCls = cls.copy(assignedTeacherId = "", assignedTeacherName = "")
                val classStudentIds = allStudents
                    .filter { it.classId == cls.id && it.status != StudentStatus.WITHDRAWN }
                    .map { it.id }
                runCloudMutationOrQueue("CLASS", clearedCls.id, "UPSERT") { uid ->
                    val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                    cloudRepo?.createOrUpdateClassCloud(clearedCls, resolvedAdmin, classStudentIds)
                }
                classDao.updateClass(clearedCls)
                allStudents.filter { it.classId == cls.id && it.teacherId == syncedTeacher.id }.forEach { stud ->
                    val clearedStud = stud.copy(
                        teacherId = "",
                        teacherName = "",
                        updatedAt = System.currentTimeMillis()
                    )
                    runCloudMutationOrQueue("STUDENT", clearedStud.id, "UPSERT") { uid ->
                        val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                        cloudRepo?.createOrUpdateStudentCloud(clearedStud, resolvedAdmin)
                    }
                    studentDao.updateStudent(clearedStud)
                }
            }
        }

        if (syncAccount) {
            val existingAcc = userDao.getUserByTeacherId(syncedTeacher.id)
            if (existingAcc != null) {
                val updatedAcc = existingAcc.copy(
                    name = syncedTeacher.fullName,
                    phone = syncedTeacher.contactNumber,
                    email = syncedTeacher.email,
                    assignedClassIds = resolvedIdsCsv,
                    isActive = syncedTeacher.isActive
                )
                runCloudMutationOrQueue("USER_ACCOUNT", updatedAcc.id, "UPSERT") { uid ->
                    val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                    cloudRepo?.upsertVaultAndTicket(updatedAcc, resolvedAdmin)
                }
                userDao.updateUser(updatedAcc)
            }
        }

        return syncedTeacher
    }

    private suspend fun removeClassFromTeacherInternal(teacherId: String, classIdToRemove: String, adminUid: String?) {
        val teacher = teacherDao.getTeacherById(teacherId) ?: return
        val remainingIds = FirestoreCloudMappers.parseIdList(teacher.assignedClassIds).filter { it != classIdToRemove }
        val allClasses = classDao.getAllClasses()
        val remainingNames = remainingIds.mapNotNull { rid -> allClasses.firstOrNull { it.id == rid }?.name }.joinToString(", ")
        val updatedTeacher = teacher.copy(
            assignedClassIds = remainingIds.joinToString(","),
            assignedClasses = remainingNames
        )
        runCloudMutationOrQueue("TEACHER", updatedTeacher.id, "UPSERT") { uid ->
            val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
            cloudRepo?.createOrUpdateTeacherCloud(updatedTeacher, resolvedAdmin)
        }
        teacherDao.updateTeacher(updatedTeacher)

        val acc = userDao.getUserByTeacherId(teacher.id)
        if (acc != null) {
            val updatedAcc = acc.copy(assignedClassIds = updatedTeacher.assignedClassIds)
            runCloudMutationOrQueue("USER_ACCOUNT", updatedAcc.id, "UPSERT") { uid ->
                val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                cloudRepo?.upsertVaultAndTicket(updatedAcc, resolvedAdmin)
            }
            userDao.updateUser(updatedAcc)
        }
    }

    private suspend fun addClassToTeacherInternal(teacherId: String, academyClass: AcademyClass, adminUid: String?) {
        val teacher = teacherDao.getTeacherById(teacherId) ?: return
        val updatedIds = (FirestoreCloudMappers.parseIdList(teacher.assignedClassIds) + academyClass.id).distinct()
        val allClasses = classDao.getAllClasses().associateBy { it.id }.toMutableMap().apply {
            put(academyClass.id, academyClass)
        }
        val updatedNames = updatedIds.mapNotNull { cid -> allClasses[cid]?.name }.joinToString(", ")
        val updatedTeacher = teacher.copy(
            assignedClassIds = updatedIds.joinToString(","),
            assignedClasses = updatedNames
        )
        runCloudMutationOrQueue("TEACHER", updatedTeacher.id, "UPSERT") { uid ->
            val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
            cloudRepo?.createOrUpdateTeacherCloud(updatedTeacher, resolvedAdmin)
        }
        teacherDao.updateTeacher(updatedTeacher)

        val acc = userDao.getUserByTeacherId(teacher.id)
        if (acc != null) {
            val updatedAcc = acc.copy(assignedClassIds = updatedTeacher.assignedClassIds)
            runCloudMutationOrQueue("USER_ACCOUNT", updatedAcc.id, "UPSERT") { uid ->
                val resolvedAdmin = adminUid ?: resolveAdminUidOrNull() ?: uid
                cloudRepo?.upsertVaultAndTicket(updatedAcc, resolvedAdmin)
            }
            userDao.updateUser(updatedAcc)
        }
    }

    // --- Student Admissions (with optional Admin-issued Parent Login + Live Cloud Sync) ---
    suspend fun admitStudent(
        fullName: String,
        guardianName: String,
        dateOfBirth: String,
        admissionDate: String,
        gender: String,
        contactNumber: String,
        alternateContact: String,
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
        parentUsername: String = "",
        parentPassword: String = "",
        photoUri: String = "",
        branchId: String = "",
        branchName: String = "",
        admissionFee: Double = 0.0,
        collectAdmissionFeeNow: Boolean = false
    ): Result<Student> = withContext(Dispatchers.IO) {
        try {
            if (fullName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Student name cannot be empty"))
            if (guardianName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Father/Guardian name is required"))
            if (contactNumber.isBlank()) return@withContext Result.failure(IllegalArgumentException("Contact number is required"))

            val existingStudents = studentDao.getAllStudents()
            val maxSeq = existingStudents
                .mapNotNull { it.admissionNumber.takeLast(4).toIntOrNull() }
                .maxOrNull() ?: 100
            val year = SimpleDateFormat("yy", Locale.US).format(Date())
            val prefix = settings.challanPrefix.trim().uppercase(Locale.US).ifBlank { "HQA" }.take(6)
            val admissionNumber = String.format(Locale.US, "%s-%s-%04d", prefix, year, maxSeq + 1)

            val cleanStudentId = FirestoreCloudMappers.sanitizeId("stud_${UUID.randomUUID().toString().take(12)}")
            val cleanClassId = if (classId.isBlank() || classId == "unassigned_class") {
                "unassigned_class"
            } else {
                FirestoreCloudMappers.sanitizeId(classId)
            }
            val matchedClass = if (cleanClassId != "unassigned_class") classDao.getClassById(cleanClassId) else null
            val resolvedClassName = matchedClass?.name ?: className.ifBlank { "Unassigned" }
            val resolvedTeacherId = matchedClass?.assignedTeacherId?.ifBlank { teacherId } ?: teacherId
            val resolvedTeacherName = matchedClass?.assignedTeacherName?.ifBlank { teacherName } ?: teacherName
            val resolvedBranch = if (branchId.isNotBlank()) branchDao.getBranchById(branchId) else null
            val effectiveAdmissionDate = admissionDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
            val isHifz = quranLevel.contains("Hifz", ignoreCase = true)

            val student = Student(
                id = cleanStudentId,
                admissionNumber = admissionNumber,
                fullName = fullName.trim(),
                guardianName = guardianName.trim(),
                dateOfBirth = dateOfBirth.trim(),
                admissionDate = effectiveAdmissionDate,
                gender = gender,
                contactNumber = contactNumber.trim(),
                alternateContact = alternateContact.trim(),
                address = address.trim(),
                classId = cleanClassId,
                className = resolvedClassName,
                teacherId = resolvedTeacherId,
                teacherName = resolvedTeacherName,
                quranLevel = quranLevel,
                monthlyFee = monthlyFee,
                feeCategory = feeCategory,
                isFsEligible = isFsEligible,
                notes = notes.trim(),
                photoUri = photoUri.trim(),
                branchId = resolvedBranch?.id ?: branchId.trim(),
                branchName = resolvedBranch?.name ?: branchName.trim().ifBlank { "Main Campus" },
                hifazStartDate = if (isHifz) effectiveAdmissionDate else ""
            )

            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("STUDENT", student.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateStudentCloud(student, adminUid ?: uid)
            }
            studentDao.insertStudent(student)

            // Provision or link Admin-managed Parent Login credentials
            val cleanPUser = parentUsername.trim()
            val cleanPPass = parentPassword.trim()
            if (cleanPUser.isNotBlank() && cleanPPass.isNotBlank()) {
                val existingParent = userDao.getUserByUsername(cleanPUser)
                if (existingParent != null && existingParent.role == UserRole.PARENT) {
                    val updatedIds = (existingParent.linkedStudentIds.split(",").map { it.trim() }.filter { it.isNotBlank() } + student.id)
                        .distinct()
                        .joinToString(",")
                    val updatedParent = existingParent.copy(
                        linkedStudentIds = updatedIds,
                        password = cleanPPass
                    )
                    runCloudMutationOrQueue("USER_ACCOUNT", updatedParent.id, "UPSERT") { uid ->
                        cloudRepo?.upsertVaultAndTicket(updatedParent, adminUid ?: uid)
                    }
                    userDao.updateUser(updatedParent)
                } else if (existingParent == null) {
                    val newParent = UserAccount(
                        id = FirestoreCloudMappers.sanitizeId("vault_parent_${cleanPUser.lowercase(Locale.US)}"),
                        name = "${guardianName.trim()} (Parent)",
                        username = cleanPUser,
                        password = cleanPPass,
                        role = UserRole.PARENT,
                        phone = contactNumber.trim(),
                        linkedStudentIds = student.id
                    )
                    runCloudMutationOrQueue("USER_ACCOUNT", newParent.id, "UPSERT") { uid ->
                        cloudRepo?.upsertVaultAndTicket(newParent, adminUid ?: uid)
                    }
                    userDao.insertUser(newParent)
                }
            }

            if (collectAdmissionFeeNow && admissionFee > 0.0) {
                val cal = Calendar.getInstance()
                val monthName = SimpleDateFormat("MMMM", Locale.US).format(cal.time)
                val yearInt = cal.get(Calendar.YEAR)
                val dueDay = settings.challanDueDay.coerceIn(1, 28)
                val dueDateStr = SimpleDateFormat("yyyy-MM-", Locale.US).format(cal.time) + String.format(Locale.US, "%02d", dueDay)
                generateChallanInternal(
                    studentId = student.id,
                    billingMonth = monthName,
                    billingYear = yearInt,
                    dueDate = dueDateStr,
                    admissionFee = admissionFee,
                    emitAdminSummary = false
                )
            }

            emitNotification(
                title = "New Student Admitted • ${student.fullName}",
                message = "${student.fullName} (${student.admissionNumber}) enrolled in ${student.className}.",
                category = NotificationCategory.GENERAL,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = student.id,
                targetClassId = student.classId,
                targetTeacherId = student.teacherId
            )
            logActivity("ADMISSION", "Student: ${student.fullName}", "Admitted #${student.admissionNumber} in ${student.className}")

            Result.success(student)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStudent(student: Student): Result<Student> = withContext(Dispatchers.IO) {
        try {
            if (student.status == StudentStatus.WITHDRAWN) {
                withdrawAndRemoveStudentPermanently(student.id)
                return@withContext Result.success(student)
            }
            val cleanClassId = if (student.classId.isBlank() || student.classId == "unassigned_class") {
                "unassigned_class"
            } else {
                FirestoreCloudMappers.sanitizeId(student.classId)
            }
            val matchedClass = if (cleanClassId != "unassigned_class") classDao.getClassById(cleanClassId) else null
            val updated = student.copy(
                fullName = student.fullName.trim(),
                guardianName = student.guardianName.trim(),
                contactNumber = student.contactNumber.trim(),
                alternateContact = student.alternateContact.trim(),
                address = student.address.trim(),
                classId = cleanClassId,
                className = matchedClass?.name ?: if (cleanClassId == "unassigned_class") "Unassigned" else student.className,
                teacherId = matchedClass?.assignedTeacherId?.ifBlank { student.teacherId }
                    ?: if (cleanClassId == "unassigned_class") "" else student.teacherId,
                teacherName = matchedClass?.assignedTeacherName?.ifBlank { student.teacherName }
                    ?: student.teacherName,
                notes = student.notes.trim(),
                completedCourse = student.completedCourse.trim(),
                completionDate = student.completionDate.trim(),
                certificateNumber = student.certificateNumber.trim(),
                finalGrade = student.finalGrade.trim(),
                certificateRemarks = student.certificateRemarks.trim(),
                updatedAt = System.currentTimeMillis()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("STUDENT", updated.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateStudentCloud(updated, adminUid ?: uid)
            }
            studentDao.updateStudent(updated)
            runCatching { syncStudentBoardResult(updated.id) }
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeStudentCourseAndIssueCertificate(
        studentId: String,
        completedCourse: String,
        completionDate: String,
        certificateNumber: String,
        finalGrade: String,
        teacherNameOverride: String,
        certificateRemarks: String
    ): Result<Student> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: cloudRepo?.getStudentById(studentId)?.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))

            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
            val admDigits = student.admissionNumber.filter { it.isDigit() }.takeLast(4).ifBlank { "0101" }
            val defaultCertNo = "HQA-SANAD-$year-$admDigits"

            val cleanCourse = completedCourse.trim().ifBlank {
                student.completedCourse.ifBlank {
                    student.quranLevel.ifBlank { "Hifz-ul-Quran Al-Kareem" }
                }
            }
            val cleanDate = completionDate.trim().ifBlank { today }
            val cleanCertNo = certificateNumber.trim().ifBlank {
                student.certificateNumber.ifBlank { defaultCertNo }
            }
            val cleanGrade = finalGrade.trim().ifBlank { "Mumtaz (A+ Distinction)" }
            val cleanTeacherName = teacherNameOverride.trim().ifBlank {
                student.teacherName.ifBlank { "Academy Senior Qari" }
            }

            val updated = student.copy(
                status = StudentStatus.COMPLETED,
                completedCourse = cleanCourse,
                completionDate = cleanDate,
                certificateNumber = cleanCertNo,
                finalGrade = cleanGrade,
                teacherName = cleanTeacherName,
                certificateRemarks = certificateRemarks.trim(),
                updatedAt = System.currentTimeMillis()
            )

            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("STUDENT", updated.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateStudentCloud(updated, adminUid ?: uid)
            }
            studentDao.insertStudent(updated)
            emitNotification(
                title = "Sanad-e-Takmeel Issued • ${updated.fullName}",
                message = "MashaAllah! ${updated.fullName} completed ${updated.completedCourse} (${updated.finalGrade}). Sanad #${updated.certificateNumber}.",
                category = NotificationCategory.CERTIFICATE,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.id,
                targetClassId = updated.classId,
                targetTeacherId = updated.teacherId
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setStudentStatus(studentId: String, newStatus: StudentStatus) = withContext(Dispatchers.IO) {
        if (newStatus == StudentStatus.WITHDRAWN) {
            withdrawAndRemoveStudentPermanently(studentId)
            return@withContext
        }
        val student = studentDao.getStudentById(studentId) ?: return@withContext
        val updated = student.copy(status = newStatus, updatedAt = System.currentTimeMillis())
        val adminUid = resolveAdminUidOrNull()
        runCloudMutationOrQueue("STUDENT", updated.id, "UPSERT") { uid ->
            cloudRepo?.createOrUpdateStudentCloud(updated, adminUid ?: uid)
        }
        studentDao.updateStudent(updated)
    }

    /**
     * Permanently removes a withdrawn student from Firestore Cloud and local Room database along with all linked
     * attendance, Quran progress, Fee Sabilillah, challan/payment records, and unlinks
     * (or deletes if no siblings remain) their Parent Portal login account.
     */
    suspend fun withdrawAndRemoveStudentPermanently(studentId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: cloudRepo?.getStudentById(studentId)?.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))
            val label = "${student.fullName} (${student.admissionNumber})"

            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("STUDENT", studentId, "DELETE") {
                cloudRepo?.deleteBoardResultCloud(currentAcademyId(), student.admissionNumber)
                cloudRepo?.withdrawStudentPermanentlyCloud(studentId)
            }

            attendanceDao.deleteAttendanceByStudentId(studentId)
            quranProgressDao.deleteProgressByStudentId(studentId)
            namazLogDao.deleteNamazLogsByStudentId(studentId)
            madniQaidaLogDao.deleteQaidaLogsByStudentId(studentId)
            leaveRequestDao.deleteLeavesByStudentId(studentId)
            examMarkDao.deleteMarksByStudentId(studentId)
            aiQuizAttemptDao.getAllAttempts().filter { it.studentId == studentId }.forEach {
                aiQuizAttemptDao.deleteAttemptById(it.id)
            }
            feePaymentsAndChallansCleanup(studentId)
            feeSabilillahDao.deleteFsByStudentId(studentId)
            studentPrayerCheckInDao.deleteByStudentId(studentId)
            studentDao.deleteStudentById(studentId)

            // Unlink from any Parent Portal account; delete Parent account if no active children remain
            val parentUsers = userDao.getAllUsers().filter { it.role == UserRole.PARENT }
            for (parent in parentUsers) {
                val linkedList = parent.linkedStudentIds
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                if (studentId in linkedList) {
                    val remaining = linkedList.filter { it != studentId }
                    if (remaining.isEmpty()) {
                        runCloudMutationOrQueue("USER_ACCOUNT", parent.id, "DELETE") {
                            cloudRepo?.deleteVaultAndTicket(parent.id)
                        }
                        userDao.deleteUser(parent)
                    } else {
                        val updatedParent = parent.copy(linkedStudentIds = remaining.joinToString(","))
                        runCloudMutationOrQueue("USER_ACCOUNT", updatedParent.id, "UPSERT") { uid ->
                            cloudRepo?.upsertVaultAndTicket(updatedParent, adminUid ?: uid)
                        }
                        userDao.updateUser(updatedParent)
                    }
                }
            }

            Result.success(label)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun feePaymentsAndChallansCleanup(studentId: String) {
        feePaymentDao.deletePaymentsByStudentId(studentId)
        feeChallanDao.deleteChallansByStudentId(studentId)
    }

    suspend fun purgeAnyWithdrawnStudents() = withContext(Dispatchers.IO) {
        val withdrawnList = studentDao.getWithdrawnStudents()
        for (student in withdrawnList) {
            withdrawAndRemoveStudentPermanently(student.id)
        }
    }

    // --- Teachers (with Admin-issued Teacher Login + Bidirectional Class/Student Sync) ---
    suspend fun addTeacher(
        fullName: String,
        contactNumber: String,
        email: String,
        address: String,
        assignedClasses: String,
        assignedClassIds: String,
        joiningDate: String,
        notes: String,
        teacherUsername: String = "",
        teacherPassword: String = ""
    ): Result<Teacher> = withContext(Dispatchers.IO) {
        try {
            if (fullName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Teacher name is required"))
            if (contactNumber.isBlank()) return@withContext Result.failure(IllegalArgumentException("Contact number is required"))

            val cleanTUser = teacherUsername.trim()
            val cleanTPass = teacherPassword.trim()
            if (cleanTUser.isNotBlank()) {
                val existingUser = userDao.getUserByUsername(cleanTUser)
                if (existingUser != null) {
                    return@withContext Result.failure(IllegalStateException("Username '$cleanTUser' is already in use."))
                }
            }

            val baseTeacher = Teacher(
                id = FirestoreCloudMappers.sanitizeId("tchr_${UUID.randomUUID().toString().take(12)}"),
                fullName = fullName.trim(),
                contactNumber = contactNumber.trim(),
                email = email.trim(),
                address = address.trim(),
                assignedClasses = assignedClasses.trim(),
                assignedClassIds = assignedClassIds.trim(),
                joiningDate = joiningDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                notes = notes.trim()
            )

            val adminUid = resolveAdminUidOrNull()
            val syncedTeacher = syncTeacherClassLinksInternal(
                teacher = baseTeacher,
                requestedClassIdsCsv = assignedClassIds,
                fallbackClassNames = assignedClasses,
                adminUid = adminUid,
                syncAccount = false
            )

            if (cleanTUser.isNotBlank() && cleanTPass.isNotBlank()) {
                val teacherAccount = UserAccount(
                    id = FirestoreCloudMappers.sanitizeId("vault_teacher_${syncedTeacher.id}"),
                    name = syncedTeacher.fullName,
                    username = cleanTUser,
                    password = cleanTPass,
                    email = syncedTeacher.email,
                    role = UserRole.TEACHER,
                    phone = syncedTeacher.contactNumber,
                    teacherId = syncedTeacher.id,
                    assignedClassIds = syncedTeacher.assignedClassIds
                )
                runCloudMutationOrQueue("USER_ACCOUNT", teacherAccount.id, "UPSERT") { uid ->
                    cloudRepo?.upsertVaultAndTicket(teacherAccount, adminUid ?: uid)
                }
                userDao.insertUser(teacherAccount)
            }

            Result.success(syncedTeacher)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTeacher(teacher: Teacher) = withContext(Dispatchers.IO) {
        val adminUid = resolveAdminUidOrNull()
        syncTeacherClassLinksInternal(
            teacher = teacher,
            requestedClassIdsCsv = teacher.assignedClassIds,
            fallbackClassNames = teacher.assignedClasses,
            adminUid = adminUid,
            syncAccount = true
        )
    }

    suspend fun updateTeacherDetails(
        teacher: Teacher,
        assignedClassIdsCsv: String,
        teacherUsername: String = "",
        teacherPassword: String = ""
    ): Result<Teacher> = withContext(Dispatchers.IO) {
        try {
            if (teacher.fullName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Teacher name is required"))
            if (teacher.contactNumber.isBlank()) return@withContext Result.failure(IllegalArgumentException("Contact number is required"))

            val existingAcc = userDao.getUserByTeacherId(teacher.id)
            val cleanUser = teacherUsername.trim()
            val cleanPass = teacherPassword.trim()
            if (cleanUser.isNotBlank()) {
                val conflict = userDao.getUserByUsername(cleanUser)
                if (conflict != null && conflict.id != existingAcc?.id) {
                    return@withContext Result.failure(IllegalStateException("Username '$cleanUser' is already in use."))
                }
            }

            val adminUid = resolveAdminUidOrNull()
            val syncedTeacher = syncTeacherClassLinksInternal(
                teacher = teacher.copy(
                    fullName = teacher.fullName.trim(),
                    contactNumber = teacher.contactNumber.trim(),
                    email = teacher.email.trim(),
                    address = teacher.address.trim(),
                    notes = teacher.notes.trim()
                ),
                requestedClassIdsCsv = assignedClassIdsCsv,
                fallbackClassNames = "",
                adminUid = adminUid,
                syncAccount = false
            )

            if (cleanUser.isNotBlank() && cleanPass.isNotBlank()) {
                val account = UserAccount(
                    id = existingAcc?.id ?: FirestoreCloudMappers.sanitizeId("vault_teacher_${syncedTeacher.id}"),
                    name = syncedTeacher.fullName,
                    username = cleanUser,
                    password = cleanPass,
                    email = syncedTeacher.email,
                    role = UserRole.TEACHER,
                    phone = syncedTeacher.contactNumber,
                    teacherId = syncedTeacher.id,
                    assignedClassIds = syncedTeacher.assignedClassIds,
                    isActive = syncedTeacher.isActive,
                    createdAt = existingAcc?.createdAt ?: System.currentTimeMillis()
                )
                runCloudMutationOrQueue("USER_ACCOUNT", account.id, "UPSERT") { uid ->
                    cloudRepo?.upsertVaultAndTicket(account, adminUid ?: uid)
                }
                userDao.insertUser(account)
            } else if (existingAcc != null) {
                val updatedAcc = existingAcc.copy(
                    name = syncedTeacher.fullName,
                    phone = syncedTeacher.contactNumber,
                    email = syncedTeacher.email,
                    assignedClassIds = syncedTeacher.assignedClassIds,
                    isActive = syncedTeacher.isActive
                )
                runCloudMutationOrQueue("USER_ACCOUNT", updatedAcc.id, "UPSERT") { uid ->
                    cloudRepo?.upsertVaultAndTicket(updatedAcc, adminUid ?: uid)
                }
                userDao.updateUser(updatedAcc)
            }

            Result.success(syncedTeacher)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacherId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val teacher = teacherDao.getTeacherById(teacherId)
                ?: return@withContext Result.failure(IllegalArgumentException("Teacher not found"))
            val adminUid = resolveAdminUidOrNull()

            val allStudents = studentDao.getAllStudents()
            classDao.getAllClasses().filter { it.assignedTeacherId == teacher.id }.forEach { cls ->
                val clearedCls = cls.copy(assignedTeacherId = "", assignedTeacherName = "")
                val classStudentIds = allStudents
                    .filter { it.classId == cls.id && it.status != StudentStatus.WITHDRAWN }
                    .map { it.id }
                runCloudMutationOrQueue("CLASS", clearedCls.id, "UPSERT") { uid ->
                    cloudRepo?.createOrUpdateClassCloud(clearedCls, adminUid ?: uid, classStudentIds)
                }
                classDao.updateClass(clearedCls)
            }

            allStudents.filter { it.teacherId == teacher.id }.forEach { stud ->
                val clearedStud = stud.copy(teacherId = "", teacherName = "", updatedAt = System.currentTimeMillis())
                runCloudMutationOrQueue("STUDENT", clearedStud.id, "UPSERT") { uid ->
                    cloudRepo?.createOrUpdateStudentCloud(clearedStud, adminUid ?: uid)
                }
                studentDao.updateStudent(clearedStud)
            }

            val acc = userDao.getUserByTeacherId(teacher.id)
            if (acc != null) {
                runCloudMutationOrQueue("USER_ACCOUNT", acc.id, "DELETE") {
                    cloudRepo?.deleteVaultAndTicket(acc.id)
                }
                userDao.deleteUser(acc)
            }

            runCloudMutationOrQueue("TEACHER", teacher.id, "DELETE") {
                cloudRepo?.deleteTeacherCloud(teacher.id)
            }
            teacherDao.deleteTeacherById(teacher.id)

            Result.success(teacher.fullName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Classes (with Bidirectional Teacher, Student & AuthTicket Sync) ---
    suspend fun addClass(
        name: String,
        section: String,
        roomNumber: String,
        capacity: Int,
        teacherId: String,
        teacherName: String,
        scheduleInfo: String
    ): Result<AcademyClass> = withContext(Dispatchers.IO) {
        try {
            if (name.isBlank()) return@withContext Result.failure(IllegalArgumentException("Class name is required"))
            val assignedTeacher = if (teacherId.isNotBlank()) teacherDao.getTeacherById(teacherId) else null
            val resolvedTeacherId = assignedTeacher?.id ?: ""
            val resolvedTeacherName = assignedTeacher?.fullName ?: ""

            val academyClass = AcademyClass(
                id = FirestoreCloudMappers.sanitizeId("class_${UUID.randomUUID().toString().take(12)}"),
                name = name.trim(),
                section = section.trim().ifBlank { "Morning" },
                roomNumber = roomNumber.trim().ifBlank { "Room A" },
                capacity = capacity.coerceIn(1, 200),
                assignedTeacherId = resolvedTeacherId,
                assignedTeacherName = resolvedTeacherName,
                scheduleInfo = scheduleInfo.trim()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("CLASS", academyClass.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateClassCloud(academyClass, adminUid ?: uid, emptyList())
            }
            classDao.insertClass(academyClass)

            if (resolvedTeacherId.isNotBlank()) {
                addClassToTeacherInternal(resolvedTeacherId, academyClass, adminUid)
            }

            Result.success(academyClass)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateClassDetails(academyClass: AcademyClass): Result<AcademyClass> = withContext(Dispatchers.IO) {
        try {
            if (academyClass.name.isBlank()) return@withContext Result.failure(IllegalArgumentException("Class name is required"))
            val existing = classDao.getClassById(academyClass.id)
                ?: return@withContext Result.failure(IllegalArgumentException("Class not found"))

            val assignedTeacher = if (academyClass.assignedTeacherId.isNotBlank()) {
                teacherDao.getTeacherById(academyClass.assignedTeacherId)
            } else null
            val resolvedTeacherId = assignedTeacher?.id ?: ""
            val resolvedTeacherName = assignedTeacher?.fullName ?: ""

            val updatedClass = academyClass.copy(
                name = academyClass.name.trim(),
                section = academyClass.section.trim().ifBlank { "Morning" },
                roomNumber = academyClass.roomNumber.trim().ifBlank { "Room A" },
                capacity = academyClass.capacity.coerceIn(1, 200),
                assignedTeacherId = resolvedTeacherId,
                assignedTeacherName = resolvedTeacherName,
                scheduleInfo = academyClass.scheduleInfo.trim()
            )

            val allStudents = studentDao.getAllStudents()
            val classStudents = allStudents.filter { it.classId == updatedClass.id && it.status != StudentStatus.WITHDRAWN }
            val adminUid = resolveAdminUidOrNull()

            runCloudMutationOrQueue("CLASS", updatedClass.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateClassCloud(updatedClass, adminUid ?: uid, classStudents.map { it.id })
            }
            classDao.updateClass(updatedClass)

            if (existing.assignedTeacherId.isNotBlank() && existing.assignedTeacherId != resolvedTeacherId) {
                removeClassFromTeacherInternal(existing.assignedTeacherId, updatedClass.id, adminUid)
            }
            if (resolvedTeacherId.isNotBlank()) {
                addClassToTeacherInternal(resolvedTeacherId, updatedClass, adminUid)
            }

            classStudents.forEach { stud ->
                if (stud.className != updatedClass.name ||
                    stud.teacherId != resolvedTeacherId ||
                    stud.teacherName != resolvedTeacherName
                ) {
                    val updatedStud = stud.copy(
                        className = updatedClass.name,
                        teacherId = resolvedTeacherId,
                        teacherName = resolvedTeacherName,
                        updatedAt = System.currentTimeMillis()
                    )
                    runCloudMutationOrQueue("STUDENT", updatedStud.id, "UPSERT") { uid ->
                        cloudRepo?.createOrUpdateStudentCloud(updatedStud, adminUid ?: uid)
                    }
                    studentDao.updateStudent(updatedStud)
                }
            }

            Result.success(updatedClass)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteClass(classId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = classDao.getClassById(classId)
                ?: return@withContext Result.failure(IllegalArgumentException("Class not found"))
            val adminUid = resolveAdminUidOrNull()

            studentDao.getAllStudents().filter { it.classId == existing.id }.forEach { stud ->
                val reassigned = stud.copy(
                    classId = "unassigned_class",
                    className = "Unassigned",
                    teacherId = "",
                    teacherName = "",
                    updatedAt = System.currentTimeMillis()
                )
                runCloudMutationOrQueue("STUDENT", reassigned.id, "UPSERT") { uid ->
                    cloudRepo?.createOrUpdateStudentCloud(reassigned, adminUid ?: uid)
                }
                studentDao.updateStudent(reassigned)
            }

            teacherDao.getAllTeachers().forEach { t ->
                val ids = FirestoreCloudMappers.parseIdList(t.assignedClassIds)
                if (existing.id in ids || t.id == existing.assignedTeacherId) {
                    removeClassFromTeacherInternal(t.id, existing.id, adminUid)
                }
            }

            runCloudMutationOrQueue("CLASS", existing.id, "DELETE") {
                cloudRepo?.deleteClassCloud(existing.id)
            }
            classDao.deleteClassById(existing.id)

            Result.success(existing.name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Attendance System ---
    suspend fun saveClassAttendance(
        classId: String,
        className: String,
        date: String,
        records: Map<String, AttendanceStatus>,
        remarksMap: Map<String, String>,
        markedByTeacherId: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val list = mutableListOf<AttendanceRecord>()
            for ((studentId, status) in records) {
                val student = studentDao.getStudentById(studentId)
                val existing = attendanceDao.getStudentAttendanceForDate(studentId, date)
                val attId = existing?.id ?: FirestoreCloudMappers.sanitizeId("att_${studentId}_${date}")
                val record = AttendanceRecord(
                    id = attId,
                    date = date,
                    classId = classId,
                    className = className,
                    studentId = studentId,
                    studentName = student?.fullName ?: "Student",
                    admissionNumber = student?.admissionNumber ?: "",
                    status = status,
                    remarks = remarksMap[studentId] ?: "",
                    markedByTeacherId = markedByTeacherId,
                    timestamp = System.currentTimeMillis()
                )
                list.add(record)
            }

            val uid = currentCloudUid()
            if (cloudRepo != null && uid != null && isCloudNetworkAvailable()) {
                try {
                    cloudRepo.saveAttendanceCloud(list, uid)
                    list.forEach { clearPendingOpIfAny("ATTENDANCE", it.id) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isTransientCloudException(e)) {
                        list.forEach {
                            enqueuePendingOp("ATTENDANCE", it.id, "UPSERT", "", e.localizedMessage ?: "Network error")
                        }
                    } else {
                        throw e
                    }
                }
            } else if (cloudRepo != null) {
                list.forEach {
                    enqueuePendingOp("ATTENDANCE", it.id, "UPSERT", "", "Offline")
                }
            }
            attendanceDao.insertAttendanceRecords(list)
            if (list.isNotEmpty()) {
                val cls = classDao.getClassById(classId)
                val classTeacherId = cls?.assignedTeacherId?.ifBlank { markedByTeacherId } ?: markedByTeacherId
                val presentCount = list.count { it.status == AttendanceStatus.PRESENT }
                val absentCount = list.count { it.status == AttendanceStatus.ABSENT }
                val lateCount = list.count { it.status == AttendanceStatus.LATE }
                val leaveCount = list.count { it.status == AttendanceStatus.LEAVE }
                emitNotification(
                    title = "Attendance Marked • $className",
                    message = "$date: $presentCount Present, $absentCount Absent, $lateCount Late, $leaveCount Leave (${list.size} students).",
                    category = NotificationCategory.ATTENDANCE,
                    targetRoles = "ADMIN,TEACHER",
                    targetStudentId = "",
                    targetClassId = classId,
                    targetTeacherId = classTeacherId
                )
                for (rec in list) {
                    emitNotification(
                        title = "Attendance: ${rec.status.name} • ${rec.studentName}",
                        message = "${rec.studentName} was marked ${rec.status.name} on ${rec.date} in ${rec.className}${if (rec.remarks.isNotBlank()) " (${rec.remarks})" else ""}.",
                        category = NotificationCategory.ATTENDANCE,
                        targetRoles = "PARENT",
                        targetStudentId = rec.studentId,
                        targetClassId = rec.classId,
                        targetTeacherId = classTeacherId
                    )
                }
            }
            Result.success(list.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAttendanceRecord(attendanceId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rec = attendanceDao.getAttendanceById(attendanceId)
                ?: return@withContext Result.failure(IllegalArgumentException("Attendance record not found"))
            val payload = JSONObject().put("studentId", rec.studentId).toString()
            runCloudMutationOrQueue("ATTENDANCE", rec.id, "DELETE", payload) {
                cloudRepo?.deleteAttendanceRecordCloud(rec.id, rec.studentId)
            }
            attendanceDao.deleteAttendanceById(rec.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteClassAttendanceForDate(classId: String, date: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val existing = attendanceDao.getAttendanceByClassAndDate(classId, date)
            for (rec in existing) {
                val payload = JSONObject().put("studentId", rec.studentId).toString()
                runCloudMutationOrQueue("ATTENDANCE", rec.id, "DELETE", payload) {
                    cloudRepo?.deleteAttendanceRecordCloud(rec.id, rec.studentId)
                }
            }
            attendanceDao.deleteAttendanceByClassAndDate(classId, date)
            Result.success(existing.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Quran Progress Tracking ---
    suspend fun recordQuranProgress(
        studentId: String,
        teacherId: String,
        teacherName: String,
        date: String,
        surahName: String,
        surahNumber: Int,
        juzNumber: Int,
        sabaqStart: Int,
        sabaqEnd: Int,
        rating: QuranProgressRating,
        sabqiSummary: String,
        manzilSummary: String,
        mistakesCount: Int,
        teacherRemarks: String,
        nextTarget: String,
        isLessonCompleted: Boolean = true
    ): Result<QuranProgressRecord> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))

            val record = QuranProgressRecord(
                id = FirestoreCloudMappers.sanitizeId("prog_${UUID.randomUUID().toString().take(12)}"),
                date = date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                studentId = studentId,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                teacherId = teacherId,
                teacherName = teacherName,
                surahName = surahName.trim(),
                surahNumber = surahNumber,
                juzNumber = juzNumber,
                sabaqAyatStart = sabaqStart,
                sabaqAyatEnd = sabaqEnd,
                sabaqRating = rating,
                sabqiSummary = sabqiSummary.trim(),
                manzilSummary = manzilSummary.trim(),
                mistakesCount = mistakesCount,
                teacherRemarks = teacherRemarks.trim(),
                nextTarget = nextTarget.trim(),
                isLessonCompleted = isLessonCompleted
            )

            runCloudMutationOrQueue("QURAN", record.id, "UPSERT") { uid ->
                cloudRepo?.recordQuranProgressCloud(record, student.classId, uid)
            }
            quranProgressDao.insertProgress(record)
            emitNotification(
                title = "Quran Sabaq Logged • ${record.studentName}",
                message = "${record.date}: ${record.surahName} (Juz ${record.juzNumber}, Ayat ${record.sabaqAyatStart}-${record.sabaqAyatEnd}) • ${record.sabaqRating.name}.",
                category = NotificationCategory.QURAN_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = record.studentId,
                targetClassId = student.classId,
                targetTeacherId = record.teacherId
            )
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateQuranProgress(record: QuranProgressRecord): Result<QuranProgressRecord> = withContext(Dispatchers.IO) {
        try {
            if (record.surahName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Surah name is required"))
            }
            val student = studentDao.getStudentById(record.studentId)
            val classId = student?.classId?.ifBlank { "unassigned_class" } ?: "unassigned_class"
            val updated = record.copy(
                surahName = record.surahName.trim(),
                sabqiSummary = record.sabqiSummary.trim(),
                manzilSummary = record.manzilSummary.trim(),
                teacherRemarks = record.teacherRemarks.trim(),
                nextTarget = record.nextTarget.trim(),
                timestamp = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("QURAN", updated.id, "UPSERT") { uid ->
                cloudRepo?.upsertQuranProgressCloud(updated, classId, uid)
            }
            quranProgressDao.updateProgress(updated)
            emitNotification(
                title = "Quran Sabaq Updated • ${updated.studentName}",
                message = "${updated.date}: ${updated.surahName} (Ayat ${updated.sabaqAyatStart}-${updated.sabaqAyatEnd}) • ${updated.sabaqRating.name}.",
                category = NotificationCategory.QURAN_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.studentId,
                targetClassId = classId,
                targetTeacherId = updated.teacherId
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteQuranProgress(progressId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rec = quranProgressDao.getProgressById(progressId)
                ?: return@withContext Result.failure(IllegalArgumentException("Progress record not found"))
            val payload = JSONObject().put("studentId", rec.studentId).toString()
            runCloudMutationOrQueue("QURAN", rec.id, "DELETE", payload) {
                cloudRepo?.deleteQuranProgressCloud(rec.id, rec.studentId)
            }
            quranProgressDao.deleteProgressById(rec.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Daily Namaz & Masnoon Dua Logs ---
    suspend fun recordNamazLog(
        studentId: String,
        teacherId: String,
        teacherName: String,
        date: String,
        prayerName: String,
        duaOrSurahTopic: String,
        rating: NamazProgressRating,
        wuduAndPostureNotes: String,
        teacherRemarks: String,
        nextTarget: String
    ): Result<NamazLogRecord> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))
            val record = NamazLogRecord(
                id = FirestoreCloudMappers.sanitizeId("namaz_${UUID.randomUUID().toString().take(12)}"),
                date = date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                studentId = studentId,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                teacherId = teacherId.ifBlank { student.teacherId.ifBlank { "Teacher" } },
                teacherName = teacherName.ifBlank { student.teacherName.ifBlank { "Academy Ustad" } },
                prayerName = prayerName.trim().ifBlank { "5 Prayers Check" },
                duaOrSurahTopic = duaOrSurahTopic.trim(),
                rating = rating,
                wuduAndPostureNotes = wuduAndPostureNotes.trim(),
                teacherRemarks = teacherRemarks.trim(),
                nextTarget = nextTarget.trim()
            )
            runCloudMutationOrQueue("NAMAZ", record.id, "UPSERT") { uid ->
                cloudRepo?.upsertNamazLogCloud(record, student.classId, uid)
            }
            namazLogDao.insertNamazLog(record)
            emitNotification(
                title = "Namaz & Dua Logged • ${record.studentName}",
                message = "${record.date}: ${record.prayerName} (${record.rating.name.replace('_', ' ')})${if (record.duaOrSurahTopic.isNotBlank()) " • ${record.duaOrSurahTopic}" else ""}.",
                category = NotificationCategory.NAMAZ_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = record.studentId,
                targetClassId = student.classId,
                targetTeacherId = record.teacherId
            )
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateNamazLog(record: NamazLogRecord): Result<NamazLogRecord> = withContext(Dispatchers.IO) {
        try {
            if (record.prayerName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Prayer / Namaz category is required"))
            }
            val student = studentDao.getStudentById(record.studentId)
            val classId = student?.classId?.ifBlank { "unassigned_class" } ?: "unassigned_class"
            val updated = record.copy(
                prayerName = record.prayerName.trim(),
                duaOrSurahTopic = record.duaOrSurahTopic.trim(),
                wuduAndPostureNotes = record.wuduAndPostureNotes.trim(),
                teacherRemarks = record.teacherRemarks.trim(),
                nextTarget = record.nextTarget.trim(),
                timestamp = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("NAMAZ", updated.id, "UPSERT") { uid ->
                cloudRepo?.upsertNamazLogCloud(updated, classId, uid)
            }
            namazLogDao.updateNamazLog(updated)
            emitNotification(
                title = "Namaz & Dua Updated • ${updated.studentName}",
                message = "${updated.date}: ${updated.prayerName} (${updated.rating.name.replace('_', ' ')}).",
                category = NotificationCategory.NAMAZ_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.studentId,
                targetClassId = classId,
                targetTeacherId = updated.teacherId
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteNamazLog(logId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rec = namazLogDao.getNamazLogById(logId)
                ?: return@withContext Result.failure(IllegalArgumentException("Namaz log not found"))
            val payload = JSONObject().put("studentId", rec.studentId).toString()
            runCloudMutationOrQueue("NAMAZ", rec.id, "DELETE", payload) {
                cloudRepo?.deleteNamazLogCloud(rec.id, rec.studentId)
            }
            namazLogDao.deleteNamazLogById(rec.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Daily Madni Qaida Logs ---
    suspend fun recordMadniQaidaLog(
        studentId: String,
        teacherId: String,
        teacherName: String,
        date: String,
        lessonNumber: Int,
        lessonTitle: String,
        pageNumber: Int,
        linesCovered: String,
        rating: QuranProgressRating,
        revisionSummary: String,
        mistakesCount: Int,
        teacherRemarks: String,
        nextTarget: String
    ): Result<MadniQaidaLogRecord> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))
            val record = MadniQaidaLogRecord(
                id = FirestoreCloudMappers.sanitizeId("qaida_${UUID.randomUUID().toString().take(12)}"),
                date = date.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
                studentId = studentId,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                teacherId = teacherId.ifBlank { student.teacherId.ifBlank { "Teacher" } },
                teacherName = teacherName.ifBlank { student.teacherName.ifBlank { "Academy Ustad" } },
                lessonNumber = lessonNumber.coerceIn(1, 30),
                lessonTitle = lessonTitle.trim().ifBlank { "Lesson $lessonNumber" },
                pageNumber = pageNumber.coerceIn(1, 150),
                linesCovered = linesCovered.trim(),
                rating = rating,
                revisionSummary = revisionSummary.trim(),
                mistakesCount = mistakesCount.coerceIn(0, 200),
                teacherRemarks = teacherRemarks.trim(),
                nextTarget = nextTarget.trim()
            )
            runCloudMutationOrQueue("QAIDA", record.id, "UPSERT") { uid ->
                cloudRepo?.upsertMadniQaidaLogCloud(record, student.classId, uid)
            }
            madniQaidaLogDao.insertQaidaLog(record)
            emitNotification(
                title = "Madni Qaida Logged • ${record.studentName}",
                message = "${record.date}: Lesson ${record.lessonNumber} (${record.lessonTitle}), Page ${record.pageNumber} • ${record.rating.name}.",
                category = NotificationCategory.QAIDA_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = record.studentId,
                targetClassId = student.classId,
                targetTeacherId = record.teacherId
            )
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMadniQaidaLog(record: MadniQaidaLogRecord): Result<MadniQaidaLogRecord> = withContext(Dispatchers.IO) {
        try {
            if (record.lessonTitle.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Lesson title is required"))
            }
            val student = studentDao.getStudentById(record.studentId)
            val classId = student?.classId?.ifBlank { "unassigned_class" } ?: "unassigned_class"
            val updated = record.copy(
                lessonNumber = record.lessonNumber.coerceIn(1, 30),
                lessonTitle = record.lessonTitle.trim(),
                pageNumber = record.pageNumber.coerceIn(1, 150),
                linesCovered = record.linesCovered.trim(),
                revisionSummary = record.revisionSummary.trim(),
                mistakesCount = record.mistakesCount.coerceIn(0, 200),
                teacherRemarks = record.teacherRemarks.trim(),
                nextTarget = record.nextTarget.trim(),
                timestamp = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("QAIDA", updated.id, "UPSERT") { uid ->
                cloudRepo?.upsertMadniQaidaLogCloud(updated, classId, uid)
            }
            madniQaidaLogDao.updateQaidaLog(updated)
            emitNotification(
                title = "Madni Qaida Updated • ${updated.studentName}",
                message = "${updated.date}: Lesson ${updated.lessonNumber} (${updated.lessonTitle}) • ${updated.rating.name}.",
                category = NotificationCategory.QAIDA_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.studentId,
                targetClassId = classId,
                targetTeacherId = updated.teacherId
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMadniQaidaLog(logId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rec = madniQaidaLogDao.getQaidaLogById(logId)
                ?: return@withContext Result.failure(IllegalArgumentException("Madni Qaida log not found"))
            val payload = JSONObject().put("studentId", rec.studentId).toString()
            runCloudMutationOrQueue("QAIDA", rec.id, "DELETE", payload) {
                cloudRepo?.deleteMadniQaidaLogCloud(rec.id, rec.studentId)
            }
            madniQaidaLogDao.deleteQaidaLogById(rec.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Student Leave Requests (Parent Submit -> Admin/Teacher Review -> Automatic Attendance LEAVE) ---
    suspend fun submitLeaveRequest(
        studentId: String,
        parentUid: String,
        parentName: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        reason: String
    ): Result<LeaveRequest> = withContext(Dispatchers.IO) {
        try {
            val cleanReason = reason.trim()
            if (cleanReason.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Please enter a brief reason for leave."))
            }
            val student = studentDao.getStudentById(studentId)
                ?: cloudRepo?.getStudentById(studentId)?.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val cleanFrom = fromDate.trim().ifBlank { today }
            val cleanTo = toDate.trim().ifBlank { cleanFrom }
            val matchedClass = if (student.classId.isNotBlank() && student.classId != "unassigned_class") {
                classDao.getClassById(student.classId)
            } else null

            val leaveRequest = LeaveRequest(
                id = FirestoreCloudMappers.sanitizeId("leave_${UUID.randomUUID().toString().take(12)}"),
                studentId = student.id,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                classId = student.classId.ifBlank { "unassigned_class" },
                className = matchedClass?.name ?: student.className.ifBlank { "Unassigned" },
                teacherId = student.teacherId.ifBlank { matchedClass?.assignedTeacherId ?: "" },
                parentUid = parentUid,
                parentName = parentName.ifBlank { student.guardianName },
                leaveType = leaveType.trim().ifBlank { "Sick / Medical" },
                fromDate = cleanFrom,
                toDate = if (cleanTo < cleanFrom) cleanFrom else cleanTo,
                reason = cleanReason,
                status = ApprovalStatus.PENDING
            )

            var saved = leaveRequest
            runCloudMutationOrQueue("LEAVE", leaveRequest.id, "UPSERT") { uid ->
                saved = cloudRepo?.submitLeaveRequestCloud(leaveRequest, uid) ?: leaveRequest
            }
            leaveRequestDao.insertLeaveRequest(saved)
            emitNotification(
                title = "Leave Request • ${saved.studentName}",
                message = "${saved.parentName} requested ${saved.leaveType} leave for ${saved.studentName} (${saved.className}) from ${saved.fromDate} to ${saved.toDate}: ${saved.reason}",
                category = NotificationCategory.LEAVE_REQUEST,
                targetRoles = "ADMIN,TEACHER",
                targetStudentId = saved.studentId,
                targetClassId = saved.classId,
                targetTeacherId = saved.teacherId,
                actorRoleOverride = UserRole.PARENT,
                actorNameOverride = saved.parentName
            )
            Result.success(saved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reviewLeaveRequest(
        leaveId: String,
        approved: Boolean,
        reviewerName: String,
        reviewerRole: String,
        reviewerRemarks: String
    ): Result<LeaveRequest> = withContext(Dispatchers.IO) {
        try {
            val existing = leaveRequestDao.getLeaveById(leaveId)
                ?: return@withContext Result.failure(IllegalArgumentException("Leave request not found"))
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val newStatus = if (approved) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED

            val reviewPayload = JSONObject()
                .put("approved", approved)
                .put("reviewerName", reviewerName)
                .put("reviewerRole", reviewerRole)
                .put("reviewedDate", today)
                .put("reviewerRemarks", reviewerRemarks)
                .toString()
            runCloudMutationOrQueue("LEAVE", existing.id, "REVIEW", reviewPayload) {
                cloudRepo?.reviewLeaveRequestCloud(
                    leaveId = existing.id,
                    approved = approved,
                    reviewerName = reviewerName,
                    reviewerRole = reviewerRole,
                    reviewedDate = today,
                    reviewerRemarks = reviewerRemarks
                )
            }

            val updated = existing.copy(
                status = newStatus,
                reviewerName = reviewerName,
                reviewerRole = reviewerRole,
                reviewedDate = today,
                reviewerRemarks = reviewerRemarks.trim(),
                updatedAt = System.currentTimeMillis()
            )
            leaveRequestDao.insertLeaveRequest(updated)

            // When Approved, automatically mark AttendanceStatus.LEAVE across requested dates
            if (approved) {
                val leaveDates = enumerateDatesInclusive(updated.fromDate, updated.toDate, maxDays = 31)
                val student = studentDao.getStudentById(updated.studentId)
                val effectiveClassId = updated.classId.ifBlank { student?.classId ?: "unassigned_class" }
                val effectiveClassName = updated.className.ifBlank { student?.className ?: "Halaqah" }
                val attendanceRecords = leaveDates.map { dateStr ->
                    val attId = FirestoreCloudMappers.sanitizeId("att_${FirestoreCloudMappers.sanitizeId(updated.studentId)}_${dateStr}")
                    AttendanceRecord(
                        id = attId,
                        date = dateStr,
                        classId = effectiveClassId,
                        className = effectiveClassName,
                        studentId = updated.studentId,
                        studentName = updated.studentName,
                        admissionNumber = updated.admissionNumber,
                        status = AttendanceStatus.LEAVE,
                        remarks = "Approved Leave (${updated.leaveType}): ${updated.reason}".take(250),
                        markedByTeacherId = reviewerName.ifBlank { reviewerRole },
                        timestamp = System.currentTimeMillis()
                    )
                }
                val uid = currentCloudUid()
                if (cloudRepo != null && uid != null && attendanceRecords.isNotEmpty() && isCloudNetworkAvailable()) {
                    try {
                        cloudRepo.saveAttendanceCloud(attendanceRecords, uid)
                        attendanceRecords.forEach { clearPendingOpIfAny("ATTENDANCE", it.id) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (isTransientCloudException(e)) {
                            attendanceRecords.forEach {
                                enqueuePendingOp("ATTENDANCE", it.id, "UPSERT", "", e.localizedMessage ?: "Network error")
                            }
                        }
                    }
                } else if (cloudRepo != null) {
                    attendanceRecords.forEach {
                        enqueuePendingOp("ATTENDANCE", it.id, "UPSERT", "", "Offline")
                    }
                }
                attendanceDao.insertAttendanceRecords(attendanceRecords)
            }

            val resolvedReviewClassId = updated.classId.ifBlank {
                studentDao.getStudentById(updated.studentId)?.classId ?: "unassigned_class"
            }
            val resolvedReviewTeacherId = updated.teacherId.ifBlank {
                classDao.getClassById(resolvedReviewClassId)?.assignedTeacherId ?: ""
            }
            emitNotification(
                title = "Leave ${if (approved) "Approved" else "Rejected"} • ${updated.studentName}",
                message = "${updated.studentName}'s ${updated.leaveType} leave (${updated.fromDate} to ${updated.toDate}) was ${if (approved) "APPROVED" else "REJECTED"} by $reviewerName.${if (updated.reviewerRemarks.isNotBlank()) " Remarks: ${updated.reviewerRemarks}" else ""}",
                category = NotificationCategory.LEAVE_REQUEST,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.studentId,
                targetClassId = resolvedReviewClassId,
                targetTeacherId = resolvedReviewTeacherId,
                actorNameOverride = reviewerName.ifBlank { activeActorName }
            )

            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLeaveRequest(leaveId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rec = leaveRequestDao.getLeaveById(leaveId)
                ?: return@withContext Result.failure(IllegalArgumentException("Leave request not found"))
            val payload = JSONObject().put("studentId", rec.studentId).toString()
            runCloudMutationOrQueue("LEAVE", rec.id, "DELETE", payload) {
                cloudRepo?.deleteLeaveRequestCloud(rec.id, rec.studentId)
            }
            leaveRequestDao.deleteLeaveById(rec.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun enumerateDatesInclusive(fromDate: String, toDate: String, maxDays: Int = 31): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val start = runCatching { sdf.parse(fromDate.trim()) }.getOrNull() ?: return listOf(fromDate.trim())
        val end = runCatching { sdf.parse(toDate.trim()) }.getOrNull() ?: start
        if (end.before(start)) return listOf(sdf.format(start))

        val cal = Calendar.getInstance(Locale.US).apply { time = start }
        val endCal = Calendar.getInstance(Locale.US).apply { time = end }
        val result = mutableListOf<String>()
        while (!cal.after(endCal) && result.size < maxDays) {
            result.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return result.ifEmpty { listOf(fromDate.trim()) }
    }

    // --- Exams Management & Role-Restricted Marks Upload ---
    suspend fun createOrUpdateExam(
        existingId: String? = null,
        title: String,
        examType: ExamType,
        subjectName: String,
        classId: String,
        academicTerm: String,
        examDate: String,
        totalMarks: Double,
        passingMarks: Double,
        instructions: String,
        createdByAdminName: String,
        allowedClassIds: Set<String>? = null
    ): Result<AcademyExam> = withContext(Dispatchers.IO) {
        try {
            val cleanTitle = title.trim()
            if (cleanTitle.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Please enter a valid exam title."))
            }
            val cleanClassId = FirestoreCloudMappers.sanitizeId(classId)
            val matchedClass = classDao.getClassById(cleanClassId)
                ?: return@withContext Result.failure(IllegalArgumentException("Please select a valid class / Halaqah."))
            if (allowedClassIds != null && matchedClass.id !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You can only schedule exams for your assigned classes.")
                )
            }
            val safeTotal = totalMarks.coerceIn(1.0, 1000.0)
            val safePassing = passingMarks.coerceIn(0.0, safeTotal)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val existing = existingId?.takeIf { it.isNotBlank() }?.let { examDao.getExamById(it) }
            if (existing != null && allowedClassIds != null && existing.classId !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You cannot modify exams from another teacher's class.")
                )
            }
            val finalClassId = if (allowedClassIds != null && existing != null) existing.classId else matchedClass.id
            val finalClass = classDao.getClassById(finalClassId) ?: matchedClass
            val examId = existing?.id ?: FirestoreCloudMappers.sanitizeId("exm_${UUID.randomUUID().toString().take(12)}")
            val now = System.currentTimeMillis()
            val exam = AcademyExam(
                id = examId,
                title = cleanTitle,
                examType = examType,
                subjectName = subjectName.trim().ifBlank { "Hifz / Nazra & Tajweed" },
                classId = finalClass.id,
                className = finalClass.name,
                academicTerm = academicTerm.trim().ifBlank { "2026-2027" },
                examDate = examDate.trim().ifBlank { today },
                totalMarks = safeTotal,
                passingMarks = safePassing,
                instructions = instructions.trim(),
                createdByAdminName = createdByAdminName.ifBlank { "Administration" },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("EXAM", exam.id, "UPSERT") { uid ->
                cloudRepo?.upsertExamCloud(exam, adminUid ?: uid)
            }
            examDao.insertExam(exam)
            val actionWord = if (existing == null) "Scheduled" else "Updated"
            emitNotification(
                title = "${exam.examType.displayLabel} $actionWord • ${exam.className}",
                message = "${exam.title} (${exam.subjectName}) on ${exam.examDate} • Total Marks: ${exam.totalMarks.toInt()}.",
                category = NotificationCategory.EXAM,
                targetRoles = "ADMIN,TEACHER",
                targetStudentId = "",
                targetClassId = exam.classId,
                targetTeacherId = finalClass.assignedTeacherId
            )
            val classActiveStudents = studentDao.getStudentsByClass(exam.classId)
            for (stud in classActiveStudents) {
                emitNotification(
                    title = "${exam.examType.displayLabel} $actionWord • ${stud.fullName}",
                    message = "${exam.title} (${exam.subjectName}) for ${exam.className} on ${exam.examDate} (Max Marks: ${exam.totalMarks.toInt()}).",
                    category = NotificationCategory.EXAM,
                    targetRoles = "PARENT",
                    targetStudentId = stud.id,
                    targetClassId = exam.classId,
                    targetTeacherId = finalClass.assignedTeacherId
                )
            }
            Result.success(exam)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteExam(examId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = examDao.getExamById(examId)
                ?: return@withContext Result.failure(IllegalArgumentException("Exam not found"))
            val linkedMarks = examMarkDao.getMarksByExam(existing.id)
            val marksArr = JSONArray().apply {
                linkedMarks.forEach { mk ->
                    put(JSONObject().put("id", mk.id).put("studentId", mk.studentId))
                }
            }
            val payload = JSONObject().put("marks", marksArr).toString()
            runCloudMutationOrQueue("EXAM", existing.id, "DELETE", payload) {
                cloudRepo?.deleteExamCloud(existing.id, linkedMarks)
            }
            examMarkDao.deleteMarksByExamId(existing.id)
            examDao.deleteExamById(existing.id)
            linkedMarks.map { it.studentId }.distinct().forEach { sid ->
                runCatching { syncStudentBoardResult(sid) }
            }
            Result.success(existing.title)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveExamMark(
        examId: String,
        studentId: String,
        obtainedMarks: Double,
        isAbsent: Boolean,
        remarks: String,
        gradedByTeacherId: String,
        gradedByTeacherName: String
    ): Result<ExamMarkRecord> = saveExamMarkInternal(
        examId = examId,
        studentId = studentId,
        obtainedMarks = obtainedMarks,
        isAbsent = isAbsent,
        remarks = remarks,
        gradedByTeacherId = gradedByTeacherId,
        gradedByTeacherName = gradedByTeacherName,
        emitAdminTeacherNotice = true
    )

    private suspend fun saveExamMarkInternal(
        examId: String,
        studentId: String,
        obtainedMarks: Double,
        isAbsent: Boolean,
        remarks: String,
        gradedByTeacherId: String,
        gradedByTeacherName: String,
        emitAdminTeacherNotice: Boolean
    ): Result<ExamMarkRecord> = withContext(Dispatchers.IO) {
        try {
            val exam = examDao.getExamById(examId)
                ?: return@withContext Result.failure(IllegalArgumentException("Exam not found."))
            val student = studentDao.getStudentById(studentId)
                ?: cloudRepo?.getStudentById(studentId)?.getOrNull()
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))

            val safeObtained = if (isAbsent) 0.0 else obtainedMarks.coerceIn(0.0, exam.totalMarks)
            val grade = ExamGradeHelper.computeGrade(safeObtained, exam.totalMarks, exam.passingMarks, isAbsent)
            val deterministicId = FirestoreCloudMappers.sanitizeId("mark_${exam.id}_${student.id}")
            val record = ExamMarkRecord(
                id = deterministicId,
                examId = exam.id,
                examTitle = exam.title,
                examType = exam.examType,
                subjectName = exam.subjectName,
                examDate = exam.examDate,
                academicTerm = exam.academicTerm,
                classId = exam.classId,
                className = exam.className,
                studentId = student.id,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                obtainedMarks = safeObtained,
                totalMarks = exam.totalMarks,
                passingMarks = exam.passingMarks,
                grade = grade,
                isAbsent = isAbsent,
                remarks = remarks.trim(),
                gradedByTeacherId = gradedByTeacherId.ifBlank { student.teacherId.ifBlank { "Teacher" } },
                gradedByTeacherName = gradedByTeacherName.ifBlank { student.teacherName.ifBlank { "Academy Ustad" } },
                timestamp = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("EXAM_MARK", record.id, "UPSERT") { uid ->
                cloudRepo?.upsertExamMarkCloud(record, uid)
            }
            examMarkDao.insertMark(record)
            runCatching { syncStudentBoardResult(record.studentId) }
            val scoreText = if (record.isAbsent) "Absent" else "${record.obtainedMarks.toInt()}/${record.totalMarks.toInt()} (${record.grade})"
            val notifyRoles = if (emitAdminTeacherNotice) "ADMIN,TEACHER,PARENT" else "PARENT"
            emitNotification(
                title = "Exam Marks Uploaded • ${record.studentName}",
                message = "${record.examTitle} (${record.examType.shortLabel}): $scoreText.",
                category = NotificationCategory.EXAM_MARKS,
                targetRoles = notifyRoles,
                targetStudentId = record.studentId,
                targetClassId = record.classId,
                targetTeacherId = record.gradedByTeacherId
            )
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBatchExamMarks(
        examId: String,
        studentMarks: List<Triple<String, Double, Boolean>>,
        remarksMap: Map<String, String>,
        gradedByTeacherId: String,
        gradedByTeacherName: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val exam = examDao.getExamById(examId)
            var count = 0
            for ((studentId, obtained, isAbsent) in studentMarks) {
                val res = saveExamMarkInternal(
                    examId = examId,
                    studentId = studentId,
                    obtainedMarks = obtained,
                    isAbsent = isAbsent,
                    remarks = remarksMap[studentId] ?: "",
                    gradedByTeacherId = gradedByTeacherId,
                    gradedByTeacherName = gradedByTeacherName,
                    emitAdminTeacherNotice = false
                )
                if (res.isSuccess) count++
            }
            if (count > 0 && exam != null) {
                val cls = classDao.getClassById(exam.classId)
                emitNotification(
                    title = "Exam Marks Uploaded • ${exam.title}",
                    message = "Marks uploaded for $count students in ${exam.className} (${exam.examType.displayLabel}) by $gradedByTeacherName.",
                    category = NotificationCategory.EXAM_MARKS,
                    targetRoles = "ADMIN,TEACHER",
                    targetStudentId = "",
                    targetClassId = exam.classId,
                    targetTeacherId = cls?.assignedTeacherId ?: gradedByTeacherId
                )
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteExamMark(markId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = examMarkDao.getMarkById(markId)
                ?: return@withContext Result.failure(IllegalArgumentException("Marks record not found"))
            val payload = JSONObject().put("studentId", existing.studentId).toString()
            runCloudMutationOrQueue("EXAM_MARK", existing.id, "DELETE", payload) {
                cloudRepo?.deleteExamMarkCloud(existing.id, existing.studentId)
            }
            examMarkDao.deleteMarkById(existing.id)
            runCatching { syncStudentBoardResult(existing.studentId) }
            Result.success("${existing.studentName} (${existing.examTitle})")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Monthly Fee Challans & Sabilillah ---
    suspend fun generateChallanForStudent(
        studentId: String,
        billingMonth: String,
        billingYear: Int,
        dueDate: String,
        additionalCharges: Double = 0.0,
        manualDiscount: Double = 0.0,
        admissionFee: Double = 0.0
    ): Result<FeeChallan> = generateChallanInternal(
        studentId = studentId,
        billingMonth = billingMonth,
        billingYear = billingYear,
        dueDate = dueDate,
        additionalCharges = additionalCharges,
        manualDiscount = manualDiscount,
        admissionFee = admissionFee,
        emitAdminSummary = true
    )

    private suspend fun generateChallanInternal(
        studentId: String,
        billingMonth: String,
        billingYear: Int,
        dueDate: String,
        additionalCharges: Double = 0.0,
        manualDiscount: Double = 0.0,
        admissionFee: Double = 0.0,
        emitAdminSummary: Boolean
    ): Result<FeeChallan> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))

            val existing = feeChallanDao.getChallanByStudentAndPeriod(studentId, billingMonth, billingYear)
            if (existing != null) {
                return@withContext Result.failure(
                    IllegalStateException("Challan already exists for ${student.fullName} for $billingMonth $billingYear (Challan #${existing.challanNumber})")
                )
            }

            val studentChallans = feeChallanDao.getAllChallans().filter { it.studentId == studentId }
            val previousUnpaid = studentChallans
                .filter { it.status == ChallanStatus.UNPAID || it.status == ChallanStatus.PARTIALLY_PAID || it.status == ChallanStatus.OVERDUE }
                .sumOf { it.remainingBalance }

            val fsRecord = feeSabilillahDao.getApprovedFsForStudent(studentId)
            val fsAssistance = when {
                fsRecord != null && fsRecord.assistanceType == AssistanceType.FULL -> student.monthlyFee
                fsRecord != null && fsRecord.assistanceType == AssistanceType.PARTIAL -> fsRecord.approvedAmount.coerceAtMost(student.monthlyFee)
                else -> 0.0
            }

            val totalDiscount = manualDiscount + fsAssistance
            val cleanAdmFee = admissionFee.coerceAtLeast(0.0)
            val totalPayable = (student.monthlyFee + cleanAdmFee + additionalCharges + previousUnpaid - totalDiscount).coerceAtLeast(0.0)

            val monthIndex = when (billingMonth.lowercase(Locale.US)) {
                "january" -> "01"; "february" -> "02"; "march" -> "03"; "april" -> "04"
                "may" -> "05"; "june" -> "06"; "july" -> "07"; "august" -> "08"
                "september" -> "09"; "october" -> "10"; "november" -> "11"; "december" -> "12"
                else -> "01"
            }
            val randSuffix = (100..999).random()
            val prefix = settings.challanPrefix.trim().uppercase(Locale.US).ifBlank { "HQA" }.take(6)
            val challanNumber = "$prefix-$billingYear$monthIndex-${student.admissionNumber.takeLast(4)}-$randSuffix"

            val issueDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

            val challan = FeeChallan(
                id = FirestoreCloudMappers.sanitizeId("ch_${UUID.randomUUID().toString().take(12)}"),
                challanNumber = challanNumber,
                studentId = studentId,
                admissionNumber = student.admissionNumber,
                studentName = student.fullName,
                guardianName = student.guardianName,
                classId = student.classId,
                className = student.className,
                billingMonth = billingMonth,
                billingYear = billingYear,
                issueDate = issueDate,
                dueDate = dueDate,
                monthlyTuitionFee = student.monthlyFee,
                admissionFee = cleanAdmFee,
                additionalCharges = additionalCharges,
                discountAmount = manualDiscount,
                fsAssistanceAmount = fsAssistance,
                previousBalance = previousUnpaid,
                totalPayable = totalPayable,
                amountPaid = 0.0,
                remainingBalance = totalPayable,
                status = if (totalPayable == 0.0) ChallanStatus.PAID else ChallanStatus.UNPAID
            )

            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("CHALLAN", challan.id, "UPSERT") { uid ->
                cloudRepo?.createChallanCloud(challan, adminUid ?: uid)
            }
            feeChallanDao.insertChallan(challan)
            emitNotification(
                title = "Fee Challan Generated • ${challan.studentName}",
                message = "Challan #${challan.challanNumber} ($billingMonth $billingYear): Rs. ${challan.totalPayable.toInt()} due by $dueDate.",
                category = NotificationCategory.FEE_CHALLAN,
                targetRoles = if (emitAdminSummary) "ADMIN,PARENT" else "PARENT",
                targetStudentId = challan.studentId,
                targetClassId = challan.classId
            )
            Result.success(challan)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateBulkChallans(
        classId: String?,
        billingMonth: String,
        billingYear: Int,
        dueDate: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val students = if (classId != null) {
                studentDao.getStudentsByClass(classId)
            } else {
                studentDao.getActiveStudents()
            }
            var count = 0
            for (student in students) {
                val res = generateChallanInternal(
                    studentId = student.id,
                    billingMonth = billingMonth,
                    billingYear = billingYear,
                    dueDate = dueDate,
                    emitAdminSummary = false
                )
                if (res.isSuccess) count++
            }
            if (count > 0) {
                emitNotification(
                    title = "Monthly Challans Issued • $billingMonth $billingYear",
                    message = "Generated $count fee challans due on $dueDate.",
                    category = NotificationCategory.FEE_CHALLAN,
                    targetRoles = "ADMIN",
                    targetStudentId = "",
                    targetClassId = classId ?: ""
                )
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateChallanDetails(challan: FeeChallan): Result<FeeChallan> = withContext(Dispatchers.IO) {
        try {
            val recomputedTotal = (challan.monthlyTuitionFee + challan.admissionFee + challan.additionalCharges + challan.previousBalance - challan.discountAmount - challan.fsAssistanceAmount)
                .coerceAtLeast(0.0)
            val recomputedRemaining = (recomputedTotal - challan.amountPaid).coerceAtLeast(0.0)
            val resolvedStatus = when {
                challan.status == ChallanStatus.CANCELLED -> ChallanStatus.CANCELLED
                recomputedRemaining <= 0.0 -> ChallanStatus.PAID
                challan.amountPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
                challan.status == ChallanStatus.OVERDUE -> ChallanStatus.OVERDUE
                else -> ChallanStatus.UNPAID
            }
            val updated = challan.copy(
                billingMonth = challan.billingMonth.trim(),
                dueDate = challan.dueDate.trim(),
                guardianName = challan.guardianName.trim().ifBlank {
                    studentDao.getStudentById(challan.studentId)?.guardianName ?: ""
                },
                totalPayable = recomputedTotal,
                remainingBalance = recomputedRemaining,
                status = resolvedStatus,
                remarks = challan.remarks.trim()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("CHALLAN", updated.id, "UPSERT") { uid ->
                cloudRepo?.upsertChallanCloud(updated, adminUid ?: uid)
            }
            feeChallanDao.updateChallan(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteChallan(challanId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val challan = feeChallanDao.getChallanById(challanId)
                ?: return@withContext Result.failure(IllegalArgumentException("Challan not found"))
            val linkedPayments = feePaymentDao.getPaymentsByChallan(challan.id)
            val payArr = JSONArray().apply { linkedPayments.forEach { put(it.id) } }
            val payload = JSONObject()
                .put("studentId", challan.studentId)
                .put("paymentIds", payArr)
                .toString()
            runCloudMutationOrQueue("CHALLAN", challan.id, "DELETE", payload) {
                cloudRepo?.deleteChallanCloud(challan.id, challan.studentId, linkedPayments.map { it.id })
            }
            feePaymentDao.deletePaymentsByChallanId(challan.id)
            feeChallanDao.deleteChallanById(challan.id)
            Result.success(challan.challanNumber)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        challanId: String,
        amount: Double,
        paymentMethod: String,
        receivedBy: String,
        remarks: String,
        transactionId: String = ""
    ): Result<FeePayment> = withContext(Dispatchers.IO) {
        try {
            val localChallanCheck = feeChallanDao.getChallanById(challanId)
            if (localChallanCheck != null && localChallanCheck.status == ChallanStatus.PAID) {
                return@withContext Result.failure(IllegalStateException("This challan is already marked PAID."))
            }
            if (amount <= 0.0) {
                return@withContext Result.failure(IllegalArgumentException("Payment amount must be greater than 0"))
            }

            val uid = currentCloudUid()
            if (cloudRepo != null && uid != null && isCloudNetworkAvailable()) {
                val cloudResult = cloudRepo.recordPaymentCloud(
                    challanId = challanId,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    receivedBy = receivedBy,
                    remarks = remarks,
                    transactionId = transactionId,
                    callerUid = uid
                )
                val cloudErr = cloudResult.exceptionOrNull()
                if (cloudResult.isSuccess) {
                    val payment = cloudResult.getOrThrow()
                    feePaymentDao.insertPayment(payment)
                    val localChallan = feeChallanDao.getChallanById(challanId)
                    if (localChallan != null) {
                        val newPaid = localChallan.amountPaid + amount
                        val newRemaining = (localChallan.totalPayable - newPaid).coerceAtLeast(0.0)
                        val newStatus = when {
                            newRemaining <= 0.0 -> ChallanStatus.PAID
                            newPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
                            else -> ChallanStatus.UNPAID
                        }
                        feeChallanDao.updateChallan(
                            localChallan.copy(
                                amountPaid = newPaid,
                                remainingBalance = newRemaining,
                                status = newStatus,
                                paymentDate = payment.paymentDate,
                                paymentMethod = paymentMethod,
                                transactionRef = payment.receiptNumber,
                                remarks = remarks.trim()
                            )
                        )
                    }
                    emitNotification(
                        title = "Fee Payment Received • ${payment.studentName}",
                        message = "Rs. ${payment.amount.toInt()} paid via ${payment.paymentMethod} for Challan #${payment.challanNumber} (${payment.receiptNumber}).",
                        category = NotificationCategory.FEE_PAYMENT,
                        targetRoles = "ADMIN,PARENT",
                        targetStudentId = payment.studentId,
                        targetClassId = localChallan?.classId ?: ""
                    )
                    return@withContext Result.success(payment)
                } else if (cloudErr != null && !isTransientCloudException(cloudErr as? Exception ?: Exception(cloudErr))) {
                    return@withContext Result.failure(cloudErr)
                }
            }

            val challan = localChallanCheck
                ?: return@withContext Result.failure(IllegalArgumentException("Challan not found"))

            val newPaid = challan.amountPaid + amount
            val newRemaining = (challan.totalPayable - newPaid).coerceAtLeast(0.0)
            val newStatus = when {
                newRemaining <= 0.0 -> ChallanStatus.PAID
                newPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
                else -> ChallanStatus.UNPAID
            }

            val paymentDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val receiptNo = if (transactionId.isNotBlank()) {
                "TID-${transactionId.trim()}"
            } else {
                "REC-${System.currentTimeMillis().toString().takeLast(6)}"
            }
            val payId = FirestoreCloudMappers.sanitizeId("pay_${UUID.randomUUID().toString().take(12)}")

            val payment = FeePayment(
                id = payId,
                challanId = challanId,
                challanNumber = challan.challanNumber,
                studentId = challan.studentId,
                studentName = challan.studentName,
                amount = amount,
                paymentDate = paymentDate,
                paymentMethod = paymentMethod,
                receiptNumber = receiptNo,
                receivedBy = receivedBy,
                remarks = remarks.trim()
            )

            feePaymentDao.insertPayment(payment)
            feeChallanDao.updateChallan(
                challan.copy(
                    amountPaid = newPaid,
                    remainingBalance = newRemaining,
                    status = newStatus,
                    paymentDate = paymentDate,
                    paymentMethod = paymentMethod,
                    transactionRef = receiptNo,
                    remarks = remarks.trim()
                )
            )
            if (cloudRepo != null) {
                val payload = JSONObject()
                    .put("challanId", challanId)
                    .put("amount", amount)
                    .put("paymentMethod", paymentMethod)
                    .put("receivedBy", receivedBy)
                    .put("remarks", remarks.trim())
                    .put("transactionId", transactionId)
                    .toString()
                enqueuePendingOp("RECORD_PAYMENT", payId, "UPSERT", payload, "Offline payment queued")
            }
            emitNotification(
                title = "Fee Payment Received • ${payment.studentName}",
                message = "Rs. ${payment.amount.toInt()} paid via ${payment.paymentMethod} for Challan #${payment.challanNumber} (${payment.receiptNumber}).",
                category = NotificationCategory.FEE_PAYMENT,
                targetRoles = "ADMIN,PARENT",
                targetStudentId = payment.studentId,
                targetClassId = challan.classId
            )

            Result.success(payment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePaymentDetails(payment: FeePayment): Result<FeePayment> = withContext(Dispatchers.IO) {
        try {
            if (payment.amount <= 0.0) {
                return@withContext Result.failure(IllegalArgumentException("Payment amount must be greater than 0"))
            }
            val cleanedPayment = payment.copy(
                paymentMethod = payment.paymentMethod.trim(),
                receiptNumber = payment.receiptNumber.trim().ifBlank { "REC-${System.currentTimeMillis().toString().takeLast(6)}" },
                remarks = payment.remarks.trim()
            )
            feePaymentDao.updatePayment(cleanedPayment)

            val challan = feeChallanDao.getChallanById(cleanedPayment.challanId)
            val updatedChallan = if (challan != null) {
                val allPayments = feePaymentDao.getPaymentsByChallan(challan.id)
                val sumPaid = allPayments.sumOf { it.amount }
                val newRemaining = (challan.totalPayable - sumPaid).coerceAtLeast(0.0)
                val newStatus = when {
                    newRemaining <= 0.0 -> ChallanStatus.PAID
                    sumPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
                    else -> ChallanStatus.UNPAID
                }
                val latest = allPayments.firstOrNull() ?: cleanedPayment
                val ch = challan.copy(
                    amountPaid = sumPaid,
                    remainingBalance = newRemaining,
                    status = newStatus,
                    paymentDate = latest.paymentDate,
                    paymentMethod = latest.paymentMethod,
                    transactionRef = latest.receiptNumber
                )
                feeChallanDao.updateChallan(ch)
                ch
            } else null

            val adminUid = resolveAdminUidOrNull()
            val payload = JSONObject().put("challanId", cleanedPayment.challanId).toString()
            runCloudMutationOrQueue("PAYMENT", cleanedPayment.id, "UPSERT", payload) { uid ->
                cloudRepo?.updatePaymentAndSyncChallanCloud(cleanedPayment, updatedChallan, adminUid ?: uid)
            }
            Result.success(cleanedPayment)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePayment(paymentId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = feePaymentDao.getPaymentById(paymentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Payment receipt not found"))
            feePaymentDao.deletePaymentById(existing.id)

            val challan = feeChallanDao.getChallanById(existing.challanId)
            val updatedChallan = if (challan != null) {
                val remainingPayments = feePaymentDao.getPaymentsByChallan(challan.id)
                val sumPaid = remainingPayments.sumOf { it.amount }
                val newRemaining = (challan.totalPayable - sumPaid).coerceAtLeast(0.0)
                val newStatus = when {
                    newRemaining <= 0.0 && (sumPaid > 0.0 || challan.totalPayable == 0.0) -> ChallanStatus.PAID
                    sumPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
                    else -> ChallanStatus.UNPAID
                }
                val latest = remainingPayments.firstOrNull()
                val ch = challan.copy(
                    amountPaid = sumPaid,
                    remainingBalance = newRemaining,
                    status = newStatus,
                    paymentDate = latest?.paymentDate ?: "",
                    paymentMethod = latest?.paymentMethod ?: "",
                    transactionRef = latest?.receiptNumber ?: ""
                )
                feeChallanDao.updateChallan(ch)
                ch
            } else null

            val adminUid = resolveAdminUidOrNull()
            val payload = JSONObject()
                .put("studentId", existing.studentId)
                .put("challanId", existing.challanId)
                .toString()
            runCloudMutationOrQueue("PAYMENT", existing.id, "DELETE", payload) { uid ->
                cloudRepo?.deletePaymentAndSyncChallanCloud(existing.id, existing.studentId, updatedChallan, adminUid ?: uid)
            }
            Result.success(existing.receiptNumber)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Fee Sabilillah (FS) Management ---
    suspend fun submitFsApplication(
        studentId: String,
        category: String,
        assistanceType: AssistanceType,
        approvedAmount: Double,
        startDate: String,
        confidentialRemarks: String
    ): Result<FeeSabilillahRecord> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found"))

            val record = FeeSabilillahRecord(
                id = FirestoreCloudMappers.sanitizeId("fs_$studentId"),
                studentId = studentId,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                className = student.className,
                category = category.trim(),
                assistanceType = assistanceType,
                approvedAmount = if (assistanceType == AssistanceType.FULL) student.monthlyFee else approvedAmount,
                effectiveStartDate = startDate.trim(),
                confidentialRemarks = confidentialRemarks.trim(),
                approvalStatus = ApprovalStatus.PENDING
            )
            val updatedStudent = student.copy(isFsEligible = true, fsStatus = "Pending")
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("FS", record.id, "UPSERT") { uid ->
                cloudRepo?.upsertFsRecordCloud(record, adminUid ?: uid)
            }
            runCloudMutationOrQueue("STUDENT", updatedStudent.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateStudentCloud(updatedStudent, adminUid ?: uid)
            }
            feeSabilillahDao.insertFsRecord(record)
            studentDao.updateStudent(updatedStudent)
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateFsRecord(record: FeeSabilillahRecord) = withContext(Dispatchers.IO) {
        val adminUid = resolveAdminUidOrNull()
        runCloudMutationOrQueue("FS", record.id, "UPSERT") { uid ->
            cloudRepo?.upsertFsRecordCloud(record, adminUid ?: uid)
        }
        feeSabilillahDao.updateFsRecord(record)

        val student = studentDao.getStudentById(record.studentId)
        if (student != null) {
            val statusLabel = when (record.approvalStatus) {
                ApprovalStatus.APPROVED -> "Approved"
                ApprovalStatus.REJECTED -> "Rejected"
                ApprovalStatus.PENDING -> "Pending"
            }
            val updatedStudent = student.copy(
                isFsEligible = record.approvalStatus == ApprovalStatus.APPROVED,
                fsStatus = statusLabel
            )
            runCloudMutationOrQueue("STUDENT", updatedStudent.id, "UPSERT") { uid ->
                cloudRepo?.createOrUpdateStudentCloud(updatedStudent, adminUid ?: uid)
            }
            studentDao.updateStudent(updatedStudent)
        }
        emitNotification(
            title = "Fee Sabilillah ${record.approvalStatus.name} • ${record.studentName}",
            message = "FS assistance status updated to ${record.approvalStatus.name} (Rs. ${record.approvedAmount.toInt()}).",
            category = NotificationCategory.FEE_PAYMENT,
            targetRoles = "ADMIN,PARENT",
            targetStudentId = record.studentId,
            targetClassId = student?.classId ?: ""
        )
    }

    suspend fun deleteFsRecord(fsId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val record = feeSabilillahDao.getFsById(fsId)
                ?: return@withContext Result.failure(IllegalArgumentException("FS record not found"))
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("FS", record.id, "DELETE") {
                cloudRepo?.deleteFsRecordCloud(record.id)
            }
            feeSabilillahDao.deleteFsById(record.id)

            val student = studentDao.getStudentById(record.studentId)
            if (student != null) {
                val resetStudent = student.copy(isFsEligible = false, fsStatus = "None")
                runCloudMutationOrQueue("STUDENT", resetStudent.id, "UPSERT") { uid ->
                    cloudRepo?.createOrUpdateStudentCloud(resetStudent, adminUid ?: uid)
                }
                studentDao.updateStudent(resetStudent)
            }
            Result.success(record.studentName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Announcements & Schedules ---
    suspend fun postAnnouncement(title: String, content: String, targetRole: String, priority: String) =
        withContext(Dispatchers.IO) {
            val announcement = Announcement(
                id = FirestoreCloudMappers.sanitizeId("ann_${UUID.randomUUID().toString().take(12)}"),
                title = title.trim(),
                content = content.trim(),
                targetRole = targetRole,
                priority = priority,
                date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("ANNOUNCEMENT", announcement.id, "UPSERT") { uid ->
                cloudRepo?.createAnnouncementCloud(announcement, adminUid ?: uid)
            }
            announcementDao.insertAnnouncement(announcement)
            val rolesCsv = when (targetRole.trim()) {
                "Teachers" -> "ADMIN,TEACHER"
                "Parents" -> "ADMIN,PARENT"
                else -> "ADMIN,TEACHER,PARENT"
            }
            emitNotification(
                title = "Notice: ${announcement.title}",
                message = announcement.content,
                category = NotificationCategory.ANNOUNCEMENT,
                targetRoles = rolesCsv,
                targetStudentId = "",
                targetClassId = "",
                targetTeacherId = ""
            )
        }

    suspend fun updateAnnouncementDetails(announcement: Announcement): Result<Announcement> = withContext(Dispatchers.IO) {
        try {
            if (announcement.title.isBlank() || announcement.content.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Title and content are required"))
            }
            val updated = announcement.copy(
                title = announcement.title.trim(),
                content = announcement.content.trim()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("ANNOUNCEMENT", updated.id, "UPSERT") { uid ->
                cloudRepo?.upsertAnnouncementCloud(updated, adminUid ?: uid)
            }
            announcementDao.updateAnnouncement(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = announcementDao.getAnnouncementById(announcementId)
                ?: return@withContext Result.failure(IllegalArgumentException("Announcement not found"))
            runCloudMutationOrQueue("ANNOUNCEMENT", existing.id, "DELETE") {
                cloudRepo?.deleteAnnouncementCloud(existing.id)
            }
            announcementDao.deleteAnnouncementById(existing.id)
            Result.success(existing.title)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Academy Holidays ---
    suspend fun saveAcademyHoliday(
        existingId: String? = null,
        date: String,
        title: String,
        reason: String,
        holidayType: HolidayType = HolidayType.ACADEMY_BREAK,
        createdByName: String = activeActorName
    ): Result<AcademyHoliday> = withContext(Dispatchers.IO) {
        try {
            val cleanDate = date.trim()
            val cleanTitle = title.trim()
            val cleanReason = reason.trim()
            if (cleanDate.length < 8) {
                return@withContext Result.failure(IllegalArgumentException("Please enter a valid date (YYYY-MM-DD)."))
            }
            if (cleanTitle.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Please enter a holiday title."))
            }
            if (cleanReason.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Please enter why the Academy declared this holiday."))
            }
            val now = System.currentTimeMillis()
            val existing = existingId?.let { holidayDao.getHolidayById(it) }
            val holiday = AcademyHoliday(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("hol_${UUID.randomUUID().toString().take(12)}"),
                date = cleanDate,
                title = cleanTitle,
                reason = cleanReason,
                holidayType = holidayType,
                createdByName = createdByName.ifBlank { "Administration" },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("HOLIDAY", holiday.id, "UPSERT") { uid ->
                cloudRepo?.upsertHolidayCloud(holiday, adminUid ?: uid)
            }
            holidayDao.insertHoliday(holiday)
            if (existing == null) {
                emitNotification(
                    title = "Academy Holiday: ${holiday.title} (${holiday.date})",
                    message = holiday.reason,
                    category = NotificationCategory.ANNOUNCEMENT,
                    targetRoles = "ADMIN,TEACHER,PARENT",
                    targetStudentId = "",
                    targetClassId = "",
                    targetTeacherId = ""
                )
            }
            Result.success(holiday)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAcademyHoliday(holidayId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = holidayDao.getHolidayById(holidayId)
                ?: return@withContext Result.failure(IllegalArgumentException("Holiday record not found"))
            runCloudMutationOrQueue("HOLIDAY", existing.id, "DELETE") {
                cloudRepo?.deleteHolidayCloud(existing.id)
            }
            holidayDao.deleteHolidayById(existing.id)
            Result.success(existing.title)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Online Classes & Live Session Notifications ---
    fun normalizeMeetingLink(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val hostAndPath = trimmed.replace(Regex("^[a-zA-Z]+://"), "")
        return "https://$hostAndPath"
    }

    suspend fun createOrUpdateOnlineClass(
        existingId: String? = null,
        title: String,
        classId: String,
        platform: OnlineClassPlatform,
        meetingLink: String,
        meetingCode: String = "",
        scheduledDate: String,
        startTime: String,
        endTime: String = "",
        topicDescription: String = "",
        status: OnlineClassStatus = OnlineClassStatus.SCHEDULED,
        actorName: String = activeActorName,
        actorRole: UserRole = activePortalRole,
        allowedClassIds: Set<String>? = null
    ): Result<OnlineClassSession> = withContext(Dispatchers.IO) {
        try {
            val cleanTitle = title.trim()
            if (cleanTitle.length < 2) {
                return@withContext Result.failure(IllegalArgumentException("Please enter an online class title."))
            }
            val cleanClassId = FirestoreCloudMappers.sanitizeId(classId)
            val matchedClass = classDao.getClassById(cleanClassId)
                ?: return@withContext Result.failure(IllegalArgumentException("Please select a valid class / Halaqah."))
            if (allowedClassIds != null && matchedClass.id !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You can only schedule online classes for your assigned Halaqahs.")
                )
            }

            val existing = existingId?.takeIf { it.isNotBlank() }?.let { onlineClassDao.getOnlineClassById(it) }
            if (existing != null && allowedClassIds != null && existing.classId !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You cannot modify online classes from another Halaqah.")
                )
            }

            val finalClass = if (allowedClassIds != null && existing != null) {
                classDao.getClassById(existing.classId) ?: matchedClass
            } else {
                matchedClass
            }
            val sessionId = existing?.id ?: FirestoreCloudMappers.sanitizeId("oc_${UUID.randomUUID().toString().take(12)}")
            val cleanLink = if (platform == OnlineClassPlatform.IN_APP_LIVE) {
                val raw = meetingLink.trim()
                if (raw.isBlank()) "https://live.hafizquranacademy.edu/room/$sessionId"
                else normalizeMeetingLink(raw)
            } else {
                normalizeMeetingLink(meetingLink).also {
                    if (it.length < 8 || !it.contains(".")) {
                        return@withContext Result.failure(
                            IllegalArgumentException("Please enter a valid meeting link (e.g. https://meet.google.com/...).")
                        )
                    }
                }
            }
            val resolvedCode = if (platform == OnlineClassPlatform.IN_APP_LIVE) {
                meetingCode.trim().ifBlank { "HQA-${sessionId.takeLast(6).uppercase(Locale.US)}" }
            } else {
                meetingCode.trim()
            }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val now = System.currentTimeMillis()
            val resolvedTeacherName = finalClass.assignedTeacherName.ifBlank {
                if (actorRole == UserRole.TEACHER) actorName else "Academy Ustad"
            }

            val session = OnlineClassSession(
                id = sessionId,
                title = cleanTitle,
                classId = finalClass.id,
                className = finalClass.name,
                teacherId = finalClass.assignedTeacherId,
                teacherName = resolvedTeacherName,
                platform = platform,
                meetingLink = cleanLink,
                meetingCode = resolvedCode,
                scheduledDate = scheduledDate.trim().ifBlank { today },
                startTime = startTime.trim().ifBlank { "04:00 PM" },
                endTime = endTime.trim(),
                topicDescription = topicDescription.trim(),
                status = status,
                createdByRole = existing?.createdByRole ?: if (actorRole == UserRole.TEACHER) "TEACHER" else "ADMIN",
                createdByName = actorName.ifBlank { "Administration" },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )

            val payload = JSONObject().put("actorRole", actorRole.name).toString()
            runCloudMutationOrQueue("ONLINE_CLASS", session.id, "UPSERT", payload) { uid ->
                cloudRepo?.upsertOnlineClassCloud(session, uid, actorRole)
            }
            onlineClassDao.insertOnlineClass(session)

            emitOnlineClassNotifications(
                session = session,
                isNew = existing == null,
                statusChangedOnly = false,
                actorRole = actorRole,
                actorName = actorName
            )
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markLiveRoomStudentsPresent(
        classId: String,
        studentIds: List<String>,
        markedByTeacherId: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val cleanClassId = FirestoreCloudMappers.sanitizeId(classId)
            val cls = classDao.getClassById(cleanClassId)
            val className = cls?.name ?: "Halaqah"
            val targetIds = if (studentIds.isNotEmpty()) {
                studentIds.distinct()
            } else {
                studentDao.getStudentsByClass(cleanClassId).map { it.id }
            }
            if (targetIds.isEmpty()) {
                return@withContext Result.success(0)
            }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val existingToday = attendanceDao.getAttendanceByClassAndDate(cleanClassId, today)
                .associateBy { it.studentId }
            val mergedRecords = existingToday.mapValues { it.value.status }.toMutableMap()
            val mergedRemarks = existingToday.mapValues { it.value.remarks }.toMutableMap()
            for (sid in targetIds) {
                mergedRecords[sid] = AttendanceStatus.PRESENT
                mergedRemarks[sid] = "Attended HQA Live Room"
            }
            saveClassAttendance(
                classId = cleanClassId,
                className = className,
                date = today,
                records = mergedRecords,
                remarksMap = mergedRemarks,
                markedByTeacherId = markedByTeacherId.ifBlank { cls?.assignedTeacherId.orEmpty() }
            )
            Result.success(targetIds.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOnlineClassStatus(
        sessionId: String,
        newStatus: OnlineClassStatus,
        allowedClassIds: Set<String>? = null
    ): Result<OnlineClassSession> = withContext(Dispatchers.IO) {
        try {
            val existing = onlineClassDao.getOnlineClassById(sessionId)
                ?: return@withContext Result.failure(IllegalArgumentException("Online class session not found."))
            if (allowedClassIds != null && existing.classId !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You can only manage online classes for your assigned Halaqahs.")
                )
            }
            val updated = existing.copy(
                status = newStatus,
                updatedAt = System.currentTimeMillis()
            )
            val payload = JSONObject().put("actorRole", activePortalRole.name).toString()
            runCloudMutationOrQueue("ONLINE_CLASS", updated.id, "UPSERT", payload) { uid ->
                cloudRepo?.upsertOnlineClassCloud(updated, uid, activePortalRole)
            }
            onlineClassDao.insertOnlineClass(updated)

            if (newStatus == OnlineClassStatus.LIVE_NOW || newStatus == OnlineClassStatus.CANCELLED) {
                emitOnlineClassNotifications(
                    session = updated,
                    isNew = false,
                    statusChangedOnly = true,
                    actorRole = activePortalRole,
                    actorName = activeActorName
                )
            }
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOnlineClass(
        sessionId: String,
        allowedClassIds: Set<String>? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = onlineClassDao.getOnlineClassById(sessionId)
                ?: return@withContext Result.failure(IllegalArgumentException("Online class session not found."))
            if (allowedClassIds != null && existing.classId !in allowedClassIds) {
                return@withContext Result.failure(
                    SecurityException("Access Denied: You can only remove online classes for your assigned Halaqahs.")
                )
            }
            runCloudMutationOrQueue("ONLINE_CLASS", existing.id, "DELETE") {
                cloudRepo?.deleteOnlineClassCloud(existing.id)
            }
            onlineClassDao.deleteOnlineClassById(existing.id)
            Result.success(existing.title)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Offline Sync Queue Replay + AI Islamic Quiz Auto-Grade Upload ---

    suspend fun flushPendingSyncQueue(): Int = withContext(Dispatchers.IO) {
        val uid = currentCloudUid() ?: return@withContext 0
        val cloud = cloudRepo ?: return@withContext 0
        if (!isCloudNetworkAvailable()) return@withContext 0

        val allOps = pendingSyncDao.getAllPendingOps()
        if (allOps.isEmpty()) return@withContext 0

        val priority = mapOf(
            "BRANCH" to 1,
            "COURSE" to 1,
            "CLASS" to 1,
            "TEACHER" to 2,
            "STUDENT" to 3,
            "STUDENT_HIFAZ" to 4,
            "USER_ACCOUNT" to 4,
            "EXAM" to 5,
            "CHALLAN" to 6,
            "EXAM_MARK" to 7,
            "BOARD_RESULT" to 8,
            "PAYMENT" to 7,
            "RECORD_PAYMENT" to 7,
            "FS" to 7,
            "ATTENDANCE" to 8,
            "TEACHER_ATTENDANCE" to 8,
            "SCHEDULE" to 8,
            "QURAN" to 8,
            "NAMAZ" to 8,
            "QAIDA" to 8,
            "LEAVE" to 8,
            "HOMEWORK" to 8,
            "HOMEWORK_SUBMIT" to 8,
            "RECITATION" to 8,
            "RECITATION_REVIEW" to 8,
            "ANNOUNCEMENT" to 8,
            "HOLIDAY" to 8,
            "ONLINE_CLASS" to 8,
            "AI_QUIZ_ATTEMPT" to 9,
            "ACTIVITY_LOG" to 10,
            "NOTIFICATION" to 10
        )

        val sortedOps = allOps.sortedWith(
            compareBy<PendingSyncEntity> { priority[it.entityType] ?: 99 }.thenBy { it.updatedAt }
        )

        val adminUid = runCatching { cloud.resolveAcademyAdminUid(uid) }.getOrNull() ?: uid
        var syncedCount = 0

        for (op in sortedOps) {
            if (!isCloudNetworkAvailable()) break
            try {
                val json = if (op.payloadJson.isNotBlank()) runCatching { JSONObject(op.payloadJson) }.getOrNull() else null
                when (op.entityType) {
                    "CLASS" -> if (op.operation == "DELETE") {
                        cloud.deleteClassCloud(op.entityId)
                    } else {
                        val cls = classDao.getClassById(op.entityId)
                        if (cls != null) {
                            val studIds = studentDao.getAllStudents()
                                .filter { it.classId == cls.id && it.status != StudentStatus.WITHDRAWN }
                                .map { it.id }
                            cloud.createOrUpdateClassCloud(cls, adminUid, studIds)
                        }
                    }

                    "TEACHER" -> if (op.operation == "DELETE") {
                        cloud.deleteTeacherCloud(op.entityId)
                    } else {
                        teacherDao.getTeacherById(op.entityId)?.let {
                            cloud.createOrUpdateTeacherCloud(it, adminUid)
                        }
                    }

                    "STUDENT" -> if (op.operation == "DELETE") {
                        cloud.withdrawStudentPermanentlyCloud(op.entityId)
                    } else {
                        studentDao.getStudentById(op.entityId)?.let {
                            cloud.createOrUpdateStudentCloud(it, adminUid)
                        }
                    }

                    "USER_ACCOUNT" -> if (op.operation == "DELETE") {
                        cloud.deleteVaultAndTicket(op.entityId)
                    } else {
                        userDao.getUserById(op.entityId)?.let { acc ->
                            cloud.upsertVaultAndTicket(
                                account = acc,
                                adminUid = adminUid,
                                activeCallerUid = if (acc.role == UserRole.ADMIN) uid else null
                            )
                        }
                    }

                    "EXAM" -> if (op.operation == "DELETE") {
                        val dummyMarks = mutableListOf<ExamMarkRecord>()
                        val arr = json?.optJSONArray("marks")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                dummyMarks += ExamMarkRecord(
                                    id = obj.optString("id"),
                                    examId = op.entityId,
                                    examTitle = "",
                                    examType = ExamType.TEST,
                                    subjectName = "",
                                    examDate = "",
                                    academicTerm = "",
                                    classId = "",
                                    className = "",
                                    studentId = obj.optString("studentId"),
                                    studentName = "",
                                    admissionNumber = "",
                                    obtainedMarks = 0.0,
                                    totalMarks = 100.0,
                                    passingMarks = 40.0,
                                    grade = "F",
                                    isAbsent = false,
                                    remarks = "",
                                    gradedByTeacherId = "",
                                    gradedByTeacherName = ""
                                )
                            }
                        }
                        cloud.deleteExamCloud(op.entityId, dummyMarks)
                    } else {
                        examDao.getExamById(op.entityId)?.let {
                            cloud.upsertExamCloud(it, adminUid)
                        }
                    }

                    "EXAM_MARK" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        cloud.deleteExamMarkCloud(op.entityId, sid)
                    } else {
                        examMarkDao.getMarkById(op.entityId)?.let {
                            cloud.upsertExamMarkCloud(it, uid)
                        }
                    }

                    "CHALLAN" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        val payIds = buildList {
                            val arr = json?.optJSONArray("paymentIds")
                            if (arr != null) {
                                for (i in 0 until arr.length()) {
                                    add(arr.optString(i))
                                }
                            }
                        }
                        cloud.deleteChallanCloud(op.entityId, sid, payIds)
                    } else {
                        feeChallanDao.getChallanById(op.entityId)?.let {
                            cloud.upsertChallanCloud(it, adminUid)
                        }
                    }

                    "PAYMENT" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        val chId = json?.optString("challanId").orEmpty()
                        val ch = if (chId.isNotBlank()) feeChallanDao.getChallanById(chId) else null
                        cloud.deletePaymentAndSyncChallanCloud(op.entityId, sid, ch, adminUid)
                    } else {
                        val pay = feePaymentDao.getPaymentById(op.entityId)
                        if (pay != null) {
                            val ch = feeChallanDao.getChallanById(pay.challanId)
                            cloud.updatePaymentAndSyncChallanCloud(pay, ch, adminUid)
                        }
                    }

                    "RECORD_PAYMENT" -> {
                        val chId = json?.optString("challanId").orEmpty()
                        val amt = json?.optDouble("amount") ?: 0.0
                        if (chId.isNotBlank() && amt > 0.0) {
                            val res = cloud.recordPaymentCloud(
                                challanId = chId,
                                amount = amt,
                                paymentMethod = json?.optString("paymentMethod").orEmpty(),
                                receivedBy = json?.optString("receivedBy").orEmpty(),
                                remarks = json?.optString("remarks").orEmpty(),
                                transactionId = json?.optString("transactionId").orEmpty(),
                                callerUid = uid
                            )
                            res.onSuccess { cloudPay ->
                                feePaymentDao.deletePaymentById(op.entityId)
                                feePaymentDao.insertPayment(cloudPay)
                            }.onFailure { err ->
                                val ex = err as? Exception ?: Exception(err)
                                if (isTransientCloudException(ex)) {
                                    throw ex
                                }
                            }
                        }
                    }

                    "FS" -> if (op.operation == "DELETE") {
                        cloud.deleteFsRecordCloud(op.entityId)
                    } else {
                        feeSabilillahDao.getFsById(op.entityId)?.let {
                            cloud.upsertFsRecordCloud(it, adminUid)
                        }
                    }

                    "ATTENDANCE" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        cloud.deleteAttendanceRecordCloud(op.entityId, sid)
                    } else {
                        attendanceDao.getAttendanceById(op.entityId)?.let {
                            cloud.saveAttendanceCloud(listOf(it), uid)
                        }
                    }

                    "QURAN" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        cloud.deleteQuranProgressCloud(op.entityId, sid)
                    } else {
                        quranProgressDao.getProgressById(op.entityId)?.let { rec ->
                            val classId = studentDao.getStudentById(rec.studentId)?.classId ?: "unassigned_class"
                            cloud.upsertQuranProgressCloud(rec, classId, uid)
                        }
                    }

                    "NAMAZ" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        cloud.deleteNamazLogCloud(op.entityId, sid)
                    } else {
                        namazLogDao.getNamazLogById(op.entityId)?.let { rec ->
                            val classId = studentDao.getStudentById(rec.studentId)?.classId ?: "unassigned_class"
                            cloud.upsertNamazLogCloud(rec, classId, uid)
                        }
                    }

                    "QAIDA" -> if (op.operation == "DELETE") {
                        val sid = json?.optString("studentId").orEmpty()
                        cloud.deleteMadniQaidaLogCloud(op.entityId, sid)
                    } else {
                        madniQaidaLogDao.getQaidaLogById(op.entityId)?.let { rec ->
                            val classId = studentDao.getStudentById(rec.studentId)?.classId ?: "unassigned_class"
                            cloud.upsertMadniQaidaLogCloud(rec, classId, uid)
                        }
                    }

                    "LEAVE" -> when (op.operation) {
                        "DELETE" -> {
                            val sid = json?.optString("studentId").orEmpty()
                            cloud.deleteLeaveRequestCloud(op.entityId, sid)
                        }
                        "REVIEW" -> {
                            cloud.reviewLeaveRequestCloud(
                                leaveId = op.entityId,
                                approved = json?.optBoolean("approved") ?: false,
                                reviewerName = json?.optString("reviewerName").orEmpty(),
                                reviewerRole = json?.optString("reviewerRole").orEmpty(),
                                reviewedDate = json?.optString("reviewedDate").orEmpty(),
                                reviewerRemarks = json?.optString("reviewerRemarks").orEmpty()
                            )
                        }
                        else -> {
                            leaveRequestDao.getLeaveById(op.entityId)?.let {
                                cloud.submitLeaveRequestCloud(it, uid)
                            }
                        }
                    }

                    "ANNOUNCEMENT" -> if (op.operation == "DELETE") {
                        cloud.deleteAnnouncementCloud(op.entityId)
                    } else {
                        announcementDao.getAnnouncementById(op.entityId)?.let {
                            cloud.upsertAnnouncementCloud(it, adminUid)
                        }
                    }

                    "HOLIDAY" -> if (op.operation == "DELETE") {
                        cloud.deleteHolidayCloud(op.entityId)
                    } else {
                        holidayDao.getHolidayById(op.entityId)?.let {
                            cloud.upsertHolidayCloud(it, adminUid)
                        }
                    }

                    "ONLINE_CLASS" -> if (op.operation == "DELETE") {
                        cloud.deleteOnlineClassCloud(op.entityId)
                    } else {
                        onlineClassDao.getOnlineClassById(op.entityId)?.let { session ->
                            val role = runCatching {
                                UserRole.valueOf(json?.optString("actorRole") ?: activePortalRole.name)
                            }.getOrDefault(activePortalRole)
                            cloud.upsertOnlineClassCloud(session, uid, role)
                        }
                    }

                    "AI_QUIZ_ATTEMPT" -> {
                        aiQuizAttemptDao.getAttemptById(op.entityId)?.let {
                            cloud.upsertAiQuizAttemptCloud(it.copy(submittedByUid = uid), uid)
                        }
                    }

                    "NOTIFICATION" -> {
                        notificationDao.getAllNotifications().firstOrNull { it.id == op.entityId }?.let {
                            cloud.publishNotificationCloud(it, uid)
                        }
                    }

                    "BOARD_RESULT" -> {
                        buildLocalBoardResultSummary(op.entityId)?.let { summary ->
                            cloud.upsertBoardResultCloud(summary, uid)
                        }
                    }

                    "COURSE" -> if (op.operation == "DELETE") {
                        cloud.deleteCourseCloud(op.entityId)
                    } else {
                        courseDao.getCourseById(op.entityId)?.let {
                            cloud.upsertCourseCloud(it, adminUid)
                        }
                    }

                    "BRANCH" -> if (op.operation == "DELETE") {
                        cloud.deleteBranchCloud(op.entityId)
                    } else {
                        branchDao.getBranchById(op.entityId)?.let {
                            cloud.upsertBranchCloud(it, adminUid)
                        }
                    }

                    "SCHEDULE" -> if (op.operation == "DELETE") {
                        cloud.deleteScheduleCloud(op.entityId)
                    } else {
                        scheduleDao.getScheduleById(op.entityId)?.let { sch ->
                            val role = runCatching {
                                UserRole.valueOf(json?.optString("actorRole") ?: activePortalRole.name)
                            }.getOrDefault(activePortalRole)
                            cloud.upsertScheduleCloud(sch, uid, role)
                        }
                    }

                    "TEACHER_ATTENDANCE" -> if (op.operation == "DELETE") {
                        cloud.deleteTeacherAttendanceCloud(op.entityId)
                    } else {
                        teacherAttendanceDao.getAllTeacherAttendance().firstOrNull { it.id == op.entityId }?.let {
                            cloud.upsertTeacherAttendanceCloud(it, adminUid)
                        }
                    }

                    "HOMEWORK" -> if (op.operation == "DELETE") {
                        cloud.deleteDigitalHomeworkCloud(op.entityId)
                    } else {
                        digitalHomeworkDao.getHomeworkById(op.entityId)?.let { hw ->
                            val role = runCatching {
                                UserRole.valueOf(json?.optString("actorRole") ?: activePortalRole.name)
                            }.getOrDefault(activePortalRole)
                            cloud.upsertDigitalHomeworkCloud(hw, uid, role)
                        }
                    }

                    "HOMEWORK_SUBMIT" -> {
                        cloud.submitDigitalHomeworkParentCloud(
                            homeworkId = op.entityId,
                            studentId = json?.optString("studentId").orEmpty(),
                            studentName = json?.optString("studentName").orEmpty(),
                            note = json?.optString("note").orEmpty()
                        )
                    }

                    "RECITATION" -> if (op.operation == "DELETE") {
                        cloud.deleteRecitationCloud(op.entityId)
                    } else {
                        recitationSubmissionDao.getRecitationById(op.entityId)?.let { rec ->
                            val role = runCatching {
                                UserRole.valueOf(json?.optString("actorRole") ?: activePortalRole.name)
                            }.getOrDefault(activePortalRole)
                            cloud.upsertRecitationCloud(rec, uid, role)
                        }
                    }

                    "RECITATION_REVIEW" -> {
                        cloud.reviewRecitationCloud(
                            recitationId = op.entityId,
                            score = json?.optDouble("score") ?: 0.0,
                            maxScore = json?.optDouble("maxScore") ?: 10.0,
                            rating = json?.optString("rating") ?: "GOOD",
                            teacherFeedback = json?.optString("teacherFeedback").orEmpty(),
                            reviewedByName = json?.optString("reviewedByName").orEmpty(),
                            reviewedAt = json?.optLong("reviewedAt") ?: System.currentTimeMillis()
                        )
                    }

                    "ACTIVITY_LOG" -> if (op.operation == "DELETE") {
                        cloud.deleteActivityLogCloud(op.entityId)
                    } else {
                        activityLogDao.getAllLogs().firstOrNull { it.id == op.entityId }?.let {
                            cloud.appendActivityLogCloud(it, uid)
                        }
                    }

                    "STUDENT_HIFAZ" -> {
                        studentDao.getStudentById(op.entityId)?.let { stud ->
                            cloud.updateStudentHifazCloud(
                                studentId = stud.id,
                                hifazStartDate = stud.hifazStartDate,
                                hifazCompletionDate = stud.hifazCompletionDate,
                                completedParasCsv = stud.completedParasCsv
                            )
                        }
                    }

                    "STUDENT_PRAYER_CHECKIN" -> {
                        studentPrayerCheckInDao.getCheckInById(op.entityId)?.let { rec ->
                            cloud.createStudentPrayerCheckInOnceCloud(rec, uid, failIfAlreadyExists = false)
                        }
                    }
                }
                pendingSyncDao.deletePendingOp(op.opKey)
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isTransientCloudException(e)) {
                    pendingSyncDao.upsertPendingOp(
                        op.copy(
                            retryCount = op.retryCount + 1,
                            lastError = (e.localizedMessage ?: "Retry scheduled").take(250),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                } else {
                    Log.e("AcademyRepository", "Dropping non-retryable sync op ${op.opKey}: ${e.localizedMessage}")
                    pendingSyncDao.deletePendingOp(op.opKey)
                }
            }
        }
        syncedCount
    }

    suspend fun submitAiQuizAndUploadMarks(
        studentId: String?,
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        quizTitle: String,
        totalQuestions: Int,
        correctAnswers: Int,
        isGeneratedByAi: Boolean,
        submittedByRole: UserRole,
        submittedByName: String
    ): Result<AiQuizAttempt> = withContext(Dispatchers.IO) {
        try {
            val safeTotalQ = totalQuestions.coerceIn(1, 20)
            val safeCorrect = correctAnswers.coerceIn(0, safeTotalQ)
            val totalMarks = safeTotalQ * 10.0
            val obtainedMarks = safeCorrect * 10.0
            val passingMarks = totalMarks * 0.5
            val grade = ExamGradeHelper.computeGrade(obtainedMarks, totalMarks, passingMarks, isAbsent = false)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val compactDate = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            val student = studentId?.takeIf { it.isNotBlank() }?.let { studentDao.getStudentById(it) }
            val hasValidClass = student != null &&
                student.classId.isNotBlank() &&
                student.classId != "unassigned_class" &&
                classDao.getClassById(student.classId) != null

            var uploadedExamId = "none"
            var uploadedMarkId = "none"

            if (student != null && hasValidClass) {
                val examId = FirestoreCloudMappers.sanitizeId(
                    "aiq_${topic.name.lowercase(Locale.US)}_${compactDate}_${student.classId}"
                )
                val existingExam = examDao.getExamById(examId)
                val effectiveTotalMarks = maxOf(existingExam?.totalMarks ?: 0.0, totalMarks)
                val effectivePassingMarks = maxOf(existingExam?.passingMarks ?: 0.0, passingMarks)
                val aiExam = AcademyExam(
                    id = examId,
                    title = "AI Quiz: ${topic.displayLabel} ($today)".take(150),
                    examType = ExamType.TEST,
                    subjectName = topic.displayLabel.take(120),
                    classId = student.classId,
                    className = student.className.ifBlank { "Halaqah" }.take(120),
                    academicTerm = "AI Quiz Auto-Grade",
                    examDate = today,
                    totalMarks = effectiveTotalMarks,
                    passingMarks = effectivePassingMarks,
                    instructions = "Automated AI Islamic Quiz (${difficulty.displayLabel})",
                    createdByAdminName = "AI Islamic Quiz",
                    createdAt = existingExam?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                if (existingExam == null || existingExam.totalMarks < effectiveTotalMarks) {
                    val adminUid = resolveAdminUidOrNull()
                    runCloudMutationOrQueue("EXAM", aiExam.id, "UPSERT") { uid ->
                        cloudRepo?.upsertExamCloud(aiExam, adminUid ?: uid)
                    }
                    examDao.insertExam(aiExam)
                }
                uploadedExamId = aiExam.id

                val markId = FirestoreCloudMappers.sanitizeId("mark_${aiExam.id}_${student.id}")
                val aiMarkGrade = ExamGradeHelper.computeGrade(obtainedMarks, aiExam.totalMarks, aiExam.passingMarks, false)
                val aiMark = ExamMarkRecord(
                    id = markId,
                    examId = aiExam.id,
                    examTitle = aiExam.title,
                    examType = ExamType.TEST,
                    subjectName = aiExam.subjectName,
                    examDate = today,
                    academicTerm = "AI Quiz Auto-Grade",
                    classId = student.classId,
                    className = student.className.ifBlank { "Halaqah" }.take(120),
                    studentId = student.id,
                    studentName = student.fullName.take(120),
                    admissionNumber = student.admissionNumber.ifBlank { "HQA" }.take(40),
                    obtainedMarks = obtainedMarks,
                    totalMarks = aiExam.totalMarks,
                    passingMarks = aiExam.passingMarks,
                    grade = aiMarkGrade,
                    isAbsent = false,
                    remarks = "AI Quiz (${difficulty.name}): $safeCorrect/$safeTotalQ correct • ${quizTitle.take(80)}".take(300),
                    gradedByTeacherId = "ai_quiz_bot",
                    gradedByTeacherName = "AI Islamic Quiz",
                    timestamp = System.currentTimeMillis()
                )
                runCloudMutationOrQueue("EXAM_MARK", aiMark.id, "UPSERT") { uid ->
                    cloudRepo?.upsertExamMarkCloud(aiMark, uid)
                }
                examMarkDao.insertMark(aiMark)
                uploadedMarkId = aiMark.id
                runCatching { syncStudentBoardResult(student.id) }
            }

            val attempt = AiQuizAttempt(
                id = FirestoreCloudMappers.sanitizeId("aiatt_${UUID.randomUUID().toString().take(12)}"),
                studentId = student?.id ?: "practice",
                studentName = student?.fullName ?: "Academy Practice",
                admissionNumber = student?.admissionNumber?.ifBlank { "HQA" } ?: "PRACTICE",
                classId = if (hasValidClass) student!!.classId else "unassigned_class",
                className = if (hasValidClass) student!!.className.ifBlank { "Halaqah" } else "Practice Mode",
                topic = topic.displayLabel.take(80),
                difficulty = difficulty.name,
                totalQuestions = safeTotalQ,
                correctAnswers = safeCorrect,
                obtainedMarks = obtainedMarks,
                totalMarks = totalMarks,
                grade = grade,
                quizTitle = quizTitle.trim().take(160).ifBlank { topic.displayLabel },
                examId = uploadedExamId,
                markId = uploadedMarkId,
                submittedByRole = submittedByRole.name,
                submittedByName = submittedByName.trim().ifBlank { submittedByRole.name }.take(120),
                submittedByUid = currentCloudUid() ?: activeCloudUid ?: "offline_local",
                isGeneratedByAi = isGeneratedByAi,
                attemptedDate = today,
                createdAt = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("AI_QUIZ_ATTEMPT", attempt.id, "UPSERT") { uid ->
                cloudRepo?.upsertAiQuizAttemptCloud(attempt.copy(submittedByUid = uid), uid)
            }
            aiQuizAttemptDao.insertAttempt(attempt)

            if (student != null && hasValidClass) {
                emitNotification(
                    title = "AI Quiz Result Uploaded • ${student.fullName}",
                    message = "${topic.displayLabel} (${difficulty.name}): $safeCorrect/$safeTotalQ correct (${obtainedMarks.toInt()}/${totalMarks.toInt()} • $grade) added to Exam Portal.",
                    category = NotificationCategory.EXAM_MARKS,
                    targetRoles = "ADMIN,TEACHER,PARENT",
                    targetStudentId = student.id,
                    targetClassId = student.classId,
                    targetTeacherId = student.teacherId
                )
            }

            Result.success(attempt)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun emitOnlineClassNotifications(
        session: OnlineClassSession,
        isNew: Boolean,
        statusChangedOnly: Boolean,
        actorRole: UserRole,
        actorName: String
    ) {
        val headline = when {
            session.status == OnlineClassStatus.LIVE_NOW -> "LIVE Online Class Started • ${session.className}"
            session.status == OnlineClassStatus.CANCELLED -> "Online Class Cancelled • ${session.className}"
            isNew -> "Online Class Scheduled • ${session.className}"
            else -> "Online Class Updated • ${session.className}"
        }
        val timeRange = if (session.endTime.isNotBlank()) "${session.startTime} - ${session.endTime}" else session.startTime
        val body = when (session.status) {
            OnlineClassStatus.LIVE_NOW ->
                "${session.title} is LIVE now on ${session.platform.displayLabel}! Tap to join (${session.scheduledDate}, $timeRange)."
            OnlineClassStatus.CANCELLED ->
                "${session.title} scheduled for ${session.scheduledDate} ($timeRange) has been cancelled."
            else ->
                "${session.title} on ${session.platform.displayLabel} • ${session.scheduledDate} at $timeRange."
        }
        val effectiveRole = if (actorRole == UserRole.PARENT) UserRole.ADMIN else actorRole
        emitNotification(
            title = headline,
            message = body,
            category = NotificationCategory.ONLINE_CLASS,
            targetRoles = "ADMIN,TEACHER",
            targetStudentId = "",
            targetClassId = session.classId,
            targetTeacherId = session.teacherId,
            actorRoleOverride = effectiveRole,
            actorNameOverride = actorName
        )
        val students = studentDao.getStudentsByClass(session.classId)
        for (stud in students) {
            val parentTitle = if (session.status == OnlineClassStatus.LIVE_NOW) {
                "Join Live Class Now • ${stud.fullName}"
            } else {
                "$headline • ${stud.fullName}"
            }
            emitNotification(
                title = parentTitle,
                message = body,
                category = NotificationCategory.ONLINE_CLASS,
                targetRoles = "PARENT",
                targetStudentId = stud.id,
                targetClassId = session.classId,
                targetTeacherId = session.teacherId,
                actorRoleOverride = effectiveRole,
                actorNameOverride = actorName
            )
        }
    }

    suspend fun buildLocalBoardResultSummary(studentId: String): BoardResultSummary? = withContext(Dispatchers.IO) {
        val student = studentDao.getStudentById(studentId) ?: return@withContext null
        // Official BISE Board Result appears ONLY after Admin or Teacher explicitly uploads exam marks
        val marks = examMarkDao.getMarksByStudent(student.id).filter { it.gradedByTeacherId != "ai_quiz_bot" }
        if (marks.isEmpty()) return@withContext null
        val acadId = currentAcademyId()
        val acadName = settings.academyName.ifBlank { "Hafiz Quran Academy" }
        val subjects = marks.map { mk ->
            BoardResultSubjectEntry(
                examId = mk.examId,
                examTitle = mk.examTitle,
                subjectName = mk.subjectName.ifBlank { mk.examTitle },
                examType = mk.examType.name,
                examDate = mk.examDate,
                obtainedMarks = mk.obtainedMarks,
                totalMarks = mk.totalMarks,
                passingMarks = mk.passingMarks,
                grade = mk.grade,
                isAbsent = mk.isAbsent
            )
        }
        val totalObt = subjects.sumOf { if (it.isAbsent) 0.0 else it.obtainedMarks }
        val totalMax = subjects.sumOf { it.totalMarks }
        val pct = if (totalMax > 0.0) (totalObt / totalMax) * 100.0 else 0.0
        val failedAny = subjects.any { it.isAbsent || it.obtainedMarks < it.passingMarks }
        val status = when {
            failedAny -> "COMPARTMENT / RE-EXAM"
            pct >= 80.0 -> "PASS (DISTINCTION)"
            else -> "PASS"
        }
        val overallGrade = ExamGradeHelper.computeGrade(
            obtainedMarks = totalObt,
            totalMarks = totalMax.coerceAtLeast(1.0),
            passingMarks = (totalMax * 0.4).coerceAtLeast(0.0),
            isAbsent = false
        )
        val latestTerm = marks.firstOrNull { it.academicTerm.isNotBlank() }?.academicTerm ?: "2026-2027"
        BoardResultSummary(
            resultId = FirestoreCloudMappers.boardResultDocId(acadId, student.admissionNumber),
            academyId = acadId,
            academyName = acadName,
            rollNumber = student.admissionNumber.trim().uppercase(Locale.US),
            studentId = student.id,
            studentName = student.fullName,
            guardianName = student.guardianName,
            classId = student.classId,
            className = student.className,
            quranLevel = student.quranLevel,
            academicTerm = latestTerm,
            totalObtained = totalObt,
            totalMax = totalMax,
            percentage = pct,
            overallGrade = overallGrade,
            resultStatus = status,
            subjects = subjects,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun syncStudentBoardResult(studentId: String) = withContext(Dispatchers.IO) {
        val student = studentDao.getStudentById(studentId)
        val summary = buildLocalBoardResultSummary(studentId)
        if (summary == null) {
            if (student != null && isCloudNetworkAvailable() && currentCloudUid() != null) {
                runCatching {
                    cloudRepo?.deleteBoardResultCloud(currentAcademyId(), student.admissionNumber)
                }
            }
            return@withContext
        }
        runCloudMutationOrQueue("BOARD_RESULT", studentId, "UPSERT") { uid ->
            cloudRepo?.upsertBoardResultCloud(summary, uid)
        }
    }

    suspend fun lookupBoardResultByRollNo(
        rollNo: String,
        preferredAcademyIds: List<String> = emptyList(),
        strictSingleAcademy: Boolean = false
    ): Result<BoardResultSummary?> = withContext(Dispatchers.IO) {
        val cleanRoll = rollNo.trim().uppercase(Locale.US)
        if (cleanRoll.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("براہِ کرم درست رول نمبر درج کریں۔"))
        }
        // 1. Check local Room students if currently signed in to an academy
        val localStudent = studentDao.getAllStudents().firstOrNull {
            it.admissionNumber.trim().equals(cleanRoll, ignoreCase = true)
        }
        if (localStudent != null) {
            val summary = buildLocalBoardResultSummary(localStudent.id)
            if (summary != null) {
                runCatching {
                    val uid = currentCloudUid()
                    if (uid != null && isCloudNetworkAvailable()) {
                        cloudRepo?.upsertBoardResultCloud(summary, uid)
                    }
                }
                return@withContext Result.success(summary)
            }
            // Student exists in this signed-in academy, and no official Admin/Teacher marks have been uploaded yet!
            return@withContext Result.success(null)
        }
        // 2. Query Firestore `/board_results/{resultId}` directly (`allow get`)
        val cloud = cloudRepo
        if (cloud == null || !isCloudNetworkAvailable()) {
            return@withContext Result.failure(
                IllegalStateException("آن لائن رزلٹ چیک کرنے کے لیے انٹرنیٹ کنکشن ضروری ہے۔")
            )
        }
        cloud.lookupBoardResultByRollNoCloud(cleanRoll, preferredAcademyIds, strictSingleAcademy)
    }

    suspend fun seedDefaultSchedulesIfEmpty() = withContext(Dispatchers.IO) {
        val sch1 = ScheduleItem(
            id = "sch_hifz1_sabaq",
            classId = "class_hifz_1",
            className = "Hifz Halaqah 1 (Advanced)",
            dayOfWeek = "Mon - Sat",
            startTime = "07:00 AM",
            endTime = "08:30 AM",
            subjectOrHalaqah = "Sabaq (New Lesson Recitation)",
            teacherName = "Qari Muhammad Abdullah"
        )
        val sch2 = ScheduleItem(
            id = "sch_hifz1_sabqi",
            classId = "class_hifz_1",
            className = "Hifz Halaqah 1 (Advanced)",
            dayOfWeek = "Mon - Sat",
            startTime = "08:45 AM",
            endTime = "10:30 AM",
            subjectOrHalaqah = "Sabqi (Recent Revision)",
            teacherName = "Qari Muhammad Abdullah"
        )
        val sch3 = ScheduleItem(
            id = "sch_hifz1_manzil",
            classId = "class_hifz_1",
            className = "Hifz Halaqah 1 (Advanced)",
            dayOfWeek = "Mon - Sat",
            startTime = "10:45 AM",
            endTime = "12:00 PM",
            subjectOrHalaqah = "Manzil / Daur (Older Memorization)",
            teacherName = "Qari Muhammad Abdullah"
        )
        scheduleDao.insertSchedules(listOf(sch1, sch2, sch3))
    }

    // --- Seed Initial Data if empty (Local-only / Unit Test mode) ---
    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (classDao.getAllClasses().isNotEmpty()) {
            ensureOfflineFallbackAccounts()
            return@withContext
        }

        // 1. Classes
        val hifzClass1 = AcademyClass(
            name = "Hifz Halaqah 1 (Advanced)",
            section = "Morning",
            roomNumber = "Halaqah Room A",
            capacity = 15,
            scheduleInfo = "Mon-Sat: 07:00 AM - 12:00 PM"
        )
        val hifzClass2 = AcademyClass(
            name = "Hifz Halaqah 2 (Intermediate)",
            section = "Morning",
            roomNumber = "Halaqah Room B",
            capacity = 15,
            scheduleInfo = "Mon-Sat: 07:00 AM - 12:00 PM"
        )
        val nazraClass = AcademyClass(
            name = "Nazra & Tajweed Foundation",
            section = "Afternoon",
            roomNumber = "Class 101",
            capacity = 25,
            scheduleInfo = "Mon-Fri: 02:30 PM - 05:00 PM"
        )
        classDao.insertClasses(listOf(hifzClass1, hifzClass2, nazraClass))

        // 2. Teachers
        val teacher1 = Teacher(
            fullName = "Qari Muhammad Abdullah",
            contactNumber = "+92 301 2345678",
            email = "abdullah@hafizquranacademy.edu",
            address = "Lahore Cantt",
            assignedClasses = "${hifzClass1.name}, ${hifzClass2.name}",
            assignedClassIds = "${hifzClass1.id},${hifzClass2.id}",
            joiningDate = "2023-01-15",
            notes = "Lead Senior Qari, 10 Qira'at certified, 15+ years experience"
        )
        val teacher2 = Teacher(
            fullName = "Hafiz Usman Tariq",
            contactNumber = "+92 302 3456789",
            email = "usman@hafizquranacademy.edu",
            address = "Johar Town, Lahore",
            assignedClasses = nazraClass.name,
            assignedClassIds = nazraClass.id,
            joiningDate = "2024-03-01",
            notes = "Specialist in Tajweed rules & Makharij for beginners"
        )
        teacherDao.insertTeachers(listOf(teacher1, teacher2))

        classDao.updateClass(hifzClass1.copy(assignedTeacherId = teacher1.id, assignedTeacherName = teacher1.fullName))
        classDao.updateClass(hifzClass2.copy(assignedTeacherId = teacher1.id, assignedTeacherName = teacher1.fullName))
        classDao.updateClass(nazraClass.copy(assignedTeacherId = teacher2.id, assignedTeacherName = teacher2.fullName))

        // 3. Students
        val s1 = Student(
            admissionNumber = "HQA-26-0101",
            fullName = "Muhammad Bilal Farooq",
            guardianName = "Farooq Ahmed",
            dateOfBirth = "2013-05-14",
            admissionDate = "2025-01-10",
            gender = "Male",
            contactNumber = "03004455667",
            address = "Model Town Block C, Lahore",
            classId = hifzClass1.id,
            className = hifzClass1.name,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            quranLevel = "Hifz (15 Juz Completed)",
            monthlyFee = 4500.0,
            feeCategory = "Regular",
            notes = "Excellent voice, preparing for annual Huffaz graduation"
        )

        val s2 = Student(
            admissionNumber = "HQA-26-0102",
            fullName = "Zayd Bin Asad",
            guardianName = "Asadullah Khan",
            dateOfBirth = "2014-08-20",
            admissionDate = "2025-02-01",
            gender = "Male",
            contactNumber = "03128899001",
            address = "Gulberg III, Lahore",
            classId = hifzClass2.id,
            className = hifzClass2.name,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            quranLevel = "Hifz (8 Juz Completed)",
            monthlyFee = 4500.0,
            feeCategory = "Need-Based",
            isFsEligible = true,
            fsStatus = "Approved",
            notes = "Fee Sabilillah approved beneficiary"
        )

        val s3 = Student(
            admissionNumber = "HQA-26-0103",
            fullName = "Hamza Noor",
            guardianName = "Farooq Ahmed",
            dateOfBirth = "2015-11-12",
            admissionDate = "2025-03-15",
            gender = "Male",
            contactNumber = "03004455667",
            address = "Model Town Block C, Lahore",
            classId = nazraClass.id,
            className = nazraClass.name,
            teacherId = teacher2.id,
            teacherName = teacher2.fullName,
            quranLevel = "Nazra with Tajweed",
            monthlyFee = 3500.0,
            feeCategory = "Sibling Discount",
            notes = "Brother of Bilal in Hifz section"
        )

        val s4 = Student(
            admissionNumber = "HQA-26-0104",
            fullName = "Ahmad Raza",
            guardianName = "Raza Ullah",
            dateOfBirth = "2012-04-05",
            admissionDate = "2024-09-01",
            gender = "Male",
            contactNumber = "03217788990",
            address = "Township, Lahore",
            classId = hifzClass1.id,
            className = hifzClass1.name,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            quranLevel = "Hifz (28 Juz Completed)",
            monthlyFee = 4500.0,
            feeCategory = "Regular",
            notes = "Completing Holy Quran memorization next month inshaAllah"
        )

        studentDao.insertStudents(listOf(s1, s2, s3, s4))

        // 4. Role-Isolated Portal Credentials (Username & Password controlled ONLY by Admin)
        val adminUser = UserAccount(
            name = "Nazim-e-Aala (Admin)",
            username = "admin",
            password = "Admin@123",
            email = "admin@hafizquranacademy.edu",
            role = UserRole.ADMIN,
            phone = "03707304820"
        )
        val teacherUser1 = UserAccount(
            name = teacher1.fullName,
            username = "qari.abdullah",
            password = "Tchr@101",
            email = teacher1.email,
            role = UserRole.TEACHER,
            phone = teacher1.contactNumber,
            teacherId = teacher1.id,
            assignedClassIds = "${hifzClass1.id},${hifzClass2.id}"
        )
        val teacherUser2 = UserAccount(
            name = teacher2.fullName,
            username = "hafiz.usman",
            password = "Tchr@102",
            email = teacher2.email,
            role = UserRole.TEACHER,
            phone = teacher2.contactNumber,
            teacherId = teacher2.id,
            assignedClassIds = nazraClass.id
        )
        val parentUser1 = UserAccount(
            name = "Farooq Ahmed (Parent)",
            username = "p.farooq",
            password = "Prnt@101",
            role = UserRole.PARENT,
            phone = s1.contactNumber,
            linkedStudentIds = "${s1.id},${s3.id}"
        )
        val parentUser2 = UserAccount(
            name = "Asadullah Khan (Parent)",
            username = "p.asad",
            password = "Prnt@102",
            role = UserRole.PARENT,
            phone = s2.contactNumber,
            linkedStudentIds = s2.id
        )
        val parentUser3 = UserAccount(
            name = "Raza Ullah (Parent)",
            username = "p.raza",
            password = "Prnt@104",
            role = UserRole.PARENT,
            phone = s4.contactNumber,
            linkedStudentIds = s4.id
        )
        userDao.insertUsers(listOf(adminUser, teacherUser1, teacherUser2, parentUser1, parentUser2, parentUser3))

        // 5. Fee Sabilillah record for s2
        val fsRecord = FeeSabilillahRecord(
            studentId = s2.id,
            studentName = s2.fullName,
            admissionNumber = s2.admissionNumber,
            className = s2.className,
            category = "Deserving Student",
            assistanceType = AssistanceType.FULL,
            approvedAmount = s2.monthlyFee,
            effectiveStartDate = "2026-01-01",
            approvalStatus = ApprovalStatus.APPROVED,
            approverName = "Admin Council",
            approvalDate = "2026-01-05",
            confidentialRemarks = "Family verified by Zakat & Social Committee. 100% Fee waived under Academy Waqf."
        )
        feeSabilillahDao.insertFsRecord(fsRecord)

        // 6. Recent Quran Progress Records
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val p1 = QuranProgressRecord(
            date = today,
            studentId = s1.id,
            studentName = s1.fullName,
            admissionNumber = s1.admissionNumber,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            surahName = "Surah Maryam",
            surahNumber = 19,
            juzNumber = 16,
            sabaqAyatStart = 1,
            sabaqAyatEnd = 25,
            sabaqRating = QuranProgressRating.EXCELLENT,
            sabqiSummary = "Surah Al-Kahf (Ayat 75-110)",
            manzilSummary = "Juz 14 Complete",
            mistakesCount = 1,
            teacherRemarks = "MashaAllah melodious recitation with strict adherence to Madd and Ghunnah rules.",
            nextTarget = "Surah Maryam Ayat 26-50"
        )

        val p2 = QuranProgressRecord(
            date = today,
            studentId = s2.id,
            studentName = s2.fullName,
            admissionNumber = s2.admissionNumber,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            surahName = "Surah Al-An'am",
            surahNumber = 6,
            juzNumber = 8,
            sabaqAyatStart = 40,
            sabaqAyatEnd = 58,
            sabaqRating = QuranProgressRating.GOOD,
            sabqiSummary = "Surah Al-An'am (Ayat 1-39)",
            manzilSummary = "Juz 7 Quarter 2",
            mistakesCount = 3,
            teacherRemarks = "Good effort. Needs attention on Ikhfaa pronunciation in Sabqi.",
            nextTarget = "Surah Al-An'am Ayat 59-73"
        )
        quranProgressDao.insertProgressList(listOf(p1, p2))

        // 7. Today's Attendance
        val att1 = AttendanceRecord(
            date = today,
            classId = hifzClass1.id,
            className = hifzClass1.name,
            studentId = s1.id,
            studentName = s1.fullName,
            admissionNumber = s1.admissionNumber,
            status = AttendanceStatus.PRESENT,
            markedByTeacherId = teacher1.id
        )
        val att2 = AttendanceRecord(
            date = today,
            classId = hifzClass1.id,
            className = hifzClass1.name,
            studentId = s4.id,
            studentName = s4.fullName,
            admissionNumber = s4.admissionNumber,
            status = AttendanceStatus.PRESENT,
            markedByTeacherId = teacher1.id
        )
        val att3 = AttendanceRecord(
            date = today,
            classId = hifzClass2.id,
            className = hifzClass2.name,
            studentId = s2.id,
            studentName = s2.fullName,
            admissionNumber = s2.admissionNumber,
            status = AttendanceStatus.PRESENT,
            markedByTeacherId = teacher1.id
        )
        attendanceDao.insertAttendanceRecords(listOf(att1, att2, att3))

        // 8. Challans for Current Month
        val currentMonth = SimpleDateFormat("MMMM", Locale.US).format(Date())
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val dueDate = SimpleDateFormat("yyyy-MM-10", Locale.US).format(Date())

        val ch1 = FeeChallan(
            challanNumber = "HQA-$currentYear-10-0101-789",
            studentId = s1.id,
            admissionNumber = s1.admissionNumber,
            studentName = s1.fullName,
            classId = s1.classId,
            className = s1.className,
            billingMonth = currentMonth,
            billingYear = currentYear,
            issueDate = today,
            dueDate = dueDate,
            monthlyTuitionFee = s1.monthlyFee,
            additionalCharges = 200.0,
            discountAmount = 0.0,
            fsAssistanceAmount = 0.0,
            previousBalance = 0.0,
            totalPayable = 4700.0,
            amountPaid = 0.0,
            remainingBalance = 4700.0,
            status = ChallanStatus.UNPAID
        )

        val ch2 = FeeChallan(
            challanNumber = "HQA-$currentYear-10-0102-456",
            studentId = s2.id,
            admissionNumber = s2.admissionNumber,
            studentName = s2.fullName,
            classId = s2.classId,
            className = s2.className,
            billingMonth = currentMonth,
            billingYear = currentYear,
            issueDate = today,
            dueDate = dueDate,
            monthlyTuitionFee = s2.monthlyFee,
            additionalCharges = 0.0,
            discountAmount = 0.0,
            fsAssistanceAmount = s2.monthlyFee,
            previousBalance = 0.0,
            totalPayable = 0.0,
            amountPaid = 0.0,
            remainingBalance = 0.0,
            status = ChallanStatus.PAID,
            remarks = "100% Fee Sabilillah (FS) Approved"
        )

        val ch4 = FeeChallan(
            challanNumber = "HQA-$currentYear-10-0104-332",
            studentId = s4.id,
            admissionNumber = s4.admissionNumber,
            studentName = s4.fullName,
            classId = s4.classId,
            className = s4.className,
            billingMonth = currentMonth,
            billingYear = currentYear,
            issueDate = today,
            dueDate = dueDate,
            monthlyTuitionFee = s4.monthlyFee,
            additionalCharges = 0.0,
            discountAmount = 0.0,
            fsAssistanceAmount = 0.0,
            previousBalance = 0.0,
            totalPayable = 4500.0,
            amountPaid = 4500.0,
            remainingBalance = 0.0,
            status = ChallanStatus.PAID,
            paymentDate = today,
            paymentMethod = "JazzCash (03707304820)",
            transactionRef = "TID-8841209341"
        )
        feeChallanDao.insertChallans(listOf(ch1, ch2, ch4))

        val payment1 = FeePayment(
            challanId = ch4.id,
            challanNumber = ch4.challanNumber,
            studentId = s4.id,
            studentName = s4.fullName,
            amount = 4500.0,
            paymentDate = today,
            paymentMethod = "JazzCash (03707304820)",
            receiptNumber = "TID-8841209341",
            receivedBy = "Online JazzCash Transfer",
            remarks = "Online QR payment verified for $currentMonth"
        )
        feePaymentDao.insertPayment(payment1)

        // 9. Announcements
        val ann1 = Announcement(
            title = "Online Fee Payment via JazzCash & EasyPaisa QR",
            content = "Parents can now pay monthly fee challans online by scanning the QR code printed on the challan via JazzCash (03707304820), EasyPaisa (03493895409), or any Banking App (Raast).",
            priority = "High",
            date = today
        )
        val ann2 = Announcement(
            title = "Friday Halaqah Schedule & Timings",
            content = "Please note that on Fridays, all morning classes will conclude by 11:30 AM to allow students and teachers to prepare for Jumu'ah prayer.",
            priority = "Normal",
            date = today
        )
        announcementDao.insertAnnouncements(listOf(ann1, ann2))

        // 10. Schedules
        val sch1 = ScheduleItem(
            classId = hifzClass1.id,
            className = hifzClass1.name,
            dayOfWeek = "Mon - Sat",
            startTime = "07:00 AM",
            endTime = "08:30 AM",
            subjectOrHalaqah = "Sabaq (New Lesson Recitation)",
            teacherName = teacher1.fullName
        )
        val sch2 = ScheduleItem(
            classId = hifzClass1.id,
            className = hifzClass1.name,
            dayOfWeek = "Mon - Sat",
            startTime = "08:45 AM",
            endTime = "10:30 AM",
            subjectOrHalaqah = "Sabqi (Recent Revision)",
            teacherName = teacher1.fullName
        )
        val sch3 = ScheduleItem(
            classId = hifzClass1.id,
            className = hifzClass1.name,
            dayOfWeek = "Mon - Sat",
            startTime = "10:45 AM",
            endTime = "12:00 PM",
            subjectOrHalaqah = "Manzil / Daur (Older Memorization)",
            teacherName = teacher1.fullName
        )
        scheduleDao.insertSchedules(listOf(sch1, sch2, sch3))

        // 11. Sample Exams & Marks (Local/Test Fallback)
        val ex1 = AcademyExam(
            id = "exm_local_test_1",
            title = "Monthly Tajweed & Sabaq Quiz",
            examType = ExamType.TEST,
            subjectName = "Hifz Sabaq & Tajweed Rules",
            classId = hifzClass1.id,
            className = hifzClass1.name,
            academicTerm = "2026-2027",
            examDate = today,
            totalMarks = 50.0,
            passingMarks = 20.0,
            instructions = "Assess daily Sabaq fluency and Tajweed Makharij.",
            createdByAdminName = "Nazim-e-Aala"
        )
        val ex2 = AcademyExam(
            id = "exm_local_mid_1",
            title = "Mid-Term Hifz Evaluation 2026",
            examType = ExamType.MID_EXAM,
            subjectName = "5 Juz Sabqi & Manzil Examination",
            classId = hifzClass1.id,
            className = hifzClass1.name,
            academicTerm = "2026-2027",
            examDate = today,
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Comprehensive mid-term oral examination.",
            createdByAdminName = "Nazim-e-Aala"
        )
        examDao.insertExams(listOf(ex1, ex2))

        val mk1 = ExamMarkRecord(
            id = "mark_${ex1.id}_${s1.id}",
            examId = ex1.id,
            examTitle = ex1.title,
            examType = ex1.examType,
            subjectName = ex1.subjectName,
            examDate = ex1.examDate,
            academicTerm = ex1.academicTerm,
            classId = hifzClass1.id,
            className = hifzClass1.name,
            studentId = s1.id,
            studentName = s1.fullName,
            admissionNumber = s1.admissionNumber,
            obtainedMarks = 47.0,
            totalMarks = ex1.totalMarks,
            passingMarks = ex1.passingMarks,
            grade = ExamGradeHelper.computeGrade(47.0, ex1.totalMarks, ex1.passingMarks, false),
            isAbsent = false,
            remarks = "MashaAllah excellent recitation.",
            gradedByTeacherId = teacher1.id,
            gradedByTeacherName = teacher1.fullName
        )
        val mk2 = ExamMarkRecord(
            id = "mark_${ex2.id}_${s1.id}",
            examId = ex2.id,
            examTitle = ex2.title,
            examType = ex2.examType,
            subjectName = ex2.subjectName,
            examDate = ex2.examDate,
            academicTerm = ex2.academicTerm,
            classId = hifzClass1.id,
            className = hifzClass1.name,
            studentId = s1.id,
            studentName = s1.fullName,
            admissionNumber = s1.admissionNumber,
            obtainedMarks = 92.0,
            totalMarks = ex2.totalMarks,
            passingMarks = ex2.passingMarks,
            grade = ExamGradeHelper.computeGrade(92.0, ex2.totalMarks, ex2.passingMarks, false),
            isAbsent = false,
            remarks = "Outstanding memorization stability.",
            gradedByTeacherId = teacher1.id,
            gradedByTeacherName = teacher1.fullName
        )
        examMarkDao.insertMarks(listOf(mk1, mk2))

        // 12. Sample Online Classes
        val oc1 = OnlineClassSession(
            id = "oc_local_hifz_1",
            title = "Morning Hifz Sabaq & Tajweed Live Halaqah",
            classId = hifzClass1.id,
            className = hifzClass1.name,
            teacherId = teacher1.id,
            teacherName = teacher1.fullName,
            platform = OnlineClassPlatform.IN_APP_LIVE,
            meetingLink = "https://live.hafizquranacademy.edu/room/oc_local_hifz_1",
            meetingCode = "HQA-HIFZ1",
            scheduledDate = today,
            startTime = "08:00 AM",
            endTime = "09:30 AM",
            topicDescription = "Built-in Live Studio: Sabaq hearing, Sabaq Spotlight & Interactive Chalkboard.",
            status = OnlineClassStatus.SCHEDULED,
            createdByRole = "ADMIN",
            createdByName = "Nazim-e-Aala"
        )
        val oc2 = OnlineClassSession(
            id = "oc_local_nazra_1",
            title = "Madni Qaida & Nazra Live Session",
            classId = nazraClass.id,
            className = nazraClass.name,
            teacherId = teacher2.id,
            teacherName = teacher2.fullName,
            platform = OnlineClassPlatform.ZOOM,
            meetingLink = "https://zoom.us/j/92302345678",
            meetingCode = "923 0234 5678",
            scheduledDate = today,
            startTime = "03:00 PM",
            endTime = "04:15 PM",
            topicDescription = "Tajweed pronunciation drill & Masnoon Duas.",
            status = OnlineClassStatus.SCHEDULED,
            createdByRole = "ADMIN",
            createdByName = "Nazim-e-Aala"
        )
        onlineClassDao.insertOnlineClasses(listOf(oc1, oc2))
        ensureDefaultBranchesAndCoursesIfEmpty(syncToCloud = false)
    }

    // --- Section 5, 19, 14, 4, 12, 17, 18, 20: Courses, Branches, Schedules, Teacher Attendance, Hifaz, Homework, Recitations, Logs, Reports, Backup ---

    suspend fun ensureDefaultBranchesAndCoursesIfEmpty(syncToCloud: Boolean = true) = withContext(Dispatchers.IO) {
        val adminUid = if (syncToCloud) resolveAdminUidOrNull() else null
        if (branchDao.getAllBranches().isEmpty()) {
            val mainBranch = AcademyBranch(
                id = "branch_main_campus",
                name = "Main Campus",
                code = "MAIN",
                address = settings.address,
                phone = settings.phone,
                inChargeName = settings.authorizedSignatory,
                isMainBranch = true,
                isActive = true
            )
            branchDao.insertBranch(mainBranch)
            if (syncToCloud && activePortalRole == UserRole.ADMIN && adminUid != null) {
                runCatching {
                    runCloudMutationOrQueue("BRANCH", mainBranch.id, "UPSERT") { uid ->
                        cloudRepo?.upsertBranchCloud(mainBranch, adminUid ?: uid)
                    }
                }
            }
        }
        if (courseDao.getAllCourses().isEmpty()) {
            val defaultCourses = listOf(
                AcademyCourse(
                    id = "course_nazra_tajweed",
                    name = "Nazra With Tajweed",
                    description = "Complete Quran Nazra recitation with Makharij and Tajweed rules.",
                    durationMonths = 12,
                    courseFee = 3500.0
                ),
                AcademyCourse(
                    id = "course_hifz_ul_quran",
                    name = "Hifz",
                    description = "Complete 30 Para Hifz-ul-Quran with daily Sabaq, Sabqi & Manzil.",
                    durationMonths = 36,
                    courseFee = 4500.0
                ),
                AcademyCourse(
                    id = "course_madni_qaida",
                    name = "Madni Qaida & Duas",
                    description = "Foundation Arabic alphabet, Harakaat, Masnoon Duas & Namaz.",
                    durationMonths = 6,
                    courseFee = 3000.0
                )
            )
            courseDao.insertCourses(defaultCourses)
            if (syncToCloud && activePortalRole == UserRole.ADMIN && adminUid != null) {
                defaultCourses.forEach { c ->
                    runCatching {
                        runCloudMutationOrQueue("COURSE", c.id, "UPSERT") { uid ->
                            cloudRepo?.upsertCourseCloud(c, adminUid ?: uid)
                        }
                    }
                }
            }
        }
    }

    suspend fun saveCourse(
        existingId: String? = null,
        name: String,
        description: String,
        durationMonths: Int,
        courseFee: Double,
        assignedTeacherId: String = "",
        isActive: Boolean = true
    ): Result<AcademyCourse> = withContext(Dispatchers.IO) {
        try {
            val cleanName = name.trim()
            if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Course name is required."))
            val teacher = if (assignedTeacherId.isNotBlank()) teacherDao.getTeacherById(assignedTeacherId) else null
            val existing = existingId?.let { courseDao.getCourseById(it) }
            val course = AcademyCourse(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("crs_${UUID.randomUUID().toString().take(12)}"),
                name = cleanName,
                description = description.trim(),
                durationMonths = durationMonths.coerceIn(1, 120),
                courseFee = courseFee.coerceIn(0.0, 500000.0),
                assignedTeacherId = teacher?.id ?: "",
                assignedTeacherName = teacher?.fullName ?: "",
                isActive = isActive,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("COURSE", course.id, "UPSERT") { uid ->
                cloudRepo?.upsertCourseCloud(course, adminUid ?: uid)
            }
            courseDao.insertCourse(course)
            logActivity(if (existing == null) "CREATE" else "UPDATE", "Course: ${course.name}", "Fee Rs. ${course.courseFee.toInt()}, ${course.durationMonths}m")
            Result.success(course)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = courseDao.getCourseById(courseId)
                ?: return@withContext Result.failure(IllegalArgumentException("Course not found."))
            runCloudMutationOrQueue("COURSE", existing.id, "DELETE") {
                cloudRepo?.deleteCourseCloud(existing.id)
            }
            courseDao.deleteCourseById(existing.id)
            logActivity("DELETE", "Course: ${existing.name}", "Removed course record")
            Result.success(existing.name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBranch(
        existingId: String? = null,
        name: String,
        code: String,
        address: String,
        phone: String,
        inChargeName: String,
        isMainBranch: Boolean,
        isActive: Boolean = true
    ): Result<AcademyBranch> = withContext(Dispatchers.IO) {
        try {
            val cleanName = name.trim()
            if (cleanName.isBlank()) return@withContext Result.failure(IllegalArgumentException("Branch name is required."))
            val existing = existingId?.let { branchDao.getBranchById(it) }
            val branch = AcademyBranch(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("br_${UUID.randomUUID().toString().take(12)}"),
                name = cleanName,
                code = code.trim().uppercase(Locale.US).ifBlank { cleanName.take(4).uppercase(Locale.US) },
                address = address.trim(),
                phone = phone.trim(),
                inChargeName = inChargeName.trim(),
                isMainBranch = isMainBranch,
                isActive = isActive,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("BRANCH", branch.id, "UPSERT") { uid ->
                cloudRepo?.upsertBranchCloud(branch, adminUid ?: uid)
            }
            branchDao.insertBranch(branch)
            logActivity(if (existing == null) "CREATE" else "UPDATE", "Branch: ${branch.name}", "Code ${branch.code}")
            Result.success(branch)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteBranch(branchId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = branchDao.getBranchById(branchId)
                ?: return@withContext Result.failure(IllegalArgumentException("Branch not found."))
            runCloudMutationOrQueue("BRANCH", existing.id, "DELETE") {
                cloudRepo?.deleteBranchCloud(existing.id)
            }
            branchDao.deleteBranchById(existing.id)
            logActivity("DELETE", "Branch: ${existing.name}", "Removed branch")
            Result.success(existing.name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveSchedule(
        existingId: String? = null,
        classId: String,
        dayOfWeek: String,
        startTime: String,
        endTime: String,
        subjectOrHalaqah: String,
        teacherId: String = "",
        teacherName: String = "",
        isRescheduled: Boolean = false,
        rescheduleNote: String = ""
    ): Result<ScheduleItem> = withContext(Dispatchers.IO) {
        try {
            val cls = classDao.getClassById(classId)
                ?: return@withContext Result.failure(IllegalArgumentException("Please select a valid class."))
            if (subjectOrHalaqah.trim().isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Subject or Halaqah title is required."))
            }
            val existing = existingId?.let { scheduleDao.getScheduleById(it) }
            val resolvedTeacherId = teacherId.ifBlank { cls.assignedTeacherId }
            val resolvedTeacherName = teacherName.ifBlank { cls.assignedTeacherName }
            val item = ScheduleItem(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("sch_${UUID.randomUUID().toString().take(12)}"),
                classId = cls.id,
                className = cls.name,
                dayOfWeek = dayOfWeek.trim().ifBlank { "Mon - Sat" },
                startTime = startTime.trim().ifBlank { "07:30 AM" },
                endTime = endTime.trim().ifBlank { "09:30 AM" },
                subjectOrHalaqah = subjectOrHalaqah.trim(),
                teacherName = resolvedTeacherName,
                teacherId = resolvedTeacherId,
                isRescheduled = isRescheduled,
                rescheduleNote = rescheduleNote.trim(),
                updatedAt = System.currentTimeMillis()
            )
            val payload = JSONObject().put("actorRole", activePortalRole.name).toString()
            runCloudMutationOrQueue("SCHEDULE", item.id, "UPSERT", payload) { uid ->
                cloudRepo?.upsertScheduleCloud(item, uid, activePortalRole)
            }
            scheduleDao.insertSchedule(item)
            if (isRescheduled) {
                emitNotification(
                    title = "Class Rescheduled • ${cls.name}",
                    message = "${item.subjectOrHalaqah} moved to ${item.dayOfWeek} (${item.startTime} - ${item.endTime}). ${item.rescheduleNote}".trim(),
                    category = NotificationCategory.GENERAL,
                    targetRoles = "ADMIN,TEACHER,PARENT",
                    targetClassId = cls.id,
                    targetTeacherId = resolvedTeacherId
                )
            }
            logActivity(if (isRescheduled) "RESCHEDULE" else "SCHEDULE", "Timetable: ${cls.name}", "${item.subjectOrHalaqah} (${item.dayOfWeek} ${item.startTime}-${item.endTime})")
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(scheduleId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = scheduleDao.getScheduleById(scheduleId)
                ?: return@withContext Result.failure(IllegalArgumentException("Schedule item not found."))
            runCloudMutationOrQueue("SCHEDULE", existing.id, "DELETE") {
                cloudRepo?.deleteScheduleCloud(existing.id)
            }
            scheduleDao.deleteScheduleById(existing.id)
            logActivity("DELETE", "Timetable: ${existing.subjectOrHalaqah}", "Removed slot from ${existing.className}")
            Result.success(existing.subjectOrHalaqah)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveTeacherAttendance(
        teacherId: String,
        date: String,
        status: AttendanceStatus,
        remarks: String,
        markedByName: String = activeActorName
    ): Result<TeacherAttendanceRecord> = withContext(Dispatchers.IO) {
        try {
            val teacher = teacherDao.getTeacherById(teacherId)
                ?: return@withContext Result.failure(IllegalArgumentException("Teacher not found."))
            val cleanDate = date.trim().ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
            val existing = teacherAttendanceDao.getByTeacherAndDate(teacher.id, cleanDate)
            val record = TeacherAttendanceRecord(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("tatt_${teacher.id}_${cleanDate}"),
                date = cleanDate,
                teacherId = teacher.id,
                teacherName = teacher.fullName,
                status = status,
                remarks = remarks.trim(),
                markedByName = markedByName.ifBlank { "Administration" },
                timestamp = System.currentTimeMillis()
            )
            val adminUid = resolveAdminUidOrNull()
            runCloudMutationOrQueue("TEACHER_ATTENDANCE", record.id, "UPSERT") { uid ->
                cloudRepo?.upsertTeacherAttendanceCloud(record, adminUid ?: uid)
            }
            teacherAttendanceDao.insertRecord(record)
            logActivity("TEACHER_ATTENDANCE", teacher.fullName, "$cleanDate marked ${status.name}")
            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveDigitalHomework(
        existingId: String? = null,
        title: String,
        description: String,
        homeworkType: String,
        classId: String,
        dueDate: String,
        teacherFeedback: String = "",
        status: String = "ASSIGNED"
    ): Result<DigitalHomework> = withContext(Dispatchers.IO) {
        try {
            if (title.trim().isBlank()) return@withContext Result.failure(IllegalArgumentException("Homework title is required."))
            val cls = classDao.getClassById(classId)
                ?: return@withContext Result.failure(IllegalArgumentException("Please select a valid class."))
            val existing = existingId?.let { digitalHomeworkDao.getHomeworkById(it) }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val hw = DigitalHomework(
                id = existing?.id ?: FirestoreCloudMappers.sanitizeId("hw_${UUID.randomUUID().toString().take(12)}"),
                title = title.trim(),
                description = description.trim().ifBlank { title.trim() },
                homeworkType = homeworkType.trim().ifBlank { "Quran Sabaq / Tajweed" },
                classId = cls.id,
                className = cls.name,
                teacherId = existing?.teacherId?.ifBlank { cls.assignedTeacherId } ?: cls.assignedTeacherId,
                teacherName = existing?.teacherName?.ifBlank { cls.assignedTeacherName } ?: cls.assignedTeacherName.ifBlank { activeActorName },
                dueDate = dueDate.trim().ifBlank { today },
                assignedDate = existing?.assignedDate?.ifBlank { today } ?: today,
                status = if (existing == null) "ASSIGNED" else status,
                parentSubmitted = existing?.parentSubmitted ?: false,
                parentSubmissionNote = existing?.parentSubmissionNote ?: "",
                submittedByStudentId = existing?.submittedByStudentId ?: "",
                submittedByStudentName = existing?.submittedByStudentName ?: "",
                teacherFeedback = teacherFeedback.trim(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val payload = JSONObject().put("actorRole", activePortalRole.name).toString()
            runCloudMutationOrQueue("HOMEWORK", hw.id, "UPSERT", payload) { uid ->
                cloudRepo?.upsertDigitalHomeworkCloud(hw, uid, activePortalRole)
            }
            digitalHomeworkDao.insertHomework(hw)
            if (existing == null) {
                emitNotification(
                    title = "New Homework • ${cls.name}",
                    message = "${hw.title} (${hw.homeworkType}) due by ${hw.dueDate}.",
                    category = NotificationCategory.GENERAL,
                    targetRoles = "ADMIN,TEACHER,PARENT",
                    targetClassId = cls.id,
                    targetTeacherId = cls.assignedTeacherId
                )
            }
            logActivity(if (existing == null) "CREATE" else "UPDATE", "Homework: ${hw.title}", "${cls.name} (${hw.status})")
            Result.success(hw)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitHomeworkAsParent(
        homeworkId: String,
        studentId: String,
        note: String
    ): Result<DigitalHomework> = withContext(Dispatchers.IO) {
        try {
            val existing = digitalHomeworkDao.getHomeworkById(homeworkId)
                ?: return@withContext Result.failure(IllegalArgumentException("Homework not found."))
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))
            val payload = JSONObject()
                .put("studentId", student.id)
                .put("studentName", student.fullName)
                .put("note", note.trim())
                .toString()
            runCloudMutationOrQueue("HOMEWORK_SUBMIT", existing.id, "UPDATE", payload) {
                cloudRepo?.submitDigitalHomeworkParentCloud(existing.id, student.id, student.fullName, note.trim())
            }
            val updated = existing.copy(
                status = "SUBMITTED",
                parentSubmitted = true,
                parentSubmissionNote = note.trim(),
                submittedByStudentId = student.id,
                submittedByStudentName = student.fullName,
                updatedAt = System.currentTimeMillis()
            )
            digitalHomeworkDao.insertHomework(updated)
            emitNotification(
                title = "Homework Submitted • ${student.fullName}",
                message = "${student.fullName} submitted '${updated.title}'.",
                category = NotificationCategory.GENERAL,
                targetRoles = "ADMIN,TEACHER",
                targetStudentId = student.id,
                targetClassId = updated.classId,
                targetTeacherId = updated.teacherId
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDigitalHomework(homeworkId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val existing = digitalHomeworkDao.getHomeworkById(homeworkId)
                ?: return@withContext Result.failure(IllegalArgumentException("Homework not found."))
            runCloudMutationOrQueue("HOMEWORK", existing.id, "DELETE") {
                cloudRepo?.deleteDigitalHomeworkCloud(existing.id)
            }
            digitalHomeworkDao.deleteHomeworkById(existing.id)
            Result.success(existing.title)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitRecitation(
        studentId: String,
        surahName: String,
        juzNumber: Int,
        ayatRange: String,
        durationSeconds: Int,
        localAudioPath: String,
        notes: String
    ): Result<QuranRecitationSubmission> = withContext(Dispatchers.IO) {
        try {
            val student = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))
            if (surahName.trim().isBlank()) return@withContext Result.failure(IllegalArgumentException("Surah name is required."))
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val now = System.currentTimeMillis()
            val item = QuranRecitationSubmission(
                id = FirestoreCloudMappers.sanitizeId("rec_${UUID.randomUUID().toString().take(12)}"),
                studentId = student.id,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                classId = student.classId.ifBlank { "unassigned_class" },
                className = student.className.ifBlank { "Halaqah" },
                surahName = surahName.trim(),
                juzNumber = juzNumber.coerceIn(1, 30),
                ayatRange = ayatRange.trim().ifBlank { "1-7" },
                durationSeconds = durationSeconds.coerceIn(0, 3600),
                localAudioPath = localAudioPath.trim(),
                notes = notes.trim(),
                status = "SUBMITTED",
                score = 0.0,
                maxScore = 10.0,
                rating = "GOOD",
                submittedDate = today,
                submittedAt = now,
                reviewedAt = 0L
            )
            val payload = JSONObject().put("actorRole", activePortalRole.name).toString()
            runCloudMutationOrQueue("RECITATION", item.id, "UPSERT", payload) { uid ->
                cloudRepo?.upsertRecitationCloud(item, uid, activePortalRole)
            }
            recitationSubmissionDao.insertRecitation(item)
            emitNotification(
                title = "Tilawat Recording Submitted • ${student.fullName}",
                message = "${student.fullName} recorded ${item.surahName} (Ayat ${item.ayatRange}, ${item.durationSeconds}s) for teacher review.",
                category = NotificationCategory.QURAN_LOG,
                targetRoles = "ADMIN,TEACHER",
                targetStudentId = student.id,
                targetClassId = student.classId,
                targetTeacherId = student.teacherId
            )
            logActivity("RECITATION_SUBMIT", student.fullName, "${item.surahName} Ayat ${item.ayatRange}")
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reviewRecitation(
        recitationId: String,
        score: Double,
        maxScore: Double,
        rating: String,
        teacherFeedback: String,
        reviewedByName: String = activeActorName
    ): Result<QuranRecitationSubmission> = withContext(Dispatchers.IO) {
        try {
            val existing = recitationSubmissionDao.getRecitationById(recitationId)
                ?: return@withContext Result.failure(IllegalArgumentException("Recitation submission not found."))
            val now = System.currentTimeMillis()
            val cleanRating = rating.trim().uppercase(Locale.US)
            val cleanScore = score.coerceIn(0.0, maxScore.coerceAtLeast(1.0))
            val payload = JSONObject()
                .put("score", cleanScore)
                .put("maxScore", maxScore.coerceIn(1.0, 100.0))
                .put("rating", cleanRating)
                .put("teacherFeedback", teacherFeedback.trim())
                .put("reviewedByName", reviewedByName.ifBlank { "Teacher" })
                .put("reviewedAt", now)
                .toString()
            runCloudMutationOrQueue("RECITATION_REVIEW", existing.id, "REVIEW", payload) {
                cloudRepo?.reviewRecitationCloud(
                    recitationId = existing.id,
                    score = cleanScore,
                    maxScore = maxScore.coerceIn(1.0, 100.0),
                    rating = cleanRating,
                    teacherFeedback = teacherFeedback.trim(),
                    reviewedByName = reviewedByName.ifBlank { "Teacher" },
                    reviewedAt = now
                )
            }
            val updated = existing.copy(
                status = "REVIEWED",
                score = cleanScore,
                maxScore = maxScore.coerceIn(1.0, 100.0),
                rating = cleanRating,
                teacherFeedback = teacherFeedback.trim(),
                reviewedByName = reviewedByName.ifBlank { "Teacher" },
                reviewedAt = now
            )
            recitationSubmissionDao.insertRecitation(updated)
            emitNotification(
                title = "Tilawat Reviewed • ${updated.studentName}",
                message = "${updated.surahName}: Score ${updated.score.toInt()}/${updated.maxScore.toInt()} (${updated.rating}) • ${updated.teacherFeedback}".trim(),
                category = NotificationCategory.QURAN_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.studentId,
                targetClassId = updated.classId
            )
            logActivity("RECITATION_REVIEW", updated.studentName, "${updated.surahName} scored ${updated.score}/${updated.maxScore}")
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRecitation(recitationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = recitationSubmissionDao.getRecitationById(recitationId)
                ?: return@withContext Result.failure(IllegalArgumentException("Recitation not found."))
            runCloudMutationOrQueue("RECITATION", existing.id, "DELETE") {
                cloudRepo?.deleteRecitationCloud(existing.id)
            }
            recitationSubmissionDao.deleteRecitationById(existing.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateStudentHifaz(
        studentId: String,
        hifazStartDate: String,
        hifazCompletionDate: String,
        completedParasCsv: String
    ): Result<Student> = withContext(Dispatchers.IO) {
        try {
            val existing = studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student not found."))
            val normalizedCsv = completedParasCsv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..30 }
                .distinct()
                .sorted()
                .joinToString(",")
            val updated = existing.copy(
                hifazStartDate = hifazStartDate.trim(),
                hifazCompletionDate = hifazCompletionDate.trim(),
                completedParasCsv = normalizedCsv,
                updatedAt = System.currentTimeMillis()
            )
            runCloudMutationOrQueue("STUDENT_HIFAZ", updated.id, "UPDATE") {
                cloudRepo?.updateStudentHifazCloud(
                    studentId = updated.id,
                    hifazStartDate = updated.hifazStartDate,
                    hifazCompletionDate = updated.hifazCompletionDate,
                    completedParasCsv = updated.completedParasCsv
                )
            }
            studentDao.updateStudent(updated)
            val paraCount = if (normalizedCsv.isBlank()) 0 else normalizedCsv.split(",").size
            emitNotification(
                title = "Hifaz Progress Updated • ${updated.fullName}",
                message = "$paraCount/30 Paras Completed.${if (updated.hifazCompletionDate.isNotBlank()) " Completion Date: ${updated.hifazCompletionDate}." else ""}",
                category = NotificationCategory.QURAN_LOG,
                targetRoles = "ADMIN,TEACHER,PARENT",
                targetStudentId = updated.id,
                targetClassId = updated.classId,
                targetTeacherId = updated.teacherId
            )
            logActivity("HIFAZ_UPDATE", updated.fullName, "$paraCount/30 Paras updated")
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun changeOwnPassword(
        username: String,
        currentPassword: String,
        newPassword: String,
        cloudProfile: com.example.data.remote.CloudUserProfile?
    ): Result<com.example.data.remote.CloudUserProfile?> = withContext(Dispatchers.IO) {
        try {
            val cleanUser = username.trim()
            val cleanCurr = currentPassword.trim()
            val cleanNew = newPassword.trim()
            if (cleanNew.length < 4) {
                return@withContext Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
            }
            val uid = currentCloudUid()
            val cloud = cloudRepo
            if (cloud != null && uid != null && cloudProfile != null) {
                if (!isCloudNetworkAvailable()) {
                    return@withContext Result.failure(IllegalStateException("Internet connection is required to change your cloud password."))
                }
                val res = cloud.changeOwnPasswordCloud(uid, cleanUser, cleanCurr, cleanNew, cloudProfile)
                if (res.isFailure) {
                    return@withContext Result.failure(res.exceptionOrNull() ?: IllegalStateException("Password change failed."))
                }
                val updatedProfile = res.getOrThrow()
                userDao.getUserByUsername(cleanUser)?.let { localAcc ->
                    userDao.insertUser(localAcc.copy(password = cleanNew))
                }
                logActivity("PASSWORD_CHANGE", cleanUser, "Portal user rotated own password", updatedProfile.displayName, updatedProfile.role.name)
                return@withContext Result.success(updatedProfile)
            }

            // Local/Unit-test fallback
            val localUser = userDao.getUserByLoginId(cleanUser)
                ?: return@withContext Result.failure(IllegalArgumentException("Account '$cleanUser' not found."))
            if (localUser.password.trim() != cleanCurr) {
                return@withContext Result.failure(IllegalArgumentException("Current password is incorrect."))
            }
            userDao.updateUser(localUser.copy(password = cleanNew))
            logActivity("PASSWORD_CHANGE", cleanUser, "Password changed locally", localUser.name, localUser.role.name)
            Result.success(null)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logActivity(
        actionType: String,
        targetEntity: String,
        details: String,
        actorNameOverride: String = activeActorName,
        actorRoleOverride: String = activePortalRole.name
    ) = withContext(Dispatchers.IO) {
        val log = ActivityLogRecord(
            id = FirestoreCloudMappers.sanitizeId("log_${UUID.randomUUID().toString().take(12)}"),
            actorName = actorNameOverride.trim().ifBlank { "Portal User" },
            actorRole = actorRoleOverride.trim().ifBlank { "ADMIN" },
            actionType = actionType.trim().ifBlank { "UPDATE" },
            targetEntity = targetEntity.trim().ifBlank { "ACADEMY" },
            details = details.trim(),
            timestamp = System.currentTimeMillis()
        )
        runCatching { activityLogDao.insertLog(log) }
        runCatching {
            runCloudMutationOrQueue("ACTIVITY_LOG", log.id, "UPSERT") { uid ->
                cloudRepo?.appendActivityLogCloud(log, uid)
            }
        }
    }

    suspend fun deleteActivityLog(logId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            runCloudMutationOrQueue("ACTIVITY_LOG", logId, "DELETE") {
                cloudRepo?.deleteActivityLogCloud(logId)
            }
            activityLogDao.deleteLogById(logId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportReportCsv(reportType: String): String = withContext(Dispatchers.IO) {
        fun esc(v: Any?): String {
            val s = v?.toString().orEmpty().replace("\"", "\"\"")
            return "\"$s\""
        }
        val students = studentDao.getAllStudents()
        val teachers = teacherDao.getAllTeachers()
        val attendance = attendanceDao.getAllAttendance()
        val progress = quranProgressDao.getAllProgress()
        val challans = feeChallanDao.getAllChallans()
        val payments = feePaymentDao.getAllPayments()
        val courses = courseDao.getAllCourses()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val monthPrefix = today.take(7)

        when (reportType.uppercase(Locale.US)) {
            "DAILY_ATTENDANCE" -> buildString {
                appendLine("Date,RollNo,Student,Class,Status,Remarks")
                attendance.filter { it.date == today }.forEach {
                    appendLine(listOf(it.date, it.admissionNumber, it.studentName, it.className, it.status.name, it.remarks).joinToString(",") { c -> esc(c) })
                }
            }
            "MONTHLY_ATTENDANCE" -> buildString {
                appendLine("RollNo,Student,Class,Present,Absent,Leave,Late,AttendancePercent")
                val monthAtt = attendance.filter { it.date.startsWith(monthPrefix) }
                students.forEach { st ->
                    val recs = monthAtt.filter { it.studentId == st.id }
                    val p = recs.count { it.status == AttendanceStatus.PRESENT }
                    val a = recs.count { it.status == AttendanceStatus.ABSENT }
                    val l = recs.count { it.status == AttendanceStatus.LEAVE }
                    val lt = recs.count { it.status == AttendanceStatus.LATE }
                    val pct = if (recs.isNotEmpty()) ((p + lt) * 100.0 / recs.size).toInt() else 0
                    appendLine(listOf(st.admissionNumber, st.fullName, st.className, p, a, l, lt, "$pct%").joinToString(",") { c -> esc(c) })
                }
            }
            "STUDENT_PROGRESS" -> buildString {
                appendLine("Date,RollNo,Student,Juz,Surah,Ayat,Rating,Completed,Mistakes,Remarks")
                progress.forEach { r ->
                    appendLine(listOf(r.date, r.admissionNumber, r.studentName, r.juzNumber, r.surahName, "${r.sabaqAyatStart}-${r.sabaqAyatEnd}", r.sabaqRating.name, r.isLessonCompleted, r.mistakesCount, r.teacherRemarks).joinToString(",") { c -> esc(c) })
                }
            }
            "TEACHER_PERFORMANCE" -> buildString {
                appendLine("Teacher,Classes,TotalStudents,AttendanceLogsCount,QuranLogsCount,TeacherPresentDays")
                val tAtt = teacherAttendanceDao.getAllTeacherAttendance()
                teachers.forEach { t ->
                    val studCount = students.count { it.teacherId == t.id }
                    val qCount = progress.count { it.teacherId == t.id }
                    val aCount = attendance.count { it.markedByTeacherId == t.id }
                    val pDays = tAtt.count { it.teacherId == t.id && it.status == AttendanceStatus.PRESENT }
                    appendLine(listOf(t.fullName, t.assignedClasses, studCount, aCount, qCount, pDays).joinToString(",") { c -> esc(c) })
                }
            }
            "MONTHLY_FEE" -> buildString {
                appendLine("ReceiptNo,ChallanNo,Student,PaymentDate,Method,AmountPKR")
                payments.forEach { p ->
                    appendLine(listOf(p.receiptNumber, p.challanNumber, p.studentName, p.paymentDate, p.paymentMethod, p.amount).joinToString(",") { c -> esc(c) })
                }
            }
            "PENDING_FEE" -> buildString {
                appendLine("ChallanNo,RollNo,Student,FatherName,Month,DueDate,TotalPayable,Paid,Remaining,Status")
                challans.filter { it.remainingBalance > 0 }.forEach { ch ->
                    appendLine(listOf(ch.challanNumber, ch.admissionNumber, ch.studentName, ch.guardianName, "${ch.billingMonth} ${ch.billingYear}", ch.dueDate, ch.totalPayable, ch.amountPaid, ch.remainingBalance, ch.status.name).joinToString(",") { c -> esc(c) })
                }
            }
            "ADMISSION" -> buildString {
                appendLine("RollNo,StudentName,FatherName,Course,Class,Branch,AdmissionDate,MonthlyFee,Status,Contact")
                students.forEach { st ->
                    appendLine(listOf(st.admissionNumber, st.fullName, st.guardianName, st.quranLevel, st.className, st.branchName, st.admissionDate, st.monthlyFee, st.status.name, st.contactNumber).joinToString(",") { c -> esc(c) })
                }
            }
            "COURSE_WISE" -> buildString {
                appendLine("Course,DurationMonths,CourseFee,AssignedTeacher,EnrolledStudents")
                courses.forEach { crs ->
                    val enrolled = students.count { it.quranLevel.contains(crs.name, ignoreCase = true) }
                    appendLine(listOf(crs.name, crs.durationMonths, crs.courseFee, crs.assignedTeacherName, enrolled).joinToString(",") { c -> esc(c) })
                }
            }
            "STUDENT_NAMAZ_REPORT" -> buildString {
                val checkIns = studentPrayerCheckInDao.getAllCheckIns()
                val calDay = today.split("-").getOrNull(2)?.toIntOrNull()?.coerceIn(1, 31) ?: 1
                appendLine("RollNo,Student,Class,TodayFajr,TodayDhuhr,TodayAsr,TodayMaghrib,TodayIsha,TodayTotal,MonthPrayedCount,MonthAdherencePercent")
                students.filter { it.status != StudentStatus.WITHDRAWN }.forEach { st ->
                    val stCheckIns = checkIns.filter { it.studentId == st.id }
                    val todayKeys = stCheckIns.filter { it.date == today }.map { it.prayerKey }.toSet()
                    val f = if ("FAJR" in todayKeys) "YES" else "-"
                    val d = if ("DHUHR" in todayKeys) "YES" else "-"
                    val a = if ("ASR" in todayKeys) "YES" else "-"
                    val m = if ("MAGHRIB" in todayKeys) "YES" else "-"
                    val i = if ("ISHA" in todayKeys) "YES" else "-"
                    val monthCnt = stCheckIns.count { it.date.startsWith(monthPrefix) }
                    val pct = ((monthCnt * 100.0) / (calDay * 5).coerceAtLeast(1)).toInt().coerceIn(0, 100)
                    appendLine(listOf(st.admissionNumber, st.fullName, st.className, f, d, a, m, i, "${todayKeys.size}/5", monthCnt, "$pct%").joinToString(",") { c -> esc(c) })
                }
            }
            else -> buildString { // HIFAZ_COMPLETION
                appendLine("RollNo,StudentName,FatherName,StartDate,CompletionDate,CompletedParasCount,CompletedParas,Status")
                students.filter { it.quranLevel.contains("Hifz", ignoreCase = true) || it.completedParasCsv.isNotBlank() }.forEach { st ->
                    val cnt = if (st.completedParasCsv.isBlank()) 0 else st.completedParasCsv.split(",").filter { it.isNotBlank() }.size
                    appendLine(listOf(st.admissionNumber, st.fullName, st.guardianName, st.hifazStartDate, st.hifazCompletionDate, "$cnt/30", st.completedParasCsv, st.status.name).joinToString(",") { c -> esc(c) })
                }
            }
        }
    }

    suspend fun importStudentsFromCsv(csvText: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val lines = csvText.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty()) return@withContext Result.failure(IllegalArgumentException("CSV file is empty."))
            var imported = 0
            val defaultClass = classDao.getAllClasses().firstOrNull()
            for ((idx, line) in lines.withIndex()) {
                val cols = line.split(",").map { it.trim().trim('"') }
                if (idx == 0 && (cols.firstOrNull()?.contains("name", ignoreCase = true) == true || cols.firstOrNull()?.contains("roll", ignoreCase = true) == true)) {
                    continue
                }
                val name = cols.getOrNull(0).orEmpty()
                val father = cols.getOrNull(1).orEmpty().ifBlank { "Guardian" }
                val contact = cols.getOrNull(2).orEmpty().ifBlank { "03000000000" }
                val course = cols.getOrNull(3).orEmpty().ifBlank { "Nazra with Tajweed" }
                val fee = cols.getOrNull(4)?.toDoubleOrNull() ?: 3500.0
                if (name.isBlank()) continue
                val res = admitStudent(
                    fullName = name,
                    guardianName = father,
                    dateOfBirth = "",
                    admissionDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                    gender = "Male",
                    contactNumber = contact,
                    alternateContact = "",
                    address = cols.getOrNull(5).orEmpty(),
                    classId = defaultClass?.id ?: "unassigned_class",
                    className = defaultClass?.name ?: "Unassigned",
                    teacherId = defaultClass?.assignedTeacherId ?: "",
                    teacherName = defaultClass?.assignedTeacherName ?: "",
                    quranLevel = course,
                    monthlyFee = fee,
                    feeCategory = "Regular",
                    isFsEligible = false,
                    notes = "Imported via CSV"
                )
                if (res.isSuccess) imported++
            }
            Result.success(imported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("version", 10)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("academyName", settings.academyName)

        val coursesArr = JSONArray()
        courseDao.getAllCourses().forEach { c ->
            coursesArr.put(JSONObject().put("id", c.id).put("name", c.name).put("description", c.description).put("durationMonths", c.durationMonths).put("courseFee", c.courseFee).put("assignedTeacherId", c.assignedTeacherId).put("assignedTeacherName", c.assignedTeacherName).put("isActive", c.isActive))
        }
        root.put("courses", coursesArr)

        val branchesArr = JSONArray()
        branchDao.getAllBranches().forEach { b ->
            branchesArr.put(JSONObject().put("id", b.id).put("name", b.name).put("code", b.code).put("address", b.address).put("phone", b.phone).put("inChargeName", b.inChargeName).put("isMainBranch", b.isMainBranch).put("isActive", b.isActive))
        }
        root.put("branches", branchesArr)

        val classesArr = JSONArray()
        classDao.getAllClasses().forEach { c ->
            classesArr.put(JSONObject().put("id", c.id).put("name", c.name).put("section", c.section).put("roomNumber", c.roomNumber).put("capacity", c.capacity).put("assignedTeacherId", c.assignedTeacherId).put("assignedTeacherName", c.assignedTeacherName).put("scheduleInfo", c.scheduleInfo))
        }
        root.put("classes", classesArr)

        val teachersArr = JSONArray()
        teacherDao.getAllTeachers().forEach { t ->
            teachersArr.put(JSONObject().put("id", t.id).put("fullName", t.fullName).put("contactNumber", t.contactNumber).put("email", t.email).put("address", t.address).put("assignedClasses", t.assignedClasses).put("assignedClassIds", t.assignedClassIds).put("joiningDate", t.joiningDate).put("notes", t.notes))
        }
        root.put("teachers", teachersArr)

        val studentsArr = JSONArray()
        studentDao.getAllStudents().forEach { s ->
            studentsArr.put(JSONObject().put("id", s.id).put("admissionNumber", s.admissionNumber).put("fullName", s.fullName).put("guardianName", s.guardianName).put("dateOfBirth", s.dateOfBirth).put("admissionDate", s.admissionDate).put("gender", s.gender).put("contactNumber", s.contactNumber).put("address", s.address).put("classId", s.classId).put("className", s.className).put("teacherId", s.teacherId).put("teacherName", s.teacherName).put("quranLevel", s.quranLevel).put("monthlyFee", s.monthlyFee).put("status", s.status.name).put("branchId", s.branchId).put("branchName", s.branchName).put("hifazStartDate", s.hifazStartDate).put("hifazCompletionDate", s.hifazCompletionDate).put("completedParasCsv", s.completedParasCsv))
        }
        root.put("students", studentsArr)

        val challansArr = JSONArray()
        feeChallanDao.getAllChallans().forEach { ch ->
            challansArr.put(JSONObject().put("id", ch.id).put("challanNumber", ch.challanNumber).put("studentId", ch.studentId).put("admissionNumber", ch.admissionNumber).put("studentName", ch.studentName).put("guardianName", ch.guardianName).put("classId", ch.classId).put("className", ch.className).put("billingMonth", ch.billingMonth).put("billingYear", ch.billingYear).put("issueDate", ch.issueDate).put("dueDate", ch.dueDate).put("monthlyTuitionFee", ch.monthlyTuitionFee).put("admissionFee", ch.admissionFee).put("additionalCharges", ch.additionalCharges).put("discountAmount", ch.discountAmount).put("fsAssistanceAmount", ch.fsAssistanceAmount).put("previousBalance", ch.previousBalance).put("totalPayable", ch.totalPayable).put("amountPaid", ch.amountPaid).put("remainingBalance", ch.remainingBalance).put("status", ch.status.name))
        }
        root.put("challans", challansArr)

        val schedulesArr = JSONArray()
        scheduleDao.getAllSchedules().forEach { sch ->
            schedulesArr.put(JSONObject().put("id", sch.id).put("classId", sch.classId).put("className", sch.className).put("dayOfWeek", sch.dayOfWeek).put("startTime", sch.startTime).put("endTime", sch.endTime).put("subjectOrHalaqah", sch.subjectOrHalaqah).put("teacherName", sch.teacherName).put("teacherId", sch.teacherId).put("isRescheduled", sch.isRescheduled).put("rescheduleNote", sch.rescheduleNote))
        }
        root.put("schedules", schedulesArr)

        root.toString(2)
    }

    suspend fun restoreFromBackupJson(jsonStr: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonStr)
            var restoredCount = 0
            val adminUid = resolveAdminUidOrNull()

            val branches = root.optJSONArray("branches")
            if (branches != null) {
                for (i in 0 until branches.length()) {
                    val o = branches.optJSONObject(i) ?: continue
                    val b = AcademyBranch(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        code = o.optString("code", "MAIN"),
                        address = o.optString("address"),
                        phone = o.optString("phone"),
                        inChargeName = o.optString("inChargeName"),
                        isMainBranch = o.optBoolean("isMainBranch"),
                        isActive = o.optBoolean("isActive", true)
                    )
                    branchDao.insertBranch(b)
                    runCloudMutationOrQueue("BRANCH", b.id, "UPSERT") { uid -> cloudRepo?.upsertBranchCloud(b, adminUid ?: uid) }
                    restoredCount++
                }
            }

            val courses = root.optJSONArray("courses")
            if (courses != null) {
                for (i in 0 until courses.length()) {
                    val o = courses.optJSONObject(i) ?: continue
                    val c = AcademyCourse(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        description = o.optString("description"),
                        durationMonths = o.optInt("durationMonths", 12),
                        courseFee = o.optDouble("courseFee", 0.0),
                        assignedTeacherId = o.optString("assignedTeacherId"),
                        assignedTeacherName = o.optString("assignedTeacherName"),
                        isActive = o.optBoolean("isActive", true)
                    )
                    courseDao.insertCourse(c)
                    runCloudMutationOrQueue("COURSE", c.id, "UPSERT") { uid -> cloudRepo?.upsertCourseCloud(c, adminUid ?: uid) }
                    restoredCount++
                }
            }

            val classes = root.optJSONArray("classes")
            if (classes != null) {
                for (i in 0 until classes.length()) {
                    val o = classes.optJSONObject(i) ?: continue
                    val c = AcademyClass(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        section = o.optString("section", "Morning"),
                        roomNumber = o.optString("roomNumber", "Room A"),
                        capacity = o.optInt("capacity", 20),
                        assignedTeacherId = o.optString("assignedTeacherId"),
                        assignedTeacherName = o.optString("assignedTeacherName"),
                        scheduleInfo = o.optString("scheduleInfo")
                    )
                    classDao.insertClass(c)
                    runCloudMutationOrQueue("CLASS", c.id, "UPSERT") { uid -> cloudRepo?.createOrUpdateClassCloud(c, adminUid ?: uid) }
                    restoredCount++
                }
            }

            val teachers = root.optJSONArray("teachers")
            if (teachers != null) {
                for (i in 0 until teachers.length()) {
                    val o = teachers.optJSONObject(i) ?: continue
                    val t = Teacher(
                        id = o.optString("id"),
                        fullName = o.optString("fullName"),
                        contactNumber = o.optString("contactNumber"),
                        email = o.optString("email"),
                        address = o.optString("address"),
                        assignedClasses = o.optString("assignedClasses"),
                        assignedClassIds = o.optString("assignedClassIds"),
                        joiningDate = o.optString("joiningDate"),
                        notes = o.optString("notes")
                    )
                    teacherDao.insertTeacher(t)
                    runCloudMutationOrQueue("TEACHER", t.id, "UPSERT") { uid -> cloudRepo?.createOrUpdateTeacherCloud(t, adminUid ?: uid) }
                    restoredCount++
                }
            }

            val students = root.optJSONArray("students")
            if (students != null) {
                for (i in 0 until students.length()) {
                    val o = students.optJSONObject(i) ?: continue
                    val st = Student(
                        id = o.optString("id"),
                        admissionNumber = o.optString("admissionNumber"),
                        fullName = o.optString("fullName"),
                        guardianName = o.optString("guardianName"),
                        dateOfBirth = o.optString("dateOfBirth"),
                        admissionDate = o.optString("admissionDate"),
                        gender = o.optString("gender", "Male"),
                        contactNumber = o.optString("contactNumber"),
                        address = o.optString("address"),
                        classId = o.optString("classId", "unassigned_class"),
                        className = o.optString("className", "Unassigned"),
                        teacherId = o.optString("teacherId"),
                        teacherName = o.optString("teacherName"),
                        quranLevel = o.optString("quranLevel", "Nazra"),
                        monthlyFee = o.optDouble("monthlyFee", 3500.0),
                        status = runCatching { StudentStatus.valueOf(o.optString("status", "ACTIVE")) }.getOrDefault(StudentStatus.ACTIVE),
                        branchId = o.optString("branchId"),
                        branchName = o.optString("branchName"),
                        hifazStartDate = o.optString("hifazStartDate"),
                        hifazCompletionDate = o.optString("hifazCompletionDate"),
                        completedParasCsv = o.optString("completedParasCsv")
                    )
                    studentDao.insertStudent(st)
                    runCloudMutationOrQueue("STUDENT", st.id, "UPSERT") { uid -> cloudRepo?.createOrUpdateStudentCloud(st, adminUid ?: uid) }
                    restoredCount++
                }
            }

            val schedules = root.optJSONArray("schedules")
            if (schedules != null) {
                for (i in 0 until schedules.length()) {
                    val o = schedules.optJSONObject(i) ?: continue
                    val sch = ScheduleItem(
                        id = o.optString("id"),
                        classId = o.optString("classId"),
                        className = o.optString("className"),
                        dayOfWeek = o.optString("dayOfWeek"),
                        startTime = o.optString("startTime"),
                        endTime = o.optString("endTime"),
                        subjectOrHalaqah = o.optString("subjectOrHalaqah"),
                        teacherName = o.optString("teacherName"),
                        teacherId = o.optString("teacherId"),
                        isRescheduled = o.optBoolean("isRescheduled"),
                        rescheduleNote = o.optString("rescheduleNote")
                    )
                    scheduleDao.insertSchedule(sch)
                    runCloudMutationOrQueue("SCHEDULE", sch.id, "UPSERT") { uid -> cloudRepo?.upsertScheduleCloud(sch, uid, activePortalRole) }
                    restoredCount++
                }
            }

            logActivity("BACKUP_RESTORE", "Academy Backup", "Restored $restoredCount records from JSON")
            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markStudentPrayerOnce(
        studentId: String,
        date: String,
        slot: DailyPrayerSlot,
        markedByUid: String,
        markedByName: String
    ): Result<StudentPrayerCheckIn> = withContext(Dispatchers.IO) {
        try {
            val cleanSid = FirestoreCloudMappers.sanitizeId(studentId)
            val cleanDate = date.trim().ifBlank {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            }
            val checkInId = FirestoreCloudMappers.sanitizeId("spc_${cleanSid}_${cleanDate}_${slot.key}")

            if (studentPrayerCheckInDao.getCheckInById(checkInId) != null) {
                return@withContext Result.failure(
                    IllegalStateException("${slot.displayName} is already marked & locked for $cleanDate.")
                )
            }

            val student = studentDao.getStudentById(cleanSid) ?: studentDao.getStudentById(studentId)
                ?: return@withContext Result.failure(IllegalArgumentException("Student record not found."))

            val record = StudentPrayerCheckIn(
                id = checkInId,
                studentId = student.id,
                studentName = student.fullName,
                admissionNumber = student.admissionNumber,
                classId = student.classId.ifBlank { "unassigned_class" },
                className = student.className.ifBlank { "Halaqah" },
                date = cleanDate,
                prayerKey = slot.key,
                status = "PRAYED",
                markedByUid = markedByUid.ifBlank { "local_user" },
                markedByName = markedByName.ifBlank { "Parent" },
                timestamp = System.currentTimeMillis()
            )

            runCloudMutationOrQueue("STUDENT_PRAYER_CHECKIN", record.id, "CREATE") { uid ->
                cloudRepo?.createStudentPrayerCheckInOnceCloud(record, uid, failIfAlreadyExists = true)
            }

            val insertedRow = studentPrayerCheckInDao.insertCheckInIgnore(record)
            if (insertedRow == -1L) {
                return@withContext Result.failure(
                    IllegalStateException("${slot.displayName} is already marked & locked for $cleanDate.")
                )
            }

            Result.success(record)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

