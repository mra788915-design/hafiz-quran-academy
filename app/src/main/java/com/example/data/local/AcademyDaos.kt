package com.example.data.local

import androidx.room.*
import com.example.data.models.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY admissionNumber ASC")
    fun getAllStudentsFlow(): Flow<List<Student>>

    @Query("SELECT * FROM students ORDER BY admissionNumber ASC")
    suspend fun getAllStudents(): List<Student>

    @Query("SELECT * FROM students WHERE status = 'ACTIVE' ORDER BY fullName ASC")
    fun getActiveStudentsFlow(): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE status = 'ACTIVE' ORDER BY fullName ASC")
    suspend fun getActiveStudents(): List<Student>

    @Query("SELECT * FROM students WHERE classId = :classId AND status = 'ACTIVE' ORDER BY fullName ASC")
    fun getStudentsByClassFlow(classId: String): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE classId = :classId AND status = 'ACTIVE' ORDER BY fullName ASC")
    suspend fun getStudentsByClass(classId: String): List<Student>

    @Query("SELECT * FROM students WHERE teacherId = :teacherId AND status = 'ACTIVE' ORDER BY fullName ASC")
    fun getStudentsByTeacherFlow(teacherId: String): Flow<List<Student>>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: String): Student?

    @Query("SELECT * FROM students WHERE admissionNumber = :admNo LIMIT 1")
    suspend fun getStudentByAdmissionNo(admNo: String): Student?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: Student)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudents(students: List<Student>)

    @Update
    suspend fun updateStudent(student: Student)

    @Delete
    suspend fun deleteStudent(student: Student)

    @Query("SELECT * FROM students WHERE status = 'WITHDRAWN'")
    suspend fun getWithdrawnStudents(): List<Student>

    @Query("DELETE FROM students WHERE id = :studentId")
    suspend fun deleteStudentById(studentId: String)
}

@Dao
interface TeacherDao {
    @Query("SELECT * FROM teachers ORDER BY fullName ASC")
    fun getAllTeachersFlow(): Flow<List<Teacher>>

    @Query("SELECT * FROM teachers ORDER BY fullName ASC")
    suspend fun getAllTeachers(): List<Teacher>

    @Query("SELECT * FROM teachers WHERE id = :id LIMIT 1")
    suspend fun getTeacherById(id: String): Teacher?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeacher(teacher: Teacher)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeachers(teachers: List<Teacher>)

    @Update
    suspend fun updateTeacher(teacher: Teacher)

    @Delete
    suspend fun deleteTeacher(teacher: Teacher)

    @Query("DELETE FROM teachers WHERE id = :id")
    suspend fun deleteTeacherById(id: String)
}

@Dao
interface ClassDao {
    @Query("SELECT * FROM classes ORDER BY name ASC")
    fun getAllClassesFlow(): Flow<List<AcademyClass>>

    @Query("SELECT * FROM classes ORDER BY name ASC")
    suspend fun getAllClasses(): List<AcademyClass>

