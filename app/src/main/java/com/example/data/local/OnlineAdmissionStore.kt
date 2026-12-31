package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.models.ChallanStatus
import com.example.data.models.FeeChallan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AdmissionApplicationStatus(val labelEn: String, val labelUr: String) {
    PENDING("Pending Review", "زیرِ جائزہ"),
    TRIAL("3-Day Trial", "مفت ٹرائل"),
    APPROVED("Approved", "منظور شدہ"),
    REJECTED("Rejected", "مسترد شدہ")
}

enum class DiscountApprovalStatus(val labelEn: String, val labelUr: String) {
    NONE("No Discount", "کوئی رعایت نہیں"),
    PENDING("Pending Approval", "منظوری درکار ہے"),
    APPROVED("Approved", "منظور شدہ"),
    REJECTED("Rejected", "مسترد شدہ")
}

data class AcademyAdmissionCourse(
    val name: String,
    val displayLabel: String,
    val monthlyFee: Double,
    val isComingSoon: Boolean = false
)

data class OnlineAdmissionApplication(
    val id: String,
    val photoUri: String = "",
    val fullName: String,
    val age: String,
    val gender: String,
    val course: String,
    val preferredTiming: String,
    val parentName: String,
    val parentWhatsapp: String,
    val previousKnowledge: String = "",
    val country: String = "",
    val city: String = "",
    val language: String = "Urdu",
    val admissionType: String = "3 Days Free Trial",
    val teacherPreference: String = "Any (Suggested)",
    val requiresFemaleTeacher: Boolean = false,
    val guardianEmail: String = "",
    val specialNotes: String = "",
    val monthlyFee: Double = OnlineAdmissionStore.courseFeeFor(course),
    /** Admin-approved discount ONLY. Always 0.0 when newly submitted by a student/parent. */
    val discountAmount: Double = 0.0,
    /** Discount requested by student/parent on the admission form, awaiting Admin approval. */
    val requestedDiscountAmount: Double = 0.0,
    val discountRequestNote: String = "",
    val discountApprovalStatus: DiscountApprovalStatus = DiscountApprovalStatus.NONE,
    val feePaid: Boolean = false,
    val feeProofNote: String = "",
    val generatedChallanId: String = "",
    val isComingSoonWaitlist: Boolean = OnlineAdmissionStore.isComingSoonCourse(course),
    val convertedFromTrial: Boolean = false,
    val status: AdmissionApplicationStatus = AdmissionApplicationStatus.PENDING,
    val submittedAtMillis: Long = System.currentTimeMillis(),
    val generatedStudentId: String = "",
    val generatedTempPassword: String = ""
) {
    /** Payable amount on the active challan (uses ONLY Admin-approved discountAmount). */
    val netPayable: Double
        get() = (monthlyFee - discountAmount).coerceAtLeast(0.0)

    val hasPendingDiscountRequest: Boolean
        get() = requestedDiscountAmount > 0.0 && discountApprovalStatus == DiscountApprovalStatus.PENDING
}

class OnlineAdmissionStore private constructor(private val prefs: SharedPreferences) {
    private val _courseFees = MutableStateFlow(loadCourseFees())
    val courseFees: StateFlow<Map<String, Double>> = _courseFees.asStateFlow()

    private val _courseCatalog = MutableStateFlow(buildCourseCatalog(_courseFees.value))
    val courseCatalog: StateFlow<List<AcademyAdmissionCourse>> = _courseCatalog.asStateFlow()

    private val _applications = MutableStateFlow(loadApplications())
    val applications: StateFlow<List<OnlineAdmissionApplication>> = _applications.asStateFlow()

    val pendingCount: Int
        get() = _applications.value.count {
            it.status == AdmissionApplicationStatus.PENDING || it.status == AdmissionApplicationStatus.TRIAL
        }

    fun getCourseCatalog(): List<AcademyAdmissionCourse> = _courseCatalog.value

    fun getCourseFee(courseName: String): Double {
        val canonical = canonicalCourseName(courseName)
        return _courseFees.value[canonical] ?: courseFeeFor(courseName)
    }

