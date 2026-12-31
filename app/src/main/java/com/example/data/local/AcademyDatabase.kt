package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.models.*

@Database(
    entities = [
        UserAccount::class,
        Student::class,
        Teacher::class,
        AcademyClass::class,
        AttendanceRecord::class,
        QuranProgressRecord::class,
        NamazLogRecord::class,
        MadniQaidaLogRecord::class,
        LeaveRequest::class,
        FeeChallan::class,
        FeePayment::class,
        FeeSabilillahRecord::class,
        Announcement::class,
        ScheduleItem::class,
        AcademyExam::class,
        ExamMarkRecord::class,
        AcademyNotification::class,
        OnlineClassSession::class,
        AcademyHoliday::class,
        CachedAiQuiz::class,
        AiQuizAttempt::class,
        PendingSyncEntity::class,
        AcademyCourse::class,
        AcademyBranch::class,
        TeacherAttendanceRecord::class,
        DigitalHomework::class,
        QuranRecitationSubmission::class,
        ActivityLogRecord::class,
        StudentPrayerCheckIn::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun teacherDao(): TeacherDao
    abstract fun classDao(): ClassDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun quranProgressDao(): QuranProgressDao
    abstract fun namazLogDao(): NamazLogDao
    abstract fun madniQaidaLogDao(): MadniQaidaLogDao
    abstract fun leaveRequestDao(): LeaveRequestDao
    abstract fun feeChallanDao(): FeeChallanDao
    abstract fun feePaymentDao(): FeePaymentDao
    abstract fun feeSabilillahDao(): FeeSabilillahDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun examDao(): ExamDao
    abstract fun examMarkDao(): ExamMarkDao
    abstract fun notificationDao(): NotificationDao
    abstract fun onlineClassDao(): OnlineClassDao
    abstract fun holidayDao(): HolidayDao
    abstract fun userDao(): UserDao
    abstract fun syncCleanupDao(): SyncCleanupDao
    abstract fun cachedAiQuizDao(): CachedAiQuizDao
    abstract fun aiQuizAttemptDao(): AiQuizAttemptDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun courseDao(): CourseDao
    abstract fun branchDao(): BranchDao
    abstract fun teacherAttendanceDao(): TeacherAttendanceDao
    abstract fun digitalHomeworkDao(): DigitalHomeworkDao
    abstract fun recitationSubmissionDao(): RecitationSubmissionDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun studentPrayerCheckInDao(): StudentPrayerCheckInDao

    companion object {
        @Volatile
        private var INSTANCE: AcademyDatabase? = null

        fun getDatabase(context: Context): AcademyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AcademyDatabase::class.java,
                    "hafiz_quran_academy_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