    @Query("SELECT * FROM classes WHERE id = :id LIMIT 1")
    suspend fun getClassById(id: String): AcademyClass?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClass(academyClass: AcademyClass)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<AcademyClass>)

    @Update
    suspend fun updateClass(academyClass: AcademyClass)

    @Delete
    suspend fun deleteClass(academyClass: AcademyClass)

    @Query("DELETE FROM classes WHERE id = :id")
    suspend fun deleteClassById(id: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance WHERE date = :date AND classId = :classId")
    fun getAttendanceByClassAndDateFlow(classId: String, date: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE date = :date AND classId = :classId")
    suspend fun getAttendanceByClassAndDate(classId: String, date: String): List<AttendanceRecord>

    @Query("SELECT * FROM attendance WHERE date = :date")
    suspend fun getAttendanceByDate(date: String): List<AttendanceRecord>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId ORDER BY date DESC")
    fun getAttendanceByStudentFlow(studentId: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId ORDER BY date DESC")
    suspend fun getAttendanceByStudent(studentId: String): List<AttendanceRecord>

    @Query("SELECT * FROM attendance WHERE date = :date AND studentId = :studentId LIMIT 1")
    suspend fun getStudentAttendanceForDate(studentId: String, date: String): AttendanceRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecord(record: AttendanceRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceRecords(records: List<AttendanceRecord>)

    @Query("SELECT * FROM attendance ORDER BY date DESC LIMIT 200")
    fun getAllAttendanceFlow(): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance ORDER BY date DESC")
    suspend fun getAllAttendance(): List<AttendanceRecord>

    @Query("SELECT * FROM attendance WHERE id = :id LIMIT 1")
    suspend fun getAttendanceById(id: String): AttendanceRecord?

    @Query("DELETE FROM attendance WHERE id = :id")
    suspend fun deleteAttendanceById(id: String)

    @Query("DELETE FROM attendance WHERE classId = :classId AND date = :date")
    suspend fun deleteAttendanceByClassAndDate(classId: String, date: String)

    @Query("DELETE FROM attendance WHERE studentId = :studentId")
    suspend fun deleteAttendanceByStudentId(studentId: String)
}

@Dao
interface QuranProgressDao {
    @Query("SELECT * FROM quran_progress WHERE studentId = :studentId ORDER BY date DESC")
    fun getProgressByStudentFlow(studentId: String): Flow<List<QuranProgressRecord>>

    @Query("SELECT * FROM quran_progress WHERE date = :date ORDER BY studentName ASC")
    fun getProgressByDateFlow(date: String): Flow<List<QuranProgressRecord>>

    @Query("SELECT * FROM quran_progress ORDER BY date DESC LIMIT 200")
    fun getAllProgressFlow(): Flow<List<QuranProgressRecord>>

    @Query("SELECT * FROM quran_progress ORDER BY date DESC")
    suspend fun getAllProgress(): List<QuranProgressRecord>

    @Query("SELECT * FROM quran_progress WHERE id = :id LIMIT 1")
    suspend fun getProgressById(id: String): QuranProgressRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(record: QuranProgressRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressList(records: List<QuranProgressRecord>)

    @Update
    suspend fun updateProgress(record: QuranProgressRecord)

    @Delete
    suspend fun deleteProgress(record: QuranProgressRecord)

    @Query("DELETE FROM quran_progress WHERE id = :id")
    suspend fun deleteProgressById(id: String)

    @Query("DELETE FROM quran_progress WHERE studentId = :studentId")
    suspend fun deleteProgressByStudentId(studentId: String)
}

@Dao
interface NamazLogDao {
    @Query("SELECT * FROM namaz_logs WHERE studentId = :studentId ORDER BY date DESC, timestamp DESC")
    fun getNamazLogsByStudentFlow(studentId: String): Flow<List<NamazLogRecord>>

    @Query("SELECT * FROM namaz_logs ORDER BY date DESC, timestamp DESC LIMIT 250")
    fun getAllNamazLogsFlow(): Flow<List<NamazLogRecord>>

    @Query("SELECT * FROM namaz_logs ORDER BY date DESC, timestamp DESC")
    suspend fun getAllNamazLogs(): List<NamazLogRecord>

    @Query("SELECT * FROM namaz_logs WHERE id = :id LIMIT 1")
    suspend fun getNamazLogById(id: String): NamazLogRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNamazLog(record: NamazLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNamazLogs(records: List<NamazLogRecord>)

    @Update
    suspend fun updateNamazLog(record: NamazLogRecord)

    @Query("DELETE FROM namaz_logs WHERE id = :id")
    suspend fun deleteNamazLogById(id: String)

    @Query("DELETE FROM namaz_logs WHERE studentId = :studentId")
    suspend fun deleteNamazLogsByStudentId(studentId: String)
}

@Dao
interface MadniQaidaLogDao {
    @Query("SELECT * FROM madni_qaida_logs WHERE studentId = :studentId ORDER BY date DESC, timestamp DESC")
    fun getQaidaLogsByStudentFlow(studentId: String): Flow<List<MadniQaidaLogRecord>>

    @Query("SELECT * FROM madni_qaida_logs ORDER BY date DESC, timestamp DESC LIMIT 250")
    fun getAllQaidaLogsFlow(): Flow<List<MadniQaidaLogRecord>>

    @Query("SELECT * FROM madni_qaida_logs ORDER BY date DESC, timestamp DESC")
    suspend fun getAllQaidaLogs(): List<MadniQaidaLogRecord>

    @Query("SELECT * FROM madni_qaida_logs WHERE id = :id LIMIT 1")
    suspend fun getQaidaLogById(id: String): MadniQaidaLogRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQaidaLog(record: MadniQaidaLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQaidaLogs(records: List<MadniQaidaLogRecord>)

    @Update
    suspend fun updateQaidaLog(record: MadniQaidaLogRecord)

    @Query("DELETE FROM madni_qaida_logs WHERE id = :id")
    suspend fun deleteQaidaLogById(id: String)

    @Query("DELETE FROM madni_qaida_logs WHERE studentId = :studentId")
    suspend fun deleteQaidaLogsByStudentId(studentId: String)
}

@Dao
interface LeaveRequestDao {
    @Query("SELECT * FROM leave_requests WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getLeavesByStudentFlow(studentId: String): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests ORDER BY createdAt DESC")
    fun getAllLeaveRequestsFlow(): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests ORDER BY createdAt DESC")
    suspend fun getAllLeaveRequests(): List<LeaveRequest>

    @Query("SELECT * FROM leave_requests WHERE id = :id LIMIT 1")
    suspend fun getLeaveById(id: String): LeaveRequest?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(leave: LeaveRequest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequests(leaves: List<LeaveRequest>)

    @Update
    suspend fun updateLeaveRequest(leave: LeaveRequest)

    @Query("DELETE FROM leave_requests WHERE id = :id")
    suspend fun deleteLeaveById(id: String)

    @Query("DELETE FROM leave_requests WHERE studentId = :studentId")
    suspend fun deleteLeavesByStudentId(studentId: String)
}

@Dao
interface FeeChallanDao {
    @Query("SELECT * FROM fee_challans ORDER BY createdAt DESC")
    fun getAllChallansFlow(): Flow<List<FeeChallan>>

    @Query("SELECT * FROM fee_challans ORDER BY createdAt DESC")
    suspend fun getAllChallans(): List<FeeChallan>

    @Query("SELECT * FROM fee_challans WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getChallansByStudentFlow(studentId: String): Flow<List<FeeChallan>>

    @Query("SELECT * FROM fee_challans WHERE id = :id LIMIT 1")
    suspend fun getChallanById(id: String): FeeChallan?

    @Query("SELECT * FROM fee_challans WHERE studentId = :studentId AND billingMonth = :month AND billingYear = :year LIMIT 1")
    suspend fun getChallanByStudentAndPeriod(studentId: String, month: String, year: Int): FeeChallan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallan(challan: FeeChallan)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallans(challans: List<FeeChallan>)

    @Update
    suspend fun updateChallan(challan: FeeChallan)

    @Delete
    suspend fun deleteChallan(challan: FeeChallan)

    @Query("DELETE FROM fee_challans WHERE id = :id")
    suspend fun deleteChallanById(id: String)

    @Query("DELETE FROM fee_challans WHERE studentId = :studentId")
    suspend fun deleteChallansByStudentId(studentId: String)
}

@Dao
interface FeePaymentDao {
    @Query("SELECT * FROM fee_payments ORDER BY timestamp DESC")
    fun getAllPaymentsFlow(): Flow<List<FeePayment>>

    @Query("SELECT * FROM fee_payments ORDER BY timestamp DESC")
    suspend fun getAllPayments(): List<FeePayment>

    @Query("SELECT * FROM fee_payments WHERE challanId = :challanId ORDER BY timestamp DESC")
    fun getPaymentsByChallanFlow(challanId: String): Flow<List<FeePayment>>

    @Query("SELECT * FROM fee_payments WHERE challanId = :challanId ORDER BY timestamp DESC")
    suspend fun getPaymentsByChallan(challanId: String): List<FeePayment>

    @Query("SELECT * FROM fee_payments WHERE id = :id LIMIT 1")
    suspend fun getPaymentById(id: String): FeePayment?

    @Query("SELECT * FROM fee_payments WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun getPaymentsByStudentFlow(studentId: String): Flow<List<FeePayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: FeePayment)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<FeePayment>)

    @Update
    suspend fun updatePayment(payment: FeePayment)

    @Delete
    suspend fun deletePayment(payment: FeePayment)

    @Query("DELETE FROM fee_payments WHERE id = :id")
    suspend fun deletePaymentById(id: String)

    @Query("DELETE FROM fee_payments WHERE challanId = :challanId")
    suspend fun deletePaymentsByChallanId(challanId: String)

    @Query("DELETE FROM fee_payments WHERE studentId = :studentId")
    suspend fun deletePaymentsByStudentId(studentId: String)
}

@Dao
interface FeeSabilillahDao {
    @Query("SELECT * FROM fs_records ORDER BY createdAt DESC")
    fun getAllFsRecordsFlow(): Flow<List<FeeSabilillahRecord>>

    @Query("SELECT * FROM fs_records ORDER BY createdAt DESC")
    suspend fun getAllFsRecords(): List<FeeSabilillahRecord>

    @Query("SELECT * FROM fs_records WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getFsByStudentFlow(studentId: String): Flow<List<FeeSabilillahRecord>>

    @Query("SELECT * FROM fs_records WHERE id = :id LIMIT 1")
    suspend fun getFsById(id: String): FeeSabilillahRecord?

    @Query("SELECT * FROM fs_records WHERE studentId = :studentId AND approvalStatus = 'APPROVED' LIMIT 1")
    suspend fun getApprovedFsForStudent(studentId: String): FeeSabilillahRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFsRecord(record: FeeSabilillahRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFsRecords(records: List<FeeSabilillahRecord>)

    @Update
    suspend fun updateFsRecord(record: FeeSabilillahRecord)

    @Delete
    suspend fun deleteFsRecord(record: FeeSabilillahRecord)

    @Query("DELETE FROM fs_records WHERE id = :id")
    suspend fun deleteFsById(id: String)

    @Query("DELETE FROM fs_records WHERE studentId = :studentId")
    suspend fun deleteFsByStudentId(studentId: String)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY timestamp DESC")
    fun getAllAnnouncementsFlow(): Flow<List<Announcement>>

    @Query("SELECT * FROM announcements ORDER BY timestamp DESC")
    suspend fun getAllAnnouncements(): List<Announcement>

    @Query("SELECT * FROM announcements WHERE id = :id LIMIT 1")
    suspend fun getAnnouncementById(id: String): Announcement?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: Announcement)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(announcements: List<Announcement>)

    @Update
    suspend fun updateAnnouncement(announcement: Announcement)

    @Delete
    suspend fun deleteAnnouncement(announcement: Announcement)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncementById(id: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules WHERE classId = :classId ORDER BY dayOfWeek ASC")
    fun getScheduleByClassFlow(classId: String): Flow<List<ScheduleItem>>

    @Query("SELECT * FROM schedules ORDER BY dayOfWeek ASC, startTime ASC")
    fun getAllSchedulesFlow(): Flow<List<ScheduleItem>>

    @Query("SELECT * FROM schedules ORDER BY dayOfWeek ASC, startTime ASC")
    suspend fun getAllSchedules(): List<ScheduleItem>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun getScheduleById(id: String): ScheduleItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<ScheduleItem>)

    @Update
    suspend fun updateSchedule(schedule: ScheduleItem)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: String)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY role ASC, name ASC")
    fun getAllUsersFlow(): Flow<List<UserAccount>>

    @Query("SELECT * FROM users ORDER BY role ASC, name ASC")
    suspend fun getAllUsers(): List<UserAccount>

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:loginId) OR (email != '' AND LOWER(email) = LOWER(:loginId)) LIMIT 1")
    suspend fun getUserByLoginId(loginId: String): UserAccount?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserAccount?

    @Query("SELECT * FROM users WHERE teacherId = :teacherId AND role = 'TEACHER' LIMIT 1")
    suspend fun getUserByTeacherId(teacherId: String): UserAccount?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserAccount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserAccount)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserAccount>)

    @Update
    suspend fun updateUser(user: UserAccount)

    @Delete
    suspend fun deleteUser(user: UserAccount)

    @Query("DELETE FROM users")
    suspend fun clearAllUsers()
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY examDate DESC, createdAt DESC")
    fun getAllExamsFlow(): Flow<List<AcademyExam>>

    @Query("SELECT * FROM exams ORDER BY examDate DESC, createdAt DESC")
    suspend fun getAllExams(): List<AcademyExam>

    @Query("SELECT * FROM exams WHERE classId = :classId ORDER BY examDate DESC, createdAt DESC")
    fun getExamsByClassFlow(classId: String): Flow<List<AcademyExam>>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: String): AcademyExam?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: AcademyExam)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<AcademyExam>)

    @Update
    suspend fun updateExam(exam: AcademyExam)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExamById(id: String)
}

@Dao
interface ExamMarkDao {
    @Query("SELECT * FROM exam_marks ORDER BY examDate DESC, timestamp DESC")
    fun getAllMarksFlow(): Flow<List<ExamMarkRecord>>

    @Query("SELECT * FROM exam_marks ORDER BY examDate DESC, timestamp DESC")
    suspend fun getAllMarks(): List<ExamMarkRecord>

    @Query("SELECT * FROM exam_marks WHERE examId = :examId ORDER BY studentName ASC")
    fun getMarksByExamFlow(examId: String): Flow<List<ExamMarkRecord>>

    @Query("SELECT * FROM exam_marks WHERE examId = :examId ORDER BY studentName ASC")
    suspend fun getMarksByExam(examId: String): List<ExamMarkRecord>

    @Query("SELECT * FROM exam_marks WHERE studentId = :studentId ORDER BY examDate DESC, timestamp DESC")
    fun getMarksByStudentFlow(studentId: String): Flow<List<ExamMarkRecord>>

    @Query("SELECT * FROM exam_marks WHERE studentId = :studentId ORDER BY examDate DESC, timestamp DESC")
    suspend fun getMarksByStudent(studentId: String): List<ExamMarkRecord>

    @Query("SELECT * FROM exam_marks WHERE examId = :examId AND studentId = :studentId LIMIT 1")
    suspend fun getMarkByExamAndStudent(examId: String, studentId: String): ExamMarkRecord?

    @Query("SELECT * FROM exam_marks WHERE id = :id LIMIT 1")
    suspend fun getMarkById(id: String): ExamMarkRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMark(record: ExamMarkRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarks(records: List<ExamMarkRecord>)

    @Update
    suspend fun updateMark(record: ExamMarkRecord)

    @Query("DELETE FROM exam_marks WHERE id = :id")
    suspend fun deleteMarkById(id: String)

    @Query("DELETE FROM exam_marks WHERE examId = :examId")
    suspend fun deleteMarksByExamId(examId: String)

    @Query("DELETE FROM exam_marks WHERE studentId = :studentId")
    suspend fun deleteMarksByStudentId(studentId: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 120")
    fun getAllNotificationsFlow(): Flow<List<AcademyNotification>>

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC LIMIT 120")
    suspend fun getAllNotifications(): List<AcademyNotification>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AcademyNotification)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotifications(notifications: List<AcademyNotification>)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllAsRead()
}

@Dao
interface OnlineClassDao {
    @Query("SELECT * FROM online_classes ORDER BY CASE WHEN status = 'LIVE_NOW' THEN 0 WHEN status = 'SCHEDULED' THEN 1 ELSE 2 END, scheduledDate DESC, createdAt DESC")
    fun getAllOnlineClassesFlow(): Flow<List<OnlineClassSession>>

    @Query("SELECT * FROM online_classes ORDER BY createdAt DESC")
    suspend fun getAllOnlineClasses(): List<OnlineClassSession>

    @Query("SELECT * FROM online_classes WHERE classId = :classId ORDER BY CASE WHEN status = 'LIVE_NOW' THEN 0 WHEN status = 'SCHEDULED' THEN 1 ELSE 2 END, scheduledDate DESC, createdAt DESC")
    fun getOnlineClassesByClassFlow(classId: String): Flow<List<OnlineClassSession>>

    @Query("SELECT * FROM online_classes WHERE id = :id LIMIT 1")
    suspend fun getOnlineClassById(id: String): OnlineClassSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOnlineClass(session: OnlineClassSession)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOnlineClasses(sessions: List<OnlineClassSession>)

    @Query("DELETE FROM online_classes WHERE id = :id")
    suspend fun deleteOnlineClassById(id: String)

    @Query("DELETE FROM online_classes WHERE classId = :classId")
    suspend fun deleteOnlineClassesByClassId(classId: String)
}

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays ORDER BY date DESC, createdAt DESC")
    fun getAllHolidaysFlow(): Flow<List<AcademyHoliday>>

    @Query("SELECT * FROM holidays ORDER BY date DESC, createdAt DESC")
    suspend fun getAllHolidays(): List<AcademyHoliday>

    @Query("SELECT * FROM holidays WHERE id = :id LIMIT 1")
    suspend fun getHolidayById(id: String): AcademyHoliday?

    @Query("SELECT * FROM holidays WHERE date = :date LIMIT 1")
    suspend fun getHolidayByDate(date: String): AcademyHoliday?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(holiday: AcademyHoliday)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(holidays: List<AcademyHoliday>)

    @Query("DELETE FROM holidays WHERE id = :id")
    suspend fun deleteHolidayById(id: String)
}

@Dao
interface SyncCleanupDao {
    @Query("DELETE FROM students")
    suspend fun clearAllStudents()

    @Query("DELETE FROM teachers")
    suspend fun clearAllTeachers()

    @Query("DELETE FROM classes")
    suspend fun clearAllClasses()

    @Query("DELETE FROM attendance")
    suspend fun clearAllAttendance()

    @Query("DELETE FROM quran_progress")
    suspend fun clearAllProgress()

    @Query("DELETE FROM fee_challans")
    suspend fun clearAllChallans()

    @Query("DELETE FROM fee_payments")
    suspend fun clearAllPayments()

    @Query("DELETE FROM fs_records")
    suspend fun clearAllFsRecords()

    @Query("DELETE FROM announcements")
    suspend fun clearAllAnnouncements()

    @Query("DELETE FROM namaz_logs")
    suspend fun clearAllNamazLogs()

    @Query("DELETE FROM madni_qaida_logs")
    suspend fun clearAllQaidaLogs()

    @Query("DELETE FROM leave_requests")
    suspend fun clearAllLeaveRequests()

    @Query("DELETE FROM exams")
    suspend fun clearAllExams()

    @Query("DELETE FROM exam_marks")
    suspend fun clearAllExamMarks()

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    @Query("DELETE FROM online_classes")
    suspend fun clearAllOnlineClasses()

    @Query("DELETE FROM holidays")
    suspend fun clearAllHolidays()

    @Query("DELETE FROM schedules")
    suspend fun clearAllSchedules()

    @Query("DELETE FROM ai_quiz_attempts")
    suspend fun clearAllAiQuizAttempts()

    @Query("DELETE FROM courses")
    suspend fun clearAllCourses()

    @Query("DELETE FROM branches")
    suspend fun clearAllBranches()

    @Query("DELETE FROM teacher_attendance")
    suspend fun clearAllTeacherAttendance()

    @Query("DELETE FROM digital_homework")
    suspend fun clearAllDigitalHomework()

    @Query("DELETE FROM recitations")
    suspend fun clearAllRecitations()

    @Query("DELETE FROM activity_logs")
    suspend fun clearAllActivityLogs()

    @Query("DELETE FROM student_prayer_checkins")
    suspend fun clearAllStudentPrayerCheckIns()
}

@Dao
interface CachedAiQuizDao {
    @Query("SELECT * FROM cached_ai_quizzes WHERE topic = :topic AND difficulty = :difficulty ORDER BY createdAt DESC LIMIT 10")
    suspend fun getCachedQuizzes(topic: String, difficulty: String): List<CachedAiQuiz>

    @Query("SELECT * FROM cached_ai_quizzes ORDER BY createdAt DESC LIMIT 25")
    suspend fun getRecentCachedQuizzes(): List<CachedAiQuiz>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedQuiz(quiz: CachedAiQuiz)
}

@Dao
interface AiQuizAttemptDao {
    @Query("SELECT * FROM ai_quiz_attempts ORDER BY createdAt DESC")
    fun getAllAttemptsFlow(): Flow<List<AiQuizAttempt>>

    @Query("SELECT * FROM ai_quiz_attempts WHERE studentId = :studentId ORDER BY createdAt DESC")
    fun getAttemptsByStudentFlow(studentId: String): Flow<List<AiQuizAttempt>>

    @Query("SELECT * FROM ai_quiz_attempts WHERE id = :id LIMIT 1")
    suspend fun getAttemptById(id: String): AiQuizAttempt?

    @Query("SELECT * FROM ai_quiz_attempts ORDER BY createdAt DESC")
    suspend fun getAllAttempts(): List<AiQuizAttempt>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: AiQuizAttempt)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempts(attempts: List<AiQuizAttempt>)

    @Query("DELETE FROM ai_quiz_attempts WHERE id = :id")
    suspend fun deleteAttemptById(id: String)
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_ops ORDER BY updatedAt ASC")
    suspend fun getAllPendingOps(): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_ops")
    fun getPendingCountFlow(): Flow<Int>

    @Query("SELECT entityId FROM pending_sync_ops WHERE entityType = :entityType")
    suspend fun getPendingIdsByType(entityType: String): List<String>

    @Query("SELECT opKey FROM pending_sync_ops WHERE entityType = :entityType AND operation = 'DELETE' AND entityId = :entityId LIMIT 1")
    suspend fun isPendingDelete(entityType: String, entityId: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingOp(op: PendingSyncEntity)

    @Query("DELETE FROM pending_sync_ops WHERE opKey = :opKey")
    suspend fun deletePendingOp(opKey: String)

    @Query("DELETE FROM pending_sync_ops")
    suspend fun clearAllPendingOps()
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY name ASC")
    fun getAllCoursesFlow(): Flow<List<AcademyCourse>>

    @Query("SELECT * FROM courses ORDER BY name ASC")
    suspend fun getAllCourses(): List<AcademyCourse>

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun getCourseById(id: String): AcademyCourse?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: AcademyCourse)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourses(courses: List<AcademyCourse>)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourseById(id: String)
}

@Dao
interface BranchDao {
    @Query("SELECT * FROM branches ORDER BY isMainBranch DESC, name ASC")
    fun getAllBranchesFlow(): Flow<List<AcademyBranch>>

    @Query("SELECT * FROM branches ORDER BY isMainBranch DESC, name ASC")
    suspend fun getAllBranches(): List<AcademyBranch>

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    suspend fun getBranchById(id: String): AcademyBranch?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranch(branch: AcademyBranch)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranches(branches: List<AcademyBranch>)

    @Query("DELETE FROM branches WHERE id = :id")
    suspend fun deleteBranchById(id: String)
}

@Dao
interface TeacherAttendanceDao {
    @Query("SELECT * FROM teacher_attendance ORDER BY date DESC, timestamp DESC")
    fun getAllTeacherAttendanceFlow(): Flow<List<TeacherAttendanceRecord>>

    @Query("SELECT * FROM teacher_attendance ORDER BY date DESC, timestamp DESC")
    suspend fun getAllTeacherAttendance(): List<TeacherAttendanceRecord>

    @Query("SELECT * FROM teacher_attendance WHERE date = :date AND teacherId = :teacherId LIMIT 1")
    suspend fun getByTeacherAndDate(teacherId: String, date: String): TeacherAttendanceRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: TeacherAttendanceRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<TeacherAttendanceRecord>)

    @Query("DELETE FROM teacher_attendance WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DigitalHomeworkDao {
    @Query("SELECT * FROM digital_homework ORDER BY createdAt DESC")
    fun getAllHomeworkFlow(): Flow<List<DigitalHomework>>

    @Query("SELECT * FROM digital_homework ORDER BY createdAt DESC")
    suspend fun getAllHomework(): List<DigitalHomework>

    @Query("SELECT * FROM digital_homework WHERE id = :id LIMIT 1")
    suspend fun getHomeworkById(id: String): DigitalHomework?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(hw: DigitalHomework)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeworkList(items: List<DigitalHomework>)

    @Query("DELETE FROM digital_homework WHERE id = :id")
    suspend fun deleteHomeworkById(id: String)
}

@Dao
interface RecitationSubmissionDao {
    @Query("SELECT * FROM recitations ORDER BY submittedAt DESC")
    fun getAllRecitationsFlow(): Flow<List<QuranRecitationSubmission>>

    @Query("SELECT * FROM recitations ORDER BY submittedAt DESC")
    suspend fun getAllRecitations(): List<QuranRecitationSubmission>

    @Query("SELECT * FROM recitations WHERE id = :id LIMIT 1")
    suspend fun getRecitationById(id: String): QuranRecitationSubmission?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecitation(item: QuranRecitationSubmission)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecitations(items: List<QuranRecitationSubmission>)

    @Query("DELETE FROM recitations WHERE id = :id")
    suspend fun deleteRecitationById(id: String)
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 250")
    fun getAllLogsFlow(): Flow<List<ActivityLogRecord>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 250")
    suspend fun getAllLogs(): List<ActivityLogRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActivityLogRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ActivityLogRecord>)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteLogById(id: String)
}

@Dao
interface StudentPrayerCheckInDao {
    @Query("SELECT * FROM student_prayer_checkins ORDER BY date DESC, timestamp DESC")
    fun getAllCheckInsFlow(): Flow<List<StudentPrayerCheckIn>>

    @Query("SELECT * FROM student_prayer_checkins ORDER BY date DESC, timestamp DESC")
    suspend fun getAllCheckIns(): List<StudentPrayerCheckIn>

    @Query("SELECT * FROM student_prayer_checkins WHERE studentId = :studentId ORDER BY date DESC, timestamp DESC")
    fun getCheckInsByStudentFlow(studentId: String): Flow<List<StudentPrayerCheckIn>>

    @Query("SELECT * FROM student_prayer_checkins WHERE id = :id LIMIT 1")
    suspend fun getCheckInById(id: String): StudentPrayerCheckIn?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCheckInIgnore(item: StudentPrayerCheckIn): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckIns(items: List<StudentPrayerCheckIn>)

    @Query("DELETE FROM student_prayer_checkins WHERE studentId = :studentId")
    suspend fun deleteByStudentId(studentId: String)

    @Query("DELETE FROM student_prayer_checkins WHERE classId = :classId")
    suspend fun deleteByClassId(classId: String)
}


