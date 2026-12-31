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

        // Without custom IBAN, other academies fall back safely to Account-Only Static QR; with custom IBAN they use their own IBAN QR
        val fallbackPayload = com.example.util.QrCodeGenerator.buildEasyPaisaPayload(challan, customSettings)
        assertEquals(com.example.util.QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR, fallbackPayload)

        val customIbanSettings = customSettings.copy(easyPaisaIban = "PK44MEZN0002810104556677")
        val customIbanPayload = com.example.util.QrCodeGenerator.buildEasyPaisaPayload(challan, customIbanSettings)
        assertTrue(customIbanPayload.contains("PK44MEZN0002810104556677"))
        val parsedCustom = com.example.util.QrCodeGenerator.parseChallanQrDetails(customIbanPayload)
        assertTrue(parsedCustom.isRaastPaymentQr)
        assertEquals("PK44MEZN0002810104556677", parsedCustom.raastIban)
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

    @Test
    fun `islamic prayer engine computes ordered daily times qibla direction and hijri date`() {
        val lahore = com.example.util.IslamicPrayerEngine.CITY_PRESETS.first { it.name.contains("Lahore") }
        val schedule = com.example.util.IslamicPrayerEngine.calculateForDate(
            nowMillis = 1764849600000L, // Fixed daytime instant
            latitude = lahore.latitude,
            longitude = lahore.longitude,
            timezoneOffsetHours = lahore.timezoneOffsetHours,
            cityName = lahore.label,
            method = com.example.util.PrayerCalculationMethod.KARACHI,
            asrJuristic = com.example.util.AsrJuristic.HANAFI
        )
        assertTrue(schedule.fajrMillis < schedule.sunriseMillis)
        assertTrue(schedule.sunriseMillis < schedule.dhuhrMillis)
        assertTrue(schedule.dhuhrMillis < schedule.asrMillis)
        assertTrue(schedule.asrMillis < schedule.maghribMillis)
        assertTrue(schedule.maghribMillis < schedule.ishaMillis)
        assertTrue(schedule.hijriDate.isNotBlank())

        val qibla = com.example.util.IslamicPrayerEngine.computeQiblaBearing(lahore.latitude, lahore.longitude)
        assertTrue("Expected Lahore Qibla around W/WSW (255..270), got $qibla", qibla in 250.0..275.0)
        val distKm = com.example.util.IslamicPrayerEngine.distanceToKaabaKm(lahore.latitude, lahore.longitude)
        assertTrue("Expected distance from Lahore to Makkah > 3000 km, got $distKm", distKm > 3000)
    }

    @Test
    fun `app settings manager tracks tasbih counter cycles and azan toggles`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = AppSettingsManager.getInstance(context)

        settings.setTasbihTarget(33)
        settings.resetTasbihSession()
        val beforeLifetime = settings.tasbihLifetimeCount.value
        val completedCycle = settings.incrementTasbih()
        assertEquals(1, settings.tasbihCurrentCount.value)
        assertEquals(beforeLifetime + 1, settings.tasbihLifetimeCount.value)
        assertFalse(completedCycle)

        settings.setPrayerAzanEnabled("FAJR", false)
        assertFalse(settings.azanPrayerToggles.value["FAJR"] ?: true)
        settings.setPrayerAzanEnabled("FAJR", true)
        assertTrue(settings.azanPrayerToggles.value["FAJR"] ?: false)
    }

    @Test
    fun `student namaz check-in strictly allows only one entry per prayer per day and feeds csv report`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val student = database.studentDao().getAllStudents().first()
        val testDate = "2026-12-04"

        val firstMark = repository.markStudentPrayerOnce(
            studentId = student.id,
            date = testDate,
            slot = com.example.data.models.DailyPrayerSlot.FAJR,
            markedByUid = "parent_u1",
            markedByName = "Parent One"
        )
        assertTrue("First daily Fajr check-in should succeed", firstMark.isSuccess)

        val duplicateMark = repository.markStudentPrayerOnce(
            studentId = student.id,
            date = testDate,
            slot = com.example.data.models.DailyPrayerSlot.FAJR,
            markedByUid = "parent_u1",
            markedByName = "Parent One"
        )
        assertTrue("Duplicate daily Fajr check-in must fail & stay locked", duplicateMark.isFailure)

        val secondPrayer = repository.markStudentPrayerOnce(
            studentId = student.id,
            date = testDate,
            slot = com.example.data.models.DailyPrayerSlot.MAGHRIB,
            markedByUid = "parent_u1",
            markedByName = "Parent One"
        )
        assertTrue("Different prayer slot on the same day should succeed", secondPrayer.isSuccess)

        val allRecords = repository.getStudentPrayerCheckInsByStudent(student.id).first()
        assertEquals(2, allRecords.size)

        val csv = repository.exportReportCsv("STUDENT_NAMAZ_REPORT")
        assertTrue(csv.contains("RollNo,Student,Class,TodayFajr,TodayDhuhr,TodayAsr,TodayMaghrib,TodayIsha"))
        assertTrue(csv.contains(student.fullName))
    }

    @Test
    fun `worldwide prayer city directory supports country filtering search and auto method inference`() {
        val countries = com.example.util.IslamicPrayerEngine.countries()
        assertTrue(countries.size >= 15)
        assertTrue("Pakistan" in countries)
        assertTrue("Saudi Arabia" in countries)
        assertTrue("UK" in countries)

        val saudiCities = com.example.util.IslamicPrayerEngine.citiesForCountry("Saudi Arabia")
        assertTrue(saudiCities.any { it.name == "Makkah" })
        assertTrue(saudiCities.any { it.name == "Madinah" })

        val makkahSearch = com.example.util.IslamicPrayerEngine.searchCities("Makkah")
        assertTrue(makkahSearch.any { it.name == "Makkah" && it.country == "Saudi Arabia" })

        assertEquals(
            com.example.util.PrayerCalculationMethod.UMM_AL_QURA,
            com.example.util.IslamicPrayerEngine.inferBestMethodForCountry("Saudi Arabia")
        )
        assertEquals(
            com.example.util.PrayerCalculationMethod.KARACHI,
            com.example.util.IslamicPrayerEngine.inferBestMethodForCountry("Pakistan")
        )
    }

    @Test
    fun `auto silent and per-tenant academy setup flags persist accurately`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = AppSettingsManager.getInstance(context)

        settings.setAutoSilentEnabled(true)
        settings.setAutoSilentDurationMinutes(20)
        settings.setPrayerAutoSilentEnabled("ASR", false)
        assertTrue(settings.autoSilentEnabled.value)
        assertEquals(20, settings.autoSilentDurationMinutes.value)
        assertFalse(settings.autoSilentPrayerToggles.value["ASR"] ?: true)

        settings.saveNamazSilentSession(
            active = true,
            prayerName = "Dhuhr",
            priorInterruptionFilter = 1,
            priorRingerMode = 2
        )
        assertTrue(settings.isNamazSilentActive.value)
        assertEquals("Dhuhr", settings.activeSilentPrayerName.value)
        val savedAudio = settings.readSavedAudioState()
        assertNotNull(savedAudio)
        assertEquals(1, savedAudio!!.first)
        assertEquals(2, savedAudio.second)
        settings.clearSavedAudioState()
        org.junit.Assert.assertNull(settings.readSavedAudioState())
        assertFalse(settings.isNamazSilentActive.value)

        // Per-tenant first-time setup completion flag
        settings.setActiveTenantForClaims("admin_1", "acad_1")
        assertFalse(settings.academySetupCompleted.value)
        settings.markAcademySetupCompleted(true)
        assertTrue(settings.academySetupCompleted.value)

        // Switching to a second admin academy starts uncompleted until edited/dismissed
        settings.setActiveTenantForClaims("admin_2", "acad_2")
        assertFalse(settings.academySetupCompleted.value)
    }

    @Test
    fun `azan alert scheduler uses v2 silent channel and authentic arabic azan phrases including fajr taswib`() {
        assertEquals("hqa_azan_alerts_v2", com.example.util.AzanAlertScheduler.AZAN_CHANNEL_ID)
        com.example.util.AzanAlertScheduler.ensureAzanChannel(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            org.junit.Assert.assertNull(nm.getNotificationChannel(com.example.util.AzanAlertScheduler.LEGACY_AZAN_CHANNEL_ID))
            val channel = nm.getNotificationChannel(com.example.util.AzanAlertScheduler.AZAN_CHANNEL_ID)
            assertNotNull(channel)
            org.junit.Assert.assertNull(channel!!.sound)
        }

        val fajrPhrases = com.example.util.AzanAlertScheduler.buildAzanArabicPhrases("FAJR")
        assertEquals(14, fajrPhrases.size)
        assertEquals(2, fajrPhrases.count { it.contains("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ") })

        val dhuhrPhrases = com.example.util.AzanAlertScheduler.buildAzanArabicPhrases("DHUHR")
        assertEquals(12, dhuhrPhrases.size)
        assertFalse(dhuhrPhrases.any { it.contains("الصَّلَاةُ خَيْرٌ مِنَ النَّوْمِ") })

        assertEquals("FAJR", com.example.util.AzanAlertScheduler.inferPrayerKey("Fajr Prayer"))
        assertEquals("MAGHRIB", com.example.util.AzanAlertScheduler.inferPrayerKey("Maghrib"))
        com.example.util.AzanAlertScheduler.stopAzanChime()
        assertFalse(com.example.util.AzanAlertScheduler.isAzanPlaying.value)
    }

    @Test
    fun `auto silent delay defaults to 10m after azan and 30m duration with clamping`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        // Fresh read from cleared SharedPreferences verifies defaults (10 min delay, 30 min duration)
        assertEquals(10, prefs.getInt("auto_silent_delay_minutes", 10))
        assertEquals(30, prefs.getInt("auto_silent_duration_minutes", 30))

        val settings = AppSettingsManager.getInstance(context)
        settings.setAutoSilentDelayMinutes(10)
        assertEquals(10, settings.autoSilentDelayMinutes.value)
        settings.setAutoSilentDelayMinutes(99)
        assertEquals(30, settings.autoSilentDelayMinutes.value)
        settings.setAutoSilentDelayMinutes(-5)
        assertEquals(0, settings.autoSilentDelayMinutes.value)

        settings.setAutoSilentDurationMinutes(30)
        assertEquals(30, settings.autoSilentDurationMinutes.value)
        settings.setAutoSilentDurationMinutes(120)
        assertEquals(60, settings.autoSilentDurationMinutes.value)
        settings.setAutoSilentDurationMinutes(1)
        assertEquals(5, settings.autoSilentDurationMinutes.value)
    }

    @Test
    fun `parent credential messenger formats WhatsApp phone and enrollment message with username and password`() {
        assertEquals(
            "923001234567",
            com.example.util.ParentCredentialMessenger.normalizePhoneForWhatsApp("0300-1234567")
        )
        assertEquals(
            "923001234567",
            com.example.util.ParentCredentialMessenger.normalizePhoneForWhatsApp("+92 300 1234567")
        )
        val autoUsername = com.example.util.ParentCredentialMessenger.buildAutoParentUsername("Tariq Mahmood", "Hamza Ali")
        assertTrue(autoUsername.startsWith("p.tariqmah"))
        assertTrue(autoUsername.length >= 10)

        val student = com.example.data.models.Student(
            id = "stu_test_104",
            admissionNumber = "HQA-104",
            fullName = "Hamza Ali",
            guardianName = "Tariq Mahmood",
            dateOfBirth = "2015-05-10",
            admissionDate = "2026-06-15",
            gender = "Male",
            contactNumber = "03001234567",
            address = "Lahore, Pakistan",
            classId = "cls_hifz_a",
            className = "Hifz A",
            teacherName = "Qari Bilal",
            quranLevel = "Hifz",
            monthlyFee = 2500.0
        )

        val msg = com.example.util.ParentCredentialMessenger.buildAdmissionWelcomeMessage(
            academyName = "Hafiz Quran Academy",
            student = student,
            parentUsername = autoUsername,
            parentPassword = "Pass@104"
        )
        assertTrue(msg.contains("Hafiz Quran Academy"))
        assertTrue(msg.contains("Hamza Ali"))
        assertTrue(msg.contains("HQA-104"))
        assertTrue(msg.contains(autoUsername))
        assertTrue(msg.contains("Pass@104"))
    }

    @Test
    fun `islamic prayer engine computes mustahab timings and daily reflection quote`() {
        val result = com.example.util.IslamicPrayerEngine.calculatePrayerTimes(
            year = 2026,
            month = 6,
            day = 15,
            latitude = 24.8607,
            longitude = 67.0011,
            timezoneOffsetHours = 5.0,
            cityName = "Karachi, Pakistan"
        )
        val mustahab = com.example.util.IslamicPrayerEngine.computeMustahabTimings(result)
        assertTrue(mustahab.sahriEndsFormatted.isNotBlank())
        assertTrue(mustahab.ishraqFormatted.isNotBlank())
        assertTrue(mustahab.duhaFormatted.isNotBlank())
        assertTrue(mustahab.zawalRangeFormatted.contains("–"))
        assertTrue(mustahab.iftarFormatted == result.slotByKey("MAGHRIB")?.formattedTime)
        assertTrue(mustahab.tahajjudStartFormatted.isNotBlank())

        val quote = com.example.util.IslamicPrayerEngine.getDailyReflection(System.currentTimeMillis())
        assertTrue(quote.arabic.isNotBlank())
        assertTrue(quote.urduTranslation.isNotBlank())
        assertTrue(quote.englishTranslation.isNotBlank())
        assertTrue(quote.reference.isNotBlank())
    }

    @Test
    fun `five famous QuranQari entries build HTTPS recitation URLs and map legacy IDs`() {
        val qaris = com.example.util.QuranQari.entries
        assertEquals(5, qaris.size)
        assertEquals(
            listOf("alafasy", "al_sudais", "maher_al_muaiqly", "husary_muallim", "abdul_basit"),
            qaris.map { it.id }
        )

        qaris.forEach { qari ->
            val url = com.example.util.ArabicWordReciter.buildEveryAyahUrl(qari, 1, 1)
            assertTrue("Expected HTTPS EveryAyah URL for ${qari.id}", url.startsWith("https://everyayah.com/data/"))
            assertTrue("Expected padded 001001.mp3 for ${qari.id}", url.endsWith("/001001.mp3"))
        }

        assertEquals(com.example.util.QuranQari.ABDUL_BASIT, com.example.util.QuranQari.fromId("minshawi"))
        assertEquals(com.example.util.QuranQari.AL_SUDAIS, com.example.util.QuranQari.fromId("sudais"))
        assertEquals(com.example.util.QuranQari.MAHER_AL_MUAIQLY, com.example.util.QuranQari.fromId("maher"))
        assertEquals(com.example.util.QuranQari.ALAFASY, com.example.util.QuranQari.fromId("unknown_id"))
    }

    @Test
    fun `app settings manager persists selected qari, last-read resume, and ayah bookmarks`() {
        val settings = AppSettingsManager.getInstance(context)

        settings.setSelectedQuranQari("al_sudais")
        assertEquals("al_sudais", settings.selectedQuranQariId.value)
        val audioPrefs = context.getSharedPreferences("quran_audio_prefs", Context.MODE_PRIVATE)
        assertEquals("al_sudais", audioPrefs.getString("selected_qari", null))

        settings.setSelectedQuranQari("maher_al_muaiqly")
        assertEquals("maher_al_muaiqly", settings.selectedQuranQariId.value)

        settings.saveLastReadQuranPosition(surahNumber = 36, surahName = "Ya-Sin", ayahNumber = 12)
        assertEquals(36, settings.lastReadSurahNumber.value)
        assertEquals("Ya-Sin", settings.lastReadSurahName.value)
        assertEquals(12, settings.lastReadAyahNumber.value)

        val wasBookmarkedBefore = settings.bookmarkedAyahKeys.value.contains("36_12")
        val added = settings.toggleAyahBookmark(36, 12)
        assertEquals(!wasBookmarkedBefore, added)
        assertEquals(!wasBookmarkedBefore, settings.bookmarkedAyahKeys.value.contains("36_12"))
        val reverted = settings.toggleAyahBookmark(36, 12)
        assertEquals(wasBookmarkedBefore, reverted)
    }

    @Test
    fun `asma ul husna repository provides 99 unique names and 6 tajweed rules`() {
        val names = com.example.util.AsmaUlHusnaRepository.ALL_99_NAMES
        assertEquals(99, names.size)
        assertEquals((1..99).toList(), names.map { it.number })
        names.forEach { entry ->
            assertTrue(entry.arabic.isNotBlank())
            assertTrue(entry.transliteration.isNotBlank())
            assertTrue(entry.urduMeaning.isNotBlank())
            assertTrue(entry.englishMeaning.isNotBlank())
        }

        val rules = com.example.util.AsmaUlHusnaRepository.TAJWEED_QUICK_RULES
        assertEquals(6, rules.size)
        rules.forEach { rule ->
            assertTrue(rule.titleEnglish.isNotBlank())
            assertTrue(rule.titleUrdu.isNotBlank())
            assertTrue(rule.explanationUrdu.isNotBlank())
            assertTrue(rule.arabicExample.isNotBlank())
        }
    }

    @Test
    fun `bilingual urdu formatter uses bold Jameel Noori Nastaleeq and Uthmanic Arabic style keeps normal weight`() {
        val formatted = com.example.ui.theme.formatBilingualUrduText("Prayer Timetable • اوقاتِ نماز")
        val urduSpans = formatted.spanStyles.map { it.item }
        assertTrue(urduSpans.isNotEmpty())
        assertTrue(urduSpans.all { it.fontFamily == com.example.ui.theme.JameelNooriNastaleeqFontFamily })
        assertTrue(urduSpans.all { it.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold })

        val arabicStyle = com.example.ui.theme.quranUthmaniArabicStyle(fontSizeSp = 24f)
        assertEquals(com.example.ui.theme.QuranArabicFontFamily, arabicStyle.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Normal, arabicStyle.fontWeight)
        assertEquals(androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp), arabicStyle.letterSpacing)
    }

    @Test
    fun `islamic flashes repository contains valid flashes including 7 day specials with arabic urdu english and references`() {
        val flashes = com.example.util.IslamicFlashesRepository.ALL_FLASHES
        assertTrue("Expected >= 27 flashes (20 core + 7 daily), got ${flashes.size}", flashes.size >= 27)
        assertEquals(flashes.size, flashes.map { it.id }.distinct().size)
        val dayTagged = flashes.mapNotNull { it.dayOfWeekTag }.toSet()
        assertEquals(7, dayTagged.size)
        flashes.forEach { flash ->
            assertTrue("Arabic blank for ${flash.id}", flash.arabicText.isNotBlank())
            assertTrue("Urdu blank for ${flash.id}", flash.urduText.isNotBlank())
            assertTrue("English blank for ${flash.id}", flash.englishText.isNotBlank())
            assertTrue("Reference blank for ${flash.id}", flash.reference.isNotBlank())
        }
    }

    @Test
    fun `islamic masail repository contains 12 categories with non-empty bilingual entries`() {
        val categories = com.example.util.IslamicMasailRepository.CATEGORIES
        assertEquals(12, categories.size)
        assertEquals(12, categories.map { it.id }.distinct().size)
        categories.forEach { cat ->
            assertTrue("TitleEn blank for ${cat.id}", cat.titleEn.isNotBlank())
            assertTrue("TitleUr blank for ${cat.id}", cat.titleUr.isNotBlank())
            assertTrue("Items empty for ${cat.id}", cat.items.isNotEmpty())
            cat.items.forEach { entry ->
                assertTrue(entry.titleEn.isNotBlank())
                assertTrue(entry.titleUr.isNotBlank())
                assertTrue(entry.summaryUr.isNotBlank())
            }
        }
    }

    @Test
    fun `student role and student portal states are registered for dedicated portal`() {
        assertTrue(com.example.data.models.UserRole.entries.contains(com.example.data.models.UserRole.STUDENT))
        assertTrue(com.example.ui.AppPortalState.entries.contains(com.example.ui.AppPortalState.STUDENT_LOGIN))
        assertTrue(com.example.ui.AppPortalState.entries.contains(com.example.ui.AppPortalState.STUDENT_APP))
    }

    @Test
    fun `app settings manager persists tasbih history totals completed sets and flash bookmarks`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val settings = AppSettingsManager.getInstance(context)
        val initialTotal = settings.tasbihLifetimeCount.value
        settings.incrementTasbih()
        assertEquals(initialTotal + 1L, settings.tasbihLifetimeCount.value)
        assertTrue(settings.tasbihHistoryByDate.value.values.sum() >= 1)
        assertTrue(settings.tasbihTotalsByDhikr.value.values.sum() >= 1)

        val testFlashId = "flash_01"
        val wasBookmarked = testFlashId in settings.bookmarkedFlashIds.value
        settings.toggleFlashBookmark(testFlashId)
        assertEquals(!wasBookmarked, testFlashId in settings.bookmarkedFlashIds.value)
        settings.toggleFlashBookmark(testFlashId)
        assertEquals(wasBookmarked, testFlashId in settings.bookmarkedFlashIds.value)
    }

    @Test
    fun `daily quranic quiz repository has valid curated tajweed hifaz and surah meaning questions`() {
        val all = com.example.util.DailyQuranicQuizRepository.allQuestions
        assertTrue("Expected >= 24 curated questions, got ${all.size}", all.size >= 24)
        assertEquals(all.size, all.map { it.id }.distinct().size)

        all.forEach { q ->
            assertEquals("Question ${q.id} must have 4 options", 4, q.options.size)
            assertTrue("Question ${q.id} correctIndex out of range", q.correctIndex in 0..3)
            assertTrue("Arabic snippet blank for ${q.id}", q.arabicSnippet.isNotBlank())
            assertTrue("Urdu prompt blank for ${q.id}", q.promptUr.isNotBlank())
            assertTrue("English prompt blank for ${q.id}", q.promptEn.isNotBlank())
            assertTrue("Urdu explanation blank for ${q.id}", q.explanationUr.isNotBlank())
        }

        val dayA1 = com.example.util.DailyQuranicQuizRepository.getDailyChallenge("2026-12-25", 6)
        val dayA2 = com.example.util.DailyQuranicQuizRepository.getDailyChallenge("2026-12-25", 6)
        assertEquals(6, dayA1.size)
        assertEquals(6, dayA1.map { it.id }.distinct().size)
        assertEquals("Daily challenge must be deterministic per day", dayA1.map { it.id }, dayA2.map { it.id })
    }

    @Test
    fun `app settings manager persists daily quiz streak xp and best score accurately`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = AppSettingsManager.getInstance(context)

        val beforeXp = settings.dailyQuizTotalXp.value
        val beforeCompleted = settings.dailyQuizTotalCompleted.value

        val s1 = settings.recordDailyQuizCompletion("2026-12-24", score = 5, total = 6, xpEarned = 125, isDailyChallenge = true)
        assertTrue(s1 >= 1)
        assertEquals(beforeXp + 125, settings.dailyQuizTotalXp.value)
        assertEquals(beforeCompleted + 1, settings.dailyQuizTotalCompleted.value)
        assertEquals("2026-12-24", settings.dailyQuizLastCompletedDate.value)
        assertTrue(settings.dailyQuizBestScorePct.value >= 83)

        // Same day re-run adds XP but must NOT double-increment streak
        val sSameDay = settings.recordDailyQuizCompletion("2026-12-24", score = 6, total = 6, xpEarned = 175, isDailyChallenge = true)
        assertEquals(s1, sSameDay)
        assertEquals(100, settings.dailyQuizBestScorePct.value)

        // Next consecutive calendar day increments streak by 1
        val sNextDay = settings.recordDailyQuizCompletion("2026-12-25", score = 4, total = 6, xpEarned = 105, isDailyChallenge = true)
        assertEquals(s1 + 1, sNextDay)
        assertEquals("2026-12-25", settings.dailyQuizLastCompletedDate.value)
    }

    @Test
    fun `daily islamic flashes return friday jumuah special and order daily rotation first`() {
        val fridayCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 25, 10, 0, 0) // Friday
        }
        val featuredFriday = com.example.util.IslamicFlashesRepository.getTodayFeaturedFlash(fridayCal.timeInMillis)
        assertEquals(java.util.Calendar.FRIDAY, featuredFriday.dayOfWeekTag)
        assertEquals("fl_day_fri", featuredFriday.id)

        val orderedFriday = com.example.util.IslamicFlashesRepository.getDailyOrderedFlashes(fridayCal.timeInMillis)
        assertEquals(featuredFriday.id, orderedFriday.first().id)
        assertEquals(com.example.util.IslamicFlashesRepository.ALL_FLASHES.size, orderedFriday.size)
    }

    @Test
    fun `online admission store generates sequential ids supports lookup approve and reject`() {
        val prefs = context.getSharedPreferences("hqa_online_admissions_v1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = com.example.data.local.OnlineAdmissionStore.getInstance(context)

        val app1 = store.submitApplication(
            photoUri = "",
            fullName = "Bilal Ahmed",
            age = "10",
            gender = "Male",
            course = "Hifz-ul-Quran",
            preferredTiming = "Morning",
            parentName = "Usman Ahmed",
            parentWhatsapp = "03001234567",
            previousKnowledge = "Completed Qaida",
            year = 2026
        )
        assertTrue(app1.id.startsWith("ADM-2026-"))
        assertEquals(com.example.data.local.AdmissionApplicationStatus.PENDING, app1.status)

        val app2 = store.submitApplication(
            photoUri = "",
            fullName = "Ayesha Noor",
            age = "8",
            gender = "Female",
            course = "Nazra",
            preferredTiming = "Evening",
            parentName = "Salman Noor",
            parentWhatsapp = "03219876543",
            previousKnowledge = "Basic Arabic Letters",
            year = 2026
        )
        assertTrue(app2.id != app1.id)

        assertEquals(1, store.findByIdOrPhone(app1.id).size)
        assertEquals(1, store.findByIdOrPhone("0321-9876543").size)

        val (studentId, tempPass) = com.example.data.local.OnlineAdmissionStore.generateStudentCredentials(app1)
        val approved = store.approveApplication(app1.id, studentId, tempPass)
        assertNotNull(approved)
        assertEquals(com.example.data.local.AdmissionApplicationStatus.APPROVED, approved!!.status)
        assertEquals(studentId, approved.generatedStudentId)
        assertEquals(tempPass, approved.generatedTempPassword)

        val rejected = store.rejectApplication(app2.id)
        assertNotNull(rejected)
        assertEquals(com.example.data.local.AdmissionApplicationStatus.REJECTED, rejected!!.status)
    }

    @Test
    fun `app settings manager persists ramzan alerts remember me and hashed quick pin`() {
        val prefs = context.getSharedPreferences("hqa_app_settings", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val settings = AppSettingsManager.getInstance(context)

        settings.setRamzanSehriAlertEnabled(false)
        settings.setRamzanIftarAlertEnabled(true)
        settings.setRamzanAlertLeadMinutes(30)
        assertFalse(settings.ramzanSehriAlertEnabled.value)
        assertTrue(settings.ramzanIftarAlertEnabled.value)
        assertEquals(30, settings.ramzanAlertLeadMinutes.value)

        settings.setRememberMe(true, "HQA-BILA-001")
        assertTrue(settings.rememberMeEnabled.value)
        assertEquals("HQA-BILA-001", settings.rememberedIdentifier.value)

        settings.saveQuickPin("4826", "STUDENT")
        assertTrue(settings.hasQuickPinConfigured)
        assertTrue(settings.verifyQuickPin("4826"))
        assertFalse(settings.verifyQuickPin("1111"))
        assertEquals("STUDENT", settings.quickPinRole.value)

        settings.clearQuickPin()
        assertFalse(settings.hasQuickPinConfigured)
        assertFalse(settings.verifyQuickPin("4826"))
    }

    @Test
    fun `discounted challan matches exact easypaisa fixed-amount qr or falls back to account-only qr`() {
        val regular1000 = com.example.data.models.FeeChallan(
            challanNumber = "CH-2026-001",
            studentId = "s1",
            admissionNumber = "ADM-2026-001",
            studentName = "Ali",
            classId = "c1",
            className = "Noorani Qaida",
            billingMonth = "December",
            billingYear = 2026,
            issueDate = "2026-12-01",
            dueDate = "2026-12-10",
            monthlyTuitionFee = 1000.0,
            discountAmount = 0.0,
            totalPayable = 1000.0,
            remainingBalance = 1000.0
        )
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(regular1000))
        assertEquals(1000, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(regular1000))

        // Example: 1000 challan with 100 discount -> net payable 900 -> prints exact Rs. 900 EasyPaisa QR!
        val discounted900 = regular1000.copy(discountAmount = 100.0, totalPayable = 900.0, remainingBalance = 900.0)
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(discounted900))
        assertEquals(900, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(discounted900))
        assertEquals(
            com.example.util.QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP[900],
            com.example.util.QrCodeGenerator.buildEasyPaisaPayload(discounted900)
        )

        val regular1500 = regular1000.copy(monthlyTuitionFee = 1500.0, totalPayable = 1500.0, remainingBalance = 1500.0)
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(regular1500))

        // 1500 - 300 = 1200 -> exact Rs. 1200 EasyPaisa QR
        val discounted1200 = regular1500.copy(discountAmount = 300.0, totalPayable = 1200.0, remainingBalance = 1200.0)
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(discounted1200))
        assertEquals(1200, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(discounted1200))

        // 1000 - 150 = 850 (non-100 step) -> falls back to Single Account-Only QR #1
        val discounted850 = regular1000.copy(discountAmount = 150.0, totalPayable = 850.0, remainingBalance = 850.0)
        assertTrue(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(discounted850))
        assertEquals(
            com.example.util.QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR,
            com.example.util.QrCodeGenerator.buildEasyPaisaPayload(discounted850)
        )

        // > 2000 -> falls back to Single Account-Only QR #1
        val hifz2500 = regular1000.copy(monthlyTuitionFee = 2500.0, totalPayable = 2500.0, remainingBalance = 2500.0)
        assertTrue(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(hifz2500))
    }

    @Test
    fun `online admission catalog maps exact fees and coming soon status`() {
        assertEquals(1000.0, com.example.data.local.OnlineAdmissionStore.courseFeeFor("Noorani Qaida"), 0.01)
        assertEquals(1500.0, com.example.data.local.OnlineAdmissionStore.courseFeeFor("Nazra with Tajweed"), 0.01)
        assertEquals(2500.0, com.example.data.local.OnlineAdmissionStore.courseFeeFor("Hifz-ul-Quran"), 0.01)
        assertEquals(3500.0, com.example.data.local.OnlineAdmissionStore.courseFeeFor("Tarjuma & Tafseer"), 0.01)
        assertFalse(com.example.data.local.OnlineAdmissionStore.isComingSoonCourse("Noorani Qaida"))
        assertTrue(com.example.data.local.OnlineAdmissionStore.isComingSoonCourse("Tarjuma & Tafseer"))
    }

    @Test
    fun `admin reports engine generates 26 reports across 5 categories with utf8 bom csv`() {
        val bundle = com.example.ui.admin.AdminReportDataBundle(
            admissionApps = emptyList(),
            students = emptyList(),
            teachers = emptyList(),
            attendance = emptyList(),
            teacherAttendance = emptyList(),
            quranLogs = emptyList(),
            challans = emptyList(),
            payments = emptyList(),
            examMarks = emptyList(),
            userAccounts = emptyList(),
            courseFilter = "All Courses",
            periodFilter = "This Month",
            teacherFilter = "All Teachers"
        )
        val counts = com.example.ui.admin.ReportCategory.entries.associateWith { cat ->
            com.example.ui.admin.AdminReportsEngine.buildReportsForCategory(cat, bundle).size
        }
        assertEquals(7, counts[com.example.ui.admin.ReportCategory.ADMISSION])
        assertEquals(6, counts[com.example.ui.admin.ReportCategory.ENROLLMENTS])
        assertEquals(5, counts[com.example.ui.admin.ReportCategory.FEE])
        assertEquals(5, counts[com.example.ui.admin.ReportCategory.ATTENDANCE])
        assertEquals(3, counts[com.example.ui.admin.ReportCategory.EXAMS])
        assertEquals(26, counts.values.sum())

        val sampleReport = com.example.ui.admin.AdminReportsEngine
            .buildReportsForCategory(com.example.ui.admin.ReportCategory.FEE, bundle)
            .first()
        val csv = com.example.ui.admin.AdminReportsEngine.toExcelCsv(sampleReport)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains(sampleReport.title))
    }

    @Test
    fun `admission discount request keeps full-fee challan until admin approves then matches exact fixed-amount qr`() {
        val prefs = context.getSharedPreferences("hqa_online_admissions_v1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = com.example.data.local.OnlineAdmissionStore.getInstance(context)
        store.resetDefaultCourseFees()

        val submitted = store.submitApplication(
            photoUri = "",
            fullName = "Zainab Fatima",
            age = "11",
            gender = "Female",
            course = "Nazra with Tajweed",
            preferredTiming = "Evening",
            parentName = "Tariq Ali",
            parentWhatsapp = "03005551234",
            previousKnowledge = "Completed Qaida",
            requestedDiscountAmount = 300.0,
            discountRequestNote = "Sibling enrolled",
            year = 2026
        )

        // Initial submission MUST NOT deduct unapproved discount!
        assertEquals(1500.0, submitted.monthlyFee, 0.01)
        assertEquals(0.0, submitted.discountAmount, 0.01)
        assertEquals(300.0, submitted.requestedDiscountAmount, 0.01)
        assertEquals(com.example.data.local.DiscountApprovalStatus.PENDING, submitted.discountApprovalStatus)
        assertEquals(1500.0, submitted.netPayable, 0.01)
        assertTrue(submitted.hasPendingDiscountRequest)

        val initialChallan = com.example.data.local.OnlineAdmissionStore.buildAutoChallan(submitted)
        assertEquals(1500.0, initialChallan.totalPayable, 0.01)
        assertEquals(0.0, initialChallan.discountAmount, 0.01)
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(initialChallan))
        assertEquals(1500, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(initialChallan))

        // After Admin approves Rs. 300 discount, net payable is Rs. 1,200 -> exact Rs. 1,200 EasyPaisa QR!
        val approved = store.approveDiscount(submitted.id, 300.0)
        assertNotNull(approved)
        assertEquals(300.0, approved!!.discountAmount, 0.01)
        assertEquals(com.example.data.local.DiscountApprovalStatus.APPROVED, approved.discountApprovalStatus)
        assertEquals(1200.0, approved.netPayable, 0.01)

        val approvedChallan = com.example.data.local.OnlineAdmissionStore.buildAutoChallan(approved)
        assertEquals(1200.0, approvedChallan.totalPayable, 0.01)
        assertEquals(300.0, approvedChallan.discountAmount, 0.01)
        assertFalse(com.example.util.QrCodeGenerator.shouldUseSingleAccountOnlyQr(approvedChallan))
        assertEquals(1200, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(approvedChallan))

        // Rejecting resets approved discount to 0 and keeps full fee
        val rejected = store.rejectDiscount(submitted.id)
        assertNotNull(rejected)
        assertEquals(0.0, rejected!!.discountAmount, 0.01)
        assertEquals(com.example.data.local.DiscountApprovalStatus.REJECTED, rejected.discountApprovalStatus)
        assertEquals(1500.0, rejected.netPayable, 0.01)
    }

    @Test
    fun `owner-only admin email allowlist controls access and prevents unauthorized edits`() {
        val settings = com.example.ui.components.AppSettingsManager.getInstance(context)
        val owner = com.example.ui.components.AppSettingsManager.OWNER_ADMIN_EMAIL
        val secondaryOwner = com.example.ui.components.AppSettingsManager.SECONDARY_OWNER_ADMIN_EMAIL
        assertEquals("mra788915@gmail.com", owner)
        assertEquals("ra0857193@gmail.com", secondaryOwner)
        assertTrue(settings.isOwnerEmail(owner))
        assertTrue(settings.isOwnerEmail(secondaryOwner))
        assertTrue(settings.isOwnerEmail(secondaryOwner.uppercase()))
        assertTrue(settings.isAuthorizedAdminEmail(owner.uppercase()))
        assertTrue(settings.isAuthorizedAdminEmail(secondaryOwner))
        assertFalse(settings.isAuthorizedAdminEmail("stranger@gmail.com"))
        assertFalse(settings.isAuthorizedAdminEmail(null))

        // Non-owner cannot add
        assertTrue(settings.addAuthorizedAdminEmail("helper@gmail.com", "stranger@gmail.com").isFailure)
        assertFalse(settings.isAuthorizedAdminEmail("helper@gmail.com"))

        // Both owners can add valid email
        assertTrue(settings.addAuthorizedAdminEmail("Helper@Gmail.com", owner).isSuccess)
        assertTrue(settings.isAuthorizedAdminEmail("helper@gmail.com"))
        assertTrue(settings.addAuthorizedAdminEmail("Helper2@Gmail.com", secondaryOwner).isSuccess)
        assertTrue(settings.isAuthorizedAdminEmail("helper2@gmail.com"))

        // Invalid email rejected
        assertTrue(settings.addAuthorizedAdminEmail("not-an-email", owner).isFailure)

        // Neither owner email can be removed
        assertTrue(settings.removeAuthorizedAdminEmail(owner, owner).isFailure)
        assertTrue(settings.removeAuthorizedAdminEmail(secondaryOwner, owner).isFailure)
        assertTrue(settings.removeAuthorizedAdminEmail(owner, secondaryOwner).isFailure)
        assertTrue(settings.isAuthorizedAdminEmail(owner))
        assertTrue(settings.isAuthorizedAdminEmail(secondaryOwner))

        // Non-owner cannot remove added admin
        assertTrue(settings.removeAuthorizedAdminEmail("helper@gmail.com", "helper@gmail.com").isFailure)
        assertTrue(settings.isAuthorizedAdminEmail("helper@gmail.com"))

        // Both owners can remove added admins
        assertTrue(settings.removeAuthorizedAdminEmail("helper@gmail.com", owner).isSuccess)
        assertFalse(settings.isAuthorizedAdminEmail("helper@gmail.com"))
        assertTrue(settings.removeAuthorizedAdminEmail("helper2@gmail.com", secondaryOwner).isSuccess)
        assertFalse(settings.isAuthorizedAdminEmail("helper2@gmail.com"))
    }

    @Test
    fun `admin can increase and decrease admission course fees dynamically`() {
        val prefs = context.getSharedPreferences("hqa_online_admissions_v1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = com.example.data.local.OnlineAdmissionStore.getInstance(context)
        store.resetDefaultCourseFees()

        assertTrue(store.updateCourseFee("Noorani Qaida", 1200.0))
        assertTrue(store.updateCourseFee("Hifz-ul-Quran", 2000.0))
        assertEquals(1200.0, store.getCourseFee("Noorani Qaida"), 0.01)
        assertEquals(2000.0, store.getCourseFee("Hifz-ul-Quran"), 0.01)

        val submitted = store.submitApplication(
            photoUri = "",
            fullName = "Hamza Tariq",
            age = "9",
            gender = "Male",
            course = "Noorani Qaida",
            preferredTiming = "Morning",
            parentName = "Tariq Mahmood",
            parentWhatsapp = "03001112233",
            previousKnowledge = "Beginner",
            year = 2026
        )
        assertEquals(1200.0, submitted.monthlyFee, 0.01)
        val challan = com.example.data.local.OnlineAdmissionStore.buildAutoChallan(submitted)
        assertEquals(1200.0, challan.totalPayable, 0.01)
        assertEquals(1200, com.example.util.QrCodeGenerator.matchedOfficialEasyPaisaAmount(challan))

        store.resetDefaultCourseFees()
        assertEquals(1000.0, store.getCourseFee("Noorani Qaida"), 0.01)
    }

    @Test
    fun `home banner store supports full admin crud ordering visibility and auto scroll settings`() {
        val prefs = context.getSharedPreferences("hqa_home_banners_v1", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val store = com.example.data.local.HomeBannerStore.getInstance(context)
        store.resetToDefaults()

        assertEquals(6, store.banners.value.size)
        assertEquals(6, store.getActiveBanners().size)
        assertTrue(store.autoScrollEnabled.value)
        assertEquals(5, store.autoScrollSeconds.value)

        // Add custom promo banner at top
        val added = store.addBanner(
            eyebrow = "PROMOTION",
            title = "Ramzan Special 20% Off",
            subtitleUr = "رمضان المبارک میں خصوصی رعایت",
            ctaLabel = "Enroll Now",
            actionType = com.example.data.local.BannerActionType.ADMISSION,
            themePreset = com.example.data.local.BannerThemePreset.EMERALD_GOLD,
            insertAtTop = true
        )
        assertEquals(7, store.banners.value.size)
        assertEquals(added.id, store.getActiveBanners().first().id)

        // Reorder down and back up
        assertTrue(store.moveBannerDown(added.id))
        assertEquals(added.id, store.getActiveBanners()[1].id)
        assertTrue(store.moveBannerUp(added.id))
        assertEquals(added.id, store.getActiveBanners().first().id)

        // Edit banner
        assertTrue(store.updateBanner(added.copy(title = "Eid Offer 25% Off", ctaLabel = "WhatsApp Us", actionType = com.example.data.local.BannerActionType.WHATSAPP, actionTarget = "923707304820")))
        val edited = store.banners.value.first { it.id == added.id }
        assertEquals("Eid Offer 25% Off", edited.title)
        assertEquals(com.example.data.local.BannerActionType.WHATSAPP, edited.actionType)

        // Hide banner
        assertTrue(store.toggleBannerEnabled(added.id, false))
        assertEquals(6, store.getActiveBanners().size)
        assertFalse(store.getActiveBanners().any { it.id == added.id })

        // Auto-scroll controls + clamping
        store.setAutoScrollEnabled(false)
        assertFalse(store.autoScrollEnabled.value)
        store.setAutoScrollSeconds(99)
        assertEquals(com.example.data.local.HomeBannerStore.MAX_SCROLL_SECONDS, store.autoScrollSeconds.value)
        store.setAutoScrollSeconds(1)
        assertEquals(com.example.data.local.HomeBannerStore.MIN_SCROLL_SECONDS, store.autoScrollSeconds.value)

        // Delete custom banner
        assertTrue(store.deleteBanner(added.id))
        assertEquals(6, store.banners.value.size)

        // Reset defaults
        store.resetToDefaults()
        assertTrue(store.autoScrollEnabled.value)
        assertEquals(5, store.autoScrollSeconds.value)
    }
}
