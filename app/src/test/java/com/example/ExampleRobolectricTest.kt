package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AcademyDatabase
import com.example.data.models.FeeChallan
import com.example.data.models.UserRole
import com.example.data.repository.AcademyRepository
import com.example.util.ChallanPdfGenerator
import com.example.util.QrCodeGenerator
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Hafiz Quran Academy", appName)
    }

    @Test
    fun `strict single portal role isolation rejects cross role logins`() = runBlocking {
        repository.seedInitialDataIfEmpty()

        // Admin can sign into Admin Portal
        val adminOk = repository.authenticatePortalUser("admin", "Admin@123", UserRole.ADMIN)
        assertTrue(adminOk.isSuccess)

        // Admin CANNOT sign into Teacher or Parent Portal
        val adminOnTeacher = repository.authenticatePortalUser("admin", "Admin@123", UserRole.TEACHER)
        assertTrue(adminOnTeacher.isFailure)

        // Teacher can sign into Teacher Portal ONLY
        val teacherOk = repository.authenticatePortalUser("qari.abdullah", "Tchr@101", UserRole.TEACHER)
        assertTrue(teacherOk.isSuccess)

        val teacherOnAdmin = repository.authenticatePortalUser("qari.abdullah", "Tchr@101", UserRole.ADMIN)
        assertTrue(teacherOnAdmin.isFailure)

        val teacherOnParent = repository.authenticatePortalUser("qari.abdullah", "Tchr@101", UserRole.PARENT)
        assertTrue(teacherOnParent.isFailure)

        // Parent can sign into Parent Portal ONLY
        val parentOk = repository.authenticatePortalUser("p.farooq", "Prnt@101", UserRole.PARENT)
        assertTrue(parentOk.isSuccess)

        val parentOnAdmin = repository.authenticatePortalUser("p.farooq", "Prnt@101", UserRole.ADMIN)
        assertTrue(parentOnAdmin.isFailure)
    }

    @Test
    fun `admin credential vault creates and suspends teacher and parent logins`() = runBlocking {
        repository.seedInitialDataIfEmpty()

        val createdParent = repository.savePortalCredentials(
            name = "Tariq Mehmood (Parent)",
            username = "p.tariq",
            password = "Secret@789",
            role = UserRole.PARENT,
            phone = "03009998877",
            linkedStudentIds = "stud_1"
        )
        assertTrue(createdParent.isSuccess)
        val userId = createdParent.getOrThrow().id

        // Active parent can log into Parent Portal
        assertTrue(repository.authenticatePortalUser("p.tariq", "Secret@789", UserRole.PARENT).isSuccess)

        // Admin suspends account -> login blocked immediately
        repository.toggleUserAccountActive(userId, false)
        assertTrue(repository.authenticatePortalUser("p.tariq", "Secret@789", UserRole.PARENT).isFailure)
    }

    @Test
    fun `render 3 copy challan and scan official easypaisa raast qr code`() {
        val challan = FeeChallan(
            challanNumber = "HQA-202610-0101-789",
            studentId = "s1",
            admissionNumber = "HQA-26-0101",
            studentName = "Muhammad Bilal Farooq",
            classId = "c1",
            className = "Hifz Halaqah 1",
            billingMonth = "October",
            billingYear = 2026,
            issueDate = "2026-10-01",
            dueDate = "2026-10-10",
            monthlyTuitionFee = 4500.0,
            additionalCharges = 200.0,
            totalPayable = 4700.0,
            remainingBalance = 4700.0
        )

        val reader = QRCodeReader()

        // 1. Render full 3-copy landscape A4 challan sheet (842 x 595) and verify page dimensions
        val sheetBitmap = ChallanPdfGenerator.renderThreeCopyChallanBitmap(challan, repository.settings, context)
        assertEquals(ChallanPdfGenerator.PAGE_WIDTH, sheetBitmap.width)
        assertEquals(ChallanPdfGenerator.PAGE_HEIGHT, sheetBitmap.height)

        // Decode both dense QRs off Copy #1 at 144 DPI vector render (scale = 2f)
        val hiResBitmap = ChallanPdfGenerator.renderThreeCopyChallanBitmap(challan, repository.settings, context, scale = 2f)
        val bankingCropBitmap = android.graphics.Bitmap.createBitmap(
            hiResBitmap,
            60,
            708,
            232,
            232
        )
        val printedQrDecoded = QrCodeGenerator.decodeQrFromBitmap(bankingCropBitmap)
        assertNotNull("Expected Banking Challan QR on Challan PDF to decode cleanly", printedQrDecoded)
        // Since challan is Rs. 4700 (> 2000), Copy #1 must print the Page-1 Account-Only QR (no amount)
        assertEquals(QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR, printedQrDecoded)
        val bankingQrInfo = QrCodeGenerator.parseChallanQrDetails(printedQrDecoded!!)
        assertTrue(bankingQrInfo.isRaastPaymentQr)
        assertEquals("PK23TMFB0000000095651623", bankingQrInfo.raastIban)

        // Also render a Rs. 1500 challan (exact tier) and verify Copy #1 prints the Rs. 1500 registered EasyPaisa QR
        val exact1500Challan = challan.copy(
            monthlyTuitionFee = 1500.0,
            additionalCharges = 0.0,
            totalPayable = 1500.0,
            remainingBalance = 1500.0
        )
        val bitmap1500 = ChallanPdfGenerator.renderThreeCopyChallanBitmap(exact1500Challan, repository.settings, context, scale = 2f)
        val decoded1500 = QrCodeGenerator.decodeQrFromBitmap(
            android.graphics.Bitmap.createBitmap(bitmap1500, 60, 708, 232, 232)
        )
        assertEquals(QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(1500), decoded1500)

        // 2. Also scan the dedicated Student Name & Roll No. Verification QR on Copy #1 right column (144 DPI vector render)
        val studentCropX = 330
        val studentCropY = 860
        val studentCropSize = 166
        val studentCropBitmap = android.graphics.Bitmap.createBitmap(
            hiResBitmap,
            studentCropX,
            studentCropY,
            studentCropSize,
            studentCropSize
        )
        val decodedStudentQr = QrCodeGenerator.decodeQrFromBitmap(studentCropBitmap)
        assertNotNull("Expected Student & Roll No. QR on Challan PDF to decode cleanly", decodedStudentQr)
        val parsedInfo = QrCodeGenerator.parseChallanQrDetails(decodedStudentQr!!)
        assertTrue(parsedInfo.isStudentChallanQr)
        assertEquals("Muhammad Bilal Farooq", parsedInfo.studentName)
        assertEquals("HQA-26-0101", parsedInfo.rollNumber)
        assertEquals("HQA-202610-0101-789", parsedInfo.challanNumber)
    }

    @Test
    fun `withdrawing student permanently removes student records and unlinks parent login`() = runBlocking {
        repository.seedInitialDataIfEmpty()

        val initialStudents = database.studentDao().getAllStudents()
        val ahmadRaza = initialStudents.first { it.admissionNumber == "HQA-26-0104" }

        // Parent p.raza can initially sign in
        assertTrue(repository.authenticatePortalUser("p.raza", "Prnt@104", UserRole.PARENT).isSuccess)

        // Withdraw student -> permanently deletes student, challans, attendance, and sole-child parent login
        repository.setStudentStatus(ahmadRaza.id, com.example.data.models.StudentStatus.WITHDRAWN)

        assertNull(database.studentDao().getStudentById(ahmadRaza.id))
        assertTrue(database.feeChallanDao().getAllChallans().none { it.studentId == ahmadRaza.id })
        assertTrue(repository.authenticatePortalUser("p.raza", "Prnt@104", UserRole.PARENT).isFailure)
    }

    @Test
    fun `exams marks upload grades cleanly and generates valid pdf result card and class report`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val students = database.studentDao().getAllStudents()
        val classes = database.classDao().getAllClasses()
        val firstClass = classes.first()
        val classStudents = students.filter { it.classId == firstClass.id }
        assertTrue(classStudents.isNotEmpty())

        val createdExam = repository.createOrUpdateExam(
            title = "Final Tajweed Evaluation",
            examType = com.example.data.models.ExamType.FINAL_EXAM,
            subjectName = "Hifz & Tajweed",
            classId = firstClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-11-20",
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Recite last 5 Surahs with Makharij.",
            createdByAdminName = "Principal Admin"
        ).getOrThrow()

        val stud = classStudents.first()
        val savedCount = repository.saveBatchExamMarks(
            examId = createdExam.id,
            studentMarks = listOf(Triple(stud.id, 92.0, false)),
            remarksMap = mapOf(stud.id to "Mumtaz performance"),
            gradedByTeacherId = firstClass.assignedTeacherId,
            gradedByTeacherName = firstClass.assignedTeacherName.ifBlank { "Qari Abdullah" }
        ).getOrThrow()
        assertEquals(1, savedCount)

        // Updating mark for the same student + exam overwrites cleanly without duplicates
        repository.saveExamMark(
            examId = createdExam.id,
            studentId = stud.id,
            obtainedMarks = 95.0,
            isAbsent = false,
            remarks = "Updated recitation score",
            gradedByTeacherId = firstClass.assignedTeacherId,
            gradedByTeacherName = firstClass.assignedTeacherName.ifBlank { "Qari Abdullah" }
        ).getOrThrow()

        val allMarksForExam = database.examMarkDao().getAllMarks().filter { it.examId == createdExam.id && it.studentId == stud.id }
        assertEquals(1, allMarksForExam.size)
        assertEquals(95.0, allMarksForExam.first().obtainedMarks, 0.01)
        assertTrue(allMarksForExam.first().grade.startsWith("A+"))

        val studentMarks = database.examMarkDao().getAllMarks().filter { it.studentId == stud.id }
        val resultPdf = com.example.util.ExamReportPdfGenerator.generateStudentResultCardPdf(
            context = context,
            student = stud,
            marks = studentMarks,
            settings = repository.settings
        )
        assertTrue(resultPdf.exists() && resultPdf.length() > 500)

        val reportPdf = com.example.util.ExamReportPdfGenerator.generateExamMarksReportPdf(
            context = context,
            exam = createdExam,
            marks = allMarksForExam,
            enrolledStudents = classStudents,
            settings = repository.settings
        )
        assertTrue(reportPdf.exists() && reportPdf.length() > 500)
    }

    @Test
    fun `teacher can create exam for assigned class and is blocked from unassigned class`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val classes = database.classDao().getAllClasses()
        assertTrue(classes.size >= 2)
        val assignedClass = classes[0]
        val unassignedClass = classes[1]

        val teacherExamResult = repository.createOrUpdateExam(
            title = "Weekly Tajweed Quiz",
            examType = com.example.data.models.ExamType.TEST,
            subjectName = "Tajweed Rules",
            classId = assignedClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-11-21",
            totalMarks = 50.0,
            passingMarks = 20.0,
            instructions = "Quiz on Noon Sakinah rules.",
            createdByAdminName = "Qari Abdullah (Ustadh)",
            allowedClassIds = setOf(assignedClass.id)
        )
        assertTrue(teacherExamResult.isSuccess)
        assertEquals(assignedClass.id, teacherExamResult.getOrThrow().classId)

        val crossClassResult = repository.createOrUpdateExam(
            title = "Unauthorized Mid Exam",
            examType = com.example.data.models.ExamType.MID_EXAM,
            subjectName = "Nazra",
            classId = unassignedClass.id,
            academicTerm = "2026-2027",
            examDate = "2026-11-21",
            totalMarks = 100.0,
            passingMarks = 40.0,
            instructions = "Should be blocked.",
            createdByAdminName = "Qari Abdullah (Ustadh)",
            allowedClassIds = setOf(assignedClass.id)
        )
        assertTrue(crossClassResult.isFailure)
        assertTrue(crossClassResult.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `parent leave request and teacher review emit targeted cross portal notifications`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val stud = database.studentDao().getAllStudents().first()

        repository.activePortalRole = UserRole.PARENT
        repository.activeActorName = stud.guardianName
        val leave = repository.submitLeaveRequest(
            studentId = stud.id,
            parentUid = "parent_uid_1",
            parentName = stud.guardianName,
            leaveType = "Family Event",
            fromDate = "2026-11-25",
            toDate = "2026-11-26",
            reason = "Out of city with family"
        ).getOrThrow()

        val afterSubmit = database.notificationDao().getAllNotifications()
        val submitNotif = afterSubmit.firstOrNull {
            it.category == com.example.data.models.NotificationCategory.LEAVE_REQUEST &&
                it.targetStudentId == stud.id &&
                it.targetRoles == "ADMIN,TEACHER"
        }
        assertNotNull(submitNotif)
        assertEquals(stud.classId, submitNotif!!.targetClassId)
        assertFalse(submitNotif.isRead)

        repository.activePortalRole = UserRole.TEACHER
        repository.activeActorName = "Qari Abdullah"
        repository.reviewLeaveRequest(
            leaveId = leave.id,
            approved = true,
            reviewerName = "Qari Abdullah",
            reviewerRole = "TEACHER",
            reviewerRemarks = "Approved, revise Sabqi on return."
        ).getOrThrow()

        val afterReview = database.notificationDao().getAllNotifications()
        val reviewNotif = afterReview.firstOrNull {
            it.category == com.example.data.models.NotificationCategory.LEAVE_REQUEST &&
                "PARENT" in it.targetRoles &&
                it.title.contains("Approved", ignoreCase = true)
        }
        assertNotNull(reviewNotif)
        assertEquals(stud.id, reviewNotif!!.targetStudentId)

        repository.markNotificationAsRead(submitNotif.id)
        assertTrue(database.notificationDao().getAllNotifications().first { it.id == submitNotif.id }.isRead)

        repository.markAllNotificationsAsRead()
        assertTrue(database.notificationDao().getAllNotifications().all { it.isRead })
    }

    @Test
    fun `attendance daily logs and exam marks emit role scoped notifications`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val stud = database.studentDao().getAllStudents().first()

        repository.activePortalRole = UserRole.TEACHER
        repository.activeActorName = "Qari Abdullah"
        repository.saveClassAttendance(
            classId = stud.classId,
            className = stud.className,
            date = "2026-11-23",
            records = mapOf(stud.id to com.example.data.models.AttendanceStatus.PRESENT),
            remarksMap = emptyMap(),
            markedByTeacherId = stud.teacherId
        ).getOrThrow()

        repository.recordQuranProgress(
            studentId = stud.id,
            teacherId = stud.teacherId,
            teacherName = "Qari Abdullah",
            date = "2026-11-23",
            surahName = "Surah Yasin",
            surahNumber = 36,
            juzNumber = 22,
            sabaqStart = 1,
            sabaqEnd = 15,
            rating = com.example.data.models.QuranProgressRating.EXCELLENT,
            sabqiSummary = "Surah Fatir",
            manzilSummary = "Juz 21",
            mistakesCount = 0,
            teacherRemarks = "MashaAllah",
            nextTarget = "Ayat 16-30"
        ).getOrThrow()

        repository.recordNamazLog(
            studentId = stud.id,
            teacherId = stud.teacherId,
            teacherName = "Qari Abdullah",
            date = "2026-11-23",
            prayerName = "Fajr & Zuhr",
            duaOrSurahTopic = "Masnoon Dua",
            rating = com.example.data.models.NamazProgressRating.PRACTICED_GOOD,
            wuduAndPostureNotes = "Complete Wudu",
            teacherRemarks = "Good",
            nextTarget = "Masnoon Dua #4"
        ).getOrThrow()

        repository.recordMadniQaidaLog(
            studentId = stud.id,
            teacherId = stud.teacherId,
            teacherName = "Qari Abdullah",
            date = "2026-11-23",
            lessonNumber = 4,
            lessonTitle = "Harakat",
            pageNumber = 9,
            linesCovered = "Lines 1-6",
            rating = com.example.data.models.QuranProgressRating.GOOD,
            revisionSummary = "Lesson 3",
            mistakesCount = 1,
            teacherRemarks = "Clear Makharij",
            nextTarget = "Lesson 5"
        ).getOrThrow()

        val all = database.notificationDao().getAllNotifications()
        assertTrue(all.any { it.category == com.example.data.models.NotificationCategory.ATTENDANCE && "ADMIN" in it.targetRoles })
        assertTrue(all.any { it.category == com.example.data.models.NotificationCategory.ATTENDANCE && it.targetRoles == "PARENT" && it.targetStudentId == stud.id })
        assertTrue(all.any { it.category == com.example.data.models.NotificationCategory.QURAN_LOG && it.targetStudentId == stud.id })
        assertTrue(all.any { it.category == com.example.data.models.NotificationCategory.NAMAZ_LOG && it.targetStudentId == stud.id })
        assertTrue(all.any { it.category == com.example.data.models.NotificationCategory.QAIDA_LOG && it.targetStudentId == stud.id })
    }

    @Test
    fun `online classes enforce teacher class scope and emit live notifications`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val classes = database.classDao().getAllClasses()
        assertTrue(classes.size >= 2)
        val assignedClass = classes[0]
        val unassignedClass = classes[1]

        // Teacher can schedule online class for assigned class
        repository.activePortalRole = UserRole.TEACHER
        repository.activeActorName = "Qari Abdullah"
        val created = repository.createOrUpdateOnlineClass(
            title = "Live Afternoon Tajweed Drill",
            classId = assignedClass.id,
            platform = com.example.data.models.OnlineClassPlatform.GOOGLE_MEET,
            meetingLink = "meet.google.com/hqa-test-live",
            meetingCode = "hqa-test-live",
            scheduledDate = "2026-11-23",
            startTime = "04:00 PM",
            endTime = "05:00 PM",
            topicDescription = "Makharij practice",
            status = com.example.data.models.OnlineClassStatus.SCHEDULED,
            actorName = "Qari Abdullah",
            actorRole = UserRole.TEACHER,
            allowedClassIds = setOf(assignedClass.id)
        ).getOrThrow()

        assertEquals("https://meet.google.com/hqa-test-live", created.meetingLink)
        assertTrue(created.id in database.onlineClassDao().getAllOnlineClasses().map { it.id })

        // Teacher cannot schedule online class for unassigned class
        val forbidden = repository.createOrUpdateOnlineClass(
            title = "Forbidden Class Session",
            classId = unassignedClass.id,
            platform = com.example.data.models.OnlineClassPlatform.ZOOM,
            meetingLink = "https://zoom.us/j/123456",
            scheduledDate = "2026-11-23",
            startTime = "06:00 PM",
            allowedClassIds = setOf(assignedClass.id)
        )
        assertTrue(forbidden.isFailure)
        assertTrue(forbidden.exceptionOrNull() is SecurityException)

        // Going LIVE emits targeted ONLINE_CLASS notification
        val wentLive = repository.updateOnlineClassStatus(
            sessionId = created.id,
            newStatus = com.example.data.models.OnlineClassStatus.LIVE_NOW,
            allowedClassIds = setOf(assignedClass.id)
        ).getOrThrow()
        assertEquals(com.example.data.models.OnlineClassStatus.LIVE_NOW, wentLive.status)

        val notifications = database.notificationDao().getAllNotifications()
        val liveNotif = notifications.firstOrNull {
            it.category == com.example.data.models.NotificationCategory.ONLINE_CLASS &&
                it.title.contains("LIVE Online Class Started", ignoreCase = true) &&
                it.targetClassId == assignedClass.id
        }
        assertNotNull(liveNotif)
        assertTrue(liveNotif!!.id in repository.locallyEmittedNotificationIds)

        // Deleting online class cleans Room store
        repository.deleteOnlineClass(created.id, allowedClassIds = setOf(assignedClass.id)).getOrThrow()
        assertNull(database.onlineClassDao().getOnlineClassById(created.id))
    }

    @Test
    fun `posting announcement builds broadcast notification and triggers local callback`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        var emittedCallbackCount = 0
        repository.onLocalNotificationEmitted = { emittedCallbackCount++ }

        repository.activePortalRole = UserRole.ADMIN
        repository.activeActorName = "Nazim-e-Aala"
        repository.postAnnouncement(
            title = "Winter Timings Notice",
            content = "Academy opens at 7:30 AM sharp starting Monday.",
            targetRole = "All",
            priority = "High"
        )

        val notifs = database.notificationDao().getAllNotifications()
        val noticeNotif = notifs.firstOrNull {
            it.category == com.example.data.models.NotificationCategory.ANNOUNCEMENT &&
                it.title.contains("Winter Timings Notice")
        }
        assertNotNull(noticeNotif)
        assertEquals("ADMIN,TEACHER,PARENT", noticeNotif!!.targetRoles)
        assertEquals("", noticeNotif.targetClassId)
        assertEquals("", noticeNotif.targetStudentId)
        assertTrue(emittedCallbackCount >= 1)
    }

    @Test
    fun `offline login succeeds even when classes already exist and userDao was empty`() = runBlocking {
        // Simulate cloud-synced classes without admin_vault user rows
        database.classDao().insertClass(
            com.example.data.models.AcademyClass(
                id = "cls_cloud_1",
                name = "Cloud Synced Halaqah",
                section = "Morning"
            )
        )
        assertTrue(database.userDao().getAllUsers().isEmpty())

        val adminRes = repository.authenticatePortalUser("admin", "Admin@123", UserRole.ADMIN)
        assertTrue("Expected offline admin fallback login to succeed", adminRes.isSuccess)

        val teacherRes = repository.authenticatePortalUser("qari.abdullah", "Tchr@101", UserRole.TEACHER)
        assertTrue("Expected offline teacher fallback login to succeed", teacherRes.isSuccess)

        val parentRes = repository.authenticatePortalUser("p.farooq", "Prnt@101", UserRole.PARENT)
        assertTrue("Expected offline parent fallback login to succeed", parentRes.isSuccess)
    }

    @Test
    fun `online verified custom credentials work offline after caching`() = runBlocking {
        val customProfile = com.example.data.remote.CloudUserProfile(
            userId = "uid_custom_1",
            displayName = "Hafiz Salman",
            role = UserRole.PARENT,
            linkedStudentIds = listOf("std_1")
        )
        repository.cacheVerifiedOnlineAccount("salman.parent", "Custom@99", customProfile)

        val offlineAuth = repository.authenticatePortalUser("salman.parent", "Custom@99", UserRole.PARENT)
        assertTrue(offlineAuth.isSuccess)
        assertEquals("Hafiz Salman", offlineAuth.getOrThrow().name)
    }

    @Test
    fun `qr payload parser extracts student roll number and challan details cleanly`() {
        val sampleQr = "ACADEMY:Hafiz Quran Academy|CHALLAN:HQA-202610-0101-789|STUDENT:Muhammad Bilal|FATHER:Farooq Ahmed|ROLLNO:HQA-26-0101|CLASS:Hifz 1|MONTH:October 2026|PAYABLE:PKR 4700|STATUS:UNPAID"
        val parsed = QrCodeGenerator.parseChallanQrDetails(sampleQr)
        assertTrue(parsed.isStudentChallanQr)
        assertEquals("Muhammad Bilal", parsed.studentName)
        assertEquals("HQA-26-0101", parsed.rollNumber)
        assertEquals("HQA-202610-0101-789", parsed.challanNumber)
        assertEquals("Farooq Ahmed", parsed.guardianName)
        assertEquals("UNPAID", parsed.status)
    }

    @Test
    fun `pdf generators create valid receipt id card and general report files`() {
        val challan = FeeChallan(
            challanNumber = "HQA-202611-0102-111",
            studentId = "std_1",
            admissionNumber = "HQA-26-0102",
            studentName = "Usman Ali",
            guardianName = "Tariq Mehmood",
            classId = "cls_1",
            className = "Nazra Halaqah",
            billingMonth = "November",
            billingYear = 2026,
            issueDate = "2026-11-01",
            dueDate = "2026-11-10",
            monthlyTuitionFee = 3500.0,
            admissionFee = 1000.0,
            totalPayable = 4500.0,
            amountPaid = 4500.0,
            remainingBalance = 0.0,
            status = com.example.data.models.ChallanStatus.PAID
        )
        val payment = com.example.data.models.FeePayment(
            challanId = challan.id,
            challanNumber = challan.challanNumber,
            studentId = challan.studentId,
            studentName = challan.studentName,
            amount = 4500.0,
            paymentDate = "2026-11-05",
            paymentMethod = "EasyPaisa",
            receiptNumber = "EP-998877"
        )

        val receiptPdf = ChallanPdfGenerator.generatePaymentReceiptPdf(context, payment, challan, repository.settings)
        assertTrue(receiptPdf.exists() && receiptPdf.length() > 500)

        val studentIdPdf = ChallanPdfGenerator.generateIdCardPdf(
            context = context,
            isTeacher = false,
            fullName = "Usman Ali",
            secondaryLabel = "S/o Tariq Mehmood",
            idNumber = "HQA-26-0102",
            classOrSubjects = "Nazra Halaqah",
            phone = "03001234567",
            branchName = "Main Campus",
            issuedDate = "2026-11-05",
            settings = repository.settings
        )
        assertTrue(studentIdPdf.exists() && studentIdPdf.length() > 500)

        val teacherIdPdf = ChallanPdfGenerator.generateIdCardPdf(
            context = context,
            isTeacher = true,
            fullName = "Qari Abdullah",
            secondaryLabel = "Senior Ustadh",
            idNumber = "TCH-001",
            classOrSubjects = "Hifz & Tajweed",
            phone = "03007654321",
            branchName = "Main Campus",
            issuedDate = "2026-11-05",
            settings = repository.settings
        )
        assertTrue(teacherIdPdf.exists() && teacherIdPdf.length() > 500)

        val reportPdf = ChallanPdfGenerator.generateGeneralReportPdf(
            context = context,
            title = "Monthly Fee Summary",
            subtitle = "November 2026",
            headers = listOf("Roll No", "Student", "Amount"),
            rows = listOf(listOf("HQA-26-0102", "Usman Ali", "4500")),
            settings = repository.settings
        )
        assertTrue(reportPdf.exists() && reportPdf.length() > 500)
    }

    @Test
    fun `enterprise modules courses branches timetable teacher attendance hifaz homework csv backup and password change work end to end`() = runBlocking {
        repository.seedInitialDataIfEmpty()
        val teachers = database.teacherDao().getAllTeachers()
        val classes = database.classDao().getAllClasses()
        val students = database.studentDao().getAllStudents()
        val teacher = teachers.first()
        val cls = classes.first()
        val student = students.first()

        // Courses & Branches
        val course = repository.saveCourse(
            name = "Hifz-ul-Quran Intensive",
            description = "Full 30 Para Memorization with Tajweed",
            durationMonths = 36,
            courseFee = 5000.0,
            assignedTeacherId = teacher.id
        ).getOrThrow()
        assertEquals("Hifz-ul-Quran Intensive", course.name)

        val branch = repository.saveBranch(
            name = "Model Town Campus",
            code = "MTC",
            address = "Block B, Model Town",
            phone = "03001112233",
            inChargeName = teacher.fullName,
            isMainBranch = false
        ).getOrThrow()
        assertEquals("MTC", branch.code)

        // Timetable Schedule
        val slot = repository.saveSchedule(
            classId = cls.id,
            dayOfWeek = "Monday",
            startTime = "08:00 AM",
            endTime = "09:30 AM",
            subjectOrHalaqah = "Sabaq & Sabqi",
            teacherId = teacher.id,
            teacherName = teacher.fullName
        ).getOrThrow()
        assertEquals("Monday", slot.dayOfWeek)

        // Teacher Attendance
        val tAtt = repository.saveTeacherAttendance(
            teacherId = teacher.id,
            date = "2026-11-24",
            status = com.example.data.models.AttendanceStatus.PRESENT,
            remarks = "On time"
        ).getOrThrow()
        assertEquals(com.example.data.models.AttendanceStatus.PRESENT, tAtt.status)

        // Hifaz 30-Para Progress
        val updatedHifaz = repository.updateStudentHifaz(
            studentId = student.id,
            hifazStartDate = "2026-01-10",
            hifazCompletionDate = "",
            completedParasCsv = "30, 1, 2, 1, 35"
        ).getOrThrow()
        assertEquals("1,2,30", updatedHifaz.completedParasCsv)

        // Digital Homework & Tilawat Submission
        val hw = repository.saveDigitalHomework(
            title = "Memorize Surah Al-Mulk Ayat 1-10",
            description = "Practice with Makharij",
            homeworkType = "Hifz Sabaq",
            classId = cls.id,
            dueDate = "2026-11-28"
        ).getOrThrow()
        val submittedHw = repository.submitHomeworkAsParent(hw.id, student.id, "Revised 5 times at home").getOrThrow()
        assertTrue(submittedHw.parentSubmitted)
        assertEquals("SUBMITTED", submittedHw.status)

        val recitation = repository.submitRecitation(
            studentId = student.id,
            surahName = "Surah Al-Mulk",
            juzNumber = 29,
            ayatRange = "1-10",
            durationSeconds = 42,
            localAudioPath = "",
            notes = "Clear voice"
        ).getOrThrow()
        val reviewedRec = repository.reviewRecitation(
            recitationId = recitation.id,
            score = 9.5,
            maxScore = 10.0,
            rating = "EXCELLENT",
            teacherFeedback = "Beautiful Tajweed",
            reviewedByName = teacher.fullName
        ).getOrThrow()
        assertEquals("REVIEWED", reviewedRec.status)
        assertEquals(9.5, reviewedRec.score, 0.01)

        // All 9 CSV Report Keys
        val reportKeys = listOf(
            "DAILY_ATTENDANCE",
            "MONTHLY_ATTENDANCE",
            "STUDENT_PROGRESS",
            "TEACHER_PERFORMANCE",
            "MONTHLY_FEE",
            "PENDING_FEE",
            "ADMISSION",
            "COURSE_WISE",
            "HIFAZ_COMPLETION"
        )
        reportKeys.forEach { key ->
            val csv = repository.exportReportCsv(key)
            assertTrue("CSV export for $key should have header line", csv.lines().firstOrNull()?.contains(",") == true)
        }

        // JSON Backup & Restore
        val backupJson = repository.exportFullBackupJson()
        assertTrue(backupJson.contains("Model Town Campus"))
        assertTrue(backupJson.contains("Hifz-ul-Quran Intensive"))
        val restoredCount = repository.restoreFromBackupJson(backupJson).getOrThrow()
        assertTrue(restoredCount > 0)

        // Self Change Password (wrong old fails, correct old rotates and authenticates)
        val badPwd = repository.changeOwnPassword("admin", "WrongOldPwd", "NewAdmin@99", null)
        assertTrue(badPwd.isFailure)
        val goodPwd = repository.changeOwnPassword("admin", "Admin@123", "NewAdmin@99", null)
        assertTrue(goodPwd.isSuccess)
        assertTrue(repository.authenticatePortalUser("admin", "NewAdmin@99", UserRole.ADMIN).isSuccess)
    }
}

