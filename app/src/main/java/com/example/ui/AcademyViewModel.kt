package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.AcademyDatabase
import com.example.data.models.*
import com.example.data.remote.AiIslamicQuizRepository
import com.example.data.remote.AiQuizUiState
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.FirestoreCloudMappers
import com.example.data.remote.FirestoreCloudRepository
import com.example.data.repository.AcademyRepository
import com.example.ui.auth.AppEditionConfig
import com.example.ui.components.AppSettingsManager
import com.example.util.AcademyNetworkMonitor
import com.example.util.AcademyNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

data class UserSession(
    val userId: String = "",
    val role: UserRole,
    val name: String,
    val username: String,
    val email: String = "",
    val teacherId: String? = null,
    val assignedClassIds: List<String> = emptyList(),
    val linkedStudentIds: List<String> = emptyList(),
    val isAuthenticated: Boolean = false
)

enum class AppPortalState {
    HUB,            // Initial Single-App Setup & Direct Login (only when phone not yet locked)
    ADMIN_LOGIN,    // Dedicated Login for Admin App Only
    ADMIN_APP,      // Strictly Isolated Admin App
    TEACHER_LOGIN,  // Dedicated Login for Teacher App Only
    TEACHER_APP,    // Strictly Isolated Teacher App
    PARENT_LOGIN,   // Dedicated Login for Parent App Only
    PARENT_APP,     // Strictly Isolated Parent App
    STUDENT_LOGIN,  // Dedicated Login for Student App Only
    STUDENT_APP     // Strictly Isolated Student App
}

data class DashboardMetrics(
    val totalStudentsCount: Int = 0,
    val activeStudentsCount: Int = 0,
    val inactiveStudentsCount: Int = 0,
    val completedStudentsCount: Int = 0,
    val activeTeachersCount: Int = 0,
    val classesCount: Int = 0,
    val todayAttendancePresent: Int = 0,
    val todayAbsentCount: Int = 0,
    val todayAttendanceTotal: Int = 0,
    val todayAttendancePercent: Double = 0.0,
    val totalFeesBilled: Double = 0.0,
    val totalFeesCollected: Double = 0.0,
    val totalFeesOutstanding: Double = 0.0,
    val thisMonthIncome: Double = 0.0,
    val pendingFsCount: Int = 0,
    val unpaidChallansCount: Int = 0,
    val pendingLeavesCount: Int = 0
)