    fun updateCourseFee(courseName: String, newFee: Double): Boolean {
        val safeFee = newFee.coerceIn(0.0, 1_000_000.0)
        val canonical = canonicalCourseName(courseName) ?: return false
        val updated = _courseFees.value.toMutableMap().apply { put(canonical, safeFee) }.toMap()
        applyCourseFeesUpdate(updated)
        return true
    }

    fun updateCourseFees(updatedFees: Map<String, Double>) {
        val merged = _courseFees.value.toMutableMap()
        updatedFees.forEach { (name, fee) ->
            val canonical = canonicalCourseName(name)
            if (canonical != null) {
                merged[canonical] = fee.coerceIn(0.0, 1_000_000.0)
            }
        }
        applyCourseFeesUpdate(merged.toMap())
    }

    fun resetDefaultCourseFees() {
        val defaults = DEFAULT_COURSE_FEES.toMap()
        applyCourseFeesUpdate(defaults)
    }

    private fun applyCourseFeesUpdate(updated: Map<String, Double>) {
        _courseFees.value = updated
        _courseCatalog.value = buildCourseCatalog(updated)
        val obj = JSONObject()
        updated.forEach { (name, fee) -> obj.put(name, fee) }
        prefs.edit().putString(KEY_COURSE_FEES_JSON, obj.toString()).apply()
    }

    private fun loadCourseFees(): Map<String, Double> {
        val result = DEFAULT_COURSE_FEES.toMutableMap()
        val raw = prefs.getString(KEY_COURSE_FEES_JSON, null) ?: return result.toMap()
        runCatching {
            val obj = JSONObject(raw)
            DEFAULT_COURSE_FEES.keys.forEach { courseName ->
                if (obj.has(courseName)) {
                    val savedFee = obj.optDouble(courseName, result.getValue(courseName))
                    if (savedFee.isFinite() && savedFee >= 0.0) {
                        result[courseName] = savedFee.coerceIn(0.0, 1_000_000.0)
                    }
                }
            }
        }
        return result.toMap()
    }

    fun submitApplication(
        photoUri: String,
        fullName: String,
        age: String,
        gender: String,
        course: String,
        preferredTiming: String,
        parentName: String,
        parentWhatsapp: String,
        previousKnowledge: String,
        country: String = "",
        city: String = "",
        language: String = "Urdu",
        admissionType: String = "Direct Regular Admission",
        teacherPreference: String = "Any (Suggested)",
        requiresFemaleTeacher: Boolean = false,
        guardianEmail: String = "",
        specialNotes: String = "",
        discountAmount: Double = 0.0,
        requestedDiscountAmount: Double = discountAmount,
        discountRequestNote: String = "",
        year: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): OnlineAdmissionApplication {
        val nextSeq = prefs.getInt(KEY_SEQUENCE, 0) + 1
        val appId = formatApplicationId(year, nextSeq)
        val challanId = "CH-$year-${nextSeq.coerceAtLeast(1).toString().padStart(3, '0')}"
        val fee = getCourseFee(course)
        val safeRequestedDiscount = requestedDiscountAmount.coerceIn(0.0, fee)
        val discountStatus = if (safeRequestedDiscount > 0.0) {
            DiscountApprovalStatus.PENDING
        } else {
            DiscountApprovalStatus.NONE
        }
        val initialStatus = if (admissionType.contains("Trial", ignoreCase = true)) {
            AdmissionApplicationStatus.TRIAL
        } else {
            AdmissionApplicationStatus.PENDING
        }
        val entry = OnlineAdmissionApplication(
            id = appId,
            photoUri = photoUri.trim(),
            fullName = fullName.trim(),
            age = age.trim(),
            gender = gender.trim(),
            course = course.trim(),
            preferredTiming = preferredTiming.trim(),
            parentName = parentName.trim(),
            parentWhatsapp = parentWhatsapp.trim(),
            previousKnowledge = previousKnowledge.trim(),
            country = country.trim(),
            city = city.trim(),
            language = language.trim().ifBlank { "Urdu" },
            admissionType = admissionType.trim().ifBlank { "3 Days Free Trial" },
            teacherPreference = if (requiresFemaleTeacher) "Female Qaria" else teacherPreference.trim().ifBlank { "Any (Suggested)" },
            requiresFemaleTeacher = requiresFemaleTeacher,
            guardianEmail = guardianEmail.trim(),
            specialNotes = specialNotes.trim(),
            monthlyFee = fee,
            // CRITICAL: Discount is NEVER applied at submission time; Admin must approve it first.
            discountAmount = 0.0,
            requestedDiscountAmount = safeRequestedDiscount,
            discountRequestNote = discountRequestNote.trim(),
            discountApprovalStatus = discountStatus,
            generatedChallanId = challanId,
            isComingSoonWaitlist = isComingSoonCourse(course),
            status = initialStatus,
            submittedAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(entry) + _applications.value
        _applications.value = updated
        prefs.edit().putInt(KEY_SEQUENCE, nextSeq).apply()
        persistApplications(updated)
        return entry
    }

    fun findByIdOrPhone(query: String): List<OnlineAdmissionApplication> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()
        val normalizedQuery = trimmed.uppercase()
        val digitsQuery = trimmed.filter { it.isDigit() }
        return _applications.value.filter { app ->
            val idMatch = app.id.uppercase() == normalizedQuery ||
                app.id.uppercase().contains(normalizedQuery) ||
                app.generatedChallanId.uppercase().contains(normalizedQuery)
            val appDigits = app.parentWhatsapp.filter { it.isDigit() }
            val phoneMatch = digitsQuery.length >= 6 && appDigits.endsWith(digitsQuery.takeLast(minOf(digitsQuery.length, 10)))
            idMatch || phoneMatch
        }
    }

