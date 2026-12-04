package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AcademyDatabase
import com.example.data.models.AiQuizDifficulty
import com.example.data.models.AiQuizTopic
import com.example.data.models.AppThemeMode
import com.example.data.models.ExamType
import com.example.data.remote.AiIslamicQuizRepository
import com.example.data.repository.AcademyRepository
import com.example.ui.components.AppSettingsManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProFeaturesUnitTest {

    private lateinit var context: Context
    private lateinit var database: AcademyDatabase
    private lateinit var repository: AcademyRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AcademyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AcademyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app settings manager persists theme mode sound and alert preferences`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val settings = AppSettingsManager.getInstance(context)
        settings.setThemeMode(AppThemeMode.DARK)
        settings.setSoundEnabled(false)
        settings.setDeadlineAlertsEnabled(false)

        assertEquals(AppThemeMode.DARK, settings.themeMode.value)
        assertFalse(settings.soundEnabled.value)
        assertFalse(settings.deadlineAlertsEnabled.value)
        assertEquals(AppThemeMode.DARK.name, prefs.getString("theme_mode", null))
        assertFalse(prefs.getBoolean("sound_enabled", true))
        assertFalse(prefs.getBoolean("deadline_alerts_enabled", true))

        // Restore defaults cleanly
        settings.setThemeMode(AppThemeMode.SYSTEM)
        settings.setSoundEnabled(true)
        settings.setDeadlineAlertsEnabled(true)
    }

    @Test
    fun `urdu offline quiz bank returns valid 4-option urdu questions for all topics`() = runBlocking {
        val aiRepo = AiIslamicQuizRepository(database.cachedAiQuizDao())

        AiQuizTopic.entries.forEach { topic ->
            val result = aiRepo.generateQuiz(
                topic = topic,
                difficulty = AiQuizDifficulty.MEDIUM,
                questionCount = 5,
                isOnline = false
            )
            assertTrue("Expected success for $topic", result.isSuccess)
            val quiz = result.getOrThrow()
            assertTrue("Expected offline cache flag for $topic", quiz.isFromOfflineCache)
            assertTrue("Expected non-empty Urdu questions for $topic", quiz.questions.isNotEmpty())
            quiz.questions.forEach { q ->
                assertTrue(q.questionText.isNotBlank())
                assertEquals(4, q.options.size)
                assertTrue(q.correctIndex in 0..3)
                assertTrue(q.explanation.isNotBlank())
            }
        }
    }

    @Test
    fun `board result summary aggregates subject marks percentage and distinction status`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val students = database.studentDao().getAllStudents()
        val classes = database.classDao().getAllClasses()
        val firstClass = classes.first()
        val student = students.first { it.classId == firstClass.id }

        val exam1 = repository.createOrUpdateExam(
            title = "Quran Hifz Paper I",
            examType = ExamType.FINAL_EXAM,
            subjectName = "Hifz-ul-Quran",
            classId = firstClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-11-20",
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Full oral exam.",
            createdByAdminName = "Principal"
        ).getOrThrow()

        val exam2 = repository.createOrUpdateExam(
            title = "Tajweed & Qaida Paper II",
            examType = ExamType.FINAL_EXAM,
            subjectName = "Tajweed",
            classId = firstClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-11-22",
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Makharij evaluation.",
            createdByAdminName = "Principal"
        ).getOrThrow()

        repository.saveExamMark(
            examId = exam1.id,
            studentId = student.id,
            obtainedMarks = 92.0,
            isAbsent = false,
            remarks = "Mumtaz",
            gradedByTeacherId = firstClass.assignedTeacherId,
            gradedByTeacherName = firstClass.assignedTeacherName
        ).getOrThrow()

        repository.saveExamMark(
            examId = exam2.id,
            studentId = student.id,
            obtainedMarks = 88.0,
            isAbsent = false,
            remarks = "Very Good",
            gradedByTeacherId = firstClass.assignedTeacherId,
            gradedByTeacherName = firstClass.assignedTeacherName
        ).getOrThrow()

        val summary = repository.buildLocalBoardResultSummary(student.id)
        assertNotNull(summary)
        summary!!
        assertEquals(student.admissionNumber.uppercase(), summary.rollNumber)
        assertTrue(summary.subjects.size >= 2)
        assertTrue(summary.percentage >= 80.0)
        assertEquals("PASS (DISTINCTION)", summary.resultStatus)
    }

    @Test
    fun `challan student verification qr encodes and parses student name and roll number`() {
        val challan = com.example.data.models.FeeChallan(
            challanNumber = "HQA-202612-0205-101",
            studentId = "std_205",
            admissionNumber = "HQA-26-0205",
            studentName = "Zainab Noor",
            classId = "cls_1",
            className = "Tajweed Section A",
            billingMonth = "December",
            billingYear = 2026,
            issueDate = "2026-12-01",
            dueDate = "2026-12-10",
            monthlyTuitionFee = 3500.0,
            totalPayable = 3500.0,
            amountPaid = 1000.0,
            remainingBalance = 2500.0,
            status = com.example.data.models.ChallanStatus.PARTIALLY_PAID
        )
        val customSettings = com.example.data.models.AcademySettings(
            academyName = "Madina Quran Center",
            easyPaisaNumber = "03001112233",
            jazzCashNumber = "03214445566",
            onlineAccountTitle = "Ustadh Tariq",
            easyPaisaIban = com.example.util.QrCodeGenerator.PLACEHOLDER_IBAN
        )
        val payload = com.example.util.QrCodeGenerator.buildChallanInfoQrPayload(challan, customSettings)
        val bmp = com.example.util.QrCodeGenerator.generateQrBitmap(payload, sizePx = 320)
        val decoded = com.example.util.QrCodeGenerator.decodeQrFromBitmap(bmp)
        assertNotNull(decoded)
        val info = com.example.util.QrCodeGenerator.parseChallanQrDetails(decoded!!)
        assertTrue(info.isStudentChallanQr)
        assertEquals("Zainab Noor", info.studentName)
        assertEquals("HQA-26-0205", info.rollNumber)
        assertEquals("HQA-202612-0205-101", info.challanNumber)
        assertEquals("Madina Quran Center", info.academyName)

        // When custom admin hasn't entered an IBAN yet, buildEasyPaisaPayload falls back to student QR
        val fallbackPayload = com.example.util.QrCodeGenerator.buildEasyPaisaPayload(challan, customSettings)
        assertTrue(fallbackPayload.contains("ROLL NO: HQA-26-0205"))
        assertTrue(fallbackPayload.contains("STUDENT: Zainab Noor"))
    }

    @Test
    fun `board result summary remains null until non-ai teacher or admin marks are uploaded`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val firstClass = database.classDao().getAllClasses().first()
        val admitted = repository.admitStudent(
            fullName = "Hamza Siddiq",
            guardianName = "Tariq Siddiq",
            dateOfBirth = "2015-05-10",
            admissionDate = "2026-12-01",
            gender = "Male",
            contactNumber = "03001234567",
            alternateContact = "",
            address = "Lahore",
            classId = firstClass.id,
            className = firstClass.name,
            teacherId = firstClass.assignedTeacherId,
            teacherName = firstClass.assignedTeacherName,
            quranLevel = "Nazra Quran",
            monthlyFee = 3000.0,
            feeCategory = "Standard",
            isFsEligible = false,
            notes = ""
        ).getOrThrow()

        // Newly admitted student has no uploaded exam marks -> board result must be null
        org.junit.Assert.assertNull(repository.buildLocalBoardResultSummary(admitted.id))

        // Saving an AI quiz score does NOT publish an official board result
        val aiQuizExam = repository.createOrUpdateExam(
            title = "AI Seerah Quiz",
            examType = ExamType.TEST,
            subjectName = "Islamic Quiz",
            classId = firstClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-12-01",
            totalMarks = 10.0,
            passingMarks = 4.0,
            instructions = "Quiz",
            createdByAdminName = "AI Bot"
        ).getOrThrow()
        repository.saveExamMark(
            examId = aiQuizExam.id,
            studentId = admitted.id,
            obtainedMarks = 9.0,
            isAbsent = false,
            remarks = "AI Quiz",
            gradedByTeacherId = "ai_quiz_bot",
            gradedByTeacherName = "AI Bot"
        ).getOrThrow()
        org.junit.Assert.assertNull(repository.buildLocalBoardResultSummary(admitted.id))

        // Uploading real Teacher/Admin exam mark unlocks board result summary
        val officialExam = repository.createOrUpdateExam(
            title = "Nazra Mid Term",
            examType = ExamType.MID_EXAM,
            subjectName = "Nazra Quran",
            classId = firstClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-12-02",
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Mid Exam",
            createdByAdminName = "Principal"
        ).getOrThrow()
        repository.saveExamMark(
            examId = officialExam.id,
            studentId = admitted.id,
            obtainedMarks = 86.0,
            isAbsent = false,
            remarks = "Excellent",
            gradedByTeacherId = firstClass.assignedTeacherId,
            gradedByTeacherName = "Qari Abdullah"
        ).getOrThrow()

        val unlocked = repository.buildLocalBoardResultSummary(admitted.id)
        assertNotNull(unlocked)
        assertEquals(1, unlocked!!.subjects.size)
        assertEquals(86.0, unlocked.totalObtained, 0.01)
    }

    @Test
    fun `switching academy clears schedules resets settings and isolates claimed roll numbers per tenant`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        repository.seedDefaultSchedulesIfEmpty()
        repository.updateSettingsLocal(
            com.example.data.models.AcademySettings(
                academyName = "Old Academy",
                easyPaisaNumber = "03009999999"
            )
        )
        assertTrue(database.scheduleDao().getAllSchedulesFlow().first().isNotEmpty())

        repository.clearAllLocalDataForAcademySwitch()
        assertTrue(database.scheduleDao().getAllSchedulesFlow().first().isEmpty())
        assertEquals("Hafiz Quran Academy", repository.settingsFlow.value.academyName)

        // Claimed Roll No. isolation per (uid, academyId)
        val settingsMgr = AppSettingsManager.getInstance(context)
        settingsMgr.setActiveTenantForClaims("parent_uid_1", "acad_alpha")
        settingsMgr.claimRollNumber("HQA-26-0101")
        assertTrue("HQA-26-0101" in settingsMgr.claimedRollNumbers.value)

        settingsMgr.setActiveTenantForClaims("parent_uid_2", "acad_beta")
        assertFalse("HQA-26-0101" in settingsMgr.claimedRollNumbers.value)
    }
}