class AcademyViewModel(
    private val appContext: Context,
    val repository: AcademyRepository,
    private val cloudRepository: FirestoreCloudRepository,
    private val localDb: AcademyDatabase,
    private val prefs: SharedPreferences,
    val firebaseUid: String,
    val firebaseEmail: String?,
    private val networkMonitor: AcademyNetworkMonitor = AcademyNetworkMonitor(appContext),
    private val aiQuizRepository: AiIslamicQuizRepository = AiIslamicQuizRepository(localDb.cachedAiQuizDao())
) : ViewModel() {

    private var syncJob: Job? = null
    @Volatile
    private var isRotatingOwnAdminTicket: Boolean = false

    private val _isRestoringCloudSession = MutableStateFlow(true)
    val isRestoringCloudSession: StateFlow<Boolean> = _isRestoringCloudSession.asStateFlow()

    private val _isCloudSyncActive = MutableStateFlow(false)
    val isCloudSyncActive: StateFlow<Boolean> = _isCloudSyncActive.asStateFlow()

    private val _currentUser = MutableStateFlow(
        UserSession(
            role = UserRole.ADMIN,
            name = "Unauthenticated",
            username = "",
            isAuthenticated = false
        )
    )
    val currentUser: StateFlow<UserSession> = _currentUser.asStateFlow()

    // Dedicated/Locked Single App Role: once set, this phone operates strictly as ONLY 1 app (Admin OR Teacher OR Parent)
    private val _lockedPortalRole = MutableStateFlow<UserRole?>(null)
    val lockedPortalRole: StateFlow<UserRole?> = _lockedPortalRole.asStateFlow()

    private val _portalState = MutableStateFlow(AppPortalState.HUB)
    val portalState: StateFlow<AppPortalState> = _portalState.asStateFlow()

    // Data Flows from Local Room Cache (live-populated by FirestoreCloudRepository)
    val students: Flow<List<Student>> = repository.allStudents
    val activeStudents: Flow<List<Student>> = repository.activeStudents
    val teachers: Flow<List<Teacher>> = repository.allTeachers
    val classes: Flow<List<AcademyClass>> = repository.allClasses
    val challans: Flow<List<FeeChallan>> = repository.allChallans
    val payments: Flow<List<FeePayment>> = repository.allPayments
    val fsRecords: Flow<List<FeeSabilillahRecord>> = repository.allFsRecords
    val announcements: Flow<List<Announcement>> = repository.allAnnouncements
    val quranProgressList: Flow<List<QuranProgressRecord>> = repository.allProgress
    val namazLogsList: Flow<List<NamazLogRecord>> = repository.allNamazLogs
    val madniQaidaLogsList: Flow<List<MadniQaidaLogRecord>> = repository.allMadniQaidaLogs
    val leaveRequestsList: Flow<List<LeaveRequest>> = repository.allLeaveRequests
    val exams: Flow<List<AcademyExam>> = repository.allExams
    val examMarks: Flow<List<ExamMarkRecord>> = repository.allExamMarks
    val allAttendance: Flow<List<AttendanceRecord>> = repository.allAttendance
    val allUserAccounts: Flow<List<UserAccount>> = repository.allUsers
    val onlineClasses: Flow<List<OnlineClassSession>> = repository.allOnlineClasses
    val holidays: Flow<List<AcademyHoliday>> = repository.allHolidays
    val aiQuizAttempts: Flow<List<AiQuizAttempt>> = repository.allAiQuizAttempts
    val courses: Flow<List<AcademyCourse>> = repository.allCourses
    val branches: Flow<List<AcademyBranch>> = repository.allBranches
    val schedules: Flow<List<ScheduleItem>> = repository.allSchedules
    val teacherAttendance: Flow<List<TeacherAttendanceRecord>> = repository.allTeacherAttendance
    val digitalHomework: Flow<List<DigitalHomework>> = repository.allDigitalHomework
    val recitations: Flow<List<QuranRecitationSubmission>> = repository.allRecitations
    val activityLogs: Flow<List<ActivityLogRecord>> = repository.allActivityLogs
    val studentPrayerCheckIns: Flow<List<StudentPrayerCheckIn>> = repository.allStudentPrayerCheckIns

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val pendingSyncCount: StateFlow<Int> = repository.pendingSyncCount
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _isSyncingQueue = MutableStateFlow(false)
    val isSyncingQueue: StateFlow<Boolean> = _isSyncingQueue.asStateFlow()

    private val _aiQuizUiState = MutableStateFlow<AiQuizUiState>(AiQuizUiState.Idle)
    val aiQuizUiState: StateFlow<AiQuizUiState> = _aiQuizUiState.asStateFlow()

    private val _lastSubmittedAiResult = MutableStateFlow<AiQuizAttempt?>(null)
    val lastSubmittedAiResult: StateFlow<AiQuizAttempt?> = _lastSubmittedAiResult.asStateFlow()

    private val settingsManager: AppSettingsManager = AppSettingsManager.getInstance(appContext)
    val academySettings: StateFlow<AcademySettings> = repository.settingsFlow
    val claimedParentRollNumbers: StateFlow<Set<String>> = settingsManager.claimedRollNumbers

    private val _activeAcademyId = MutableStateFlow(
        prefs.getString("active_academy_id_$firebaseUid", FirestoreCloudMappers.ACADEMY_ID)
            ?: FirestoreCloudMappers.ACADEMY_ID
    )
    val activeAcademyId: StateFlow<String> = _activeAcademyId.asStateFlow()

    sealed interface BoardResultLookupState {
        data object Idle : BoardResultLookupState
        data object Loading : BoardResultLookupState
        data class Found(val summary: BoardResultSummary) : BoardResultLookupState
        data class NotFound(val rollNumber: String) : BoardResultLookupState
        data class Error(val message: String) : BoardResultLookupState
    }

    private val _boardResultLookupState = MutableStateFlow<BoardResultLookupState>(BoardResultLookupState.Idle)
    val boardResultLookupState: StateFlow<BoardResultLookupState> = _boardResultLookupState.asStateFlow()

    private val readPrefsKey = "read_notification_ids_$firebaseUid"
    private val seenPrefsKey = "seen_notification_ids_$firebaseUid"
    private val localEmittedPrefsKey = "local_emitted_ids_$firebaseUid"
    private val _readNotificationIds = MutableStateFlow(loadPrefsIdSet(readPrefsKey))
    private val seenNotificationIds = Collections.synchronizedSet(loadPrefsIdSet(seenPrefsKey).toMutableSet())
    @Volatile
    private var sessionActivatedAtMillis: Long = System.currentTimeMillis()

    val notifications: StateFlow<List<AcademyNotification>> = combine(
        repository.allNotifications,
        _currentUser,
        classes,
        _readNotificationIds
    ) { allNotifs, user, classList, readIds ->
        if (!user.isAuthenticated) {
            emptyList()
        } else {
            val teacherClassIds = if (user.role == UserRole.TEACHER) {
                (user.assignedClassIds + classList.filter { cls ->
                    !user.teacherId.isNullOrBlank() && cls.assignedTeacherId == user.teacherId
                }.map { it.id }).toSet()
            } else {
                emptySet()
            }
            allNotifs.filter { n ->
                val targetRoles = n.targetRoles.split(",")
                    .map { it.trim().uppercase(Locale.US) }
                    .filter { it.isNotBlank() }
                if (user.role.name !in targetRoles) {
                    false
                } else {
                    when (user.role) {
                        UserRole.ADMIN -> true
                        UserRole.TEACHER -> {
                            (n.targetClassId.isNotBlank() && n.targetClassId in teacherClassIds) ||
                                (n.targetTeacherId.isNotBlank() && !user.teacherId.isNullOrBlank() && n.targetTeacherId == user.teacherId) ||
                                (n.targetClassId.isBlank() && n.targetTeacherId.isBlank() && n.targetStudentId.isBlank())
                        }
                        UserRole.PARENT, UserRole.STUDENT -> {
                            (n.targetStudentId.isNotBlank() && n.targetStudentId in user.linkedStudentIds) ||
                                (n.targetClassId.isBlank() && n.targetTeacherId.isBlank() && n.targetStudentId.isBlank())
                        }
                    }
                }
            }.map { n ->
                val isActorSelf = n.id in repository.locallyEmittedNotificationIds
                val resolvedRead = n.isRead || (n.id in readIds) || isActorSelf
                if (resolvedRead != n.isRead) n.copy(isRead = resolvedRead) else n
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unreadNotificationsCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _incomingSystemNotification = MutableSharedFlow<AcademyNotification>(extraBufferCapacity = 32)
    val incomingSystemNotification = _incomingSystemNotification.asSharedFlow()

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        combine(students, teachers, classes) { s, t, c -> Triple(s, t, c) },
        combine(allAttendance, challans, fsRecords) { a, ch, f -> Triple(a, ch, f) },
        combine(leaveRequestsList, payments) { lv, pay -> lv to pay }
    ) { group1, group2, group3 ->
        val studList = group1.first
        val teachList = group1.second
        val classList = group1.third

        val attList = group2.first
        val chList = group2.second
        val fsList = group2.third
        val leaves = group3.first
        val paymentList = group3.second

        val nonWithdrawnStuds = studList.filter { it.status != StudentStatus.WITHDRAWN }
        val activeStuds = nonWithdrawnStuds.filter { it.status == StudentStatus.ACTIVE }
        val inactiveStuds = nonWithdrawnStuds.count { it.status == StudentStatus.INACTIVE }
        val completedStuds = nonWithdrawnStuds.count { it.status == StudentStatus.COMPLETED }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val currentMonthPrefix = today.take(7)
        val todayAtt = attList.filter { it.date == today }
        val presentCount = todayAtt.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = todayAtt.count { it.status == AttendanceStatus.ABSENT }
        val totalAtt = todayAtt.size
        val attPercent = if (totalAtt > 0) (presentCount.toDouble() / totalAtt) * 100.0 else 100.0

        val totalBilled = chList.sumOf { it.totalPayable }
        val totalCollected = chList.sumOf { it.amountPaid }
        val totalOutstanding = chList.sumOf { it.remainingBalance }
        val monthIncome = paymentList.filter { it.paymentDate.startsWith(currentMonthPrefix) }.sumOf { it.amount }
        val unpaidCount = chList.count { it.status == ChallanStatus.UNPAID || it.status == ChallanStatus.OVERDUE }
        val pendingFs = fsList.count { it.approvalStatus == ApprovalStatus.PENDING }
        val pendingLeaves = leaves.count { it.status == ApprovalStatus.PENDING }

        DashboardMetrics(
            totalStudentsCount = nonWithdrawnStuds.size,
            activeStudentsCount = activeStuds.size,
            inactiveStudentsCount = inactiveStuds,
            completedStudentsCount = completedStuds,
            activeTeachersCount = teachList.count { it.isActive },
            classesCount = classList.count { it.isActive },
            todayAttendancePresent = presentCount,
            todayAbsentCount = absentCount,
            todayAttendanceTotal = totalAtt,
            todayAttendancePercent = attPercent,
            totalFeesBilled = totalBilled,
            totalFeesCollected = totalCollected,
            totalFeesOutstanding = totalOutstanding,
            thisMonthIncome = monthIncome,
            pendingFsCount = pendingFs,
            unpaidChallansCount = unpaidCount,
            pendingLeavesCount = pendingLeaves
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        repository.activeCloudUid = firebaseUid
        repository.locallyEmittedNotificationIds.addAll(loadPrefsIdSet(localEmittedPrefsKey))
        repository.onLocalNotificationEmitted = { _ ->
            savePrefsIdSet(localEmittedPrefsKey, repository.locallyEmittedNotificationIds.toSet())
        }
        val editionRole = AppEditionConfig.ACTIVE_EDITION.prelockedRole
        val savedLockedRole = if (editionRole != null) {
            editionRole
        } else {
            prefs.edit().remove("locked_portal_role").apply()
            null
        }
        if (savedLockedRole != null) {
            _lockedPortalRole.value = savedLockedRole
            _portalState.value = loginStateForRole(savedLockedRole)
        } else {
            _lockedPortalRole.value = null
            _portalState.value = AppPortalState.HUB
        }

        viewModelScope.launch {
            try {
                val cachedProfile = loadCachedProfile()
                val restoredProfile = runCatching {
                    withTimeout(8_000L) {
                        cloudRepository.restoreCloudSession(firebaseUid)
                    }
                }.getOrNull() ?: cachedProfile
                if (restoredProfile != null && (editionRole == null || restoredProfile.role == editionRole)) {
                    val savedUsername = prefs.getString("active_username", restoredProfile.role.name.lowercase(Locale.US)) ?: ""
                    activateLocalOrCloudSession(
                        profile = restoredProfile,
                        username = savedUsername,
                        lockDevice = editionRole != null,
                        startCloudSync = true
                    )
                } else {
                    _portalState.value = if (savedLockedRole != null) {
                        loginStateForRole(savedLockedRole)
                    } else {
                        AppPortalState.HUB
                    }
                }
            } finally {
                _isRestoringCloudSession.value = false
            }
        }

        // Resume realtime sync & flush any queued updates when online
        viewModelScope.launch {
            combine(isOnline, _currentUser) { online, user -> online to user }
                .collect { (online, user) ->
                    if (online && user.isAuthenticated) {
                        if (syncJob == null || syncJob?.isActive != true) {
                            loadCachedProfile()?.let { startRealtimeSync(it) }
                        }
                        triggerManualSync(silentIfEmpty = true)
                    } else if (!online) {
                        _isCloudSyncActive.value = false
                    }
                }
        }

        // Watch newly arriving remote notifications for live Android tray + in-app alert banners
        viewModelScope.launch {
            combine(notifications, _isCloudSyncActive, _currentUser) { list, syncActive, user ->
                Triple(list, syncActive, user)
            }.collect { (list, syncActive, user) ->
                if (!syncActive || !user.isAuthenticated) return@collect
                val sevenDaysCutoff = System.currentTimeMillis() - 7L * 24L * 3600_000L
                val newlyArrived = list.filter { n ->
                    !n.isRead &&
                        n.id !in repository.locallyEmittedNotificationIds &&
                        n.id !in seenNotificationIds &&
                        n.createdAt >= sevenDaysCutoff
                }
                if (newlyArrived.isNotEmpty()) {
                    newlyArrived.take(6).reversed().forEach { n ->
                        AcademyNotificationHelper.showSystemNotification(appContext, n)
                        _incomingSystemNotification.tryEmit(n)
                    }
                    seenNotificationIds.addAll(newlyArrived.map { it.id })
                    savePrefsIdSet(seenPrefsKey, seenNotificationIds.toSet())
                }
            }
        }

        // Watch approaching & today's deadlines for Parents (Fee Due Date, Exams, Leave Expiry, Holidays, Online Classes)
        viewModelScope.launch {
            val deadlinePrefsKey = "parent_deadline_alerts_$firebaseUid"
            val sentDeadlineKeys = Collections.synchronizedSet(loadPrefsIdSet(deadlinePrefsKey).toMutableSet())
            val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

            combine(
                combine(_currentUser, _isCloudSyncActive, students) { u, sync, s -> Triple(u, sync, s) },
                combine(challans, exams, leaveRequestsList) { ch, ex, lv -> Triple(ch, ex, lv) },
                combine(holidays, onlineClasses) { h, oc -> h to oc }
            ) { userGroup, academicGroup, scheduleGroup ->
                Triple(userGroup, academicGroup, scheduleGroup)
            }.collectLatest { (userGroup, academicGroup, scheduleGroup) ->
                val (user, _, studList) = userGroup
                if (!user.isAuthenticated || (user.role != UserRole.PARENT && user.role != UserRole.STUDENT)) return@collectLatest

                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val todayCal = Calendar.getInstance()
                val todayStr = fmt.format(todayCal.time)
                val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                val tomorrowStr = fmt.format(tomorrowCal.time)

                val linkedIds = user.linkedStudentIds.toSet()
                val linkedStudents = studList.filter { it.id in linkedIds }
                val childClassIds = linkedStudents.map { it.classId }.filter { it.isNotBlank() }.toSet()

                val alertsToFire = mutableListOf<Pair<String, AcademyNotification>>()

                fun enqueueIfNew(
                    dedupeKey: String,
                    title: String,
                    message: String,
                    category: NotificationCategory,
                    targetStudentId: String = "",
                    targetClassId: String = ""
                ) {
                    if (dedupeKey in sentDeadlineKeys) return
                    val notifId = "dl_${dedupeKey.hashCode().toUInt()}"
                    alertsToFire += dedupeKey to AcademyNotification(
                        id = notifId,
                        title = title,
                        message = message,
                        category = category,
                        targetRoles = "PARENT",
                        targetStudentId = targetStudentId,
                        targetClassId = targetClassId,
                        actorRole = "SYSTEM",
                        actorName = "Deadline Reminder",
                        actorUid = firebaseUid,
                        isRead = false,
                        createdAt = System.currentTimeMillis()
                    )
                }

                // 1. Fee Challan Last Dates
                academicGroup.first
                    .filter { it.studentId in linkedIds && it.remainingBalance > 0.0 && it.status != ChallanStatus.PAID && it.status != ChallanStatus.CANCELLED }
                    .forEach { ch ->
                        val due = ch.dueDate.trim()
                        if (!dateRegex.matches(due)) return@forEach
                        val amtText = "Rs. ${ch.remainingBalance.toInt()}"
                        when {
                            due == todayStr -> enqueueIfNew(
                                dedupeKey = "fee_${ch.id}_${due}_today",
                                title = "Last Date Today: Fee Challan #${ch.challanNumber}",
                                message = "${ch.studentName}'s fee ($amtText) for ${ch.billingMonth} ${ch.billingYear} is due TODAY ($due).",
                                category = NotificationCategory.FEE_CHALLAN,
                                targetStudentId = ch.studentId,
                                targetClassId = ch.classId
                            )
                            due == tomorrowStr -> enqueueIfNew(
                                dedupeKey = "fee_${ch.id}_${due}_tomorrow",
                                title = "Fee Due Tomorrow: ${ch.studentName}",
                                message = "Last date for Challan #${ch.challanNumber} ($amtText) is TOMORROW ($due). Pay via JazzCash/EasyPaisa QR.",
                                category = NotificationCategory.FEE_CHALLAN,
                                targetStudentId = ch.studentId,
                                targetClassId = ch.classId
                            )
                            due < todayStr -> enqueueIfNew(
                                dedupeKey = "fee_${ch.id}_${todayStr}_overdue",
                                title = "Overdue Fee Alert: ${ch.studentName}",
                                message = "Challan #${ch.challanNumber} ($amtText) due date ($due) has passed. Please clear dues promptly.",
                                category = NotificationCategory.FEE_CHALLAN,
                                targetStudentId = ch.studentId,
                                targetClassId = ch.classId
                            )
                        }
                    }

                // 2. Child's Exam Dates
                academicGroup.second
                    .filter { it.classId in childClassIds }
                    .forEach { ex ->
                        val exDate = ex.examDate.trim()
                        if (!dateRegex.matches(exDate)) return@forEach
                        when (exDate) {
                            todayStr -> enqueueIfNew(
                                dedupeKey = "exam_${ex.id}_${exDate}_today",
                                title = "Exam Today: ${ex.title}",
                                message = "${ex.className} • ${ex.subjectName} exam is scheduled TODAY ($exDate).",
                                category = NotificationCategory.EXAM,
                                targetClassId = ex.classId
                            )
                            tomorrowStr -> enqueueIfNew(
                                dedupeKey = "exam_${ex.id}_${exDate}_tomorrow",
                                title = "Exam Tomorrow: ${ex.title}",
                                message = "Last day of preparation — ${ex.className} (${ex.subjectName}) exam is TOMORROW ($exDate).",
                                category = NotificationCategory.EXAM,
                                targetClassId = ex.classId
                            )
                        }
                    }

                // 3. Approved Leave Last Day Reminder
                academicGroup.third
                    .filter { it.studentId in linkedIds && it.status == ApprovalStatus.APPROVED }
                    .forEach { lv ->
                        val end = lv.toDate.trim()
                        if (end == todayStr) {
                            enqueueIfNew(
                                dedupeKey = "leave_${lv.id}_${end}_lastday",
                                title = "Approved Leave Ends Today: ${lv.studentName}",
                                message = "${lv.studentName}'s approved ${lv.leaveType} ends TODAY ($end). Regular class resumes next Academy day.",
                                category = NotificationCategory.LEAVE_REQUEST,
                                targetStudentId = lv.studentId,
                                targetClassId = lv.classId
                            )
                        }
                    }

                // 4. Academy Holidays (Today / Tomorrow)
                scheduleGroup.first.forEach { hol ->
                    when (hol.date.trim()) {
                        todayStr -> enqueueIfNew(
                            dedupeKey = "hol_${hol.id}_${hol.date}_today",
                            title = "Academy Holiday Today: ${hol.title}",
                            message = hol.reason,
                            category = NotificationCategory.ANNOUNCEMENT
                        )
                        tomorrowStr -> enqueueIfNew(
                            dedupeKey = "hol_${hol.id}_${hol.date}_tomorrow",
                            title = "Holiday Tomorrow: ${hol.title} (${hol.date})",
                            message = hol.reason,
                            category = NotificationCategory.ANNOUNCEMENT
                        )
                    }
                }

                // 5. Today's Scheduled Online Class Reminder
                scheduleGroup.second
                    .filter { it.classId in childClassIds && it.scheduledDate.trim() == todayStr && it.status == OnlineClassStatus.SCHEDULED }
                    .forEach { oc ->
                        enqueueIfNew(
                            dedupeKey = "oc_${oc.id}_${todayStr}_today",
                            title = "Online Class Today: ${oc.title}",
                            message = "${oc.className} live session at ${oc.startTime} (${oc.platform.displayLabel}).",
                            category = NotificationCategory.ONLINE_CLASS,
                            targetClassId = oc.classId
                        )
                    }

                if (alertsToFire.isNotEmpty()) {
                    val newNotifs = alertsToFire.map { it.second }
                    seenNotificationIds.addAll(newNotifs.map { it.id })
                    savePrefsIdSet(seenPrefsKey, seenNotificationIds.toSet())
                    localDb.notificationDao().insertNotifications(newNotifs)
                    alertsToFire.take(4).forEach { (_, notif) ->
                        AcademyNotificationHelper.showSystemNotification(appContext, notif)
                        _incomingSystemNotification.tryEmit(notif)
                    }
                    sentDeadlineKeys.addAll(alertsToFire.map { it.first })
                    savePrefsIdSet(deadlinePrefsKey, sentDeadlineKeys.toSet())
                }
            }
        }
    }

    private fun loginStateForRole(role: UserRole): AppPortalState = when (role) {
        UserRole.ADMIN -> AppPortalState.ADMIN_LOGIN
        UserRole.TEACHER -> AppPortalState.TEACHER_LOGIN
        UserRole.PARENT -> AppPortalState.PARENT_LOGIN
        UserRole.STUDENT -> AppPortalState.STUDENT_LOGIN
    }

    private fun appStateForRole(role: UserRole): AppPortalState = when (role) {
        UserRole.ADMIN -> AppPortalState.ADMIN_APP
        UserRole.TEACHER -> AppPortalState.TEACHER_APP
        UserRole.PARENT -> AppPortalState.PARENT_APP
        UserRole.STUDENT -> AppPortalState.STUDENT_APP
    }

    fun lockDeviceToPortal(role: UserRole?) {
        val enforcedRole = AppEditionConfig.ACTIVE_EDITION.prelockedRole ?: role
        _lockedPortalRole.value = enforcedRole
        if (enforcedRole != null) {
            prefs.edit().putString("locked_portal_role", enforcedRole.name).apply()
        } else {
            prefs.edit().remove("locked_portal_role").apply()
        }
    }

    fun openPortal(state: AppPortalState, lockToThisPortal: Boolean = false) {
        if (_currentUser.value.isAuthenticated) {
            _portalState.value = appStateForRole(_currentUser.value.role)
            return
        }
        val enforcedEditionRole = AppEditionConfig.ACTIVE_EDITION.prelockedRole
        if (enforcedEditionRole != null) {
            _portalState.value = loginStateForRole(enforcedEditionRole)
            return
        }
        if (lockToThisPortal) {
            when (state) {
                AppPortalState.ADMIN_LOGIN -> lockDeviceToPortal(UserRole.ADMIN)
                AppPortalState.TEACHER_LOGIN -> lockDeviceToPortal(UserRole.TEACHER)
                AppPortalState.PARENT_LOGIN -> lockDeviceToPortal(UserRole.PARENT)
                AppPortalState.STUDENT_LOGIN -> lockDeviceToPortal(UserRole.STUDENT)
                else -> {}
            }
        }
        _portalState.value = state
    }

    private suspend fun activateCloudPortalSession(
        profile: CloudUserProfile,
        username: String,
        lockDevice: Boolean
    ) {
        activateLocalOrCloudSession(
            profile = profile,
            username = username,
            lockDevice = lockDevice,
            startCloudSync = firebaseUid != "offline_local" && networkMonitor.refreshNow()
        )
    }

    private suspend fun activateLocalOrCloudSession(
        profile: CloudUserProfile,
        username: String,
        lockDevice: Boolean,
        startCloudSync: Boolean
    ) {
        if (lockDevice) {
            lockDeviceToPortal(profile.role)
        }
        val targetAcademyId = profile.academyId.ifBlank { FirestoreCloudMappers.ACADEMY_ID }
        val lastAcademyId = prefs.getString("active_academy_id_$firebaseUid", null)
        if (lastAcademyId != targetAcademyId) {
            repository.clearAllLocalDataForAcademySwitch()
        }
        if (targetAcademyId == FirestoreCloudMappers.ACADEMY_ID) {
            repository.seedDefaultSchedulesIfEmpty()
        }
        settingsManager.setActiveTenantForClaims(firebaseUid, targetAcademyId)
        prefs.edit().putString("active_academy_id_$firebaseUid", targetAcademyId).apply()
        _activeAcademyId.value = targetAcademyId

        sessionActivatedAtMillis = System.currentTimeMillis()
        repository.activeCloudUid = firebaseUid
        repository.activePortalRole = profile.role
        repository.activeActorName = profile.displayName
        if (profile.role == UserRole.ADMIN) {
            runCatching {
                repository.ensureDefaultBranchesAndCoursesIfEmpty(syncToCloud = startCloudSync && firebaseUid != "offline_local")
            }
        }
        saveCachedProfile(profile)
        _currentUser.value = UserSession(
            userId = profile.userId,
            role = profile.role,
            name = profile.displayName,
            username = username,
            email = firebaseEmail ?: "",
            teacherId = profile.teacherId.ifBlank { null },
            assignedClassIds = profile.assignedClassIds,
            linkedStudentIds = profile.linkedStudentIds,
            isAuthenticated = true
        )
        _portalState.value = appStateForRole(profile.role)
        prefs.edit()
            .putString("bg_sync_role_$firebaseUid", profile.role.name)
            .putString("bg_sync_display_name_$firebaseUid", profile.displayName)
            .putString("bg_sync_teacher_id_$firebaseUid", profile.teacherId)
            .putStringSet("bg_sync_class_ids_$firebaseUid", profile.assignedClassIds.toSet())
            .putStringSet("bg_sync_student_ids_$firebaseUid", profile.linkedStudentIds.toSet())
            .apply()
        if (firebaseUid != "offline_local") {
            AcademyNotificationHelper.scheduleBackgroundNotificationSync(appContext)
        }
        if (startCloudSync && firebaseUid != "offline_local") {
            startRealtimeSync(profile)
        } else {
            _isCloudSyncActive.value = false
        }
    }

    private fun startRealtimeSync(profile: CloudUserProfile) {
        syncJob?.cancel()
        _isCloudSyncActive.value = true
        syncJob = viewModelScope.launch {
            try {
                cloudRepository.syncRoleDataRealtime(
                    uid = firebaseUid,
                    profile = profile,
                    localDb = localDb,
                    onSessionRevoked = {
                        if (!isRotatingOwnAdminTicket && networkMonitor.refreshNow()) {
                            viewModelScope.launch {
                                _snackbarMessage.emit("Login session updated or suspended by Admin. Please sign in again.")
                                logout()
                            }
                        }
                    },
                    onProfileUpdated = { updatedProfile ->
                        saveCachedProfile(updatedProfile)
                        val classesChanged = updatedProfile.assignedClassIds != _currentUser.value.assignedClassIds
                        val studentsChanged = updatedProfile.linkedStudentIds != _currentUser.value.linkedStudentIds
                        prefs.edit()
                            .putString("bg_sync_display_name_$firebaseUid", updatedProfile.displayName)
                            .putStringSet("bg_sync_class_ids_$firebaseUid", updatedProfile.assignedClassIds.toSet())
                            .putStringSet("bg_sync_student_ids_$firebaseUid", updatedProfile.linkedStudentIds.toSet())
                            .apply()
                        _currentUser.update { curr ->
                            curr.copy(
                                name = updatedProfile.displayName,
                                assignedClassIds = updatedProfile.assignedClassIds,
                                linkedStudentIds = updatedProfile.linkedStudentIds
                            )
                        }
                        if (classesChanged || studentsChanged) {
                            startRealtimeSync(updatedProfile)
                        }
                    },
                    onAcademySettingsUpdated = { newSettings ->
                        repository.updateSettingsLocal(newSettings)
                        settingsManager.setLanguageMode(newSettings.languageCode)
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isCloudSyncActive.value = false
            }
        }
    }

    /**
     * Direct Single-App Live Cloud Login:
     * Verifies Admin-issued username & password strictly against Firebase `/auth_tickets`.
     */
    fun authenticateDirectSingleApp(
        usernameInput: String,
        passwordInput: String,
        requiredRole: UserRole? = null,
        lockDeviceToRole: Boolean = true,
        onResult: (Boolean, String?) -> Unit
    ) {
        val enforcedRole = AppEditionConfig.ACTIVE_EDITION.prelockedRole ?: _lockedPortalRole.value ?: requiredRole
        if (enforcedRole == UserRole.ADMIN && !settingsManager.isAuthorizedAdminEmail(firebaseEmail)) {
            val attempted = firebaseEmail?.takeIf { it.isNotBlank() } ?: "No Google account signed in"
            onResult(false, "Access Denied: '$attempted' is not authorized by the Academy Owner to access the Admin Portal.")
            return
        }
        if (_currentUser.value.isAuthenticated && enforcedRole != null && _currentUser.value.role != enforcedRole) {
            onResult(false, "Another app session is active. Only one dedicated app login is allowed.")
            return
        }

        viewModelScope.launch {
            if (!networkMonitor.refreshNow()) {
                onResult(false, "Internet connection is required to sign in to Hafiz Quran Academy.")
                return@launch
            }

            val result = cloudRepository.authenticateAndClaimSession(
                uid = firebaseUid,
                email = firebaseEmail,
                usernameInput = usernameInput,
                passwordInput = passwordInput,
                requiredRole = enforcedRole
            )
            result.onSuccess { profile ->
                if (profile.role == UserRole.ADMIN && !settingsManager.isAuthorizedAdminEmail(firebaseEmail)) {
                    val attempted = firebaseEmail?.takeIf { it.isNotBlank() } ?: "No Google account signed in"
                    onResult(false, "Access Denied: '$attempted' is not authorized by the Academy Owner to access the Admin Portal.")
                    return@onSuccess
                }
                val cleanUser = usernameInput.trim()
                prefs.edit().putString("active_username", cleanUser).apply()
                activateCloudPortalSession(
                    profile = profile,
                    username = cleanUser,
                    lockDevice = lockDeviceToRole
                )
                triggerManualSync(silentIfEmpty = true)
                val appLabel = when (profile.role) {
                    UserRole.ADMIN -> "HQA Admin App"
                    UserRole.TEACHER -> "HQA Teacher App"
                    UserRole.PARENT -> "HQA Parent App"
                    UserRole.STUDENT -> "HQA Student App"
                }
                _snackbarMessage.emit("Live Connected to $appLabel: ${profile.displayName}")
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Invalid username or password.")
            }
        }
    }

    fun authenticateForPortal(
        usernameInput: String,
        passwordInput: String,
        requiredRole: UserRole,
        lockDeviceToRole: Boolean = false,
        onResult: (Boolean, String?) -> Unit
    ) {
        authenticateDirectSingleApp(
            usernameInput = usernameInput,
            passwordInput = passwordInput,
            requiredRole = requiredRole,
            lockDeviceToRole = lockDeviceToRole,
            onResult = onResult
        )
    }

    fun authenticateAdminWithConnectedGoogle(
        lockDeviceToRole: Boolean = false,
        onResult: (Boolean, String?) -> Unit
    ) {
        val enforcedRole = AppEditionConfig.ACTIVE_EDITION.prelockedRole ?: _lockedPortalRole.value
        if (enforcedRole != null && enforcedRole != UserRole.ADMIN) {
            onResult(false, "Google 1-Tap Admin Sync is only available in Admin Portal.")
            return
        }
        if (!settingsManager.isAuthorizedAdminEmail(firebaseEmail)) {
            val attempted = firebaseEmail?.takeIf { it.isNotBlank() } ?: "No Google account signed in"
            onResult(false, "Access Denied: '$attempted' is not authorized by the Academy Owner to access the Admin Portal.")
            return
        }
        viewModelScope.launch {
            if (!networkMonitor.refreshNow()) {
                onResult(false, "Internet connection is required to sync your Google Admin Firebase backend.")
                return@launch
            }
            val result = cloudRepository.authenticateAdminWithGoogleAccount(
                uid = firebaseUid,
                email = firebaseEmail
            )
            result.onSuccess { res ->
                prefs.edit().putString("active_username", res.username).apply()
                activateCloudPortalSession(
                    profile = res.profile,
                    username = res.username,
                    lockDevice = lockDeviceToRole
                )
                triggerManualSync(silentIfEmpty = true)
                _snackbarMessage.emit("Google Firebase Backend Synced (${res.profile.academyId})")
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to sync Google Admin Firebase backend.")
            }
        }
    }

    fun logout() {
        syncJob?.cancel()
        _isCloudSyncActive.value = false
        val previousRole = _currentUser.value.role
        repository.activePortalRole = UserRole.ADMIN
        repository.activeActorName = "Academy Administration"
        clearCachedProfile()
        prefs.edit()
            .remove("active_username")
            .remove("active_academy_id_$firebaseUid")
            .remove("bg_sync_role_$firebaseUid")
            .remove("bg_sync_display_name_$firebaseUid")
            .remove("bg_sync_teacher_id_$firebaseUid")
            .remove("bg_sync_class_ids_$firebaseUid")
            .remove("bg_sync_student_ids_$firebaseUid")
            .apply()
        AcademyNotificationHelper.cancelBackgroundNotificationSync(appContext)
        _currentUser.value = UserSession(
            role = previousRole,
            name = "Unauthenticated",
            username = "",
            isAuthenticated = false
        )
        val prelocked = AppEditionConfig.ACTIVE_EDITION.prelockedRole
        if (prelocked != null) {
            _portalState.value = loginStateForRole(prelocked)
        } else {
            lockDeviceToPortal(null)
            _portalState.value = AppPortalState.HUB
        }
        _activeAcademyId.value = FirestoreCloudMappers.ACADEMY_ID
        settingsManager.setActiveTenantForClaims(firebaseUid, FirestoreCloudMappers.ACADEMY_ID)
        viewModelScope.launch {
            runCatching { repository.clearAllLocalDataForAcademySwitch() }
            if (networkMonitor.refreshNow()) {
                runCatching { cloudRepository.clearCloudSession(firebaseUid) }
            }
            _snackbarMessage.emit("Logged out safely.")
        }
    }

    fun triggerManualSync(silentIfEmpty: Boolean = false) {
        if (!networkMonitor.refreshNow()) {
            if (!silentIfEmpty) {
                viewModelScope.launch {
                    _snackbarMessage.emit("Internet connection required for live cloud sync.")
                }
            }
            return
        }
        if (_isSyncingQueue.value) return
        viewModelScope.launch {
            _isSyncingQueue.value = true
            try {
                val synced = repository.flushPendingSyncQueue()
                if (synced > 0) {
                    _snackbarMessage.emit("Synced $synced offline change(s) to Live Cloud!")
                } else if (!silentIfEmpty) {
                    _snackbarMessage.emit("All Academy records are synced with Live Cloud.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!silentIfEmpty) {
                    _snackbarMessage.emit("Sync paused: ${e.localizedMessage ?: "Will retry when online"}")
                }
            } finally {
                _isSyncingQueue.value = false
            }
        }
    }

    // --- AI Islamic Quizzes (Firebase AI Logic + Offline Cache + Auto Portal Marks) ---
    fun generateAiQuiz(
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        questionCount: Int
    ) {
        viewModelScope.launch {
            _lastSubmittedAiResult.value = null
            _aiQuizUiState.value = AiQuizUiState.Loading
            val onlineNow = networkMonitor.refreshNow()
            val res = aiQuizRepository.generateQuiz(
                topic = topic,
                difficulty = difficulty,
                questionCount = questionCount,
                isOnline = onlineNow
            )
            res.onSuccess { quiz ->
                _aiQuizUiState.value = AiQuizUiState.Ready(quiz)
            }.onFailure { err ->
                _aiQuizUiState.value = AiQuizUiState.Error(
                    err.localizedMessage ?: "Failed to generate AI Islamic quiz."
                )
            }
        }
    }

    fun submitAiQuizResult(
        studentId: String?,
        topic: AiQuizTopic,
        difficulty: AiQuizDifficulty,
        quizTitle: String,
        totalQuestions: Int,
        correctAnswers: Int,
        isGeneratedByAi: Boolean,
        onComplete: (AiQuizAttempt) -> Unit = {}
    ) {
        val user = _currentUser.value
        viewModelScope.launch {
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val safeCorrect = correctAnswers.coerceIn(0, safeTotal)
            val res = repository.submitAiQuizAndUploadMarks(
                studentId = studentId,
                topic = topic,
                difficulty = difficulty,
                quizTitle = quizTitle,
                totalQuestions = safeTotal,
                correctAnswers = safeCorrect,
                isGeneratedByAi = isGeneratedByAi,
                submittedByRole = user.role,
                submittedByName = user.name.ifBlank { user.role.name }
            )
            val finalAttempt = res.getOrElse { err ->
                Log.w("AcademyViewModel", "Quiz portal persistence warning: ${err.message}", err)
                val pct = (safeCorrect * 100.0) / safeTotal
                val grade = when {
                    pct >= 90.0 -> "A+"
                    pct >= 80.0 -> "A"
                    pct >= 70.0 -> "B"
                    pct >= 60.0 -> "C"
                    pct >= 50.0 -> "D"
                    else -> "Needs Practice"
                }
                AiQuizAttempt(
                    id = "quiz_local_${System.currentTimeMillis()}",
                    studentId = studentId?.ifBlank { "practice" } ?: "practice",
                    studentName = "Practice Learner",
                    admissionNumber = "PRACTICE",
                    classId = "public",
                    className = "Islamic Quiz",
                    topic = topic.name,
                    difficulty = difficulty.name,
                    totalQuestions = safeTotal,
                    correctAnswers = safeCorrect,
                    obtainedMarks = (safeCorrect * 10).toDouble(),
                    totalMarks = (safeTotal * 10).toDouble(),
                    grade = grade,
                    quizTitle = quizTitle,
                    examId = "none",
                    markId = "",
                    submittedByRole = user.role.name,
                    submittedByName = user.name.ifBlank { user.role.name },
                    isGeneratedByAi = isGeneratedByAi,
                    attemptedDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                )
            }
            _lastSubmittedAiResult.value = finalAttempt
            _aiQuizUiState.value = AiQuizUiState.Idle
            val msg = if (finalAttempt.examId != "none") {
                "MashaAllah! Marks (${finalAttempt.obtainedMarks.toInt()}/${finalAttempt.totalMarks.toInt()} • ${finalAttempt.grade}) uploaded to Portals!"
            } else {
                "کوئز مکمل: $safeCorrect/$safeTotal (${finalAttempt.grade})"
            }
            _snackbarMessage.emit(msg)
            onComplete(finalAttempt)
        }
    }

    fun resetAiQuizState() {
        _aiQuizUiState.value = AiQuizUiState.Idle
        _lastSubmittedAiResult.value = null
    }

    fun markAcademySetupCompletedInSettings(completed: Boolean = true) {
        settingsManager.markAcademySetupCompleted(completed)
    }

    fun saveAcademySettings(
        updated: AcademySettings,
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || user.role != UserRole.ADMIN) {
            onResult(false, "Only Academy Admin can update Academy & Payment settings.")
            return
        }
        viewModelScope.launch {
            repository.saveAcademySettings(updated)
                .onSuccess { saved ->
                    settingsManager.setLanguageMode(saved.languageCode)
                    settingsManager.markAcademySetupCompleted(true)
                    _snackbarMessage.emit("Saved settings for ${saved.academyName} (${saved.easyPaisaNumber}) — moved to Admin Settings")
                    onResult(true, null)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to save Academy & Payment settings."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    fun claimRollNumberForParentPortal(rollNumber: String) {
        val cleanRoll = rollNumber.trim().uppercase(Locale.US)
        if (cleanRoll.isBlank()) return
        settingsManager.claimRollNumber(cleanRoll)
        viewModelScope.launch {
            _snackbarMessage.emit("رزلٹ پیرنٹس پورٹل میں شامل ہو گیا ✓ ($cleanRoll)")
        }
    }

    fun lookupBoardResult(rollNumber: String) {
        val cleanRoll = rollNumber.trim().uppercase(Locale.US)
        if (cleanRoll.isBlank()) {
            _boardResultLookupState.value = BoardResultLookupState.Error("براہِ کرم طالب علم کا رول نمبر درج کریں۔")
            return
        }
        viewModelScope.launch {
            _boardResultLookupState.value = BoardResultLookupState.Loading
            val user = _currentUser.value
            val strictSingle = user.isAuthenticated
            val preferred = if (strictSingle) {
                listOf(_activeAcademyId.value.ifBlank { FirestoreCloudMappers.ACADEMY_ID })
            } else {
                listOfNotNull(
                    _activeAcademyId.value.takeIf { it.isNotBlank() },
                    cloudRepository.currentAcademyId.takeIf { it.isNotBlank() },
                    "acad_$firebaseUid",
                    FirestoreCloudMappers.ACADEMY_ID
                ).distinct()
            }
            val res = repository.lookupBoardResultByRollNo(cleanRoll, preferred, strictSingleAcademy = strictSingle)
            res.onSuccess { summary ->
                if (summary != null) {
                    if (user.isAuthenticated && (user.role == UserRole.PARENT || user.role == UserRole.STUDENT)) {
                        settingsManager.claimRollNumber(summary.rollNumber)
                        val portalName = if (user.role == UserRole.STUDENT) "اسٹوڈنٹ پورٹل" else "پیرنٹس پورٹل"
                        _snackbarMessage.emit("رزلٹ $portalName میں شامل ہو گیا ✓ (${summary.rollNumber})")
                    }
                    _boardResultLookupState.value = BoardResultLookupState.Found(summary)
                } else {
                    _boardResultLookupState.value = BoardResultLookupState.NotFound(cleanRoll)
                }
            }.onFailure { err ->
                _boardResultLookupState.value = BoardResultLookupState.Error(
                    err.localizedMessage ?: "رزلٹ تلاش کرنے میں مسئلہ پیش آیا۔"
                )
            }
        }
    }

    fun resetBoardResultLookup() {
        _boardResultLookupState.value = BoardResultLookupState.Idle
    }

    private fun parseCsvIds(raw: String): List<String> =
        raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()

    private fun saveCachedProfile(profile: CloudUserProfile) {
        val json = JSONObject().apply {
            put("userId", profile.userId)
            put("displayName", profile.displayName)
            put("role", profile.role.name)
            put("ticketHash", profile.ticketHash)
            put("academyId", profile.academyId)
            put("teacherId", profile.teacherId)
            put("assignedClassIds", JSONArray(profile.assignedClassIds))
            put("linkedStudentIds", JSONArray(profile.linkedStudentIds))
        }
        prefs.edit().putString("cached_cloud_profile_$firebaseUid", json.toString()).apply()
    }

    private fun loadCachedProfile(): CloudUserProfile? {
        val raw = prefs.getString("cached_cloud_profile_$firebaseUid", null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val role = runCatching { UserRole.valueOf(json.optString("role", "PARENT")) }
                .getOrDefault(UserRole.PARENT)
            val classIds = mutableListOf<String>()
            val cArr = json.optJSONArray("assignedClassIds")
            if (cArr != null) {
                for (i in 0 until cArr.length()) {
                    cArr.optString(i).takeIf { it.isNotBlank() }?.let { classIds.add(it) }
                }
            }
            val studIds = mutableListOf<String>()
            val sArr = json.optJSONArray("linkedStudentIds")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    sArr.optString(i).takeIf { it.isNotBlank() }?.let { studIds.add(it) }
                }
            }
            CloudUserProfile(
                userId = json.optString("userId", firebaseUid),
                displayName = json.optString("displayName", role.name),
                role = role,
                ticketHash = json.optString("ticketHash", ""),
                academyId = json.optString("academyId", FirestoreCloudMappers.ACADEMY_ID),
                teacherId = json.optString("teacherId", ""),
                assignedClassIds = classIds,
                linkedStudentIds = studIds
            )
        }.getOrNull()
    }

    private fun clearCachedProfile() {
        prefs.edit().remove("cached_cloud_profile_$firebaseUid").apply()
    }

    fun sendTestMobileNotification() {
        val user = _currentUser.value
        val alertNotif = AcademyNotification(
            id = "mobile_check_${System.currentTimeMillis()}",
            title = "Hafiz Quran Academy • Mobile Notification Active",
            message = "Assalamu Alaikum ${user.name}! Live mobile status-bar & lock-screen alerts are active on this device.",
            category = NotificationCategory.ANNOUNCEMENT,
            targetRoles = user.role.name,
            actorName = "System Check",
            actorRole = user.role.name,
            actorUid = firebaseUid,
            createdAt = System.currentTimeMillis()
        )
        AcademyNotificationHelper.showSystemNotification(appContext, alertNotif)
        viewModelScope.launch {
            _snackbarMessage.emit("Mobile notification sent to your phone status bar!")
        }
    }

    fun markNotificationRead(notificationId: String) {
        val updated = (_readNotificationIds.value + notificationId).toSet()
        _readNotificationIds.value = updated
        savePrefsIdSet(readPrefsKey, updated)
        viewModelScope.launch {
            repository.markNotificationAsRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val allIds = notifications.value.map { it.id }.toSet()
        val updated = (_readNotificationIds.value + allIds).toSet()
        _readNotificationIds.value = updated
        savePrefsIdSet(readPrefsKey, updated)
        viewModelScope.launch {
            repository.markAllNotificationsAsRead()
        }
    }

    private fun loadPrefsIdSet(key: String): Set<String> {
        return prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    }

    private fun savePrefsIdSet(key: String, ids: Set<String>) {
        // Keep up to 300 most recent entries to keep SharedPreferences compact
        val bounded = if (ids.size > 300) ids.toList().takeLast(300).toSet() else ids
        prefs.edit().putStringSet(key, bounded).apply()
    }

    /**
     * Allows resetting which single dedicated app this phone is configured for ONLY when logged out
     * (and when not using a prelocked build edition).
     */
    fun unlockPortalSelectionWhenLoggedOut() {
        if (_currentUser.value.isAuthenticated) return
        if (AppEditionConfig.ACTIVE_EDITION.prelockedRole != null) return
        lockDeviceToPortal(null)
        _portalState.value = AppPortalState.HUB
    }

    // --- Admin-Only Credential Management Actions ---
    fun savePortalCredentials(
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
        isActive: Boolean = true,
        onSuccess: () -> Unit
    ) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            viewModelScope.launch {
                _snackbarMessage.emit("Unauthorized: Only Admin can manage login credentials.")
            }
            return
        }
        viewModelScope.launch {
            if (role == UserRole.ADMIN) {
                isRotatingOwnAdminTicket = true
            }
            try {
                val res = repository.savePortalCredentials(
                    existingId = existingId,
                    name = name,
                    username = username,
                    password = password,
                    role = role,
                    phone = phone,
                    email = email,
                    teacherId = teacherId,
                    assignedClassIds = assignedClassIds,
                    linkedStudentIds = linkedStudentIds,
                    isActive = isActive
                )
                res.onSuccess { savedAcc ->
                    if (role == UserRole.ADMIN) {
                        val acadId = cloudRepository.currentAcademyId.ifBlank { FirestoreCloudMappers.ACADEMY_ID }
                        val restored = runCatching { cloudRepository.restoreCloudSession(firebaseUid) }.getOrNull()
                        val newHash = restored?.ticketHash?.takeIf { it.isNotBlank() }
                            ?: FirestoreCloudMappers.computeTicketHash(savedAcc.username, savedAcc.password)
                        prefs.edit().putString("active_username", savedAcc.username).apply()
                        activateCloudPortalSession(
                            profile = CloudUserProfile(
                                userId = firebaseUid,
                                displayName = savedAcc.name,
                                role = UserRole.ADMIN,
                                ticketHash = newHash,
                                academyId = restored?.academyId ?: acadId
                            ),
                            username = savedAcc.username,
                            lockDevice = true
                        )
                    }
                    _snackbarMessage.emit("Cloud Login saved for ${savedAcc.name} (@${savedAcc.username})")
                    onSuccess()
                }.onFailure {
                    _snackbarMessage.emit("Credential error: ${it.localizedMessage}")
                }
            } finally {
                isRotatingOwnAdminTicket = false
            }
        }
    }

    fun changeAdminOwnCredentials(
        newUsername: String,
        newPassword: String,
        displayName: String = "Nazim-e-Aala (Admin)",
        onResult: (Boolean, String?) -> Unit
    ) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            onResult(false, "Unauthorized: Only signed-in Admin can change Admin credentials.")
            return
        }
        viewModelScope.launch {
            isRotatingOwnAdminTicket = true
            try {
                val res = repository.changeAdminOwnCredentials(newUsername, newPassword, displayName)
                res.onSuccess { (account, cloudProfile) ->
                    val acadId = cloudRepository.currentAcademyId.ifBlank { FirestoreCloudMappers.ACADEMY_ID }
                    val effectiveProfile = cloudProfile ?: CloudUserProfile(
                        userId = firebaseUid,
                        displayName = account.name,
                        role = UserRole.ADMIN,
                        ticketHash = FirestoreCloudMappers.computeScopedTicketHash(
                            acadId,
                            account.username,
                            account.password
                        ),
                        academyId = acadId
                    )
                    prefs.edit().putString("active_username", account.username).apply()
                    activateCloudPortalSession(
                        profile = effectiveProfile,
                        username = account.username,
                        lockDevice = true
                    )
                    _snackbarMessage.emit("Admin Username & Password changed to @${account.username}")
                    onResult(true, null)
                }.onFailure { err ->
                    onResult(false, err.localizedMessage ?: "Failed to update Admin credentials.")
                }
            } finally {
                isRotatingOwnAdminTicket = false
            }
        }
    }

    fun recoverOrResetAdminCredentials(
        newUsername: String,
        newPassword: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            if (!networkMonitor.refreshNow()) {
                onResult(false, "Internet connection is required to reset Admin credentials.")
                return@launch
            }

            val result = cloudRepository.recoverOrResetAdminCredentials(
                uid = firebaseUid,
                email = firebaseEmail,
                newUsername = newUsername,
                newPassword = newPassword
            )
            result.onSuccess { profile ->
                val cleanUser = newUsername.trim()
                prefs.edit().putString("active_username", cleanUser).apply()
                activateCloudPortalSession(
                    profile = profile,
                    username = cleanUser,
                    lockDevice = true
                )
                _snackbarMessage.emit("Admin Login Reset & Connected: @${cleanUser}")
                onResult(true, null)
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "Admin reset failed.")
            }
        }
    }

    fun toggleUserAccountActive(userId: String, isActive: Boolean) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.toggleUserAccountActive(userId, isActive)
                .onSuccess {
                    _snackbarMessage.emit(if (isActive) "Login account activated in Cloud" else "Login account suspended in Cloud")
                }
                .onFailure {
                    _snackbarMessage.emit("Error: ${it.localizedMessage}")
                }
        }
    }

    fun deleteUserAccount(userId: String) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteUserAccount(userId)
                .onSuccess { _snackbarMessage.emit("Login account deleted from Cloud") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    // --- Student Actions ---
    fun admitStudent(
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
        collectAdmissionFeeNow: Boolean = false,
        onSuccess: (Student) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.admitStudent(
                fullName = fullName,
                guardianName = guardianName,
                dateOfBirth = dateOfBirth,
                admissionDate = admissionDate,
                gender = gender,
                contactNumber = contactNumber,
                alternateContact = alternateContact,
                address = address,
                classId = classId,
                className = className,
                teacherId = teacherId,
                teacherName = teacherName,
                quranLevel = quranLevel,
                monthlyFee = monthlyFee,
                feeCategory = feeCategory,
                isFsEligible = isFsEligible,
                notes = notes,
                parentUsername = parentUsername,
                parentPassword = parentPassword,
                photoUri = photoUri,
                branchId = branchId,
                branchName = branchName,
                admissionFee = admissionFee,
                collectAdmissionFeeNow = collectAdmissionFeeNow
            )
            result.onSuccess {
                _snackbarMessage.emit("Student admitted & synced: ${it.fullName} (${it.admissionNumber})")
                onSuccess(it)
            }.onFailure {
                _snackbarMessage.emit("Failed: ${it.localizedMessage}")
            }
        }
    }

    fun updateStudent(student: Student, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateStudent(student)
                .onSuccess {
                    _snackbarMessage.emit("Student details updated & synced: ${it.fullName}")
                    onComplete()
                }
                .onFailure {
                    _snackbarMessage.emit("Failed to update student: ${it.localizedMessage}")
                }
        }
    }

    fun setStudentStatus(studentId: String, status: StudentStatus) {
        if (status == StudentStatus.WITHDRAWN) {
            withdrawStudentPermanently(studentId)
            return
        }
        viewModelScope.launch {
            repository.setStudentStatus(studentId, status)
            _snackbarMessage.emit("Student status set to ${status.name}")
        }
    }

    fun completeStudentCourseAndIssueCertificate(
        studentId: String,
        completedCourse: String,
        completionDate: String,
        certificateNumber: String,
        finalGrade: String,
        teacherNameOverride: String,
        certificateRemarks: String,
        onCompleted: (Student) -> Unit
    ) {
        viewModelScope.launch {
            repository.completeStudentCourseAndIssueCertificate(
                studentId = studentId,
                completedCourse = completedCourse,
                completionDate = completionDate,
                certificateNumber = certificateNumber,
                finalGrade = finalGrade,
                teacherNameOverride = teacherNameOverride,
                certificateRemarks = certificateRemarks
            ).onSuccess { updated ->
                _snackbarMessage.emit("MashaAllah! Course Completed & Sanad Ready: ${updated.fullName}")
                onCompleted(updated)
            }.onFailure { err ->
                _snackbarMessage.emit("Certificate error: ${err.localizedMessage}")
            }
        }
    }

    fun withdrawStudentPermanently(studentId: String) {
        viewModelScope.launch {
            repository.withdrawAndRemoveStudentPermanently(studentId)
                .onSuccess { label ->
                    _snackbarMessage.emit("Withdrawn & permanently removed from Cloud: $label")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Error removing student: ${err.localizedMessage}")
                }
        }
    }

    // --- Teacher Actions ---
    fun addTeacher(
        fullName: String,
        contactNumber: String,
        email: String,
        address: String,
        assignedClasses: String,
        assignedClassIds: String,
        joiningDate: String,
        notes: String,
        teacherUsername: String = "",
        teacherPassword: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.addTeacher(
                fullName, contactNumber, email, address,
                assignedClasses, assignedClassIds, joiningDate, notes,
                teacherUsername, teacherPassword
            )
            result.onSuccess {
                _snackbarMessage.emit("Teacher registered & synced: ${it.fullName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Error: ${it.localizedMessage}")
            }
        }
    }

    fun updateTeacherDetails(
        teacher: Teacher,
        assignedClassIdsCsv: String,
        teacherUsername: String = "",
        teacherPassword: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.updateTeacherDetails(teacher, assignedClassIdsCsv, teacherUsername, teacherPassword)
                .onSuccess {
                    _snackbarMessage.emit("Teacher updated & synced: ${it.fullName}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Error updating teacher: ${it.localizedMessage}")
                }
        }
    }

    fun deleteTeacher(teacherId: String) {
        viewModelScope.launch {
            repository.deleteTeacher(teacherId)
                .onSuccess { name ->
                    _snackbarMessage.emit("Teacher removed from Cloud: $name")
                }
                .onFailure {
                    _snackbarMessage.emit("Error removing teacher: ${it.localizedMessage}")
                }
        }
    }

    // --- Class Actions ---
    fun addClass(
        name: String,
        section: String,
        roomNumber: String,
        capacity: Int,
        teacherId: String,
        teacherName: String,
        scheduleInfo: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.addClass(name, section, roomNumber, capacity, teacherId, teacherName, scheduleInfo)
            res.onSuccess {
                _snackbarMessage.emit("Class added & synced: ${it.name}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Error: ${it.localizedMessage}")
            }
        }
    }

    fun updateClassDetails(academyClass: AcademyClass, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateClassDetails(academyClass)
                .onSuccess {
                    _snackbarMessage.emit("Class updated & synced: ${it.name}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Error updating class: ${it.localizedMessage}")
                }
        }
    }

    fun deleteClass(classId: String) {
        viewModelScope.launch {
            repository.deleteClass(classId)
                .onSuccess { name ->
                    _snackbarMessage.emit("Class deleted & students unassigned: $name")
                }
                .onFailure {
                    _snackbarMessage.emit("Error deleting class: ${it.localizedMessage}")
                }
        }
    }

    // --- Attendance ---
    fun saveAttendance(
        classId: String,
        className: String,
        date: String,
        records: Map<String, AttendanceStatus>,
        remarks: Map<String, String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val teacherId = _currentUser.value.teacherId ?: "Admin"
            val res = repository.saveClassAttendance(classId, className, date, records, remarks, teacherId)
            res.onSuccess { count ->
                _snackbarMessage.emit("Attendance synced live for $count students")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Attendance save failed: ${it.localizedMessage}")
            }
        }
    }

    fun deleteAttendanceRecord(attendanceId: String) {
        viewModelScope.launch {
            repository.deleteAttendanceRecord(attendanceId)
                .onSuccess { _snackbarMessage.emit("Attendance record removed") }
                .onFailure { _snackbarMessage.emit("Error removing attendance: ${it.localizedMessage}") }
        }
    }

    fun clearClassAttendanceForDate(classId: String, date: String) {
        viewModelScope.launch {
            repository.deleteClassAttendanceForDate(classId, date)
                .onSuccess { count ->
                    _snackbarMessage.emit("Cleared $count attendance records for $date")
                }
                .onFailure {
                    _snackbarMessage.emit("Error clearing attendance: ${it.localizedMessage}")
                }
        }
    }

    // --- Quran Progress ---
    fun recordQuranProgress(
        studentId: String,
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
        isLessonCompleted: Boolean = true,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val teacherId = _currentUser.value.teacherId ?: "Teacher"
            val teacherName = _currentUser.value.name
            val res = repository.recordQuranProgress(
                studentId = studentId,
                teacherId = teacherId,
                teacherName = teacherName,
                date = date,
                surahName = surahName,
                surahNumber = surahNumber,
                juzNumber = juzNumber,
                sabaqStart = sabaqStart,
                sabaqEnd = sabaqEnd,
                rating = rating,
                sabqiSummary = sabqiSummary,
                manzilSummary = manzilSummary,
                mistakesCount = mistakesCount,
                teacherRemarks = teacherRemarks,
                nextTarget = nextTarget,
                isLessonCompleted = isLessonCompleted
            )
            res.onSuccess {
                _snackbarMessage.emit("Quran progress synced live for ${it.studentName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Failed to record progress: ${it.localizedMessage}")
            }
        }
    }

    fun updateQuranProgress(record: QuranProgressRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateQuranProgress(record)
                .onSuccess {
                    _snackbarMessage.emit("Quran lesson updated for ${it.studentName}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Failed to update lesson: ${it.localizedMessage}")
                }
        }
    }

    fun deleteQuranProgress(progressId: String) {
        viewModelScope.launch {
            repository.deleteQuranProgress(progressId)
                .onSuccess { _snackbarMessage.emit("Quran lesson record deleted") }
                .onFailure { _snackbarMessage.emit("Failed to delete lesson: ${it.localizedMessage}") }
        }
    }

    // --- Namaz & Masnoon Dua Logs ---
    fun recordNamazLog(
        studentId: String,
        date: String,
        prayerName: String,
        duaOrSurahTopic: String,
        rating: NamazProgressRating,
        wuduAndPostureNotes: String,
        teacherRemarks: String,
        nextTarget: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val teacherId = _currentUser.value.teacherId ?: "Admin"
            val teacherName = _currentUser.value.name
            repository.recordNamazLog(
                studentId = studentId,
                teacherId = teacherId,
                teacherName = teacherName,
                date = date,
                prayerName = prayerName,
                duaOrSurahTopic = duaOrSurahTopic,
                rating = rating,
                wuduAndPostureNotes = wuduAndPostureNotes,
                teacherRemarks = teacherRemarks,
                nextTarget = nextTarget
            ).onSuccess {
                _snackbarMessage.emit("Namaz log synced live for ${it.studentName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Failed to save Namaz log: ${it.localizedMessage}")
            }
        }
    }

    fun updateNamazLog(record: NamazLogRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateNamazLog(record)
                .onSuccess {
                    _snackbarMessage.emit("Namaz log updated for ${it.studentName}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Failed to update Namaz log: ${it.localizedMessage}")
                }
        }
    }

    fun deleteNamazLog(logId: String) {
        viewModelScope.launch {
            repository.deleteNamazLog(logId)
                .onSuccess { _snackbarMessage.emit("Namaz log removed") }
                .onFailure { _snackbarMessage.emit("Failed to remove Namaz log: ${it.localizedMessage}") }
        }
    }

    // --- Madni Qaida Logs ---
    fun recordMadniQaidaLog(
        studentId: String,
        date: String,
        lessonNumber: Int,
        lessonTitle: String,
        pageNumber: Int,
        linesCovered: String,
        rating: QuranProgressRating,
        revisionSummary: String,
        mistakesCount: Int,
        teacherRemarks: String,
        nextTarget: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val teacherId = _currentUser.value.teacherId ?: "Admin"
            val teacherName = _currentUser.value.name
            repository.recordMadniQaidaLog(
                studentId = studentId,
                teacherId = teacherId,
                teacherName = teacherName,
                date = date,
                lessonNumber = lessonNumber,
                lessonTitle = lessonTitle,
                pageNumber = pageNumber,
                linesCovered = linesCovered,
                rating = rating,
                revisionSummary = revisionSummary,
                mistakesCount = mistakesCount,
                teacherRemarks = teacherRemarks,
                nextTarget = nextTarget
            ).onSuccess {
                _snackbarMessage.emit("Madni Qaida log synced live for ${it.studentName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Failed to save Qaida log: ${it.localizedMessage}")
            }
        }
    }

    fun updateMadniQaidaLog(record: MadniQaidaLogRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateMadniQaidaLog(record)
                .onSuccess {
                    _snackbarMessage.emit("Madni Qaida log updated for ${it.studentName}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Failed to update Qaida log: ${it.localizedMessage}")
                }
        }
    }

    fun deleteMadniQaidaLog(logId: String) {
        viewModelScope.launch {
            repository.deleteMadniQaidaLog(logId)
                .onSuccess { _snackbarMessage.emit("Madni Qaida log removed") }
                .onFailure { _snackbarMessage.emit("Failed to remove Qaida log: ${it.localizedMessage}") }
        }
    }

    // --- Student Leave Requests (Parent Submit & Admin/Teacher Approve or Reject) ---
    fun submitLeaveRequest(
        studentId: String,
        leaveType: String,
        fromDate: String,
        toDate: String,
        reason: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = _currentUser.value
            repository.submitLeaveRequest(
                studentId = studentId,
                parentUid = firebaseUid,
                parentName = user.name,
                leaveType = leaveType,
                fromDate = fromDate,
                toDate = toDate,
                reason = reason
            ).onSuccess {
                _snackbarMessage.emit("Leave application submitted for ${it.studentName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Leave submission error: ${it.localizedMessage}")
            }
        }
    }

    fun reviewLeaveRequest(
        leaveId: String,
        approved: Boolean,
        remarks: String,
        onSuccess: () -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin or Assigned Teacher can approve or reject leaves.")
            }
            return
        }
        viewModelScope.launch {
            repository.reviewLeaveRequest(
                leaveId = leaveId,
                approved = approved,
                reviewerName = user.name,
                reviewerRole = user.role.name,
                reviewerRemarks = remarks
            ).onSuccess {
                val msg = if (approved) {
                    "Leave Approved & Attendance marked as LEAVE for ${it.studentName}"
                } else {
                    "Leave Rejected for ${it.studentName}"
                }
                _snackbarMessage.emit(msg)
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Leave review failed: ${it.localizedMessage}")
            }
        }
    }

    fun deleteLeaveRequest(leaveId: String) {
        viewModelScope.launch {
            repository.deleteLeaveRequest(leaveId)
                .onSuccess { _snackbarMessage.emit("Leave request cancelled/removed") }
                .onFailure { _snackbarMessage.emit("Failed to cancel leave request: ${it.localizedMessage}") }
        }
    }

    // --- Exams Management & Role-Restricted Marks Entry ---
    fun createOrUpdateExam(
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
        onSuccess: (AcademyExam) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin or Assigned Teacher can create or edit exams.")
            }
            return
        }
        viewModelScope.launch {
            val allowedClassIds: Set<String>? = if (user.role == UserRole.TEACHER) {
                val dbAssignedIds = localDb.classDao().getAllClasses()
                    .filter { cls ->
                        (user.teacherId != null && cls.assignedTeacherId == user.teacherId) ||
                            cls.id in user.assignedClassIds
                    }
                    .map { it.id }
                (dbAssignedIds + user.assignedClassIds).toSet()
            } else {
                null
            }
            val creatorLabel = if (user.role == UserRole.TEACHER) "${user.name} (Ustadh)" else user.name
            repository.createOrUpdateExam(
                existingId = existingId,
                title = title,
                examType = examType,
                subjectName = subjectName,
                classId = classId,
                academicTerm = academicTerm,
                examDate = examDate,
                totalMarks = totalMarks,
                passingMarks = passingMarks,
                instructions = instructions,
                createdByAdminName = creatorLabel,
                allowedClassIds = allowedClassIds
            ).onSuccess { exam ->
                _snackbarMessage.emit("Exam saved & synced: ${exam.title}")
                onSuccess(exam)
            }.onFailure { err ->
                _snackbarMessage.emit("Exam save error: ${err.localizedMessage}")
            }
        }
    }

    fun deleteExam(examId: String) {
        val user = _currentUser.value
        if (!user.isAuthenticated || user.role != UserRole.ADMIN) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin can delete exams.")
            }
            return
        }
        viewModelScope.launch {
            repository.deleteExam(examId)
                .onSuccess { title ->
                    _snackbarMessage.emit("Exam & linked marks deleted: $title")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Exam delete error: ${err.localizedMessage}")
                }
        }
    }

    fun saveExamMark(
        examId: String,
        studentId: String,
        obtainedMarks: Double,
        isAbsent: Boolean,
        remarks: String,
        onSuccess: () -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Unauthorized: Only Admin or Assigned Teacher can upload marks.")
            }
            return
        }
        viewModelScope.launch {
            repository.saveExamMark(
                examId = examId,
                studentId = studentId,
                obtainedMarks = obtainedMarks,
                isAbsent = isAbsent,
                remarks = remarks,
                gradedByTeacherId = user.teacherId ?: "Admin",
                gradedByTeacherName = user.name
            ).onSuccess { mark ->
                _snackbarMessage.emit("Marks uploaded for ${mark.studentName}: ${if (mark.isAbsent) "Absent" else "${mark.obtainedMarks}/${mark.totalMarks}"}")
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.emit("Failed to upload marks: ${err.localizedMessage}")
            }
        }
    }

    fun saveBatchExamMarks(
        examId: String,
        studentMarks: List<Triple<String, Double, Boolean>>,
        remarksMap: Map<String, String>,
        onSuccess: () -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Unauthorized: Only Admin or Assigned Teacher can upload marks.")
            }
            return
        }
        viewModelScope.launch {
            repository.saveBatchExamMarks(
                examId = examId,
                studentMarks = studentMarks,
                remarksMap = remarksMap,
                gradedByTeacherId = user.teacherId ?: "Admin",
                gradedByTeacherName = user.name
            ).onSuccess { count ->
                _snackbarMessage.emit("Uploaded & synced marks for $count students")
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.emit("Batch marks upload failed: ${err.localizedMessage}")
            }
        }
    }

    fun deleteExamMark(markId: String) {
        val user = _currentUser.value
        if (!user.isAuthenticated || user.role != UserRole.ADMIN) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin can delete marks.")
            }
            return
        }
        viewModelScope.launch {
            repository.deleteExamMark(markId)
                .onSuccess { label ->
                    _snackbarMessage.emit("Marks entry deleted: $label")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Delete marks failed: ${err.localizedMessage}")
                }
        }
    }

    // --- Fees & Challans ---
    fun generateChallan(
        studentId: String,
        billingMonth: String,
        billingYear: Int,
        dueDate: String,
        additionalCharges: Double = 0.0,
        manualDiscount: Double = 0.0,
        admissionFee: Double = 0.0,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.generateChallanForStudent(
                studentId = studentId,
                billingMonth = billingMonth,
                billingYear = billingYear,
                dueDate = dueDate,
                additionalCharges = additionalCharges,
                manualDiscount = manualDiscount,
                admissionFee = admissionFee
            )
            res.onSuccess {
                _snackbarMessage.emit("Challan #${it.challanNumber} generated & synced live")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Challan generation error: ${it.localizedMessage}")
            }
        }
    }

    fun generateBulkChallans(
        classId: String?,
        billingMonth: String,
        billingYear: Int,
        dueDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.generateBulkChallans(classId, billingMonth, billingYear, dueDate)
            res.onSuccess { count ->
                _snackbarMessage.emit("Generated & synced $count fee challans for $billingMonth $billingYear")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Bulk generation error: ${it.localizedMessage}")
            }
        }
    }

    fun updateChallanDetails(challan: FeeChallan, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateChallanDetails(challan)
                .onSuccess {
                    _snackbarMessage.emit("Challan #${it.challanNumber} updated & synced")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Error updating challan: ${it.localizedMessage}")
                }
        }
    }

    fun deleteChallan(challanId: String) {
        viewModelScope.launch {
            repository.deleteChallan(challanId)
                .onSuccess { chNo ->
                    _snackbarMessage.emit("Challan #$chNo deleted from Cloud")
                }
                .onFailure {
                    _snackbarMessage.emit("Error deleting challan: ${it.localizedMessage}")
                }
        }
    }

    fun recordPayment(
        challanId: String,
        amount: Double,
        paymentMethod: String,
        remarks: String,
        transactionId: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val receivedBy = _currentUser.value.name
            val res = repository.recordPayment(challanId, amount, paymentMethod, receivedBy, remarks, transactionId)
            res.onSuccess { payment ->
                _snackbarMessage.emit("Payment Rs. ${payment.amount.toInt()} synced live (${payment.receiptNumber})")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("Payment error: ${it.localizedMessage}")
            }
        }
    }

    fun updatePaymentDetails(payment: FeePayment, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updatePaymentDetails(payment)
                .onSuccess {
                    _snackbarMessage.emit("Payment receipt ${it.receiptNumber} updated & challan synced")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Error updating payment: ${it.localizedMessage}")
                }
        }
    }

    fun deletePayment(paymentId: String) {
        viewModelScope.launch {
            repository.deletePayment(paymentId)
                .onSuccess { recNo ->
                    _snackbarMessage.emit("Payment receipt $recNo removed & challan balance adjusted")
                }
                .onFailure {
                    _snackbarMessage.emit("Error deleting payment: ${it.localizedMessage}")
                }
        }
    }

    // --- Fee Sabilillah (FS) ---
    fun submitFsApplication(
        studentId: String,
        category: String,
        assistanceType: AssistanceType,
        amount: Double,
        startDate: String,
        confidentialRemarks: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.submitFsApplication(
                studentId, category, assistanceType, amount, startDate, confidentialRemarks
            )
            res.onSuccess {
                _snackbarMessage.emit("FS application submitted & synced for ${it.studentName}")
                onSuccess()
            }.onFailure {
                _snackbarMessage.emit("FS submission error: ${it.localizedMessage}")
            }
        }
    }

    fun updateFsStatus(record: FeeSabilillahRecord, approved: Boolean, remarks: String) {
        viewModelScope.launch {
            val updated = record.copy(
                approvalStatus = if (approved) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED,
                approverName = _currentUser.value.name,
                approvalDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                confidentialRemarks = if (remarks.isNotBlank()) remarks else record.confidentialRemarks
            )
            repository.updateFsRecord(updated)
            _snackbarMessage.emit("FS application ${if (approved) "Approved" else "Rejected"} & synced")
        }
    }

    fun updateFsDetails(record: FeeSabilillahRecord, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val updated = if (record.approvalStatus != ApprovalStatus.PENDING && record.approverName.isBlank()) {
                record.copy(
                    approverName = _currentUser.value.name,
                    approvalDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                )
            } else {
                record
            }
            repository.updateFsRecord(updated)
            _snackbarMessage.emit("FS record updated & synced for ${updated.studentName}")
            onSuccess()
        }
    }

    fun deleteFsRecord(fsId: String) {
        viewModelScope.launch {
            repository.deleteFsRecord(fsId)
                .onSuccess { name ->
                    _snackbarMessage.emit("FS record removed for $name")
                }
                .onFailure {
                    _snackbarMessage.emit("Error removing FS record: ${it.localizedMessage}")
                }
        }
    }

    // --- Announcements ---
    fun postAnnouncement(title: String, content: String, targetRole: String, priority: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.postAnnouncement(title, content, targetRole, priority)
            _snackbarMessage.emit("Announcement published live to connected apps")
            onSuccess()
        }
    }

    fun updateAnnouncement(announcement: Announcement, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.updateAnnouncementDetails(announcement)
                .onSuccess {
                    _snackbarMessage.emit("Notice updated & synced: ${it.title}")
                    onSuccess()
                }
                .onFailure {
                    _snackbarMessage.emit("Error updating notice: ${it.localizedMessage}")
                }
        }
    }

    fun deleteAnnouncement(announcementId: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(announcementId)
                .onSuccess { title ->
                    _snackbarMessage.emit("Notice removed: $title")
                }
                .onFailure {
                    _snackbarMessage.emit("Error removing notice: ${it.localizedMessage}")
                }
        }
    }

    // --- Academy Holidays ---
    fun saveAcademyHoliday(
        existingId: String? = null,
        date: String,
        title: String,
        reason: String,
        holidayType: HolidayType = HolidayType.ACADEMY_BREAK,
        onSuccess: (AcademyHoliday) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || user.role != UserRole.ADMIN) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin can declare or edit Academy Holidays.")
            }
            return
        }
        viewModelScope.launch {
            repository.saveAcademyHoliday(
                existingId = existingId,
                date = date,
                title = title,
                reason = reason,
                holidayType = holidayType,
                createdByName = user.name
            ).onSuccess { holiday ->
                val verb = if (existingId == null) "Holiday announced" else "Holiday updated"
                _snackbarMessage.emit("$verb: ${holiday.title} (${holiday.date})")
                onSuccess(holiday)
            }.onFailure { err ->
                _snackbarMessage.emit("Holiday error: ${err.localizedMessage}")
            }
        }
    }

    fun deleteAcademyHoliday(holidayId: String) {
        val user = _currentUser.value
        if (!user.isAuthenticated || user.role != UserRole.ADMIN) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin can remove Academy Holidays.")
            }
            return
        }
        viewModelScope.launch {
            repository.deleteAcademyHoliday(holidayId)
                .onSuccess { title ->
                    _snackbarMessage.emit("Holiday removed: $title")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Error removing holiday: ${err.localizedMessage}")
                }
        }
    }

    // --- Online Classes Management ---
    fun createOrUpdateOnlineClass(
        existingId: String? = null,
        title: String,
        classId: String,
        platform: OnlineClassPlatform,
        meetingLink: String,
        meetingCode: String,
        scheduledDate: String,
        startTime: String,
        endTime: String,
        topicDescription: String,
        status: OnlineClassStatus,
        onSuccess: (OnlineClassSession) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin or Assigned Teacher can schedule online classes.")
            }
            return
        }
        viewModelScope.launch {
            val allowedClassIds: Set<String>? = if (user.role == UserRole.TEACHER) {
                val dbAssignedIds = localDb.classDao().getAllClasses()
                    .filter { cls ->
                        (user.teacherId != null && cls.assignedTeacherId == user.teacherId) ||
                            cls.id in user.assignedClassIds
                    }
                    .map { it.id }
                (dbAssignedIds + user.assignedClassIds).toSet()
            } else {
                null
            }
            repository.createOrUpdateOnlineClass(
                existingId = existingId,
                title = title,
                classId = classId,
                platform = platform,
                meetingLink = meetingLink,
                meetingCode = meetingCode,
                scheduledDate = scheduledDate,
                startTime = startTime,
                endTime = endTime,
                topicDescription = topicDescription,
                status = status,
                actorName = user.name,
                actorRole = user.role,
                allowedClassIds = allowedClassIds
            ).onSuccess { session ->
                val statusTag = if (session.status == OnlineClassStatus.LIVE_NOW) "LIVE NOW" else "Scheduled"
                _snackbarMessage.emit("Online Class $statusTag & Parents Notified: ${session.title}")
                onSuccess(session)
            }.onFailure { err ->
                _snackbarMessage.emit("Online class error: ${err.localizedMessage}")
            }
        }
    }

    fun setOnlineClassStatus(sessionId: String, newStatus: OnlineClassStatus) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin or Assigned Teacher can update online class status.")
            }
            return
        }
        viewModelScope.launch {
            val allowedClassIds: Set<String>? = if (user.role == UserRole.TEACHER) {
                val dbAssignedIds = localDb.classDao().getAllClasses()
                    .filter { cls ->
                        (user.teacherId != null && cls.assignedTeacherId == user.teacherId) ||
                            cls.id in user.assignedClassIds
                    }
                    .map { it.id }
                (dbAssignedIds + user.assignedClassIds).toSet()
            } else {
                null
            }
            repository.updateOnlineClassStatus(sessionId, newStatus, allowedClassIds)
                .onSuccess { session ->
                    val label = when (session.status) {
                        OnlineClassStatus.LIVE_NOW -> "LIVE NOW — Parents Notified!"
                        OnlineClassStatus.COMPLETED -> "Marked Completed"
                        OnlineClassStatus.CANCELLED -> "Cancelled & Notified"
                        OnlineClassStatus.SCHEDULED -> "Set to Scheduled"
                    }
                    _snackbarMessage.emit("${session.title}: $label")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Status update failed: ${err.localizedMessage}")
                }
        }
    }

    fun deleteOnlineClass(sessionId: String) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Unauthorized action.")
            }
            return
        }
        viewModelScope.launch {
            val allowedClassIds: Set<String>? = if (user.role == UserRole.TEACHER) {
                val dbAssignedIds = localDb.classDao().getAllClasses()
                    .filter { cls ->
                        (user.teacherId != null && cls.assignedTeacherId == user.teacherId) ||
                            cls.id in user.assignedClassIds
                    }
                    .map { it.id }
                (dbAssignedIds + user.assignedClassIds).toSet()
            } else {
                null
            }
            repository.deleteOnlineClass(sessionId, allowedClassIds)
                .onSuccess { title ->
                    _snackbarMessage.emit("Online class removed: $title")
                }
                .onFailure { err ->
                    _snackbarMessage.emit("Error removing online class: ${err.localizedMessage}")
                }
        }
    }

    val cloudRepo: FirestoreCloudRepository
        get() = cloudRepository

    fun markLiveRoomStudentsPresent(
        classId: String,
        studentIds: List<String>
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch {
                _snackbarMessage.emit("Only Admin or Teacher can mark classroom attendance.")
            }
            return
        }
        viewModelScope.launch {
            repository.markLiveRoomStudentsPresent(
                classId = classId,
                studentIds = studentIds,
                markedByTeacherId = user.teacherId ?: user.userId
            ).onSuccess { count ->
                _snackbarMessage.emit("Marked $count Halaqah student(s) PRESENT from Live Room!")
            }.onFailure { err ->
                _snackbarMessage.emit("Attendance update failed: ${err.localizedMessage}")
            }
        }
    }

    // --- Section 5 & 19: Courses & Branches ---
    fun saveCourse(
        existingId: String? = null,
        name: String,
        description: String,
        durationMonths: Int,
        courseFee: Double,
        assignedTeacherId: String = "",
        isActive: Boolean = true,
        onSuccess: (AcademyCourse) -> Unit = {}
    ) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            viewModelScope.launch { _snackbarMessage.emit("Only Admin can manage courses.") }
            return
        }
        viewModelScope.launch {
            repository.saveCourse(existingId, name, description, durationMonths, courseFee, assignedTeacherId, isActive)
                .onSuccess { course ->
                    _snackbarMessage.emit("Course saved: ${course.name}")
                    onSuccess(course)
                }
                .onFailure { _snackbarMessage.emit("Course error: ${it.localizedMessage}") }
        }
    }

    fun deleteCourse(courseId: String) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteCourse(courseId)
                .onSuccess { _snackbarMessage.emit("Course deleted: $it") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    fun saveBranch(
        existingId: String? = null,
        name: String,
        code: String,
        address: String,
        phone: String,
        inChargeName: String,
        isMainBranch: Boolean,
        isActive: Boolean = true,
        onSuccess: (AcademyBranch) -> Unit = {}
    ) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            viewModelScope.launch { _snackbarMessage.emit("Only Admin can manage branches.") }
            return
        }
        viewModelScope.launch {
            repository.saveBranch(existingId, name, code, address, phone, inChargeName, isMainBranch, isActive)
                .onSuccess { branch ->
                    _snackbarMessage.emit("Branch saved: ${branch.name}")
                    onSuccess(branch)
                }
                .onFailure { _snackbarMessage.emit("Branch error: ${it.localizedMessage}") }
        }
    }

    fun deleteBranch(branchId: String) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteBranch(branchId)
                .onSuccess { _snackbarMessage.emit("Branch deleted: $it") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    // --- Section 14: Timetable & Rescheduling ---
    fun saveSchedule(
        existingId: String? = null,
        classId: String,
        dayOfWeek: String,
        startTime: String,
        endTime: String,
        subjectOrHalaqah: String,
        teacherId: String = "",
        teacherName: String = "",
        isRescheduled: Boolean = false,
        rescheduleNote: String = "",
        onSuccess: (ScheduleItem) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) {
            viewModelScope.launch { _snackbarMessage.emit("Only Admin or Teacher can manage timetable.") }
            return
        }
        viewModelScope.launch {
            repository.saveSchedule(
                existingId = existingId,
                classId = classId,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                subjectOrHalaqah = subjectOrHalaqah,
                teacherId = teacherId,
                teacherName = teacherName,
                isRescheduled = isRescheduled,
                rescheduleNote = rescheduleNote
            ).onSuccess { item ->
                _snackbarMessage.emit(if (isRescheduled) "Class rescheduled & Parents notified" else "Timetable slot saved")
                onSuccess(item)
            }.onFailure { _snackbarMessage.emit("Timetable error: ${it.localizedMessage}") }
        }
    }

    fun deleteSchedule(scheduleId: String) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteSchedule(scheduleId)
                .onSuccess { _snackbarMessage.emit("Timetable slot removed: $it") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    // --- Section 4: Teacher Attendance ---
    fun saveTeacherAttendance(
        teacherId: String,
        date: String,
        status: AttendanceStatus,
        remarks: String,
        onSuccess: (TeacherAttendanceRecord) -> Unit = {}
    ) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            viewModelScope.launch { _snackbarMessage.emit("Only Admin can mark Teacher Attendance.") }
            return
        }
        viewModelScope.launch {
            repository.saveTeacherAttendance(teacherId, date, status, remarks, _currentUser.value.name)
                .onSuccess { rec ->
                    _snackbarMessage.emit("Teacher attendance saved: ${rec.teacherName} (${rec.status.name})")
                    onSuccess(rec)
                }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    // --- Section 20: Digital Homework & Recitation Submissions ---
    fun saveDigitalHomework(
        existingId: String? = null,
        title: String,
        description: String,
        homeworkType: String,
        classId: String,
        dueDate: String,
        teacherFeedback: String = "",
        status: String = "ASSIGNED",
        onSuccess: (DigitalHomework) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) return
        viewModelScope.launch {
            repository.saveDigitalHomework(existingId, title, description, homeworkType, classId, dueDate, teacherFeedback, status)
                .onSuccess { hw ->
                    _snackbarMessage.emit("Homework saved: ${hw.title}")
                    onSuccess(hw)
                }
                .onFailure { _snackbarMessage.emit("Homework error: ${it.localizedMessage}") }
        }
    }

    fun submitHomeworkAsParent(
        homeworkId: String,
        studentId: String,
        note: String,
        onSuccess: (DigitalHomework) -> Unit = {}
    ) {
        if (!_currentUser.value.isAuthenticated) return
        viewModelScope.launch {
            repository.submitHomeworkAsParent(homeworkId, studentId, note)
                .onSuccess { hw ->
                    _snackbarMessage.emit("Homework submitted for ${hw.submittedByStudentName}")
                    onSuccess(hw)
                }
                .onFailure { _snackbarMessage.emit("Submission error: ${it.localizedMessage}") }
        }
    }

    fun deleteDigitalHomework(homeworkId: String) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) return
        viewModelScope.launch {
            repository.deleteDigitalHomework(homeworkId)
                .onSuccess { _snackbarMessage.emit("Homework removed: $it") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    fun submitRecitation(
        studentId: String,
        surahName: String,
        juzNumber: Int,
        ayatRange: String,
        durationSeconds: Int,
        localAudioPath: String,
        notes: String,
        onSuccess: (QuranRecitationSubmission) -> Unit = {}
    ) {
        if (!_currentUser.value.isAuthenticated) return
        viewModelScope.launch {
            repository.submitRecitation(studentId, surahName, juzNumber, ayatRange, durationSeconds, localAudioPath, notes)
                .onSuccess { rec ->
                    _snackbarMessage.emit("Tilawat recording submitted for ${rec.studentName}")
                    onSuccess(rec)
                }
                .onFailure { _snackbarMessage.emit("Recitation error: ${it.localizedMessage}") }
        }
    }

    fun reviewRecitation(
        recitationId: String,
        score: Double,
        maxScore: Double,
        rating: String,
        teacherFeedback: String,
        onSuccess: (QuranRecitationSubmission) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) return
        viewModelScope.launch {
            repository.reviewRecitation(recitationId, score, maxScore, rating, teacherFeedback, user.name)
                .onSuccess { rec ->
                    _snackbarMessage.emit("Recitation graded: ${rec.score.toInt()}/${rec.maxScore.toInt()}")
                    onSuccess(rec)
                }
                .onFailure { _snackbarMessage.emit("Review error: ${it.localizedMessage}") }
        }
    }

    fun deleteRecitation(recitationId: String) {
        if (!_currentUser.value.isAuthenticated) return
        viewModelScope.launch {
            repository.deleteRecitation(recitationId)
                .onSuccess { _snackbarMessage.emit("Recitation removed") }
                .onFailure { _snackbarMessage.emit("Error: ${it.localizedMessage}") }
        }
    }

    // --- Section 12: Hifaz 30-Para Management ---
    fun updateStudentHifaz(
        studentId: String,
        hifazStartDate: String,
        hifazCompletionDate: String,
        completedParasCsv: String,
        onSuccess: (Student) -> Unit = {}
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated || (user.role != UserRole.ADMIN && user.role != UserRole.TEACHER)) return
        viewModelScope.launch {
            repository.updateStudentHifaz(studentId, hifazStartDate, hifazCompletionDate, completedParasCsv)
                .onSuccess { st ->
                    val cnt = if (st.completedParasCsv.isBlank()) 0 else st.completedParasCsv.split(",").size
                    _snackbarMessage.emit("Hifaz updated for ${st.fullName}: $cnt/30 Paras")
                    onSuccess(st)
                }
                .onFailure { _snackbarMessage.emit("Hifaz update error: ${it.localizedMessage}") }
        }
    }

    // --- Section 1: Self Password Change (Admin / Teacher / Parent) ---
    fun changeOwnPassword(
        currentPassword: String,
        newPassword: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated) {
            onResult(false, "Please sign in first.")
            return
        }
        val effectiveUsername = user.username.ifBlank {
            prefs.getString("active_username", "") ?: ""
        }
        viewModelScope.launch {
            isRotatingOwnAdminTicket = true
            try {
                val cachedProfile = loadCachedProfile()
                val res = repository.changeOwnPassword(
                    username = effectiveUsername,
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    cloudProfile = cachedProfile
                )
                res.onSuccess { updatedProfile ->
                    if (updatedProfile != null) {
                        saveCachedProfile(updatedProfile)
                    }
                    _snackbarMessage.emit("Password updated successfully!")
                    onResult(true, null)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to change password."
                    onResult(false, msg)
                }
            } finally {
                isRotatingOwnAdminTicket = false
            }
        }
    }

    // --- Section 16, 17, 18: Reports, CSV Import, Backup & Restore, Activity Logs ---
    fun logActivity(actionType: String, targetEntity: String, details: String) {
        viewModelScope.launch {
            repository.logActivity(actionType, targetEntity, details, _currentUser.value.name, _currentUser.value.role.name)
        }
    }

    fun deleteActivityLog(logId: String) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteActivityLog(logId)
        }
    }

    fun exportReportCsv(reportType: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val csv = repository.exportReportCsv(reportType)
            onReady(csv)
        }
    }

    fun importStudentsFromCsv(csvText: String, onResult: (Boolean, String) -> Unit) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            onResult(false, "Only Admin can import student CSV records.")
            return
        }
        viewModelScope.launch {
            repository.importStudentsFromCsv(csvText)
                .onSuccess { count ->
                    val msg = "Imported $count student(s) successfully!"
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "CSV import failed."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    fun exportFullBackupJson(onReady: (String) -> Unit) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) return
        viewModelScope.launch {
            val json = repository.exportFullBackupJson()
            logActivity("BACKUP_EXPORT", "Academy Data", "Exported full JSON backup")
            onReady(json)
        }
    }

    fun restoreFromBackupJson(jsonStr: String, onResult: (Boolean, String) -> Unit) {
        if (!_currentUser.value.isAuthenticated || _currentUser.value.role != UserRole.ADMIN) {
            onResult(false, "Only Admin can restore Academy backups.")
            return
        }
        viewModelScope.launch {
            repository.restoreFromBackupJson(jsonStr)
                .onSuccess { count ->
                    val msg = "Restored $count record(s) from backup!"
                    _snackbarMessage.emit(msg)
                    onResult(true, msg)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Restore failed."
                    _snackbarMessage.emit(msg)
                    onResult(false, msg)
                }
        }
    }

    fun markStudentPrayerOnce(
        studentId: String,
        slot: DailyPrayerSlot,
        date: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
        onResult: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val user = _currentUser.value
        if (!user.isAuthenticated) {
            onResult(false, "Please sign in first.")
            return
        }
        viewModelScope.launch {
            repository.markStudentPrayerOnce(
                studentId = studentId,
                date = date,
                slot = slot,
                markedByUid = firebaseUid,
                markedByName = user.name
            ).onSuccess {
                val msg = "${slot.displayName} marked for $date (Locked for today)"
                _snackbarMessage.emit(msg)
                onResult(true, msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Already marked for today."
                _snackbarMessage.emit(msg)
                onResult(false, msg)
            }
        }
    }

    override fun onCleared() {
        syncJob?.cancel()
        networkMonitor.unregister()
        super.onCleared()
    }

    companion object {
        fun provideFactory(
            firebaseUid: String,
            firebaseEmail: String?
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val netMonitor = AcademyNetworkMonitor(app.applicationContext)
                val firestore = FirestoreCloudRepository.getConfiguredFirestore(app.applicationContext)
                val cloudRepo = FirestoreCloudRepository(firestore)
                val localDb = AcademyDatabase.getDatabase(app)
                val repository = AcademyRepository(localDb, cloudRepo, netMonitor).apply {
                    activeCloudUid = firebaseUid
                }
                val aiRepo = AiIslamicQuizRepository(localDb.cachedAiQuizDao())
                val prefs = app.getSharedPreferences("hqa_single_portal_lock", Context.MODE_PRIVATE)
                AcademyViewModel(
                    appContext = app.applicationContext,
                    repository = repository,
                    cloudRepository = cloudRepo,
                    localDb = localDb,
                    prefs = prefs,
                    firebaseUid = firebaseUid,
                    firebaseEmail = firebaseEmail,
                    networkMonitor = netMonitor,
                    aiQuizRepository = aiRepo
                )
            }
        }
    }
}