    fun approveApplication(
        applicationId: String,
        studentId: String,
        tempPassword: String
    ): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                app.copy(
                    status = AdmissionApplicationStatus.APPROVED,
                    convertedFromTrial = app.status == AdmissionApplicationStatus.TRIAL || app.admissionType.contains("Trial", ignoreCase = true),
                    generatedStudentId = studentId.trim(),
                    generatedTempPassword = tempPassword.trim()
                ).also { updatedApp = it }
            } else {
                app
            }
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    fun moveToTrial(applicationId: String): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                app.copy(status = AdmissionApplicationStatus.TRIAL).also { updatedApp = it }
            } else app
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    fun markFeePaid(
        applicationId: String,
        paid: Boolean,
        proofNote: String = ""
    ): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                app.copy(feePaid = paid, feeProofNote = proofNote.trim()).also { updatedApp = it }
            } else app
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    fun rejectApplication(applicationId: String): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                app.copy(status = AdmissionApplicationStatus.REJECTED).also { updatedApp = it }
            } else {
                app
            }
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    /** Admin-only action: approve (full or adjusted) discount request and update the challan payable amount. */
    fun approveDiscount(
        applicationId: String,
        approvedAmount: Double
    ): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                val safeApproved = approvedAmount.coerceIn(0.0, app.monthlyFee)
                app.copy(
                    discountAmount = safeApproved,
                    discountApprovalStatus = if (safeApproved > 0.0) {
                        DiscountApprovalStatus.APPROVED
                    } else {
                        DiscountApprovalStatus.REJECTED
                    }
                ).also { updatedApp = it }
            } else app
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    /** Admin-only action: reject discount request so the challan remains at the full course fee. */
    fun rejectDiscount(applicationId: String): OnlineAdmissionApplication? {
        var updatedApp: OnlineAdmissionApplication? = null
        val updatedList = _applications.value.map { app ->
            if (app.id == applicationId) {
                app.copy(
                    discountAmount = 0.0,
                    discountApprovalStatus = DiscountApprovalStatus.REJECTED
                ).also { updatedApp = it }
            } else app
        }
        if (updatedApp != null) {
            _applications.value = updatedList
            persistApplications(updatedList)
        }
        return updatedApp
    }

    private fun loadApplications(): List<OnlineAdmissionApplication> {
        val raw = prefs.getString(KEY_APPLICATIONS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val statusStr = obj.optString("status", AdmissionApplicationStatus.PENDING.name)
                    val status = runCatching { AdmissionApplicationStatus.valueOf(statusStr) }
                        .getOrDefault(AdmissionApplicationStatus.PENDING)
                    val courseName = obj.optString("course")
                    add(
                        OnlineAdmissionApplication(
                            id = obj.optString("id"),
                            photoUri = obj.optString("photoUri"),
                            fullName = obj.optString("fullName"),
                            age = obj.optString("age"),
                            gender = obj.optString("gender"),
                            course = courseName,
                            preferredTiming = obj.optString("preferredTiming"),
                            parentName = obj.optString("parentName"),
                            parentWhatsapp = obj.optString("parentWhatsapp"),
                            previousKnowledge = obj.optString("previousKnowledge"),
                            country = obj.optString("country"),
                            city = obj.optString("city"),
                            language = obj.optString("language", "Urdu"),
                            admissionType = obj.optString("admissionType", "3 Days Free Trial"),
                            teacherPreference = obj.optString("teacherPreference", "Any (Suggested)"),
                            requiresFemaleTeacher = obj.optBoolean("requiresFemaleTeacher", false),
                            guardianEmail = obj.optString("guardianEmail"),
                            specialNotes = obj.optString("specialNotes"),
                            monthlyFee = obj.optDouble("monthlyFee", courseFeeFor(courseName)),
                            discountAmount = obj.optDouble("discountAmount", 0.0),
                            requestedDiscountAmount = obj.optDouble("requestedDiscountAmount", 0.0),
                            discountRequestNote = obj.optString("discountRequestNote"),
                            discountApprovalStatus = runCatching {
                                DiscountApprovalStatus.valueOf(
                                    obj.optString("discountApprovalStatus", DiscountApprovalStatus.NONE.name)
                                )
                            }.getOrDefault(DiscountApprovalStatus.NONE),
                            feePaid = obj.optBoolean("feePaid", false),
                            feeProofNote = obj.optString("feeProofNote"),
                            generatedChallanId = obj.optString("generatedChallanId"),
                            isComingSoonWaitlist = obj.optBoolean("isComingSoonWaitlist", isComingSoonCourse(courseName)),
                            convertedFromTrial = obj.optBoolean("convertedFromTrial", false),
                            status = status,
                            submittedAtMillis = obj.optLong("submittedAtMillis", 0L),
                            generatedStudentId = obj.optString("generatedStudentId"),
                            generatedTempPassword = obj.optString("generatedTempPassword")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistApplications(list: List<OnlineAdmissionApplication>) {
        val arr = JSONArray()
        list.forEach { app ->
            val obj = JSONObject().apply {
                put("id", app.id)
                put("photoUri", app.photoUri)
                put("fullName", app.fullName)
                put("age", app.age)
                put("gender", app.gender)
                put("course", app.course)
                put("preferredTiming", app.preferredTiming)
                put("parentName", app.parentName)
                put("parentWhatsapp", app.parentWhatsapp)
                put("previousKnowledge", app.previousKnowledge)
                put("country", app.country)
                put("city", app.city)
                put("language", app.language)
                put("admissionType", app.admissionType)
                put("teacherPreference", app.teacherPreference)
                put("requiresFemaleTeacher", app.requiresFemaleTeacher)
                put("guardianEmail", app.guardianEmail)
                put("specialNotes", app.specialNotes)
                put("monthlyFee", app.monthlyFee)
                put("discountAmount", app.discountAmount)
                put("requestedDiscountAmount", app.requestedDiscountAmount)
                put("discountRequestNote", app.discountRequestNote)
                put("discountApprovalStatus", app.discountApprovalStatus.name)
                put("feePaid", app.feePaid)
                put("feeProofNote", app.feeProofNote)
                put("generatedChallanId", app.generatedChallanId)
                put("isComingSoonWaitlist", app.isComingSoonWaitlist)
                put("convertedFromTrial", app.convertedFromTrial)
                put("status", app.status.name)
                put("submittedAtMillis", app.submittedAtMillis)
                put("generatedStudentId", app.generatedStudentId)
                put("generatedTempPassword", app.generatedTempPassword)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_APPLICATIONS_JSON, arr.toString()).apply()
    }

    companion object {
        const val DEFAULT_ACADEMY_WHATSAPP = "923707304820"
        private const val PREFS_NAME = "hqa_online_admissions_v1"
        private const val KEY_APPLICATIONS_JSON = "applications_json"
        private const val KEY_SEQUENCE = "application_sequence"
        private const val KEY_COURSE_FEES_JSON = "course_fees_json"

        val DEFAULT_COURSE_FEES: Map<String, Double> = linkedMapOf(
            "Noorani Qaida" to 1000.0,
            "Nazra with Tajweed" to 1500.0,
            "Hifz-ul-Quran" to 2500.0,
            "Tarjuma & Tafseer" to 3500.0
        )

        val ADMISSION_COURSE_CATALOG: List<AcademyAdmissionCourse> = buildCourseCatalog(DEFAULT_COURSE_FEES)

        private fun formatCourseFeeLabel(courseName: String, fee: Double, comingSoon: Boolean): String {
            val formatted = java.text.NumberFormat.getNumberInstance(Locale.US).format(fee.toInt())
            return if (comingSoon) "$courseName • Rs. $formatted/mo (Coming Soon)"
            else "$courseName • Rs. $formatted/mo"
        }

        private fun buildCourseCatalog(fees: Map<String, Double>): List<AcademyAdmissionCourse> = listOf(
            AcademyAdmissionCourse(
                "Noorani Qaida",
                formatCourseFeeLabel("Noorani Qaida", fees["Noorani Qaida"] ?: 1000.0, false),
                fees["Noorani Qaida"] ?: 1000.0,
                false
            ),
            AcademyAdmissionCourse(
                "Nazra with Tajweed",
                formatCourseFeeLabel("Nazra with Tajweed", fees["Nazra with Tajweed"] ?: 1500.0, false),
                fees["Nazra with Tajweed"] ?: 1500.0,
                false
            ),
            AcademyAdmissionCourse(
                "Hifz-ul-Quran",
                formatCourseFeeLabel("Hifz-ul-Quran", fees["Hifz-ul-Quran"] ?: 2500.0, false),
                fees["Hifz-ul-Quran"] ?: 2500.0,
                false
            ),
            AcademyAdmissionCourse(
                "Tarjuma & Tafseer",
                formatCourseFeeLabel("Tarjuma & Tafseer", fees["Tarjuma & Tafseer"] ?: 3500.0, true),
                fees["Tarjuma & Tafseer"] ?: 3500.0,
                true
            )
        )

        fun canonicalCourseName(courseName: String): String? {
            val lower = courseName.trim().lowercase(Locale.US)
            return when {
                lower.contains("tarjuma") || lower.contains("tafseer") -> "Tarjuma & Tafseer"
                lower.contains("hifz") || lower.contains("hifaz") -> "Hifz-ul-Quran"
                lower.contains("nazra") || lower.contains("tajweed") -> "Nazra with Tajweed"
                lower.contains("qaida") -> "Noorani Qaida"
                else -> null
            }
        }

        fun courseFeeFor(courseName: String): Double {
            val lower = courseName.lowercase(Locale.US)
            return when {
                lower.contains("tarjuma") || lower.contains("tafseer") -> 3500.0
                lower.contains("hifz") || lower.contains("hifaz") -> 2500.0
                lower.contains("nazra") || lower.contains("tajweed") -> 1500.0
                else -> 1000.0
            }
        }

        fun isComingSoonCourse(courseName: String): Boolean {
            val lower = courseName.lowercase(Locale.US)
            return lower.contains("tarjuma") || lower.contains("tafseer")
        }

        /**
         * Generates a printable FeeChallan from an Online Admission application.
         * Automatically follows the Single Account-Only QR rule when discount > 0 or payable > Rs. 2,000.
         */
        fun buildAutoChallan(application: OnlineAdmissionApplication): FeeChallan {
            val cal = Calendar.getInstance()
            val monthName = SimpleDateFormat("MMMM", Locale.US).format(cal.time)
            val year = cal.get(Calendar.YEAR)
            val issueDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(application.submittedAtMillis.takeIf { it > 0 } ?: cal.timeInMillis))
            val dueCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 7) }
            val dueDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dueCal.time)
            val fee = if (application.monthlyFee > 0.0) application.monthlyFee else courseFeeFor(application.course)
            val discount = application.discountAmount.coerceIn(0.0, fee)
            val payable = (fee - discount).coerceAtLeast(0.0)
            val paidAmt = if (application.feePaid) payable else 0.0
            val dueAmt = (payable - paidAmt).coerceAtLeast(0.0)
            return FeeChallan(
                id = "adm_ch_${application.id}",
                challanNumber = application.generatedChallanId.ifBlank { "CH-${application.id}" },
                studentId = application.generatedStudentId.ifBlank { application.id },
                admissionNumber = application.id,
                studentName = application.fullName,
                guardianName = application.parentName,
                classId = "online_admission",
                className = application.course,
                billingMonth = monthName,
                billingYear = year,
                issueDate = issueDate,
                dueDate = dueDate,
                monthlyTuitionFee = fee,
                admissionFee = 0.0,
                discountAmount = discount,
                totalPayable = payable,
                amountPaid = paidAmt,
                remainingBalance = dueAmt,
                status = if (application.feePaid) ChallanStatus.PAID else ChallanStatus.UNPAID,
                remarks = buildString {
                    append(application.admissionType)
                    if (application.isComingSoonWaitlist) append(" • Coming Soon Waitlist")
                    if (application.hasPendingDiscountRequest) {
                        append(" • Discount Req Rs. ${application.requestedDiscountAmount.toInt()} (Pending Admin)")
                    } else if (discount > 0.0 && application.discountApprovalStatus == DiscountApprovalStatus.APPROVED) {
                        append(" • Admin Approved Discount Rs. ${discount.toInt()}")
                    }
                    val matchesFixedEasyPaisa = payable in 100.0..2000.0 &&
                        kotlin.math.abs(payable - kotlin.math.round(payable)) < 0.01 &&
                        kotlin.math.round(payable).toInt() % 100 == 0
                    if (!matchesFixedEasyPaisa) append(" • Account-Only QR Rule")
                }
            )
        }

        @Volatile
        private var INSTANCE: OnlineAdmissionStore? = null

        fun getInstance(context: Context): OnlineAdmissionStore =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: OnlineAdmissionStore(
                    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ).also { INSTANCE = it }
            }

        fun formatApplicationId(year: Int, sequence: Int): String =
            "ADM-$year-${sequence.coerceAtLeast(1).toString().padStart(3, '0')}"

        fun generateStudentCredentials(application: OnlineAdmissionApplication): Pair<String, String> {
            val cleanPrefix = application.fullName
                .lowercase()
                .filter { it.isLetter() }
                .take(4)
                .ifBlank { "stud" }
            val numSuffix = application.id.filter { it.isDigit() }.takeLast(3).ifBlank { "101" }
            val studentId = "HQA-${cleanPrefix.uppercase()}-$numSuffix"
            val tempPass = "Hqa@${numSuffix}${cleanPrefix.take(2).replaceFirstChar { it.uppercase() }}"
            return studentId to tempPass
        }

        fun formatWhatsappDigits(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return when {
                digits.startsWith("00") -> digits.drop(2)
                digits.startsWith("0") && digits.length == 11 -> "92${digits.drop(1)}"
                digits.length == 10 && digits.startsWith("3") -> "92$digits"
                else -> digits
            }
        }
    }
}
