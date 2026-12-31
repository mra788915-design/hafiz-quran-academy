package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AcademyDatabase
import com.example.data.models.*
import com.example.data.remote.FirestoreCloudMappers.ACADEMY_ID
import com.example.data.remote.FirestoreCloudMappers.getStringList
import com.example.data.remote.FirestoreCloudMappers.sanitizeId
import com.example.data.remote.FirestoreCloudMappers.toAcademyBranch
import com.example.data.remote.FirestoreCloudMappers.toAcademyClass
import com.example.data.remote.FirestoreCloudMappers.toAcademyCourse
import com.example.data.remote.FirestoreCloudMappers.toAcademyExam
import com.example.data.remote.FirestoreCloudMappers.toAcademyHoliday
import com.example.data.remote.FirestoreCloudMappers.toAcademyNotification
import com.example.data.remote.FirestoreCloudMappers.toAcademySettings
import com.example.data.remote.FirestoreCloudMappers.toActivityLogRecord
import com.example.data.remote.FirestoreCloudMappers.toAiQuizAttempt
import com.example.data.remote.FirestoreCloudMappers.toAnnouncement
import com.example.data.remote.FirestoreCloudMappers.toAttendanceRecord
import com.example.data.remote.FirestoreCloudMappers.toBoardResultSummary
import com.example.data.remote.FirestoreCloudMappers.toCloudUserProfile
import com.example.data.remote.FirestoreCloudMappers.toDigitalHomework
import com.example.data.remote.FirestoreCloudMappers.toExamMarkRecord
import com.example.data.remote.FirestoreCloudMappers.toFeeChallan
import com.example.data.remote.FirestoreCloudMappers.toFeePayment
import com.example.data.remote.FirestoreCloudMappers.toFsRecord
import com.example.data.remote.FirestoreCloudMappers.toLeaveRequest
import com.example.data.remote.FirestoreCloudMappers.toMadniQaidaLogRecord
import com.example.data.remote.FirestoreCloudMappers.toNamazLogRecord
import com.example.data.remote.FirestoreCloudMappers.toOnlineClassSession
import com.example.data.remote.FirestoreCloudMappers.toQuranProgressRecord
import com.example.data.remote.FirestoreCloudMappers.toQuranRecitationSubmission
import com.example.data.remote.FirestoreCloudMappers.toScheduleItem
import com.example.data.remote.FirestoreCloudMappers.toStudent
import com.example.data.remote.FirestoreCloudMappers.toStudentPrayerCheckIn
import com.example.data.remote.FirestoreCloudMappers.toTeacher
import com.example.data.remote.FirestoreCloudMappers.toTeacherAttendanceRecord
import com.example.data.remote.FirestoreCloudMappers.toUserAccount
import com.example.util.QrCodeGenerator
import androidx.room.withTransaction
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FirestoreCloudRepository(private val db: FirebaseFirestore) {

    @Volatile
    var currentAcademyId: String = ACADEMY_ID
        private set

    constructor(context: Context) : this(getConfiguredFirestore(context))

    private fun isOwnerBootstrapEmail(email: String?): Boolean =
        email?.trim()?.equals("mra788915@gmail.com", ignoreCase = true) == true

    private fun ownAcademyIdForUid(uid: String): String =
        sanitizeId("acad_${sanitizeId(uid)}")

    private fun adminVaultDocId(academyId: String): String =
        if (academyId == ACADEMY_ID) "acc_admin_main" else sanitizeId("acc_admin_${sanitizeId(academyId)}")

    companion object {
        fun getConfiguredFirestore(context: Context): FirebaseFirestore {
            val appContext = context.applicationContext
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            runCatching {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(100L * 1024L * 1024L)
                            .build()
                    )
                    .build()
                firestore.firestoreSettings = settings
            }
            return firestore
        }
    }

    private suspend fun <T> replaceTablePreservingPending(
        localDb: AcademyDatabase,
        entityType: String,
        idOf: (T) -> String,
        fetchLocalExisting: suspend () -> List<T>,
        clearAll: suspend () -> Unit,
        insertAll: suspend (List<T>) -> Unit,
        cloudItems: List<T>
    ) {
        val pendingOps = localDb.pendingSyncDao().getAllPendingOps()
            .filter { it.entityType == entityType }
        val pendingDeleteIds = pendingOps.filter { it.operation == "DELETE" }.map { it.entityId }.toSet()
        val pendingUpsertIds = pendingOps.filter { it.operation == "UPSERT" }.map { it.entityId }.toSet()

        val preservedLocalUpserts = if (pendingUpsertIds.isNotEmpty()) {
            fetchLocalExisting().filter { idOf(it) in pendingUpsertIds }
        } else emptyList()

        val filteredCloud = cloudItems.filter { item ->
            val id = idOf(item)
            id !in pendingDeleteIds && id !in pendingUpsertIds
        }
        val merged = filteredCloud + preservedLocalUpserts
        localDb.withTransaction {
            clearAll()
            if (merged.isNotEmpty()) {
                insertAll(merged)
            }
        }
    }

    private suspend fun <T> upsertPreservingPending(
        localDb: AcademyDatabase,
        entityType: String,
        idOf: (T) -> String,
        insertAll: suspend (List<T>) -> Unit,
        cloudItems: List<T>
    ) {
        if (cloudItems.isEmpty()) return
        val pendingIds = localDb.pendingSyncDao().getPendingIdsByType(entityType).toSet()
        val filtered = cloudItems.filter { idOf(it) !in pendingIds }
        if (filtered.isNotEmpty()) {
            insertAll(filtered)
        }
    }

    // --- 1. Authentication, Role Ticket Claiming & Cloud Bootstrap ---

    suspend fun authenticateAndClaimSession(
        uid: String,
        email: String?,
        usernameInput: String,
        passwordInput: String,
        requiredRole: UserRole? = null
    ): Result<CloudUserProfile> {
        val cleanUser = usernameInput.trim()
        val cleanPass = passwordInput.trim()
        if (cleanUser.isBlank() || passwordInput.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your assigned username and password."))
        }

        val plainTicketHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanPass)
        val ownAcademyId = ownAcademyIdForUid(uid)
        try {
            // 1. Admin Portal Login: Strictly isolate each Google account to its own Academy
            //    (Owner email / hqa_main.adminUid -> hqa_main; any other Google user -> empty acad_<uid>)
            if (requiredRole == UserRole.ADMIN) {
                val mainAcademySnap = runCatching {
                    db.collection("academies").document(ACADEMY_ID).get().await()
                }.getOrNull()
                val mainAdminUid = mainAcademySnap?.getString("adminUid")?.trim().orEmpty()
                val isPrimaryHqaOwner = isOwnerBootstrapEmail(email) ||
                    (mainAdminUid.isNotBlank() && mainAdminUid == uid)

                if (isPrimaryHqaOwner) {
                    val isBootstrapDefault = cleanUser.equals("admin", ignoreCase = true) && cleanPass == "Admin@123"
                    if (mainAcademySnap == null || !mainAcademySnap.exists()) {
                        if (isBootstrapDefault || isOwnerBootstrapEmail(email)) {
                            currentAcademyId = ACADEMY_ID
                            val profile = CloudUserProfile(
                                userId = uid,
                                displayName = "Nazim-e-Aala (Admin)",
                                role = UserRole.ADMIN,
                                ticketHash = plainTicketHash,
                                academyId = ACADEMY_ID
                            )
                            writeUserSessionDocument(profile)
                            FirestoreAcademySeeder.bootstrapAcademyWithInitialData(db, uid)
                            if (!isBootstrapDefault && cleanUser.length >= 3 && cleanPass.length >= 4) {
                                val customAdmin = UserAccount(
                                    id = "acc_admin_main",
                                    name = "Nazim-e-Aala (Admin)",
                                    username = cleanUser,
                                    password = cleanPass,
                                    email = email ?: "admin@hafizquranacademy.edu",
                                    role = UserRole.ADMIN,
                                    phone = "03707304820"
                                )
                                upsertVaultAndTicket(customAdmin, uid, activeCallerUid = uid, academyId = ACADEMY_ID)
                            }
                            return Result.success(profile)
                        }
                    } else {
                        val ticketSnap = db.collection("auth_tickets").document(plainTicketHash).get().await()
                        val ticketAcademy = ticketSnap.getString("academyId") ?: ACADEMY_ID
                        if (ticketSnap.exists() && ticketAcademy == ACADEMY_ID) {
                            val ticketRole = runCatching { UserRole.valueOf(ticketSnap.getString("role") ?: "ADMIN") }
                                .getOrDefault(UserRole.PARENT)
                            if (ticketRole != UserRole.ADMIN) {
                                return Result.failure(
                                    SecurityException("Access Denied: Yeh login ${ticketRole.name} App ka hai aur ADMIN App mein istemal nahi ho sakta.")
                                )
                            }
                            if (ticketSnap.getBoolean("isActive") == false) {
                                return Result.failure(SecurityException("Yeh login account Academy Administration ki taraf se suspend hai."))
                            }
                            currentAcademyId = ACADEMY_ID
                            val profile = CloudUserProfile(
                                userId = uid,
                                displayName = ticketSnap.getString("displayName") ?: cleanUser,
                                role = UserRole.ADMIN,
                                ticketHash = plainTicketHash,
                                academyId = ACADEMY_ID
                            )
                            writeUserSessionDocument(profile)
                            return Result.success(profile)
                        }
                        if (cleanUser.length >= 3 && cleanPass.length >= 4) {
                            val vaultSnap = runCatching {
                                db.collection("admin_vault").document("acc_admin_main").get().await()
                            }.getOrNull()
                            val vaultExists = vaultSnap != null && vaultSnap.exists()
                            val vaultUser = vaultSnap?.getString("username")?.trim().orEmpty()
                            val vaultPass = vaultSnap?.getString("password")?.trim().orEmpty()
                            val vaultTicketHash = vaultSnap?.getString("ticketHash").orEmpty()
                            val matchesVault = vaultExists &&
                                vaultUser.equals(cleanUser, ignoreCase = true) &&
                                vaultPass == cleanPass
                            val isOrphaned = !vaultExists || vaultTicketHash.length != 64 || runCatching {
                                !db.collection("auth_tickets").document(vaultTicketHash).get().await().exists()
                            }.getOrDefault(true)
                            if (matchesVault || isOrphaned) {
                                currentAcademyId = ACADEMY_ID
                                val canonicalAdminUid = mainAdminUid.ifBlank { uid }
                                val recovered = UserAccount(
                                    id = "acc_admin_main",
                                    name = vaultSnap?.getString("name")?.takeIf { it.isNotBlank() } ?: "Nazim-e-Aala (Admin)",
                                    username = cleanUser,
                                    password = cleanPass,
                                    email = vaultSnap?.getString("email")?.takeIf { it.isNotBlank() } ?: (email ?: "admin@hafizquranacademy.edu"),
                                    role = UserRole.ADMIN,
                                    phone = vaultSnap?.getString("phone") ?: "03707304820",
                                    isActive = true
                                )
                                val healed = upsertVaultAndTicket(
                                    account = recovered,
                                    adminUid = canonicalAdminUid,
                                    activeCallerUid = uid,
                                    academyId = ACADEMY_ID
                                ) ?: CloudUserProfile(
                                    userId = uid,
                                    displayName = recovered.name,
                                    role = UserRole.ADMIN,
                                    ticketHash = plainTicketHash,
                                    academyId = ACADEMY_ID
                                )
                                return Result.success(healed)
                            }
                        }
                    }
                    return Result.failure(IllegalArgumentException("Invalid Admin username or password."))
                } else {
                    // Non-owner Google user -> strictly isolated empty Academy (`acad_<uid>`)
                    val scopedHash = FirestoreCloudMappers.computeScopedTicketHash(ownAcademyId, cleanUser, cleanPass)
                    val ownAcademySnap = runCatching {
                        db.collection("academies").document(ownAcademyId).get().await()
                    }.getOrNull()

                    if (ownAcademySnap == null || !ownAcademySnap.exists()) {
                        if (cleanUser.length < 3 || cleanPass.length < 4) {
                            return Result.failure(IllegalArgumentException("Admin username kam az kam 3 aur password 4 characters ka hona chahiye."))
                        }
                        val profile = bootstrapEmptyAcademyForNewAdmin(
                            uid = uid,
                            academyId = ownAcademyId,
                            email = email,
                            username = cleanUser,
                            password = cleanPass
                        )
                        return Result.success(profile)
                    }

                    // Existing academy for this Google user: match ticket scoped to ownAcademyId
                    val scopedTicket = runCatching {
                        db.collection("auth_tickets").document(scopedHash).get().await()
                    }.getOrNull()
                    val plainTicket = runCatching {
                        db.collection("auth_tickets").document(plainTicketHash).get().await()
                    }.getOrNull()
                    val matchedTicket = when {
                        scopedTicket != null && scopedTicket.exists() && scopedTicket.getString("academyId") == ownAcademyId -> scopedTicket
                        plainTicket != null && plainTicket.exists() && plainTicket.getString("academyId") == ownAcademyId -> plainTicket
                        else -> null
                    }
                    if (matchedTicket != null) {
                        val ticketRole = runCatching { UserRole.valueOf(matchedTicket.getString("role") ?: "ADMIN") }
                            .getOrDefault(UserRole.PARENT)
                        if (ticketRole != UserRole.ADMIN) {
                            return Result.failure(
                                SecurityException("Access Denied: Yeh login ${ticketRole.name} App ka hai aur ADMIN App mein istemal nahi ho sakta.")
                            )
                        }
                        if (matchedTicket.getBoolean("isActive") == false) {
                            return Result.failure(SecurityException("Yeh login account suspend hai."))
                        }
                        currentAcademyId = ownAcademyId
                        val profile = CloudUserProfile(
                            userId = uid,
                            displayName = matchedTicket.getString("displayName") ?: cleanUser,
                            role = UserRole.ADMIN,
                            ticketHash = matchedTicket.id,
                            academyId = ownAcademyId
                        )
                        writeUserSessionDocument(profile)
                        return Result.success(profile)
                    }

                    // Self-heal if own vault matches or ticket was orphaned for ownAcademyId
                    val ownVaultId = adminVaultDocId(ownAcademyId)
                    val ownVault = runCatching {
                        db.collection("admin_vault").document(ownVaultId).get().await()
                    }.getOrNull()
                    val matchesVault = ownVault != null && ownVault.exists() &&
                        ownVault.getString("username")?.trim()?.equals(cleanUser, ignoreCase = true) == true &&
                        ownVault.getString("password")?.trim() == cleanPass
                    if (matchesVault) {
                        currentAcademyId = ownAcademyId
                        val healedAcc = UserAccount(
                            id = ownVaultId,
                            name = ownVault?.getString("name")?.takeIf { it.isNotBlank() } ?: "Nazim-e-Aala (Admin)",
                            username = cleanUser,
                            password = cleanPass,
                            email = email ?: "admin@academy.local",
                            role = UserRole.ADMIN,
                            isActive = true
                        )
                        val healedProfile = upsertVaultAndTicket(
                            account = healedAcc,
                            adminUid = uid,
                            activeCallerUid = uid,
                            academyId = ownAcademyId
                        ) ?: CloudUserProfile(
                            userId = uid,
                            displayName = healedAcc.name,
                            role = UserRole.ADMIN,
                            ticketHash = scopedHash,
                            academyId = ownAcademyId
                        )
                        return Result.success(healedProfile)
                    }
                    return Result.failure(
                        IllegalArgumentException("Invalid Admin username or password. Reset karne ke liye 'Reset / Change Admin Username & Password' par tap karein.")
                    )
                }
            }

            // 2. Teacher / Parent Login (or generic login): Claim ticket by username+password
            val ticketSnap = db.collection("auth_tickets").document(plainTicketHash).get().await()
            if (!ticketSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invalid username or password. Credentials are issued only by Academy Admin."))
            }

            val ticketRoleStr = ticketSnap.getString("role") ?: "PARENT"
            val ticketRole = runCatching { UserRole.valueOf(ticketRoleStr) }.getOrDefault(UserRole.PARENT)
            val isActive = ticketSnap.getBoolean("isActive") ?: false

            if (requiredRole != null && ticketRole != requiredRole) {
                return Result.failure(
                    SecurityException("Access Denied: Yeh login ${ticketRole.name} App ka hai aur ${requiredRole.name} App mein istemal nahi ho sakta.")
                )
            }
            if (!isActive) {
                return Result.failure(
                    SecurityException("Yeh login account Academy Administration ki taraf se suspend hai.")
                )
            }

            val resolvedAcademyId = sanitizeId(ticketSnap.getString("academyId") ?: ACADEMY_ID)
            currentAcademyId = resolvedAcademyId
            val profile = CloudUserProfile(
                userId = uid,
                displayName = ticketSnap.getString("displayName") ?: cleanUser,
                role = ticketRole,
                ticketHash = plainTicketHash,
                academyId = resolvedAcademyId,
                teacherId = ticketSnap.getString("teacherId") ?: "",
                assignedClassIds = ticketSnap.getStringList("assignedClassIds"),
                linkedStudentIds = ticketSnap.getStringList("linkedStudentIds")
            )
            writeUserSessionDocument(profile)
            return Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "auth_tickets/$plainTicketHash")
            return Result.failure(e)
        }
    }

    /**
     * Provisions a brand-new empty Academy (`acad_<uid>`) when another Google user
     * signs into Admin Portal on their device, ensuring zero data leakage from `hqa_main`.
     */
    private suspend fun bootstrapEmptyAcademyForNewAdmin(
        uid: String,
        academyId: String,
        email: String?,
        username: String,
        password: String
    ): CloudUserProfile {
        val cleanAcademyId = sanitizeId(academyId)
        currentAcademyId = cleanAcademyId
        val academyName = email?.substringBefore("@")
            ?.replace(".", " ")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { "${it.replaceFirstChar { ch -> ch.uppercase() }} Quran Academy" }
            ?: "My Quran Academy"

        val academyPayload = mapOf<String, Any>(
            "academyId" to cleanAcademyId,
            "adminUid" to uid,
            "academyName" to academyName.take(120),
            "easyPaisaNumber" to "Not Set",
            "jazzCashNumber" to "Not Set",
            "onlineAccountTitle" to academyName.take(120),
            "easyPaisaIban" to QrCodeGenerator.PLACEHOLDER_IBAN,
            "tagline" to "Excellence in Quran Memorization, Tajweed & Tarbiyah",
            "phone" to "",
            "email" to (email ?: "").take(120),
            "address" to "",
            "bankAccountTitle" to academyName.take(120),
            "bankName" to "EasyPaisa / JazzCash / Bank Transfer",
            "bankAccountNumber" to "",
            "paymentInstructions" to "Configure your EasyPaisa, JazzCash, and Bank details in Academy & Payment Settings.",
            "authorizedSignatory" to "Principal / Nazim-e-Aala",
            "easyPaisaRaastQrPayload" to "",
            "classIds" to emptyList<String>(),
            "teacherIds" to emptyList<String>(),
            "studentIds" to emptyList<String>(),
            "announcementIds" to emptyList<String>(),
            "examIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("academies").document(cleanAcademyId).set(academyPayload).await()

        val adminAcc = UserAccount(
            id = adminVaultDocId(cleanAcademyId),
            name = "Nazim-e-Aala (Admin)",
            username = username.trim(),
            password = password.trim(),
            email = email ?: "admin@academy.local",
            role = UserRole.ADMIN,
            phone = "",
            isActive = true
        )
        return upsertVaultAndTicket(
            account = adminAcc,
            adminUid = uid,
            activeCallerUid = uid,
            academyId = cleanAcademyId
        ) ?: CloudUserProfile(
            userId = uid,
            displayName = adminAcc.name,
            role = UserRole.ADMIN,
            ticketHash = FirestoreCloudMappers.computeScopedTicketHash(cleanAcademyId, username, password),
            academyId = cleanAcademyId
        )
    }

    data class GoogleAdminLoginResult(
        val profile: CloudUserProfile,
        val username: String
    )

    /**
     * 1-Tap Google Admin Login & Per-Account Firebase Backend Sync:
     * Maps primary owner to `hqa_main` and every other Google account to its own
     * strictly isolated Firebase Academy (`acad_<uid>`), provisioning or syncing
     * `academies`, `admin_vault`, `auth_tickets`, and `users/{uid}` automatically.
     */
    suspend fun authenticateAdminWithGoogleAccount(
        uid: String,
        email: String?
    ): Result<GoogleAdminLoginResult> {
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("Google account session is not signed in yet."))
        }
        return try {
            val mainAcademySnap = runCatching {
                db.collection("academies").document(ACADEMY_ID).get().await()
            }.getOrNull()
            val mainAdminUid = mainAcademySnap?.getString("adminUid")?.trim().orEmpty()
            val isPrimaryHqaOwner = isOwnerBootstrapEmail(email) ||
                (mainAdminUid.isNotBlank() && mainAdminUid == uid)

            if (isPrimaryHqaOwner) {
                currentAcademyId = ACADEMY_ID
                if (mainAcademySnap == null || !mainAcademySnap.exists()) {
                    val defaultHash = FirestoreCloudMappers.computeTicketHash("admin", "Admin@123")
                    val profile = CloudUserProfile(
                        userId = uid,
                        displayName = "Nazim-e-Aala (Admin)",
                        role = UserRole.ADMIN,
                        ticketHash = defaultHash,
                        academyId = ACADEMY_ID
                    )
                    writeUserSessionDocument(profile)
                    FirestoreAcademySeeder.bootstrapAcademyWithInitialData(db, uid)
                    return Result.success(GoogleAdminLoginResult(profile, "admin"))
                }

                val canonicalAdminUid = mainAdminUid.ifBlank { uid }
                val vaultSnap = runCatching {
                    db.collection("admin_vault").document("acc_admin_main").get().await()
                }.getOrNull()
                val vaultExists = vaultSnap != null && vaultSnap.exists()
                val resolvedUser = vaultSnap?.getString("username")?.trim()?.takeIf { it.length >= 3 } ?: "admin"
                val resolvedPass = vaultSnap?.getString("password")?.trim()?.takeIf { it.length >= 4 } ?: "Admin@123"
                val resolvedName = vaultSnap?.getString("name")?.trim()?.takeIf { it.isNotBlank() } ?: "Nazim-e-Aala (Admin)"
                val storedTicketHash = vaultSnap?.getString("ticketHash")?.takeIf { it.length == 64 }
                    ?: FirestoreCloudMappers.computeTicketHash(resolvedUser, resolvedPass)
                val ticketExists = runCatching {
                    db.collection("auth_tickets").document(storedTicketHash).get().await().exists()
                }.getOrDefault(false)

                val profile = if (!vaultExists || !ticketExists) {
                    val adminAcc = UserAccount(
                        id = "acc_admin_main",
                        name = resolvedName,
                        username = resolvedUser,
                        password = resolvedPass,
                        email = vaultSnap?.getString("email")?.takeIf { it.isNotBlank() }
                            ?: (email ?: "admin@hafizquranacademy.edu"),
                        role = UserRole.ADMIN,
                        phone = vaultSnap?.getString("phone") ?: "03707304820",
                        isActive = true
                    )
                    upsertVaultAndTicket(
                        account = adminAcc,
                        adminUid = canonicalAdminUid,
                        activeCallerUid = uid,
                        academyId = ACADEMY_ID
                    ) ?: CloudUserProfile(
                        userId = uid,
                        displayName = resolvedName,
                        role = UserRole.ADMIN,
                        ticketHash = storedTicketHash,
                        academyId = ACADEMY_ID
                    )
                } else {
                    CloudUserProfile(
                        userId = uid,
                        displayName = resolvedName,
                        role = UserRole.ADMIN,
                        ticketHash = storedTicketHash,
                        academyId = ACADEMY_ID
                    ).also { writeUserSessionDocument(it) }
                }
                return Result.success(GoogleAdminLoginResult(profile, resolvedUser))
            }

            // Every other Google Admin gets their own strictly isolated `acad_<uid>` backend
            val ownAcademyId = ownAcademyIdForUid(uid)
            val ownAcademySnap = runCatching {
                db.collection("academies").document(ownAcademyId).get().await()
            }.getOrNull()

            if (ownAcademySnap == null || !ownAcademySnap.exists()) {
                val rawHandle = email?.substringBefore("@")
                    ?.lowercase(Locale.US)
                    ?.replace(Regex("[^a-z0-9]"), "")
                    ?.take(12)
                    .orEmpty()
                val generatedUser = if (rawHandle.length >= 3) rawHandle else "admin_${uid.take(6).lowercase(Locale.US)}"
                val generatedPass = "Ggl#${uid.take(6)}${(100..999).random()}"
                val createdProfile = bootstrapEmptyAcademyForNewAdmin(
                    uid = uid,
                    academyId = ownAcademyId,
                    email = email,
                    username = generatedUser,
                    password = generatedPass
                )
                return Result.success(GoogleAdminLoginResult(createdProfile, generatedUser))
            }

            currentAcademyId = ownAcademyId
            val ownVaultId = adminVaultDocId(ownAcademyId)
            val ownVaultSnap = runCatching {
                db.collection("admin_vault").document(ownVaultId).get().await()
            }.getOrNull()
            val ownVaultExists = ownVaultSnap != null && ownVaultSnap.exists()
            val resolvedUser = ownVaultSnap?.getString("username")?.trim()?.takeIf { it.length >= 3 }
                ?: (email?.substringBefore("@")?.lowercase(Locale.US)?.replace(Regex("[^a-z0-9]"), "")?.take(12)
                    ?.takeIf { it.length >= 3 } ?: "admin_${uid.take(6).lowercase(Locale.US)}")
            val resolvedPass = ownVaultSnap?.getString("password")?.trim()?.takeIf { it.length >= 4 }
                ?: "Ggl#${uid.take(6)}123"
            val resolvedName = ownVaultSnap?.getString("name")?.trim()?.takeIf { it.isNotBlank() }
                ?: "Nazim-e-Aala (Admin)"
            val storedTicketHash = ownVaultSnap?.getString("ticketHash")?.takeIf { it.length == 64 }
                ?: FirestoreCloudMappers.computeScopedTicketHash(ownAcademyId, resolvedUser, resolvedPass)
            val ticketExists = runCatching {
                db.collection("auth_tickets").document(storedTicketHash).get().await().exists()
            }.getOrDefault(false)

            val ownProfile = if (!ownVaultExists || !ticketExists) {
                val adminAcc = UserAccount(
                    id = ownVaultId,
                    name = resolvedName,
                    username = resolvedUser,
                    password = resolvedPass,
                    email = email ?: "admin@academy.local",
                    role = UserRole.ADMIN,
                    phone = ownVaultSnap?.getString("phone") ?: "",
                    isActive = true
                )
                upsertVaultAndTicket(
                    account = adminAcc,
                    adminUid = uid,
                    activeCallerUid = uid,
                    academyId = ownAcademyId
                ) ?: CloudUserProfile(
                    userId = uid,
                    displayName = resolvedName,
                    role = UserRole.ADMIN,
                    ticketHash = storedTicketHash,
                    academyId = ownAcademyId
                )
            } else {
                CloudUserProfile(
                    userId = uid,
                    displayName = resolvedName,
                    role = UserRole.ADMIN,
                    ticketHash = storedTicketHash,
                    academyId = ownAcademyId
                ).also { writeUserSessionDocument(it) }
            }
            Result.success(GoogleAdminLoginResult(ownProfile, resolvedUser))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "academies/${ownAcademyIdForUid(uid)}")
            Result.failure(e)
        }
    }

    /**
     * Verified Academy Owner Recovery / Reset:
     * Resets/updates Admin username & password strictly for the signed-in Google user's own Academy.
     */
    suspend fun recoverOrResetAdminCredentials(
        uid: String,
        email: String?,
        newUsername: String,
        newPassword: String,
        displayName: String = "Nazim-e-Aala (Admin)"
    ): Result<CloudUserProfile> {
        val cleanUser = newUsername.trim()
        val cleanPass = newPassword.trim()
        if (cleanUser.length < 3) {
            return Result.failure(IllegalArgumentException("Admin username kam az kam 3 characters ka hona chahiye."))
        }
        if (cleanPass.length < 4) {
            return Result.failure(IllegalArgumentException("Admin password kam az kam 4 characters ka hona chahiye."))
        }

        return try {
            val mainAcademySnap = runCatching {
                db.collection("academies").document(ACADEMY_ID).get().await()
            }.getOrNull()
            val mainAdminUid = mainAcademySnap?.getString("adminUid")?.trim().orEmpty()
            val isPrimaryHqaOwner = isOwnerBootstrapEmail(email) ||
                (mainAdminUid.isNotBlank() && mainAdminUid == uid) ||
                (mainAcademySnap == null || !mainAcademySnap.exists())

            if (isPrimaryHqaOwner && isOwnerBootstrapEmail(email)) {
                currentAcademyId = ACADEMY_ID
                if (mainAcademySnap == null || !mainAcademySnap.exists()) {
                    val newHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanPass)
                    val profile = CloudUserProfile(
                        userId = uid,
                        displayName = displayName.ifBlank { "Nazim-e-Aala (Admin)" },
                        role = UserRole.ADMIN,
                        ticketHash = newHash,
                        academyId = ACADEMY_ID
                    )
                    writeUserSessionDocument(profile)
                    FirestoreAcademySeeder.bootstrapAcademyWithInitialData(db, uid)
                    val adminAcc = UserAccount(
                        id = "acc_admin_main",
                        name = profile.displayName,
                        username = cleanUser,
                        password = cleanPass,
                        email = email ?: "admin@hafizquranacademy.edu",
                        role = UserRole.ADMIN,
                        phone = "03707304820",
                        isActive = true
                    )
                    upsertVaultAndTicket(adminAcc, uid, activeCallerUid = uid, academyId = ACADEMY_ID)
                    return Result.success(profile)
                }

                val canonicalAdminUid = mainAdminUid.ifBlank { uid }
                val existingVault = runCatching {
                    db.collection("admin_vault").document("acc_admin_main").get().await()
                }.getOrNull()
                val adminAcc = UserAccount(
                    id = "acc_admin_main",
                    name = existingVault?.getString("name")?.takeIf { it.isNotBlank() } ?: displayName.ifBlank { "Nazim-e-Aala (Admin)" },
                    username = cleanUser,
                    password = cleanPass,
                    email = existingVault?.getString("email")?.takeIf { it.isNotBlank() } ?: (email ?: "admin@hafizquranacademy.edu"),
                    role = UserRole.ADMIN,
                    phone = existingVault?.getString("phone") ?: "03707304820",
                    isActive = true
                )
                val updatedProfile = upsertVaultAndTicket(
                    account = adminAcc,
                    adminUid = canonicalAdminUid,
                    activeCallerUid = uid,
                    academyId = ACADEMY_ID
                ) ?: CloudUserProfile(
                    userId = uid,
                    displayName = adminAcc.name,
                    role = UserRole.ADMIN,
                    ticketHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanPass),
                    academyId = ACADEMY_ID
                )
                return Result.success(updatedProfile)
            }

            if (mainAcademySnap != null && mainAcademySnap.exists() && mainAdminUid == uid) {
                currentAcademyId = ACADEMY_ID
                val existingVault = runCatching {
                    db.collection("admin_vault").document("acc_admin_main").get().await()
                }.getOrNull()
                val adminAcc = UserAccount(
                    id = "acc_admin_main",
                    name = existingVault?.getString("name")?.takeIf { it.isNotBlank() } ?: displayName.ifBlank { "Nazim-e-Aala (Admin)" },
                    username = cleanUser,
                    password = cleanPass,
                    email = existingVault?.getString("email")?.takeIf { it.isNotBlank() } ?: (email ?: "admin@hafizquranacademy.edu"),
                    role = UserRole.ADMIN,
                    phone = existingVault?.getString("phone") ?: "03707304820",
                    isActive = true
                )
                val updatedProfile = upsertVaultAndTicket(
                    account = adminAcc,
                    adminUid = uid,
                    activeCallerUid = uid,
                    academyId = ACADEMY_ID
                ) ?: CloudUserProfile(
                    userId = uid,
                    displayName = adminAcc.name,
                    role = UserRole.ADMIN,
                    ticketHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanPass),
                    academyId = ACADEMY_ID
                )
                return Result.success(updatedProfile)
            }

            // Per-user Academy (`acad_<uid>`): bootstrap empty if missing, or reset own vault
            val ownAcademyId = ownAcademyIdForUid(uid)
            val ownAcademySnap = runCatching {
                db.collection("academies").document(ownAcademyId).get().await()
            }.getOrNull()
            if (ownAcademySnap == null || !ownAcademySnap.exists()) {
                val createdProfile = bootstrapEmptyAcademyForNewAdmin(
                    uid = uid,
                    academyId = ownAcademyId,
                    email = email,
                    username = cleanUser,
                    password = cleanPass
                )
                return Result.success(createdProfile)
            }

            currentAcademyId = ownAcademyId
            val ownVaultId = adminVaultDocId(ownAcademyId)
            val existingOwnVault = runCatching {
                db.collection("admin_vault").document(ownVaultId).get().await()
            }.getOrNull()
            val ownAdminAcc = UserAccount(
                id = ownVaultId,
                name = existingOwnVault?.getString("name")?.takeIf { it.isNotBlank() } ?: displayName.ifBlank { "Nazim-e-Aala (Admin)" },
                username = cleanUser,
                password = cleanPass,
                email = email ?: "admin@academy.local",
                role = UserRole.ADMIN,
                phone = existingOwnVault?.getString("phone") ?: "",
                isActive = true
            )
            val updatedOwn = upsertVaultAndTicket(
                account = ownAdminAcc,
                adminUid = uid,
                activeCallerUid = uid,
                academyId = ownAcademyId
            ) ?: CloudUserProfile(
                userId = uid,
                displayName = ownAdminAcc.name,
                role = UserRole.ADMIN,
                ticketHash = FirestoreCloudMappers.computeScopedTicketHash(ownAcademyId, cleanUser, cleanPass),
                academyId = ownAcademyId
            )
            Result.success(updatedOwn)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admin_vault/${adminVaultDocId(currentAcademyId)}")
            Result.failure(e)
        }
    }

    private suspend fun writeUserSessionDocument(profile: CloudUserProfile) {
        val docRef = db.collection("users").document(profile.userId)
        val existingSnap = runCatching { docRef.get().await() }.getOrNull()
        val existingCreatedAt = existingSnap?.takeIf { it.exists() }
            ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val payload = mapOf<String, Any>(
            "userId" to profile.userId,
            "displayName" to profile.displayName.take(120).ifBlank { "Portal User" },
            "role" to profile.role.name,
            "ticketHash" to profile.ticketHash,
            "academyId" to sanitizeId(profile.academyId),
            "teacherId" to profile.teacherId.take(128),
            "assignedClassIds" to profile.assignedClassIds.take(20),
            "linkedStudentIds" to profile.linkedStudentIds.take(20),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    suspend fun restoreCloudSession(uid: String): CloudUserProfile? {
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val profile = snap.toCloudUserProfile() ?: return null
            val ticketSnap = db.collection("auth_tickets").document(profile.ticketHash).get().await()
            if (!ticketSnap.exists() || ticketSnap.getBoolean("isActive") == false) {
                runCatching { db.collection("users").document(uid).delete().await() }
                return null
            }
            val resolvedAcademyId = sanitizeId(ticketSnap.getString("academyId") ?: profile.academyId)
            val updatedAssigned = ticketSnap.getStringList("assignedClassIds")
            val updatedLinked = ticketSnap.getStringList("linkedStudentIds")
            val refreshed = profile.copy(
                displayName = ticketSnap.getString("displayName") ?: profile.displayName,
                academyId = resolvedAcademyId,
                assignedClassIds = updatedAssigned,
                linkedStudentIds = updatedLinked
            )
            currentAcademyId = resolvedAcademyId
            if (updatedAssigned != profile.assignedClassIds || updatedLinked != profile.linkedStudentIds || resolvedAcademyId != profile.academyId) {
                writeUserSessionDocument(refreshed)
            }
            refreshed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun clearCloudSession(uid: String) {
        currentAcademyId = ACADEMY_ID
        val docRef = db.collection("users").document(uid)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
        }
    }

    suspend fun resolveAcademyAdminUid(fallbackUid: String, academyId: String = currentAcademyId): String {
        val cleanAcademyId = sanitizeId(academyId.ifBlank { ACADEMY_ID })
        val snap = runCatching {
            db.collection("academies").document(cleanAcademyId).get().await()
        }.getOrNull()
        return snap?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: fallbackUid
    }

    suspend fun updateAcademySettingsCloud(
        academyId: String,
        settings: AcademySettings
    ): Result<AcademySettings> {
        val cleanAcademyId = sanitizeId(academyId.ifBlank { currentAcademyId })
        val ref = db.collection("academies").document(cleanAcademyId)
        val cleanIban = settings.easyPaisaIban.trim().uppercase(Locale.US)
        val computedQrPayload = when {
            cleanIban == QrCodeGenerator.DEFAULT_EASYPAISA_IBAN -> QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR
            cleanIban.startsWith("PK") && cleanIban.length >= 16 && cleanIban != QrCodeGenerator.PLACEHOLDER_IBAN ->
                QrCodeGenerator.buildRaastStaticIbanQr(cleanIban)
            else -> ""
        }
        val normalized = settings.copy(
            academyName = settings.academyName.trim().ifBlank { "My Quran Academy" },
            easyPaisaNumber = settings.easyPaisaNumber.trim().ifBlank { "Not Set" },
            jazzCashNumber = settings.jazzCashNumber.trim().ifBlank { "Not Set" },
            onlineAccountTitle = settings.onlineAccountTitle.trim().ifBlank { settings.academyName.trim().ifBlank { "Academy" } },
            easyPaisaIban = cleanIban.ifBlank { QrCodeGenerator.PLACEHOLDER_IBAN },
            easyPaisaRaastQrPayload = computedQrPayload
        )
        return try {
            val payload = FirestoreCloudMappers.buildAcademySettingsUpdatePayload(normalized, computedQrPayload)
            ref.update(payload).await()
            Result.success(normalized)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 2. Direct Reactive Flows & Scoped Reads (Verified in RuleTest & Realtime Sync) ---

    fun observeAdminStudents(adminUid: String): Flow<List<Student>> =
        db.collection("students")
            .whereEqualTo("adminUid", adminUid)
            .snapshots()
            .map { qs -> qs.documents.mapNotNull { it.toStudent() } }

    fun observeStudentById(studentId: String): Flow<Student?> =
        db.collection("students").document(sanitizeId(studentId))
            .snapshots()
            .map { it.toStudent() }

    fun observeChallanById(challanId: String): Flow<FeeChallan?> =
        db.collection("fee_challans").document(sanitizeId(challanId))
            .snapshots()
            .map { it.toFeeChallan() }

    suspend fun getStudentById(studentId: String): Result<Student> {
        val docRef = db.collection("students").document(sanitizeId(studentId))
        return try {
            val snap = docRef.get().await()
            val student = snap.toStudent()
                ?: return Result.failure(NoSuchElementException("Student not found"))
            Result.success(student)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun getAdminVaultAccount(accountId: String): Result<UserAccount> {
        val docRef = db.collection("admin_vault").document(sanitizeId(accountId))
        return try {
            val snap = docRef.get().await()
            val acc = snap.toUserAccount()
                ?: return Result.failure(NoSuchElementException("Account not found"))
            Result.success(acc)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    // --- 3. Real-Time Multi-Device Synchronization into Local Room Cache ---

    suspend fun syncRoleDataRealtime(
        uid: String,
        profile: CloudUserProfile,
        localDb: AcademyDatabase,
        onSessionRevoked: () -> Unit,
        onProfileUpdated: (CloudUserProfile) -> Unit,
        onAcademySettingsUpdated: (AcademySettings) -> Unit = {}
    ) = coroutineScope {
        val cleanup = localDb.syncCleanupDao()
        val academyId = sanitizeId(profile.academyId.ifBlank { ACADEMY_ID })
        currentAcademyId = academyId

        // Watch auth_ticket in real-time for suspension, deletion, or linked student/class updates
        launch {
            db.collection("auth_tickets").document(profile.ticketHash)
                .snapshots()
                .catch { e -> handleFirestoreError(e as? Exception ?: Exception(e), OperationType.GET, "auth_tickets/${profile.ticketHash}") }
                .collectLatest { snap ->
                    if (!snap.exists() || snap.getBoolean("isActive") == false) {
                        onSessionRevoked()
                        return@collectLatest
                    }
                    val newClasses = snap.getStringList("assignedClassIds")
                    val newStudents = snap.getStringList("linkedStudentIds")
                    if (newClasses != profile.assignedClassIds || newStudents != profile.linkedStudentIds) {
                        val updated = profile.copy(assignedClassIds = newClasses, linkedStudentIds = newStudents)
                        runCatching { writeUserSessionDocument(updated) }
                        onProfileUpdated(updated)
                    }
                }
        }

        when (profile.role) {
            UserRole.ADMIN -> syncAdminCollectionsRealtime(uid, profile, localDb, onAcademySettingsUpdated)
            UserRole.TEACHER -> {
                cleanup.clearAllChallans()
                cleanup.clearAllPayments()
                cleanup.clearAllFsRecords()
                cleanup.clearAllNotifications()
                cleanup.clearAllOnlineClasses()
                cleanup.clearAllHolidays()
                cleanup.clearAllActivityLogs()
                localDb.userDao().clearAllUsers()
                syncTeacherRealtime(profile, localDb, onAcademySettingsUpdated)
            }
            UserRole.PARENT, UserRole.STUDENT -> {
                cleanup.clearAllTeachers()
                cleanup.clearAllTeacherAttendance()
                cleanup.clearAllFsRecords()
                cleanup.clearAllNotifications()
                cleanup.clearAllOnlineClasses()
                cleanup.clearAllHolidays()
                cleanup.clearAllDigitalHomework()
                cleanup.clearAllRecitations()
                cleanup.clearAllActivityLogs()
                localDb.userDao().clearAllUsers()
                syncParentRealtime(profile, localDb, onAcademySettingsUpdated)
            }
        }
    }

    private suspend fun syncAdminCollectionsRealtime(
        uid: String,
        profile: CloudUserProfile,
        localDb: AcademyDatabase,
        onAcademySettingsUpdated: (AcademySettings) -> Unit = {}
    ) = coroutineScope {
        val academyId = sanitizeId(profile.academyId.ifBlank { ACADEMY_ID })
        val adminUid = resolveAcademyAdminUid(uid, academyId)
        val cleanup = localDb.syncCleanupDao()

        launch {
            db.collection("academies").document(academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "academies/$academyId") }
                .collectLatest { dirSnap ->
                    dirSnap.toAcademySettings()?.let(onAcademySettingsUpdated)
                }
        }
        launch {
            runCatching { reconcileAcademyLinksCloud(adminUid) }
        }
        launch {
            db.collection("classes").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "classes") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyClass() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "CLASS",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.classDao().getAllClasses() },
                        clearAll = { cleanup.clearAllClasses() },
                        insertAll = { localDb.classDao().insertClasses(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("teachers").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "teachers") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toTeacher() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "TEACHER",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.teacherDao().getAllTeachers() },
                        clearAll = { cleanup.clearAllTeachers() },
                        insertAll = { localDb.teacherDao().insertTeachers(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("students").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "students") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toStudent() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "STUDENT",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.studentDao().getAllStudents() },
                        clearAll = { cleanup.clearAllStudents() },
                        insertAll = { localDb.studentDao().insertStudents(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("attendance").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "attendance") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAttendanceRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "ATTENDANCE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.attendanceDao().getAllAttendance() },
                        clearAll = { cleanup.clearAllAttendance() },
                        insertAll = { localDb.attendanceDao().insertAttendanceRecords(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("quran_progress").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "quran_progress") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toQuranProgressRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "QURAN",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.quranProgressDao().getAllProgress() },
                        clearAll = { cleanup.clearAllProgress() },
                        insertAll = { localDb.quranProgressDao().insertProgressList(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("namaz_logs").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "namaz_logs") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toNamazLogRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "NAMAZ",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.namazLogDao().getAllNamazLogs() },
                        clearAll = { cleanup.clearAllNamazLogs() },
                        insertAll = { localDb.namazLogDao().insertNamazLogs(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("madni_qaida_logs").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "madni_qaida_logs") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toMadniQaidaLogRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "QAIDA",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.madniQaidaLogDao().getAllQaidaLogs() },
                        clearAll = { cleanup.clearAllQaidaLogs() },
                        insertAll = { localDb.madniQaidaLogDao().insertQaidaLogs(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("leave_requests").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "leave_requests") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toLeaveRequest() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "LEAVE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.leaveRequestDao().getAllLeaveRequests() },
                        clearAll = { cleanup.clearAllLeaveRequests() },
                        insertAll = { localDb.leaveRequestDao().insertLeaveRequests(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("fee_challans").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "fee_challans") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toFeeChallan() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "CHALLAN",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.feeChallanDao().getAllChallans() },
                        clearAll = { cleanup.clearAllChallans() },
                        insertAll = { localDb.feeChallanDao().insertChallans(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("fee_payments").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "fee_payments") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toFeePayment() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "PAYMENT",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.feePaymentDao().getAllPayments() },
                        clearAll = { cleanup.clearAllPayments() },
                        insertAll = { localDb.feePaymentDao().insertPayments(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("fs_records").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "fs_records") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toFsRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "FS",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.feeSabilillahDao().getAllFsRecords() },
                        clearAll = { cleanup.clearAllFsRecords() },
                        insertAll = { localDb.feeSabilillahDao().insertFsRecords(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("announcements").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "announcements") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAnnouncement() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "ANNOUNCEMENT",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.announcementDao().getAllAnnouncements() },
                        clearAll = { cleanup.clearAllAnnouncements() },
                        insertAll = { localDb.announcementDao().insertAnnouncements(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("exams").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "exams") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyExam() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "EXAM",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.examDao().getAllExams() },
                        clearAll = { cleanup.clearAllExams() },
                        insertAll = { localDb.examDao().insertExams(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("exam_marks").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "exam_marks") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toExamMarkRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "EXAM_MARK",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.examMarkDao().getAllMarks() },
                        clearAll = { cleanup.clearAllExamMarks() },
                        insertAll = { localDb.examMarkDao().insertMarks(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("admin_vault").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "admin_vault") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toUserAccount() }
                    if (items.isNotEmpty()) {
                        val existingAdmin = localDb.userDao().getAllUsers().firstOrNull { it.role == UserRole.ADMIN }
                        val mergedCloud = if (items.none { it.role == UserRole.ADMIN } && existingAdmin != null) {
                            items + existingAdmin
                        } else {
                            items
                        }
                        replaceTablePreservingPending(
                            localDb = localDb,
                            entityType = "USER_ACCOUNT",
                            idOf = { it.id },
                            fetchLocalExisting = { localDb.userDao().getAllUsers() },
                            clearAll = { localDb.userDao().clearAllUsers() },
                            insertAll = { localDb.userDao().insertUsers(it) },
                            cloudItems = mergedCloud
                        )
                    }
                }
        }
        launch {
            db.collection("notifications").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                .collectLatest { qs ->
                    val readIds = localDb.notificationDao().getAllNotifications()
                        .filter { it.isRead }
                        .map { it.id }
                        .toSet()
                    val items = qs.documents.mapNotNull { it.toAcademyNotification() }
                        .map { if (it.id in readIds) it.copy(isRead = true) else it }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "NOTIFICATION",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.notificationDao().getAllNotifications() },
                        clearAll = { cleanup.clearAllNotifications() },
                        insertAll = { localDb.notificationDao().insertNotifications(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("online_classes").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "online_classes") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toOnlineClassSession() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "ONLINE_CLASS",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.onlineClassDao().getAllOnlineClasses() },
                        clearAll = { cleanup.clearAllOnlineClasses() },
                        insertAll = { localDb.onlineClassDao().insertOnlineClasses(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("holidays").whereEqualTo("academyId", academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "holidays") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyHoliday() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "HOLIDAY",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.holidayDao().getAllHolidays() },
                        clearAll = { cleanup.clearAllHolidays() },
                        insertAll = { localDb.holidayDao().insertHolidays(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("ai_quiz_attempts").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "ai_quiz_attempts") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAiQuizAttempt() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "AI_QUIZ_ATTEMPT",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.aiQuizAttemptDao().getAllAttempts() },
                        clearAll = { cleanup.clearAllAiQuizAttempts() },
                        insertAll = { localDb.aiQuizAttemptDao().insertAttempts(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("courses").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "courses") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyCourse() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "COURSE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.courseDao().getAllCourses() },
                        clearAll = { cleanup.clearAllCourses() },
                        insertAll = { localDb.courseDao().insertCourses(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("branches").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "branches") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyBranch() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "BRANCH",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.branchDao().getAllBranches() },
                        clearAll = { cleanup.clearAllBranches() },
                        insertAll = { localDb.branchDao().insertBranches(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("schedules").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "schedules") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toScheduleItem() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "SCHEDULE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.scheduleDao().getAllSchedules() },
                        clearAll = { cleanup.clearAllSchedules() },
                        insertAll = { localDb.scheduleDao().insertSchedules(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("teacher_attendance").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "teacher_attendance") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toTeacherAttendanceRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "TEACHER_ATTENDANCE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.teacherAttendanceDao().getAllTeacherAttendance() },
                        clearAll = { cleanup.clearAllTeacherAttendance() },
                        insertAll = { localDb.teacherAttendanceDao().insertRecords(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("digital_homework").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "digital_homework") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toDigitalHomework() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "HOMEWORK",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.digitalHomeworkDao().getAllHomework() },
                        clearAll = { cleanup.clearAllDigitalHomework() },
                        insertAll = { localDb.digitalHomeworkDao().insertHomeworkList(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("recitations").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "recitations") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toQuranRecitationSubmission() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "RECITATION",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.recitationSubmissionDao().getAllRecitations() },
                        clearAll = { cleanup.clearAllRecitations() },
                        insertAll = { localDb.recitationSubmissionDao().insertRecitations(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("activity_logs").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "activity_logs") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toActivityLogRecord() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "ACTIVITY_LOG",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.activityLogDao().getAllLogs() },
                        clearAll = { cleanup.clearAllActivityLogs() },
                        insertAll = { localDb.activityLogDao().insertLogs(it) },
                        cloudItems = items
                    )
                }
        }
        launch {
            db.collection("student_prayer_checkins").whereEqualTo("adminUid", adminUid).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "student_prayer_checkins") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toStudentPrayerCheckIn() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "STUDENT_PRAYER_CHECKIN",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.studentPrayerCheckInDao().getAllCheckIns() },
                        clearAll = { cleanup.clearAllStudentPrayerCheckIns() },
                        insertAll = { localDb.studentPrayerCheckInDao().insertCheckIns(it) },
                        cloudItems = items
                    )
                }
        }
    }

    private suspend fun upsertNotificationsPreservingRead(
        localDb: AcademyDatabase,
        incoming: List<AcademyNotification>
    ) {
        if (incoming.isEmpty()) return
        val readIds = localDb.notificationDao().getAllNotifications()
            .filter { it.isRead }
            .map { it.id }
            .toSet()
        val merged = incoming.map { if (it.id in readIds) it.copy(isRead = true) else it }
        localDb.notificationDao().insertNotifications(merged)
    }

    private suspend fun syncTeacherRealtime(
        profile: CloudUserProfile,
        localDb: AcademyDatabase,
        onAcademySettingsUpdated: (AcademySettings) -> Unit = {}
    ) = coroutineScope {
        val academyId = sanitizeId(profile.academyId.ifBlank { currentAcademyId })
        val cleanup = localDb.syncCleanupDao()
        val refreshMutex = Mutex()
        val observedClassListeners = mutableSetOf<String>()
        val observedNotifClassListeners = mutableSetOf<String>()
        val observedOnlineClassListeners = mutableSetOf<String>()
        val observedSupportClassListeners = mutableSetOf<String>()

        suspend fun refreshTeacherPortalData(): Unit = refreshMutex.withLock {
            val teacherDoc = if (profile.teacherId.isNotBlank()) {
                runCatching { db.collection("teachers").document(profile.teacherId).get().await() }.getOrNull()
            } else null
            val teacherObj = teacherDoc?.toTeacher()
            localDb.withTransaction {
                cleanup.clearAllTeachers()
                if (teacherObj != null) {
                    localDb.teacherDao().insertTeacher(teacherObj)
                }
            }

            val dirSnap = runCatching { db.collection("academies").document(academyId).get().await() }.getOrNull()
            val dirClassIds = dirSnap?.takeIf { it.exists() }?.getStringList("classIds") ?: emptyList()
            val dirStudentIds = dirSnap?.takeIf { it.exists() }?.getStringList("studentIds") ?: emptyList()
            val teacherClassIds = teacherObj?.let { FirestoreCloudMappers.parseIdList(it.assignedClassIds) } ?: emptyList()
            val teacherClassNames = teacherObj?.assignedClasses
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?: emptyList()

            val candidateClassIds = (dirClassIds + profile.assignedClassIds + teacherClassIds)
                .map { sanitizeId(it) }
                .distinct()

            val matchedClassSnaps = mutableListOf<DocumentSnapshot>()
            val matchedClasses = mutableListOf<AcademyClass>()
            for (cid in candidateClassIds) {
                val cSnap = runCatching { db.collection("classes").document(cid).get().await() }.getOrNull()
                val cls = cSnap?.toAcademyClass() ?: continue
                val isAssignedToTeacher = cid in profile.assignedClassIds ||
                        cid in teacherClassIds ||
                        (profile.teacherId.isNotBlank() && cls.assignedTeacherId == profile.teacherId) ||
                        teacherClassNames.any { it.equals(cls.name, ignoreCase = true) }
                if (isAssignedToTeacher) {
                    matchedClassSnaps.add(cSnap)
                    matchedClasses.add(cls)
                }
            }

            localDb.withTransaction {
                cleanup.clearAllClasses()
                if (matchedClasses.isNotEmpty()) {
                    localDb.classDao().insertClasses(matchedClasses)
                }
            }

            val matchedClassIdSet = matchedClasses.map { it.id }.toSet()
            val studentIdsToFetch = mutableSetOf<String>()
            matchedClassSnaps.forEach { snap ->
                studentIdsToFetch.addAll(snap.getStringList("studentIds"))
            }
            // Fallback discovery: also inspect directory studentIds in case a student was admitted before class.studentIds synced
            studentIdsToFetch.addAll(dirStudentIds)

            val validStudentSnaps = studentIdsToFetch.mapNotNull { sid ->
                val snap = runCatching { db.collection("students").document(sanitizeId(sid)).get().await() }
                    .getOrNull()
                    ?.takeIf { it.exists() } ?: return@mapNotNull null
                val stud = snap.toStudent() ?: return@mapNotNull null
                val belongsToTeacher = stud.classId in matchedClassIdSet ||
                        stud.classId in profile.assignedClassIds ||
                        (profile.teacherId.isNotBlank() && stud.teacherId == profile.teacherId)
                if (belongsToTeacher) snap else null
            }

            val students = validStudentSnaps.mapNotNull { it.toStudent() }
            localDb.withTransaction {
                cleanup.clearAllStudents()
                if (students.isNotEmpty()) {
                    localDb.studentDao().insertStudents(students)
                }
            }
            syncStudentIndexedRecords(validStudentSnaps, includeBilling = false, localDb = localDb)

            // Fetch Admin-created Exams for Teacher's assigned classes (Teacher sees only their classes' exams)
            val dirExamIds = dirSnap?.takeIf { it.exists() }?.getStringList("examIds") ?: emptyList()
            val teacherExams = dirExamIds.mapNotNull { exId ->
                runCatching { db.collection("exams").document(sanitizeId(exId)).get().await().toAcademyExam() }.getOrNull()
            }.filter { ex ->
                ex.classId in matchedClassIdSet || ex.classId in profile.assignedClassIds
            }
            val pendingExams = localDb.pendingSyncDao().getAllPendingOps()
                .filter { it.entityType == "EXAM" && it.operation == "UPSERT" }
                .mapNotNull { localDb.examDao().getExamById(it.entityId) }
            val mergedExams = (teacherExams.filter { ex -> ex.id !in localDb.pendingSyncDao().getPendingIdsByType("EXAM") } + pendingExams).distinctBy { it.id }
            localDb.withTransaction {
                cleanup.clearAllExams()
                if (mergedExams.isNotEmpty()) {
                    localDb.examDao().insertExams(mergedExams)
                }
            }

            // Attach live snapshot listeners to any newly discovered assigned classes
            for (cid in matchedClassIdSet) {
                if (observedClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("classes").document(cid).snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "classes/$cid") }
                            .collectLatest {
                                refreshTeacherPortalData()
                            }
                    }
                    this@coroutineScope.launch {
                        db.collection("ai_quiz_attempts")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "ai_quiz_attempts") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toAiQuizAttempt() }
                                upsertPreservingPending(
                                    localDb = localDb,
                                    entityType = "AI_QUIZ_ATTEMPT",
                                    idOf = { it.id },
                                    insertAll = { localDb.aiQuizAttemptDao().insertAttempts(it) },
                                    cloudItems = items
                                )
                            }
                    }
                }
                if (observedNotifClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("notifications")
                            .whereEqualTo("targetClassId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                            .collectLatest { qs ->
                                val filtered = qs.documents.mapNotNull { it.toAcademyNotification() }
                                    .filter { n -> "TEACHER" in n.targetRoles.split(",") }
                                upsertNotificationsPreservingRead(localDb, filtered)
                            }
                    }
                }
                if (observedOnlineClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("online_classes")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "online_classes") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toOnlineClassSession() }
                                val pendingOps = localDb.pendingSyncDao().getAllPendingOps().filter { it.entityType == "ONLINE_CLASS" }
                                val pendingDel = pendingOps.filter { it.operation == "DELETE" }.map { it.entityId }.toSet()
                                val pendingUps = pendingOps.filter { it.operation == "UPSERT" }.map { it.entityId }.toSet()
                                val localPreserved = localDb.onlineClassDao().getAllOnlineClasses().filter { it.classId == cid && it.id in pendingUps }
                                localDb.onlineClassDao().deleteOnlineClassesByClassId(cid)
                                val merged = items.filter { it.id !in pendingDel && it.id !in pendingUps } + localPreserved
                                if (merged.isNotEmpty()) {
                                    localDb.onlineClassDao().insertOnlineClasses(merged)
                                }
                            }
                    }
                }
                if (observedSupportClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("digital_homework")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "digital_homework") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toDigitalHomework() }
                                val pendingOps = localDb.pendingSyncDao().getAllPendingOps().filter { it.entityType == "HOMEWORK" }
                                val pendingDel = pendingOps.filter { it.operation == "DELETE" }.map { it.entityId }.toSet()
                                val pendingUps = pendingOps.filter { it.operation == "UPSERT" }.map { it.entityId }.toSet()
                                val incomingIds = items.map { it.id }.toSet()
                                val filtered = items.filter { it.id !in pendingDel && it.id !in pendingUps }
                                localDb.withTransaction {
                                    localDb.digitalHomeworkDao().getAllHomework()
                                        .filter { it.classId == cid && it.id !in pendingUps && it.id !in incomingIds }
                                        .forEach { localDb.digitalHomeworkDao().deleteHomeworkById(it.id) }
                                    if (filtered.isNotEmpty()) {
                                        localDb.digitalHomeworkDao().insertHomeworkList(filtered)
                                    }
                                }
                            }
                    }
                    this@coroutineScope.launch {
                        db.collection("recitations")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "recitations") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toQuranRecitationSubmission() }
                                val pendingOps = localDb.pendingSyncDao().getAllPendingOps().filter { it.entityType == "RECITATION" }
                                val pendingDel = pendingOps.filter { it.operation == "DELETE" }.map { it.entityId }.toSet()
                                val pendingUps = pendingOps.filter { it.operation == "UPSERT" || it.operation == "REVIEW" }.map { it.entityId }.toSet()
                                val incomingIds = items.map { it.id }.toSet()
                                val filtered = items.filter { it.id !in pendingDel && it.id !in pendingUps }
                                localDb.withTransaction {
                                    localDb.recitationSubmissionDao().getAllRecitations()
                                        .filter { it.classId == cid && it.id !in pendingUps && it.id !in incomingIds }
                                        .forEach { localDb.recitationSubmissionDao().deleteRecitationById(it.id) }
                                    if (filtered.isNotEmpty()) {
                                        localDb.recitationSubmissionDao().insertRecitations(filtered)
                                    }
                                }
                            }
                    }
                    this@coroutineScope.launch {
                        db.collection("student_prayer_checkins")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "student_prayer_checkins") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toStudentPrayerCheckIn() }
                                val pendingOps = localDb.pendingSyncDao().getAllPendingOps().filter { it.entityType == "STUDENT_PRAYER_CHECKIN" }
                                val pendingIds = pendingOps.map { it.entityId }.toSet()
                                val localPreserved = localDb.studentPrayerCheckInDao().getAllCheckIns().filter { it.classId == cid && it.id in pendingIds }
                                localDb.withTransaction {
                                    localDb.studentPrayerCheckInDao().deleteByClassId(cid)
                                    val merged = items.filter { it.id !in pendingIds } + localPreserved
                                    if (merged.isNotEmpty()) {
                                        localDb.studentPrayerCheckInDao().insertCheckIns(merged)
                                    }
                                }
                            }
                    }
                }
            }
        }

        launch {
            db.collection("ai_quiz_attempts")
                .whereEqualTo("submittedByUid", profile.userId)
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "ai_quiz_attempts") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAiQuizAttempt() }
                    upsertPreservingPending(
                        localDb = localDb,
                        entityType = "AI_QUIZ_ATTEMPT",
                        idOf = { it.id },
                        insertAll = { localDb.aiQuizAttemptDao().insertAttempts(it) },
                        cloudItems = items
                    )
                }
        }

        if (profile.teacherId.isNotBlank()) {
            launch {
                db.collection("teachers").document(profile.teacherId).snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "teachers/${profile.teacherId}") }
                    .collectLatest {
                        refreshTeacherPortalData()
                    }
            }
            launch {
                db.collection("notifications")
                    .whereEqualTo("targetTeacherId", profile.teacherId)
                    .snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                    .collectLatest { qs ->
                        val filtered = qs.documents.mapNotNull { it.toAcademyNotification() }
                            .filter { n -> "TEACHER" in n.targetRoles.split(",") }
                        upsertNotificationsPreservingRead(localDb, filtered)
                    }
            }
        }

        // Academy-wide Teacher broadcast notifications (single-field array-contains, zero composite index needed)
        launch {
            db.collection("notifications")
                .whereArrayContains("recipientScopes", "${academyId}_BROADCAST_TEACHER")
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                .collectLatest { qs ->
                    val filtered = qs.documents.mapNotNull { it.toAcademyNotification() }
                        .filter { n -> "TEACHER" in n.targetRoles.split(",") }
                    upsertNotificationsPreservingRead(localDb, filtered)
                }
        }

        launch {
            db.collection("holidays").whereEqualTo("academyId", academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "holidays") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyHoliday() }
                    cleanup.clearAllHolidays()
                    if (items.isNotEmpty()) localDb.holidayDao().insertHolidays(items)
                }
        }

        launch {
            db.collection("courses").whereEqualTo("academyId", academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "courses") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyCourse() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "COURSE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.courseDao().getAllCourses() },
                        clearAll = { cleanup.clearAllCourses() },
                        insertAll = { localDb.courseDao().insertCourses(it) },
                        cloudItems = items
                    )
                }
        }

        launch {
            db.collection("branches").whereEqualTo("academyId", academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "branches") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyBranch() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "BRANCH",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.branchDao().getAllBranches() },
                        clearAll = { cleanup.clearAllBranches() },
                        insertAll = { localDb.branchDao().insertBranches(it) },
                        cloudItems = items
                    )
                }
        }

        launch {
            db.collection("schedules").whereEqualTo("academyId", academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "schedules") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toScheduleItem() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "SCHEDULE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.scheduleDao().getAllSchedules() },
                        clearAll = { cleanup.clearAllSchedules() },
                        insertAll = { localDb.scheduleDao().insertSchedules(it) },
                        cloudItems = items
                    )
                }
        }

        if (profile.teacherId.isNotBlank()) {
            launch {
                db.collection("teacher_attendance").whereEqualTo("teacherId", profile.teacherId).snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "teacher_attendance") }
                    .collectLatest { qs ->
                        val items = qs.documents.mapNotNull { it.toTeacherAttendanceRecord() }
                        replaceTablePreservingPending(
                            localDb = localDb,
                            entityType = "TEACHER_ATTENDANCE",
                            idOf = { it.id },
                            fetchLocalExisting = { localDb.teacherAttendanceDao().getAllTeacherAttendance() },
                            clearAll = { cleanup.clearAllTeacherAttendance() },
                            insertAll = { localDb.teacherAttendanceDao().insertRecords(it) },
                            cloudItems = items
                        )
                    }
            }
        }

        launch {
            db.collection("academies").document(academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "academies/$academyId") }
                .collectLatest { dirSnap ->
                    if (dirSnap.exists()) {
                        dirSnap.toAcademySettings()?.let(onAcademySettingsUpdated)
                        val anns = dirSnap.getStringList("announcementIds").mapNotNull { id ->
                            runCatching { db.collection("announcements").document(id).get().await().toAnnouncement() }.getOrNull()
                        }
                        cleanup.clearAllAnnouncements()
                        if (anns.isNotEmpty()) localDb.announcementDao().insertAnnouncements(anns)
                    }
                    refreshTeacherPortalData()
                }
        }

        for (classId in profile.assignedClassIds) {
            val cleanCid = sanitizeId(classId)
            if (observedClassListeners.add(cleanCid)) {
                launch {
                    db.collection("classes").document(cleanCid).snapshots()
                        .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "classes/$cleanCid") }
                        .collectLatest {
                            refreshTeacherPortalData()
                        }
                }
            }
            if (observedNotifClassListeners.add(cleanCid)) {
                launch {
                    db.collection("notifications")
                        .whereEqualTo("targetClassId", cleanCid)
                        .snapshots()
                        .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                        .collectLatest { qs ->
                            val filtered = qs.documents.mapNotNull { it.toAcademyNotification() }
                                .filter { n -> "TEACHER" in n.targetRoles.split(",") }
                            upsertNotificationsPreservingRead(localDb, filtered)
                        }
                }
            }
            if (observedOnlineClassListeners.add(cleanCid)) {
                launch {
                    db.collection("online_classes")
                        .whereEqualTo("classId", cleanCid)
                        .snapshots()
                        .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "online_classes") }
                        .collectLatest { qs ->
                            val items = qs.documents.mapNotNull { it.toOnlineClassSession() }
                            localDb.onlineClassDao().deleteOnlineClassesByClassId(cleanCid)
                            if (items.isNotEmpty()) {
                                localDb.onlineClassDao().insertOnlineClasses(items)
                            }
                        }
                }
            }
        }
    }

    /**
     * Automatically heals and synchronizes any pre-existing Teacher <-> Class <-> Student <-> AuthTicket links
     * in Firestore when Admin connects so that Teachers always see every student in their assigned classes.
     */
    suspend fun reconcileAcademyLinksCloud(adminUid: String) {
        val classSnaps = runCatching { db.collection("classes").whereEqualTo("adminUid", adminUid).get().await() }.getOrNull()?.documents ?: return
        val teacherSnaps = runCatching { db.collection("teachers").whereEqualTo("adminUid", adminUid).get().await() }.getOrNull()?.documents ?: return
        val studentSnaps = runCatching { db.collection("students").whereEqualTo("adminUid", adminUid).get().await() }.getOrNull()?.documents ?: return
        val vaultSnaps = runCatching { db.collection("admin_vault").whereEqualTo("adminUid", adminUid).get().await() }.getOrNull()?.documents ?: emptyList()

        val classesById = classSnaps.mapNotNull { it.toAcademyClass() }.associateBy { it.id }.toMutableMap()
        val teachersById = teacherSnaps.mapNotNull { it.toTeacher() }.associateBy { it.id }.toMutableMap()
        val students = studentSnaps.mapNotNull { it.toStudent() }

        // 1. Reconcile Teacher <-> Class links (both ID and name matches)
        for (teacher in teachersById.values.toList()) {
            val explicitIds = FirestoreCloudMappers.parseIdList(teacher.assignedClassIds).toMutableSet()
            val nameTokens = teacher.assignedClasses.split(",").map { it.trim() }.filter { it.isNotBlank() }
            for (cls in classesById.values) {
                if (cls.assignedTeacherId == teacher.id || (cls.assignedTeacherId.isBlank() && nameTokens.any { it.equals(cls.name, ignoreCase = true) })) {
                    explicitIds.add(cls.id)
                    if (cls.assignedTeacherId != teacher.id || cls.assignedTeacherName != teacher.fullName) {
                        val updatedCls = cls.copy(assignedTeacherId = teacher.id, assignedTeacherName = teacher.fullName)
                        classesById[cls.id] = updatedCls
                    }
                }
            }
            val validIds = explicitIds.filter { it in classesById.keys }
            val resolvedNames = validIds.mapNotNull { classesById[it]?.name }.joinToString(", ")
            val resolvedIdsCsv = validIds.joinToString(",")
            if (resolvedIdsCsv != teacher.assignedClassIds || (validIds.isNotEmpty() && resolvedNames != teacher.assignedClasses)) {
                val updatedTeacher = teacher.copy(
                    assignedClassIds = resolvedIdsCsv,
                    assignedClasses = if (validIds.isNotEmpty()) resolvedNames else teacher.assignedClasses
                )
                teachersById[teacher.id] = updatedTeacher
                runCatching { createOrUpdateTeacherCloud(updatedTeacher, adminUid) }
            }
        }

        // 2. Reconcile Class studentIds & teacher assignments
        val studentsByClass = students.filter { it.status != StudentStatus.WITHDRAWN }.groupBy { sanitizeId(it.classId) }
        for (cSnap in classSnaps) {
            val origCls = cSnap.toAcademyClass() ?: continue
            val currentCls = classesById[origCls.id] ?: origCls
            val expectedStudentIds = (cSnap.getStringList("studentIds") + (studentsByClass[currentCls.id]?.map { sanitizeId(it.id) } ?: emptyList()))
                .distinct()
                .filter { sid -> students.any { sanitizeId(it.id) == sid && sanitizeId(it.classId) == currentCls.id } }
            if (expectedStudentIds != cSnap.getStringList("studentIds") ||
                currentCls.assignedTeacherId != origCls.assignedTeacherId ||
                currentCls.assignedTeacherName != origCls.assignedTeacherName
            ) {
                runCatching { createOrUpdateClassCloud(currentCls, adminUid, expectedStudentIds) }
            }
        }

        // 3. Ensure Students reflect their Class's assigned teacher
        for (stud in students) {
            val cls = classesById[sanitizeId(stud.classId)] ?: continue
            if (cls.assignedTeacherId.isNotBlank() && (stud.teacherId != cls.assignedTeacherId || stud.teacherName != cls.assignedTeacherName)) {
                runCatching {
                    createOrUpdateStudentCloud(
                        stud.copy(teacherId = cls.assignedTeacherId, teacherName = cls.assignedTeacherName),
                        adminUid
                    )
                }
            }
        }

        // 4. Reconcile Teacher Vault & AuthTicket assignedClassIds
        for (vSnap in vaultSnaps) {
            val acc = vSnap.toUserAccount() ?: continue
            if (acc.role == UserRole.TEACHER && acc.teacherId.isNotBlank()) {
                val teacher = teachersById[acc.teacherId] ?: continue
                if (acc.assignedClassIds != teacher.assignedClassIds) {
                    runCatching {
                        upsertVaultAndTicket(acc.copy(assignedClassIds = teacher.assignedClassIds), adminUid)
                    }
                }
            }
        }
    }

    private suspend fun syncParentRealtime(
        profile: CloudUserProfile,
        localDb: AcademyDatabase,
        onAcademySettingsUpdated: (AcademySettings) -> Unit = {}
    ) = coroutineScope {
        val academyId = sanitizeId(profile.academyId.ifBlank { currentAcademyId })
        val cleanup = localDb.syncCleanupDao()
        val observedParentOnlineClassListeners = mutableSetOf<String>()

        launch {
            db.collection("academies").document(academyId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "academies/$academyId") }
                .collectLatest { dirSnap ->
                    if (!dirSnap.exists()) return@collectLatest
                    dirSnap.toAcademySettings()?.let(onAcademySettingsUpdated)
                    val anns = dirSnap.getStringList("announcementIds").mapNotNull { id ->
                        runCatching { db.collection("announcements").document(id).get().await().toAnnouncement() }.getOrNull()
                    }
                    cleanup.clearAllAnnouncements()
                    if (anns.isNotEmpty()) localDb.announcementDao().insertAnnouncements(anns)
                }
        }

        // Academy-wide Parent broadcast notifications (single-field array-contains, zero composite index needed)
        launch {
            db.collection("notifications")
                .whereArrayContains("recipientScopes", "${academyId}_BROADCAST_PARENT")
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "notifications") }
                .collectLatest { qs ->
                    val filtered = qs.documents.mapNotNull { it.toAcademyNotification() }
                        .filter { n -> "PARENT" in n.targetRoles.split(",") }
                    upsertNotificationsPreservingRead(localDb, filtered)
                }
        }

        // Academy-wide Holidays (visible to all enrolled Parents even before student listeners settle)
        launch {
            db.collection("holidays")
                .whereEqualTo("academyId", academyId)
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "holidays") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyHoliday() }
                    cleanup.clearAllHolidays()
                    if (items.isNotEmpty()) localDb.holidayDao().insertHolidays(items)
                }
        }

        launch {
            db.collection("courses")
                .whereEqualTo("academyId", academyId)
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "courses") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyCourse() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "COURSE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.courseDao().getAllCourses() },
                        clearAll = { cleanup.clearAllCourses() },
                        insertAll = { localDb.courseDao().insertCourses(it) },
                        cloudItems = items
                    )
                }
        }

        launch {
            db.collection("branches")
                .whereEqualTo("academyId", academyId)
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "branches") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toAcademyBranch() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "BRANCH",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.branchDao().getAllBranches() },
                        clearAll = { cleanup.clearAllBranches() },
                        insertAll = { localDb.branchDao().insertBranches(it) },
                        cloudItems = items
                    )
                }
        }

        launch {
            db.collection("schedules")
                .whereEqualTo("academyId", academyId)
                .snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "schedules") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toScheduleItem() }
                    replaceTablePreservingPending(
                        localDb = localDb,
                        entityType = "SCHEDULE",
                        idOf = { it.id },
                        fetchLocalExisting = { localDb.scheduleDao().getAllSchedules() },
                        clearAll = { cleanup.clearAllSchedules() },
                        insertAll = { localDb.scheduleDao().insertSchedules(it) },
                        cloudItems = items
                    )
                }
        }

        if (profile.linkedStudentIds.isEmpty()) {
            cleanup.clearAllStudents()
            cleanup.clearAllChallans()
            cleanup.clearAllPayments()
            cleanup.clearAllAttendance()
            cleanup.clearAllProgress()
            cleanup.clearAllNamazLogs()
            cleanup.clearAllQaidaLogs()
            cleanup.clearAllLeaveRequests()
            cleanup.clearAllExams()
            cleanup.clearAllExamMarks()
            cleanup.clearAllOnlineClasses()
            cleanup.clearAllDigitalHomework()
            cleanup.clearAllRecitations()
            cleanup.clearAllSchedules()
            cleanup.clearAllStudentPrayerCheckIns()
            return@coroutineScope
        }

        launch {
            db.collection("leave_requests").whereEqualTo("parentUid", profile.userId).snapshots()
                .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "leave_requests") }
                .collectLatest { qs ->
                    val items = qs.documents.mapNotNull { it.toLeaveRequest() }
                    if (items.isNotEmpty()) {
                        localDb.leaveRequestDao().insertLeaveRequests(items)
                    }
                }
        }

        val observedParentSupportClassListeners = mutableSetOf<String>()

        fun ensureParentOnlineClassListeners(classIds: List<String>) {
            for (rawCid in classIds) {
                val cid = sanitizeId(rawCid)
                if (cid.isBlank() || cid == "unassigned_class") continue
                if (observedParentOnlineClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("online_classes")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "online_classes") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toOnlineClassSession() }
                                localDb.onlineClassDao().deleteOnlineClassesByClassId(cid)
                                if (items.isNotEmpty()) {
                                    localDb.onlineClassDao().insertOnlineClasses(items)
                                }
                            }
                    }
                }
                if (observedParentSupportClassListeners.add(cid)) {
                    this@coroutineScope.launch {
                        db.collection("digital_homework")
                            .whereEqualTo("classId", cid)
                            .snapshots()
                            .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "digital_homework") }
                            .collectLatest { qs ->
                                val items = qs.documents.mapNotNull { it.toDigitalHomework() }
                                val pendingOps = localDb.pendingSyncDao().getAllPendingOps()
                                    .filter { it.entityType == "HOMEWORK" || it.entityType == "HOMEWORK_SUBMIT" }
                                val pendingIds = pendingOps.map { it.entityId }.toSet()
                                val incomingIds = items.map { it.id }.toSet()
                                val filtered = items.filter { it.id !in pendingIds }
                                localDb.withTransaction {
                                    localDb.digitalHomeworkDao().getAllHomework()
                                        .filter { it.classId == cid && it.id !in pendingIds && it.id !in incomingIds }
                                        .forEach { localDb.digitalHomeworkDao().deleteHomeworkById(it.id) }
                                    if (filtered.isNotEmpty()) {
                                        localDb.digitalHomeworkDao().insertHomeworkList(filtered)
                                    }
                                }
                            }
                    }
                }
            }
        }

        for (studentId in profile.linkedStudentIds) {
            val cleanSid = sanitizeId(studentId)
            launch {
                db.collection("students").document(cleanSid).snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.GET, "students/$cleanSid") }
                    .collectLatest {
                        val classIds = refreshParentChildren(profile.linkedStudentIds, localDb, academyId)
                        ensureParentOnlineClassListeners(classIds)
                    }
            }
            launch {
                db.collection("ai_quiz_attempts")
                    .whereEqualTo("studentId", cleanSid)
                    .snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "ai_quiz_attempts") }
                    .collectLatest { qs ->
                        val items = qs.documents.mapNotNull { it.toAiQuizAttempt() }
                        upsertPreservingPending(
                            localDb = localDb,
                            entityType = "AI_QUIZ_ATTEMPT",
                            idOf = { it.id },
                            insertAll = { localDb.aiQuizAttemptDao().insertAttempts(it) },
                            cloudItems = items
                        )
                    }
            }
            launch {
                db.collection("recitations")
                    .whereEqualTo("studentId", cleanSid)
                    .snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "recitations") }
                    .collectLatest { qs ->
                        val items = qs.documents.mapNotNull { it.toQuranRecitationSubmission() }
                        val pendingOps = localDb.pendingSyncDao().getAllPendingOps().filter { it.entityType == "RECITATION" }
                        val pendingDel = pendingOps.filter { it.operation == "DELETE" }.map { it.entityId }.toSet()
                        val pendingUps = pendingOps.filter { it.operation == "UPSERT" }.map { it.entityId }.toSet()
                        val incomingIds = items.map { it.id }.toSet()
                        val filtered = items.filter { it.id !in pendingDel && it.id !in pendingUps }
                        localDb.withTransaction {
                            localDb.recitationSubmissionDao().getAllRecitations()
                                .filter { it.studentId == cleanSid && it.id !in pendingUps && it.id !in incomingIds }
                                .forEach { localDb.recitationSubmissionDao().deleteRecitationById(it.id) }
                            if (filtered.isNotEmpty()) {
                                localDb.recitationSubmissionDao().insertRecitations(filtered)
                            }
                        }
                    }
            }
            launch {
                db.collection("student_prayer_checkins")
                    .whereEqualTo("studentId", cleanSid)
                    .snapshots()
                    .catch { handleFirestoreError(it as? Exception ?: Exception(it), OperationType.LIST, "student_prayer_checkins") }
                    .collectLatest { qs ->
                        val items = qs.documents.mapNotNull { it.toStudentPrayerCheckIn() }
                        upsertPreservingPending(
                            localDb = localDb,
                            entityType = "STUDENT_PRAYER_CHECKIN",
                            idOf = { it.id },
                            insertAll = { localDb.studentPrayerCheckInDao().insertCheckIns(it) },
                            cloudItems = items
                        )
                    }
            }
        }
    }

    private suspend fun refreshParentChildren(
        linkedStudentIds: List<String>,
        localDb: AcademyDatabase,
        academyId: String = currentAcademyId
    ): List<String> {
        val cleanup = localDb.syncCleanupDao()
        val studentSnaps = linkedStudentIds.mapNotNull { sid ->
            runCatching { db.collection("students").document(sid).get().await() }.getOrNull()?.takeIf { it.exists() }
        }
        val students = studentSnaps.mapNotNull { it.toStudent() }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "STUDENT",
            idOf = { it.id },
            fetchLocalExisting = { localDb.studentDao().getAllStudents() },
            clearAll = { cleanup.clearAllStudents() },
            insertAll = { localDb.studentDao().insertStudents(it) },
            cloudItems = students
        )

        val classIds = students.map { it.classId }.distinct()
        val classes = classIds.mapNotNull { cid ->
            runCatching { db.collection("classes").document(cid).get().await().toAcademyClass() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "CLASS",
            idOf = { it.id },
            fetchLocalExisting = { localDb.classDao().getAllClasses() },
            clearAll = { cleanup.clearAllClasses() },
            insertAll = { localDb.classDao().insertClasses(it) },
            cloudItems = classes
        )

        val dirSnap = runCatching { db.collection("academies").document(academyId).get().await() }.getOrNull()
        val dirExamIds = dirSnap?.takeIf { it.exists() }?.getStringList("examIds") ?: emptyList()
        val childExams = dirExamIds.mapNotNull { exId ->
            runCatching { db.collection("exams").document(sanitizeId(exId)).get().await().toAcademyExam() }.getOrNull()
        }.filter { it.classId in classIds }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "EXAM",
            idOf = { it.id },
            fetchLocalExisting = { localDb.examDao().getAllExams() },
            clearAll = { cleanup.clearAllExams() },
            insertAll = { localDb.examDao().insertExams(it) },
            cloudItems = childExams
        )

        syncStudentIndexedRecords(studentSnaps, includeBilling = true, localDb = localDb)
        return classIds
    }

    private suspend fun syncStudentIndexedRecords(
        studentSnaps: List<DocumentSnapshot>,
        includeBilling: Boolean,
        localDb: AcademyDatabase
    ) {
        val cleanup = localDb.syncCleanupDao()
        val attIds = studentSnaps.flatMap { it.getStringList("recentAttendanceIds") }.distinct()
        val progIds = studentSnaps.flatMap { it.getStringList("recentProgressIds") }.distinct()
        val namazIds = studentSnaps.flatMap { it.getStringList("recentNamazIds") }.distinct()
        val qaidaIds = studentSnaps.flatMap { it.getStringList("recentQaidaIds") }.distinct()
        val leaveIds = studentSnaps.flatMap { it.getStringList("recentLeaveIds") }.distinct()
        val markIds = studentSnaps.flatMap { it.getStringList("recentExamMarkIds") }.distinct()

        val attRecords = attIds.mapNotNull { id ->
            runCatching { db.collection("attendance").document(id).get().await().toAttendanceRecord() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "ATTENDANCE",
            idOf = { it.id },
            fetchLocalExisting = { localDb.attendanceDao().getAllAttendance() },
            clearAll = { cleanup.clearAllAttendance() },
            insertAll = { localDb.attendanceDao().insertAttendanceRecords(it) },
            cloudItems = attRecords
        )

        val progRecords = progIds.mapNotNull { id ->
            runCatching { db.collection("quran_progress").document(id).get().await().toQuranProgressRecord() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "QURAN",
            idOf = { it.id },
            fetchLocalExisting = { localDb.quranProgressDao().getAllProgress() },
            clearAll = { cleanup.clearAllProgress() },
            insertAll = { localDb.quranProgressDao().insertProgressList(it) },
            cloudItems = progRecords
        )

        val namazRecords = namazIds.mapNotNull { id ->
            runCatching { db.collection("namaz_logs").document(id).get().await().toNamazLogRecord() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "NAMAZ",
            idOf = { it.id },
            fetchLocalExisting = { localDb.namazLogDao().getAllNamazLogs() },
            clearAll = { cleanup.clearAllNamazLogs() },
            insertAll = { localDb.namazLogDao().insertNamazLogs(it) },
            cloudItems = namazRecords
        )

        val qaidaRecords = qaidaIds.mapNotNull { id ->
            runCatching { db.collection("madni_qaida_logs").document(id).get().await().toMadniQaidaLogRecord() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "QAIDA",
            idOf = { it.id },
            fetchLocalExisting = { localDb.madniQaidaLogDao().getAllQaidaLogs() },
            clearAll = { cleanup.clearAllQaidaLogs() },
            insertAll = { localDb.madniQaidaLogDao().insertQaidaLogs(it) },
            cloudItems = qaidaRecords
        )

        val leaveRecords = leaveIds.mapNotNull { id ->
            runCatching { db.collection("leave_requests").document(id).get().await().toLeaveRequest() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "LEAVE",
            idOf = { it.id },
            fetchLocalExisting = { localDb.leaveRequestDao().getAllLeaveRequests() },
            clearAll = { cleanup.clearAllLeaveRequests() },
            insertAll = { localDb.leaveRequestDao().insertLeaveRequests(it) },
            cloudItems = leaveRecords
        )

        val examMarkRecords = markIds.mapNotNull { id ->
            runCatching { db.collection("exam_marks").document(id).get().await().toExamMarkRecord() }.getOrNull()
        }
        replaceTablePreservingPending(
            localDb = localDb,
            entityType = "EXAM_MARK",
            idOf = { it.id },
            fetchLocalExisting = { localDb.examMarkDao().getAllMarks() },
            clearAll = { cleanup.clearAllExamMarks() },
            insertAll = { localDb.examMarkDao().insertMarks(it) },
            cloudItems = examMarkRecords
        )

        if (includeBilling) {
            val chIds = studentSnaps.flatMap { it.getStringList("recentChallanIds") }.distinct()
            val payIds = studentSnaps.flatMap { it.getStringList("recentPaymentIds") }.distinct()

            val challans = chIds.mapNotNull { id ->
                runCatching { db.collection("fee_challans").document(id).get().await().toFeeChallan() }.getOrNull()
            }
            replaceTablePreservingPending(
                localDb = localDb,
                entityType = "CHALLAN",
                idOf = { it.id },
                fetchLocalExisting = { localDb.feeChallanDao().getAllChallans() },
                clearAll = { cleanup.clearAllChallans() },
                insertAll = { localDb.feeChallanDao().insertChallans(it) },
                cloudItems = challans
            )

            val payments = payIds.mapNotNull { id ->
                runCatching { db.collection("fee_payments").document(id).get().await().toFeePayment() }.getOrNull()
            }
            replaceTablePreservingPending(
                localDb = localDb,
                entityType = "PAYMENT",
                idOf = { it.id },
                fetchLocalExisting = { localDb.feePaymentDao().getAllPayments() },
                clearAll = { cleanup.clearAllPayments() },
                insertAll = { localDb.feePaymentDao().insertPayments(it) },
                cloudItems = payments
            )
        }
    }

    // --- 4. Cloud Write Operations (Admin, Teacher & Parent) ---

    suspend fun upsertVaultAndTicket(
        account: UserAccount,
        adminUid: String,
        activeCallerUid: String? = null,
        academyId: String = currentAcademyId
    ): CloudUserProfile? {
        val cleanId = sanitizeId(account.id)
        val targetAcademyId = sanitizeId(academyId.ifBlank { currentAcademyId })
        val vaultRef = db.collection("admin_vault").document(cleanId)
        try {
            val existingVault = runCatching { vaultRef.get().await() }.getOrNull()
            val oldTicketHash = existingVault?.takeIf { it.exists() }?.getString("ticketHash")
            val existingVaultCreatedAt = existingVault?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val plainHash = FirestoreCloudMappers.computeTicketHash(account.username, account.password)
            val existingPlainTicket = runCatching { db.collection("auth_tickets").document(plainHash).get().await() }.getOrNull()
            val plainBelongsElsewhere = existingPlainTicket != null &&
                existingPlainTicket.exists() &&
                existingPlainTicket.getString("academyId") != targetAcademyId

            val chosenTicketHash = if (plainBelongsElsewhere) {
                if (account.role == UserRole.ADMIN) {
                    FirestoreCloudMappers.computeScopedTicketHash(targetAcademyId, account.username, account.password)
                } else {
                    throw IllegalStateException("Username '${account.username}' pehle se kisi doosri academy mein istemal ho raha hai. Koi aur munfarid username rakhein.")
                }
            } else {
                plainHash
            }

            val existingTargetTicket = if (chosenTicketHash == plainHash) {
                existingPlainTicket
            } else {
                runCatching { db.collection("auth_tickets").document(chosenTicketHash).get().await() }.getOrNull()
            }
            val existingTicketCreatedAt = existingTargetTicket?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val (newTicketHash, ticketPayload) = FirestoreCloudMappers.buildAuthTicketPayload(
                account = account,
                adminUid = adminUid,
                existingCreatedAt = existingTicketCreatedAt,
                academyId = targetAcademyId,
                explicitTicketHash = chosenTicketHash
            )
            val vaultPayload = FirestoreCloudMappers.buildVaultPayload(
                account = account.copy(id = cleanId),
                adminUid = adminUid,
                ticketHash = newTicketHash,
                existingCreatedAt = existingVaultCreatedAt,
                academyId = targetAcademyId
            )

            // CRITICAL ORDER: Write new auth_ticket and vault FIRST, update active Admin session SECOND,
            // and delete oldTicketHash LAST so active Admin sessions are never prematurely revoked!
            db.collection("auth_tickets").document(newTicketHash).set(ticketPayload).await()
            vaultRef.set(vaultPayload).await()

            var updatedCallerProfile: CloudUserProfile? = null
            if (account.role == UserRole.ADMIN && !activeCallerUid.isNullOrBlank()) {
                val adminProfile = CloudUserProfile(
                    userId = activeCallerUid,
                    displayName = account.name.take(120).ifBlank { "Nazim-e-Aala (Admin)" },
                    role = UserRole.ADMIN,
                    ticketHash = newTicketHash,
                    academyId = targetAcademyId
                )
                writeUserSessionDocument(adminProfile)
                updatedCallerProfile = adminProfile
            }

            if (!oldTicketHash.isNullOrBlank() && oldTicketHash != newTicketHash) {
                runCatching { db.collection("auth_tickets").document(oldTicketHash).delete().await() }
            }

            return updatedCallerProfile
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, vaultRef.path)
            throw e
        }
    }

    suspend fun deleteVaultAndTicket(accountId: String) {
        val cleanId = sanitizeId(accountId)
        val vaultRef = db.collection("admin_vault").document(cleanId)
        try {
            val existing = vaultRef.get().await()
            val ticketHash = existing.getString("ticketHash")
            if (!ticketHash.isNullOrBlank()) {
                runCatching { db.collection("auth_tickets").document(ticketHash).delete().await() }
            }
            if (existing.exists()) {
                vaultRef.delete().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, vaultRef.path)
            throw e
        }
    }

    suspend fun createOrUpdateClassCloud(
        academyClass: AcademyClass,
        adminUid: String,
        explicitStudentIds: List<String>? = null
    ) {
        val cid = sanitizeId(academyClass.id)
        val classRef = db.collection("classes").document(cid)
        try {
            val existing = classRef.get().await()
            val studentIds = explicitStudentIds
                ?: if (existing.exists()) existing.getStringList("studentIds") else emptyList()
            val createdAt = existing.takeIf { it.exists() }?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            classRef.set(FirestoreCloudMappers.buildClassPayload(academyClass.copy(id = cid), adminUid, studentIds, createdAt, currentAcademyId)).await()
            appendIdToAcademyDirectory("classIds", cid, 50)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, classRef.path)
            throw e
        }
    }

    suspend fun deleteClassCloud(classId: String) {
        val cid = sanitizeId(classId)
        val classRef = db.collection("classes").document(cid)
        try {
            classRef.delete().await()
            removeIdFromAcademyDirectory("classIds", cid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, classRef.path)
            throw e
        }
    }

    suspend fun createOrUpdateTeacherCloud(teacher: Teacher, adminUid: String) {
        val tid = sanitizeId(teacher.id)
        val ref = db.collection("teachers").document(tid)
        try {
            val existing = ref.get().await()
            val createdAt = existing.takeIf { it.exists() }?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(FirestoreCloudMappers.buildTeacherPayload(teacher.copy(id = tid), adminUid, createdAt, currentAcademyId)).await()
            appendIdToAcademyDirectory("teacherIds", tid, 60)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteTeacherCloud(teacherId: String) {
        val tid = sanitizeId(teacherId)
        val ref = db.collection("teachers").document(tid)
        try {
            ref.delete().await()
            removeIdFromAcademyDirectory("teacherIds", tid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun createOrUpdateStudentCloud(student: Student, adminUid: String) {
        val sid = sanitizeId(student.id)
        val cid = sanitizeId(student.classId)
        val ref = db.collection("students").document(sid)
        try {
            val existing = ref.get().await()
            val oldClassId = existing.takeIf { it.exists() }?.getString("classId")
            val attIds = if (existing.exists()) existing.getStringList("recentAttendanceIds") else emptyList()
            val progIds = if (existing.exists()) existing.getStringList("recentProgressIds") else emptyList()
            val namazIds = if (existing.exists()) existing.getStringList("recentNamazIds") else emptyList()
            val qaidaIds = if (existing.exists()) existing.getStringList("recentQaidaIds") else emptyList()
            val leaveIds = if (existing.exists()) existing.getStringList("recentLeaveIds") else emptyList()
            val chIds = if (existing.exists()) existing.getStringList("recentChallanIds") else emptyList()
            val payIds = if (existing.exists()) existing.getStringList("recentPaymentIds") else emptyList()
            val markIds = if (existing.exists()) existing.getStringList("recentExamMarkIds") else emptyList()
            val createdAt = existing.takeIf { it.exists() }?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            ref.set(
                FirestoreCloudMappers.buildStudentPayload(
                    student.copy(id = sid, classId = cid),
                    adminUid,
                    attIds,
                    progIds,
                    namazIds,
                    qaidaIds,
                    leaveIds,
                    chIds,
                    payIds,
                    markIds,
                    createdAt,
                    currentAcademyId
                )
            ).await()

            if (!oldClassId.isNullOrBlank() && oldClassId != cid) {
                removeStudentFromClass(oldClassId, sid)
            }
            addStudentToClass(cid, sid)
            appendIdToAcademyDirectory("studentIds", sid, 300)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun withdrawStudentPermanentlyCloud(studentId: String) {
        val sid = sanitizeId(studentId)
        val studentRef = db.collection("students").document(sid)
        try {
            val snap = studentRef.get().await()
            if (snap.exists()) {
                val classId = snap.getString("classId") ?: ""
                for (aid in snap.getStringList("recentAttendanceIds")) {
                    runCatching { db.collection("attendance").document(aid).delete().await() }
                }
                for (pid in snap.getStringList("recentProgressIds")) {
                    runCatching { db.collection("quran_progress").document(pid).delete().await() }
                }
                for (nid in snap.getStringList("recentNamazIds")) {
                    runCatching { db.collection("namaz_logs").document(nid).delete().await() }
                }
                for (qid in snap.getStringList("recentQaidaIds")) {
                    runCatching { db.collection("madni_qaida_logs").document(qid).delete().await() }
                }
                for (lid in snap.getStringList("recentLeaveIds")) {
                    runCatching { db.collection("leave_requests").document(lid).delete().await() }
                }
                for (payId in snap.getStringList("recentPaymentIds")) {
                    runCatching { db.collection("fee_payments").document(payId).delete().await() }
                }
                for (chId in snap.getStringList("recentChallanIds")) {
                    runCatching { db.collection("fee_challans").document(chId).delete().await() }
                }
                for (mkId in snap.getStringList("recentExamMarkIds")) {
                    runCatching { db.collection("exam_marks").document(mkId).delete().await() }
                }
                runCatching { db.collection("fs_records").document("fs_$sid").delete().await() }
                runCatching {
                    val prayerSnaps = db.collection("student_prayer_checkins").whereEqualTo("studentId", sid).get().await()
                    for (pDoc in prayerSnaps.documents) {
                        runCatching { pDoc.reference.delete().await() }
                    }
                }
                studentRef.delete().await()
                if (classId.isNotBlank()) {
                    removeStudentFromClass(classId, sid)
                }
            }
            removeIdFromAcademyDirectory("studentIds", sid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, studentRef.path)
            throw e
        }
    }

    suspend fun saveAttendanceCloud(records: List<AttendanceRecord>, callerUid: String) {
        val adminUid = resolveAcademyAdminUid(callerUid)
        for (rec in records) {
            val sid = sanitizeId(rec.studentId)
            val attId = sanitizeId("att_${sid}_${rec.date}")
            val attRef = db.collection("attendance").document(attId)
            try {
                val existing = attRef.get().await()
                if (existing.exists()) {
                    attRef.update(
                        mapOf(
                            "status" to rec.status.name,
                            "remarks" to rec.remarks.take(250),
                            "markedByTeacherId" to rec.markedByTeacherId.take(128).ifBlank { "Teacher" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    attRef.set(
                        FirestoreCloudMappers.buildAttendancePayload(
                            rec.copy(id = attId, studentId = sid),
                            adminUid,
                            academyId = currentAcademyId
                        )
                    ).await()
                }
                val studRef = db.collection("students").document(sid)
                val studSnap = studRef.get().await()
                if (studSnap.exists()) {
                    val updatedList = (listOf(attId) + studSnap.getStringList("recentAttendanceIds"))
                        .distinct()
                        .take(40)
                    studRef.update(
                        mapOf(
                            "recentAttendanceIds" to updatedList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, attRef.path)
                throw e
            }
        }
    }

    suspend fun deleteAttendanceRecordCloud(attendanceId: String, studentId: String) {
        val aid = sanitizeId(attendanceId)
        val sid = sanitizeId(studentId)
        val attRef = db.collection("attendance").document(aid)
        try {
            attRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updated = studSnap.getStringList("recentAttendanceIds").filter { it != aid }
                studRef.update(
                    mapOf(
                        "recentAttendanceIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, attRef.path)
            throw e
        }
    }

    suspend fun recordQuranProgressCloud(record: QuranProgressRecord, classId: String, callerUid: String) {
        upsertQuranProgressCloud(record, classId, callerUid)
    }

    suspend fun upsertQuranProgressCloud(record: QuranProgressRecord, classId: String, callerUid: String) {
        val adminUid = resolveAcademyAdminUid(callerUid)
        val sid = sanitizeId(record.studentId)
        val pid = sanitizeId(record.id)
        val progRef = db.collection("quran_progress").document(pid)
        try {
            val existing = runCatching { progRef.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
            val effectiveClassId = existing?.takeIf { it.exists() }?.getString("classId")?.takeIf { it.isNotBlank() } ?: classId

            progRef.set(
                FirestoreCloudMappers.buildProgressPayload(
                    record.copy(id = pid, studentId = sid),
                    effectiveClassId,
                    effectiveAdminUid,
                    createdAt,
                    currentAcademyId
                )
            ).await()
            if (existing == null || !existing.exists()) {
                val studRef = db.collection("students").document(sid)
                val studSnap = studRef.get().await()
                if (studSnap.exists()) {
                    val updatedList = (listOf(pid) + studSnap.getStringList("recentProgressIds"))
                        .distinct()
                        .take(30)
                    studRef.update(
                        mapOf(
                            "recentProgressIds" to updatedList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progRef.path)
            throw e
        }
    }

    suspend fun deleteQuranProgressCloud(progressId: String, studentId: String) {
        val pid = sanitizeId(progressId)
        val sid = sanitizeId(studentId)
        val progRef = db.collection("quran_progress").document(pid)
        try {
            progRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedList = studSnap.getStringList("recentProgressIds").filter { it != pid }
                studRef.update(
                    mapOf(
                        "recentProgressIds" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, progRef.path)
            throw e
        }
    }

    suspend fun upsertNamazLogCloud(record: NamazLogRecord, classId: String, callerUid: String) {
        val adminUid = resolveAcademyAdminUid(callerUid)
        val sid = sanitizeId(record.studentId)
        val lid = sanitizeId(record.id)
        val logRef = db.collection("namaz_logs").document(lid)
        try {
            val existing = runCatching { logRef.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
            val effectiveClassId = existing?.takeIf { it.exists() }?.getString("classId")?.takeIf { it.isNotBlank() } ?: classId

            logRef.set(
                FirestoreCloudMappers.buildNamazLogPayload(
                    record.copy(id = lid, studentId = sid),
                    effectiveClassId,
                    effectiveAdminUid,
                    createdAt,
                    currentAcademyId
                )
            ).await()
            if (existing == null || !existing.exists()) {
                val studRef = db.collection("students").document(sid)
                val studSnap = studRef.get().await()
                if (studSnap.exists()) {
                    val updatedList = (listOf(lid) + studSnap.getStringList("recentNamazIds"))
                        .distinct()
                        .take(30)
                    studRef.update(
                        mapOf(
                            "recentNamazIds" to updatedList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logRef.path)
            throw e
        }
    }

    suspend fun deleteNamazLogCloud(logId: String, studentId: String) {
        val lid = sanitizeId(logId)
        val sid = sanitizeId(studentId)
        val logRef = db.collection("namaz_logs").document(lid)
        try {
            logRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedList = studSnap.getStringList("recentNamazIds").filter { it != lid }
                studRef.update(
                    mapOf(
                        "recentNamazIds" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, logRef.path)
            throw e
        }
    }

    suspend fun upsertMadniQaidaLogCloud(record: MadniQaidaLogRecord, classId: String, callerUid: String) {
        val adminUid = resolveAcademyAdminUid(callerUid)
        val sid = sanitizeId(record.studentId)
        val lid = sanitizeId(record.id)
        val logRef = db.collection("madni_qaida_logs").document(lid)
        try {
            val existing = runCatching { logRef.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
            val effectiveClassId = existing?.takeIf { it.exists() }?.getString("classId")?.takeIf { it.isNotBlank() } ?: classId

            logRef.set(
                FirestoreCloudMappers.buildMadniQaidaLogPayload(
                    record.copy(id = lid, studentId = sid),
                    effectiveClassId,
                    effectiveAdminUid,
                    createdAt,
                    currentAcademyId
                )
            ).await()
            if (existing == null || !existing.exists()) {
                val studRef = db.collection("students").document(sid)
                val studSnap = studRef.get().await()
                if (studSnap.exists()) {
                    val updatedList = (listOf(lid) + studSnap.getStringList("recentQaidaIds"))
                        .distinct()
                        .take(30)
                    studRef.update(
                        mapOf(
                            "recentQaidaIds" to updatedList,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logRef.path)
            throw e
        }
    }

    suspend fun deleteMadniQaidaLogCloud(logId: String, studentId: String) {
        val lid = sanitizeId(logId)
        val sid = sanitizeId(studentId)
        val logRef = db.collection("madni_qaida_logs").document(lid)
        try {
            logRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedList = studSnap.getStringList("recentQaidaIds").filter { it != lid }
                studRef.update(
                    mapOf(
                        "recentQaidaIds" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, logRef.path)
            throw e
        }
    }

    suspend fun submitLeaveRequestCloud(request: LeaveRequest, callerUid: String): LeaveRequest {
        val adminUid = resolveAcademyAdminUid(callerUid)
        val sid = sanitizeId(request.studentId)
        val lid = sanitizeId(request.id)
        val leaveRef = db.collection("leave_requests").document(lid)
        val effectiveRequest = request.copy(
            id = lid,
            studentId = sid,
            parentUid = request.parentUid.ifBlank { callerUid },
            status = ApprovalStatus.PENDING,
            reviewerName = "",
            reviewerRole = "",
            reviewedDate = "",
            reviewerRemarks = ""
        )
        try {
            leaveRef.set(
                FirestoreCloudMappers.buildLeaveRequestPayload(
                    effectiveRequest,
                    adminUid,
                    academyId = currentAcademyId
                )
            ).await()

            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedList = (listOf(lid) + studSnap.getStringList("recentLeaveIds"))
                    .distinct()
                    .take(24)
                studRef.update(
                    mapOf(
                        "recentLeaveIds" to updatedList,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            return effectiveRequest
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, leaveRef.path)
            throw e
        }
    }

    suspend fun reviewLeaveRequestCloud(
        leaveId: String,
        approved: Boolean,
        reviewerName: String,
        reviewerRole: String,
        reviewedDate: String,
        reviewerRemarks: String
    ) {
        val lid = sanitizeId(leaveId)
        val leaveRef = db.collection("leave_requests").document(lid)
        val statusStr = if (approved) ApprovalStatus.APPROVED.name else ApprovalStatus.REJECTED.name
        try {
            leaveRef.update(
                mapOf(
                    "status" to statusStr,
                    "reviewerName" to reviewerName.take(120).ifBlank { "Reviewer" },
                    "reviewerRole" to reviewerRole.take(30).ifBlank { "ADMIN" },
                    "reviewedDate" to reviewedDate.take(25),
                    "reviewerRemarks" to reviewerRemarks.trim().take(350),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, leaveRef.path)
            throw e
        }
    }

    suspend fun deleteLeaveRequestCloud(leaveId: String, studentId: String) {
        val lid = sanitizeId(leaveId)
        val sid = sanitizeId(studentId)
        val leaveRef = db.collection("leave_requests").document(lid)
        try {
            leaveRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val existingList = studSnap.getStringList("recentLeaveIds")
                if (lid in existingList) {
                    studRef.update(
                        mapOf(
                            "recentLeaveIds" to existingList.filter { it != lid },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, leaveRef.path)
            throw e
        }
    }

    suspend fun createChallanCloud(challan: FeeChallan, adminUid: String) {
        upsertChallanCloud(challan, adminUid)
    }

    suspend fun upsertChallanCloud(challan: FeeChallan, adminUid: String) {
        val chId = sanitizeId(challan.id)
        val sid = sanitizeId(challan.studentId)
        val chRef = db.collection("fee_challans").document(chId)
        try {
            val existing = runCatching { chRef.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            chRef.set(
                FirestoreCloudMappers.buildChallanPayload(
                    challan.copy(id = chId, studentId = sid),
                    adminUid,
                    createdAt,
                    currentAcademyId
                )
            ).await()
            if (existing == null || !existing.exists()) {
                val studRef = db.collection("students").document(sid)
                val studSnap = studRef.get().await()
                if (studSnap.exists()) {
                    val updated = (listOf(chId) + studSnap.getStringList("recentChallanIds")).distinct().take(24)
                    studRef.update(
                        mapOf(
                            "recentChallanIds" to updated,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, chRef.path)
            throw e
        }
    }

    suspend fun deleteChallanCloud(challanId: String, studentId: String, paymentIds: List<String>) {
        val chId = sanitizeId(challanId)
        val sid = sanitizeId(studentId)
        val chRef = db.collection("fee_challans").document(chId)
        try {
            val cleanPayIds = paymentIds.map { sanitizeId(it) }.toSet()
            for (pid in cleanPayIds) {
                runCatching { db.collection("fee_payments").document(pid).delete().await() }
            }
            chRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedCh = studSnap.getStringList("recentChallanIds").filter { it != chId }
                val updatedPay = studSnap.getStringList("recentPaymentIds").filter { it !in cleanPayIds }
                studRef.update(
                    mapOf(
                        "recentChallanIds" to updatedCh,
                        "recentPaymentIds" to updatedPay,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, chRef.path)
            throw e
        }
    }

    suspend fun recordPaymentCloud(
        challanId: String,
        amount: Double,
        paymentMethod: String,
        receivedBy: String,
        remarks: String,
        transactionId: String,
        callerUid: String
    ): Result<FeePayment> {
        val chId = sanitizeId(challanId)
        val chRef = db.collection("fee_challans").document(chId)
        return try {
            val chSnap = chRef.get().await()
            val challan = chSnap.toFeeChallan()
                ?: return Result.failure(IllegalArgumentException("Challan not found in cloud."))
            val adminUid = chSnap.getString("adminUid")?.takeIf { it.isNotBlank() } ?: resolveAcademyAdminUid(callerUid)

            if (challan.status == ChallanStatus.PAID) {
                return Result.failure(IllegalStateException("This challan is already marked PAID."))
            }
            if (amount <= 0.0) {
                return Result.failure(IllegalArgumentException("Payment amount must be greater than 0."))
            }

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
            val payId = sanitizeId("pay_${UUID.randomUUID().toString().take(12)}")
            val payment = FeePayment(
                id = payId,
                challanId = chId,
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

            db.collection("fee_payments").document(payId)
                .set(FirestoreCloudMappers.buildPaymentPayload(payment, adminUid, academyId = currentAcademyId))
                .await()

            chRef.update(
                mapOf(
                    "amountPaid" to newPaid,
                    "remainingBalance" to newRemaining,
                    "status" to newStatus.name,
                    "paymentDate" to paymentDate.take(35),
                    "paymentMethod" to paymentMethod.take(80),
                    "transactionRef" to receiptNo.take(80),
                    "remarks" to remarks.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val studRef = db.collection("students").document(sanitizeId(challan.studentId))
            val studSnap = studRef.get().await()
            if (studSnap.exists()) {
                val updatedPayIds = (listOf(payId) + studSnap.getStringList("recentPaymentIds")).distinct().take(24)
                studRef.update(
                    mapOf(
                        "recentPaymentIds" to updatedPayIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(payment)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, chRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePaymentAndSyncChallanCloud(
        payment: FeePayment,
        updatedChallan: FeeChallan?,
        adminUid: String
    ) {
        val pid = sanitizeId(payment.id)
        val payRef = db.collection("fee_payments").document(pid)
        try {
            val existing = runCatching { payRef.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            payRef.set(FirestoreCloudMappers.buildPaymentPayload(payment.copy(id = pid), adminUid, createdAt, currentAcademyId)).await()
            if (updatedChallan != null) {
                upsertChallanCloud(updatedChallan, adminUid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, payRef.path)
            throw e
        }
    }

    suspend fun deletePaymentAndSyncChallanCloud(
        paymentId: String,
        studentId: String,
        updatedChallan: FeeChallan?,
        adminUid: String
    ) {
        val pid = sanitizeId(paymentId)
        val sid = sanitizeId(studentId)
        val payRef = db.collection("fee_payments").document(pid)
        try {
            payRef.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updated = studSnap.getStringList("recentPaymentIds").filter { it != pid }
                studRef.update(
                    mapOf(
                        "recentPaymentIds" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (updatedChallan != null) {
                upsertChallanCloud(updatedChallan, adminUid)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, payRef.path)
            throw e
        }
    }

    suspend fun upsertFsRecordCloud(record: FeeSabilillahRecord, adminUid: String) {
        val fsId = sanitizeId(record.id)
        val ref = db.collection("fs_records").document(fsId)
        try {
            val existing = ref.get().await()
            val createdAt = existing.takeIf { it.exists() }?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(FirestoreCloudMappers.buildFsPayload(record.copy(id = fsId), adminUid, createdAt, currentAcademyId)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteFsRecordCloud(fsId: String) {
        val cleanId = sanitizeId(fsId)
        val ref = db.collection("fs_records").document(cleanId)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun createAnnouncementCloud(announcement: Announcement, adminUid: String) {
        upsertAnnouncementCloud(announcement, adminUid)
    }

    suspend fun upsertAnnouncementCloud(announcement: Announcement, adminUid: String) {
        val annId = sanitizeId(announcement.id)
        val ref = db.collection("announcements").document(annId)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(FirestoreCloudMappers.buildAnnouncementPayload(announcement.copy(id = annId), adminUid, createdAt, currentAcademyId)).await()
            appendIdToAcademyDirectory("announcementIds", annId, 50)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteAnnouncementCloud(announcementId: String) {
        val annId = sanitizeId(announcementId)
        val ref = db.collection("announcements").document(annId)
        try {
            ref.delete().await()
            removeIdFromAcademyDirectory("announcementIds", annId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertHolidayCloud(holiday: AcademyHoliday, adminUid: String) {
        val hid = sanitizeId(holiday.id)
        val ref = db.collection("holidays").document(hid)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(FirestoreCloudMappers.buildHolidayPayload(holiday.copy(id = hid), adminUid, createdAt, currentAcademyId)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteHolidayCloud(holidayId: String) {
        val hid = sanitizeId(holidayId)
        val ref = db.collection("holidays").document(hid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertExamCloud(exam: AcademyExam, adminUid: String) {
        val exId = sanitizeId(exam.id)
        val ref = db.collection("exams").document(exId)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(FirestoreCloudMappers.buildExamPayload(exam.copy(id = exId), adminUid, createdAt, currentAcademyId)).await()
            appendIdToAcademyDirectory("examIds", exId, 200)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteExamCloud(examId: String, linkedMarks: List<ExamMarkRecord>) {
        val exId = sanitizeId(examId)
        val ref = db.collection("exams").document(exId)
        try {
            for (mk in linkedMarks) {
                val mkId = sanitizeId(mk.id)
                val sid = sanitizeId(mk.studentId)
                runCatching { db.collection("exam_marks").document(mkId).delete().await() }
                val studRef = db.collection("students").document(sid)
                val studSnap = runCatching { studRef.get().await() }.getOrNull()
                if (studSnap != null && studSnap.exists()) {
                    val existingIds = studSnap.getStringList("recentExamMarkIds")
                    if (mkId in existingIds) {
                        runCatching {
                            studRef.update(
                                mapOf(
                                    "recentExamMarkIds" to existingIds.filter { it != mkId },
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
            ref.delete().await()
            removeIdFromAcademyDirectory("examIds", exId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertExamMarkCloud(mark: ExamMarkRecord, callerUid: String) {
        val adminUid = resolveAcademyAdminUid(callerUid)
        val mkId = sanitizeId(mark.id)
        val sid = sanitizeId(mark.studentId)
        val exId = sanitizeId(mark.examId)
        val cid = sanitizeId(mark.classId)
        val ref = db.collection("exam_marks").document(mkId)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val total = mark.totalMarks.coerceIn(1.0, 1000.0)
            val passing = mark.passingMarks.coerceIn(0.0, total)
            val obtained = if (mark.isAbsent) 0.0 else mark.obtainedMarks.coerceIn(0.0, total)
            val computedGrade = mark.grade.ifBlank {
                ExamGradeHelper.computeGrade(obtained, total, passing, mark.isAbsent)
            }

            if (existing != null && existing.exists()) {
                if (mkId.startsWith("mark_aiq_") && mark.gradedByTeacherId == "ai_quiz_bot") {
                    ref.update(
                        mapOf(
                            "obtainedMarks" to obtained,
                            "totalMarks" to total,
                            "passingMarks" to passing,
                            "grade" to computedGrade.take(40),
                            "isAbsent" to mark.isAbsent,
                            "remarks" to mark.remarks.trim().take(300),
                            "gradedByTeacherName" to mark.gradedByTeacherName.take(120).ifBlank { "AI Islamic Quiz" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    // Use restricted update field set so both Admin & Assigned Teacher pass security rules cleanly
                    ref.update(
                        mapOf(
                            "obtainedMarks" to obtained,
                            "grade" to computedGrade.take(40),
                            "isAbsent" to mark.isAbsent,
                            "remarks" to mark.remarks.trim().take(300),
                            "gradedByTeacherId" to mark.gradedByTeacherId.take(128).ifBlank { "Teacher" },
                            "gradedByTeacherName" to mark.gradedByTeacherName.take(120).ifBlank { "Academy Ustad" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val normalized = mark.copy(
                    id = mkId,
                    examId = exId,
                    studentId = sid,
                    classId = cid,
                    obtainedMarks = obtained,
                    totalMarks = total,
                    passingMarks = passing,
                    grade = computedGrade
                )
                ref.set(FirestoreCloudMappers.buildExamMarkPayload(normalized, adminUid, academyId = currentAcademyId)).await()
            }

            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val updatedIds = (listOf(mkId) + studSnap.getStringList("recentExamMarkIds"))
                    .distinct()
                    .take(60)
                studRef.update(
                    mapOf(
                        "recentExamMarkIds" to updatedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteExamMarkCloud(markId: String, studentId: String) {
        val mkId = sanitizeId(markId)
        val sid = sanitizeId(studentId)
        val ref = db.collection("exam_marks").document(mkId)
        try {
            ref.delete().await()
            val studRef = db.collection("students").document(sid)
            val studSnap = runCatching { studRef.get().await() }.getOrNull()
            if (studSnap != null && studSnap.exists()) {
                val existingIds = studSnap.getStringList("recentExamMarkIds")
                if (mkId in existingIds) {
                    studRef.update(
                        mapOf(
                            "recentExamMarkIds" to existingIds.filter { it != mkId },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertAiQuizAttemptCloud(attempt: AiQuizAttempt, callerUid: String) {
        val aid = sanitizeId(attempt.id)
        val ref = db.collection("ai_quiz_attempts").document(aid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val normalized = attempt.copy(
                id = aid,
                submittedByUid = attempt.submittedByUid.ifBlank { callerUid }
            )
            ref.set(FirestoreCloudMappers.buildAiQuizAttemptPayload(normalized, adminUid, currentAcademyId)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteAiQuizAttemptCloud(attemptId: String) {
        val aid = sanitizeId(attemptId)
        val ref = db.collection("ai_quiz_attempts").document(aid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    private suspend fun addStudentToClass(classId: String, studentId: String) {
        val ref = db.collection("classes").document(classId)
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return
        if (!snap.exists()) return
        val updated = (snap.getStringList("studentIds") + studentId).distinct().take(60)
        ref.update(mapOf("studentIds" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    private suspend fun removeStudentFromClass(classId: String, studentId: String) {
        val ref = db.collection("classes").document(classId)
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return
        if (!snap.exists()) return
        val updated = snap.getStringList("studentIds").filter { it != studentId }
        ref.update(mapOf("studentIds" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    private suspend fun appendIdToAcademyDirectory(field: String, id: String, maxItems: Int) {
        val acadId = sanitizeId(currentAcademyId.ifBlank { ACADEMY_ID })
        val ref = db.collection("academies").document(acadId)
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return
        if (!snap.exists()) return
        val current = snap.getStringList(field)
        val updated = if (id in current) current else (current + id).takeLast(maxItems)
        ref.update(mapOf(field to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    private suspend fun removeIdFromAcademyDirectory(field: String, id: String) {
        val acadId = sanitizeId(currentAcademyId.ifBlank { ACADEMY_ID })
        val ref = db.collection("academies").document(acadId)
        val snap = runCatching { ref.get().await() }.getOrNull() ?: return
        if (!snap.exists()) return
        val updated = snap.getStringList(field).filter { it != id }
        ref.update(mapOf(field to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun publishNotificationCloud(notification: AcademyNotification, callerUid: String) {
        val nid = sanitizeId(notification.id)
        val ref = db.collection("notifications").document(nid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val payload = FirestoreCloudMappers.buildNotificationPayload(
                n = notification.copy(id = nid),
                adminUid = adminUid,
                actorUid = callerUid,
                academyId = currentAcademyId
            )
            ref.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun upsertOnlineClassCloud(
        session: OnlineClassSession,
        callerUid: String,
        actorRole: UserRole
    ) {
        val sid = sanitizeId(session.id)
        val cid = sanitizeId(session.classId)
        val ref = db.collection("online_classes").document(sid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                if (actorRole == UserRole.TEACHER) {
                    val fallbackLink = if (session.platform == OnlineClassPlatform.IN_APP_LIVE) {
                        "https://live.hafizquranacademy.edu/room/$sid"
                    } else {
                        "https://meet.google.com/"
                    }
                    ref.update(
                        mapOf(
                            "title" to session.title.trim().take(150).let { if (it.length < 2) "Online Halaqah" else it },
                            "teacherId" to session.teacherId.trim().take(128),
                            "teacherName" to session.teacherName.trim().take(120),
                            "platform" to session.platform.name,
                            "meetingLink" to session.meetingLink.trim().take(600).let { if (it.length < 5) fallbackLink else it },
                            "meetingCode" to session.meetingCode.trim().take(80),
                            "scheduledDate" to session.scheduledDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
                            "startTime" to session.startTime.trim().take(40).let { if (it.length < 2) "04:00 PM" else it },
                            "endTime" to session.endTime.trim().take(40),
                            "topicDescription" to session.topicDescription.trim().take(400),
                            "status" to session.status.name,
                            "createdByName" to session.createdByName.trim().take(120),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val createdAt = existing.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val existingAdminUid = existing.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
                    ref.set(
                        FirestoreCloudMappers.buildOnlineClassPayload(
                            s = session.copy(id = sid, classId = cid),
                            adminUid = existingAdminUid,
                            existingCreatedAt = createdAt,
                            academyId = currentAcademyId
                        )
                    ).await()
                }
            } else {
                val safeCreatorRole = if (actorRole == UserRole.TEACHER) "TEACHER" else "ADMIN"
                ref.set(
                    FirestoreCloudMappers.buildOnlineClassPayload(
                        s = session.copy(id = sid, classId = cid, createdByRole = safeCreatorRole),
                        adminUid = adminUid,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteOnlineClassCloud(sessionId: String) {
        val sid = sanitizeId(sessionId)
        val ref = db.collection("online_classes").document(sid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    // --- Built-In In-App Live Classroom Sync ---

    fun observeClassroomRoomState(sessionId: String): Flow<ClassroomRoomState?> = callbackFlow {
        val sid = sanitizeId(sessionId)
        val reg = db.collection("online_classes")
            .document(sid)
            .collection("room_state")
            .document("current")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    return@addSnapshotListener
                }
                val state = with(FirestoreCloudMappers) { snap?.toClassroomRoomState() }
                trySend(state)
            }
        awaitClose { reg.remove() }
    }

    fun observeClassroomParticipants(sessionId: String, classId: String): Flow<List<ClassroomParticipant>> = callbackFlow {
        val sid = sanitizeId(sessionId)
        val cid = sanitizeId(classId)
        val reg = db.collection("online_classes")
            .document(sid)
            .collection("participants")
            .whereEqualTo("classId", cid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull {
                    with(FirestoreCloudMappers) { it.toClassroomParticipant() }
                }.sortedWith(
                    compareBy<ClassroomParticipant> {
                        when (it.role) {
                            "ADMIN", "TEACHER" -> 0
                            else -> 1
                        }
                    }.thenBy { it.displayName }
                )
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeClassroomMessages(sessionId: String, classId: String): Flow<List<ClassroomMessage>> = callbackFlow {
        val sid = sanitizeId(sessionId)
        val cid = sanitizeId(classId)
        val reg = db.collection("online_classes")
            .document(sid)
            .collection("messages")
            .whereEqualTo("classId", cid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull {
                    with(FirestoreCloudMappers) { it.toClassroomMessage() }
                }.sortedBy { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeClassroomWhiteboard(sessionId: String, classId: String): Flow<List<ClassroomStroke>> = callbackFlow {
        val sid = sanitizeId(sessionId)
        val cid = sanitizeId(classId)
        val reg = db.collection("online_classes")
            .document(sid)
            .collection("whiteboard")
            .whereEqualTo("classId", cid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull {
                    with(FirestoreCloudMappers) { it.toClassroomStroke() }
                }.sortedBy { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeIncomingClassroomSignals(sessionId: String, myUid: String): Flow<List<ClassroomSignal>> = callbackFlow {
        val sid = sanitizeId(sessionId)
        val cleanUid = sanitizeId(myUid)
        val reg = db.collection("online_classes")
            .document(sid)
            .collection("signals")
            .whereEqualTo("toUid", cleanUid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val list = snap.documents.mapNotNull {
                    with(FirestoreCloudMappers) { it.toClassroomSignal() }
                }.sortedBy { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun upsertClassroomRoomState(
        sessionId: String,
        state: ClassroomRoomState,
        callerUid: String
    ) {
        val sid = sanitizeId(sessionId)
        val ref = db.collection("online_classes")
            .document(sid)
            .collection("room_state")
            .document("current")
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                ref.update(
                    mapOf(
                        "sabaqTitle" to state.sabaqTitle.trim().take(160),
                        "sabaqFocusText" to state.sabaqFocusText.trim().take(800),
                        "recitationMode" to state.recitationMode.name,
                        "activeSpeakerUid" to state.activeSpeakerUid.trim().take(128),
                        "activeSpeakerName" to state.activeSpeakerName.trim().take(120),
                        "teacherMuteEpoch" to state.teacherMuteEpoch.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val adminUid = resolveAcademyAdminUid(callerUid)
                ref.set(
                    FirestoreCloudMappers.buildClassroomRoomStatePayload(
                        state = state.copy(sessionId = sid),
                        adminUid = adminUid,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun upsertClassroomParticipant(
        sessionId: String,
        participant: ClassroomParticipant,
        callerUid: String
    ) {
        val sid = sanitizeId(sessionId)
        val uid = sanitizeId(participant.uid.ifBlank { callerUid })
        val ref = db.collection("online_classes")
            .document(sid)
            .collection("participants")
            .document(uid)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val safeRole = participant.role.trim().uppercase(Locale.US).let {
                    if (it in listOf("ADMIN", "TEACHER", "PARENT")) it else "PARENT"
                }
                ref.update(
                    mapOf(
                        "displayName" to participant.displayName.trim().take(120).ifBlank { "Member" },
                        "role" to safeRole,
                        "linkedStudentIds" to participant.linkedStudentIds.map { sanitizeId(it) }.distinct().take(10),
                        "isMicOn" to participant.isMicOn,
                        "isCamOn" to participant.isCamOn,
                        "isHandRaised" to participant.isHandRaised,
                        "isPresentInRoom" to participant.isPresentInRoom,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val adminUid = resolveAcademyAdminUid(callerUid)
                ref.set(
                    FirestoreCloudMappers.buildClassroomParticipantPayload(
                        p = participant.copy(uid = uid, sessionId = sid),
                        adminUid = adminUid,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun deleteClassroomParticipant(sessionId: String, participantUid: String) {
        val sid = sanitizeId(sessionId)
        val uid = sanitizeId(participantUid)
        runCatching {
            db.collection("online_classes")
                .document(sid)
                .collection("participants")
                .document(uid)
                .delete()
                .await()
        }
    }

    suspend fun sendClassroomMessage(
        sessionId: String,
        message: ClassroomMessage,
        callerUid: String
    ) {
        val sid = sanitizeId(sessionId)
        val mid = sanitizeId(message.id.ifBlank { "msg_${UUID.randomUUID().toString().take(12)}" })
        val ref = db.collection("online_classes")
            .document(sid)
            .collection("messages")
            .document(mid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            ref.set(
                FirestoreCloudMappers.buildClassroomMessagePayload(
                    m = message.copy(id = mid, sessionId = sid, senderUid = sanitizeId(callerUid)),
                    adminUid = adminUid,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun addClassroomStroke(
        sessionId: String,
        stroke: ClassroomStroke,
        callerUid: String
    ) {
        val sid = sanitizeId(sessionId)
        val stId = sanitizeId(stroke.id.ifBlank { "st_${UUID.randomUUID().toString().take(12)}" })
        val ref = db.collection("online_classes")
            .document(sid)
            .collection("whiteboard")
            .document(stId)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            ref.set(
                FirestoreCloudMappers.buildClassroomStrokePayload(
                    st = stroke.copy(id = stId, sessionId = sid, authorUid = sanitizeId(callerUid)),
                    adminUid = adminUid,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun clearClassroomWhiteboard(sessionId: String, classId: String) {
        val sid = sanitizeId(sessionId)
        val cid = sanitizeId(classId)
        runCatching {
            val snap = db.collection("online_classes")
                .document(sid)
                .collection("whiteboard")
                .whereEqualTo("classId", cid)
                .get()
                .await()
            val batch = db.batch()
            snap.documents.take(400).forEach { doc -> batch.delete(doc.reference) }
            if (!snap.isEmpty) {
                batch.commit().await()
            }
        }
    }

    suspend fun sendClassroomSignal(
        sessionId: String,
        signal: ClassroomSignal,
        callerUid: String
    ) {
        val sid = sanitizeId(sessionId)
        val sigId = sanitizeId(signal.id.ifBlank { "sig_${UUID.randomUUID().toString().take(12)}" })
        val ref = db.collection("online_classes")
            .document(sid)
            .collection("signals")
            .document(sigId)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            ref.set(
                FirestoreCloudMappers.buildClassroomSignalPayload(
                    sig = signal.copy(id = sigId, sessionId = sid, fromUid = sanitizeId(callerUid)),
                    adminUid = adminUid,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun deleteClassroomSignal(sessionId: String, signalId: String) {
        val sid = sanitizeId(sessionId)
        val sigId = sanitizeId(signalId)
        runCatching {
            db.collection("online_classes")
                .document(sid)
                .collection("signals")
                .document(sigId)
                .delete()
                .await()
        }
    }

    /**
     * One-shot background fetch using strictly single-field queries (zero composite indexes required)
     * so JobScheduler can deliver mobile notifications even while the app UI is closed.
     */
    suspend fun fetchLatestNotificationsForProfile(
        uid: String,
        profile: CloudUserProfile
    ): List<AcademyNotification> {
        val results = linkedMapOf<String, AcademyNotification>()
        val academyId = sanitizeId(profile.academyId.ifBlank { currentAcademyId })
        currentAcademyId = academyId
        try {
            when (profile.role) {
                UserRole.ADMIN -> {
                    val adminUid = resolveAcademyAdminUid(uid, academyId)
                    val snap = db.collection("notifications")
                        .whereEqualTo("adminUid", adminUid)
                        .get()
                        .await()
                    snap.documents.mapNotNull { it.toAcademyNotification() }
                        .forEach { results[it.id] = it }
                }
                UserRole.TEACHER -> {
                    runCatching {
                        db.collection("notifications")
                            .whereArrayContains("recipientScopes", "${academyId}_BROADCAST_TEACHER")
                            .get()
                            .await()
                            .documents.mapNotNull { it.toAcademyNotification() }
                            .filter { "TEACHER" in it.targetRoles.split(",") }
                            .forEach { results[it.id] = it }
                    }
                    if (profile.teacherId.isNotBlank()) {
                        runCatching {
                            db.collection("notifications")
                                .whereEqualTo("targetTeacherId", profile.teacherId)
                                .get()
                                .await()
                                .documents.mapNotNull { it.toAcademyNotification() }
                                .filter { "TEACHER" in it.targetRoles.split(",") }
                                .forEach { results[it.id] = it }
                        }
                    }
                    for (cid in profile.assignedClassIds) {
                        val cleanCid = sanitizeId(cid)
                        runCatching {
                            db.collection("notifications")
                                .whereEqualTo("targetClassId", cleanCid)
                                .get()
                                .await()
                                .documents.mapNotNull { it.toAcademyNotification() }
                                .filter { "TEACHER" in it.targetRoles.split(",") }
                                .forEach { results[it.id] = it }
                        }
                    }
                }
                UserRole.PARENT, UserRole.STUDENT -> {
                    val roleTag = profile.role.name
                    runCatching {
                        db.collection("notifications")
                            .whereArrayContains("recipientScopes", "${academyId}_BROADCAST_${roleTag}")
                            .get()
                            .await()
                            .documents.mapNotNull { it.toAcademyNotification() }
                            .filter { roleTag in it.targetRoles.split(",") }
                            .forEach { results[it.id] = it }
                    }
                    if (profile.role == UserRole.STUDENT) {
                        runCatching {
                            db.collection("notifications")
                                .whereArrayContains("recipientScopes", "${academyId}_BROADCAST_PARENT")
                                .get()
                                .await()
                                .documents.mapNotNull { it.toAcademyNotification() }
                                .filter { "PARENT" in it.targetRoles.split(",") }
                                .forEach { results[it.id] = it }
                        }
                    }
                    for (sid in profile.linkedStudentIds) {
                        val cleanSid = sanitizeId(sid)
                        runCatching {
                            db.collection("notifications")
                                .whereEqualTo("targetStudentId", cleanSid)
                                .get()
                                .await()
                                .documents.mapNotNull { it.toAcademyNotification() }
                                .filter { roleTag in it.targetRoles.split(",") || "PARENT" in it.targetRoles.split(",") }
                                .forEach { results[it.id] = it }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "notifications")
        }
        return results.values.sortedByDescending { it.createdAt }
    }

    // --- Online BISE-Style Roll No. Board Results (`board_results/{resultId}`, `get` only) ---

    suspend fun upsertBoardResultCloud(summary: BoardResultSummary, callerUid: String) {
        val effectiveAcademyId = sanitizeId(summary.academyId.ifBlank { currentAcademyId })
        val adminUid = resolveAcademyAdminUid(callerUid, effectiveAcademyId)
        val docId = FirestoreCloudMappers.boardResultDocId(effectiveAcademyId, summary.rollNumber)
        val ref = db.collection("board_results").document(docId)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(
                FirestoreCloudMappers.buildBoardResultPayload(
                    summary = summary.copy(resultId = docId, academyId = effectiveAcademyId),
                    adminUid = adminUid,
                    existingCreatedAt = createdAt
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun deleteBoardResultCloud(academyId: String, rollNumber: String) {
        val effectiveAcademyId = sanitizeId(academyId.ifBlank { currentAcademyId })
        val docId = FirestoreCloudMappers.boardResultDocId(effectiveAcademyId, rollNumber)
        val ref = db.collection("board_results").document(docId)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
        }
    }

    suspend fun lookupBoardResultByRollNoCloud(
        rollNumber: String,
        preferredAcademyIds: List<String> = emptyList(),
        strictSingleAcademy: Boolean = false
    ): Result<BoardResultSummary?> {
        val cleanRoll = rollNumber.trim().uppercase(Locale.US)
        if (cleanRoll.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid Roll Number."))
        }
        val baseIds = if (strictSingleAcademy) {
            preferredAcademyIds.ifEmpty { listOf(currentAcademyId) }
        } else {
            preferredAcademyIds + listOf(currentAcademyId, ACADEMY_ID)
        }
        val candidates = baseIds
            .map { sanitizeId(it) }
            .filter { it.isNotBlank() }
            .distinct()
        return try {
            for (acadId in candidates) {
                val docId = FirestoreCloudMappers.boardResultDocId(acadId, cleanRoll)
                val ref = db.collection("board_results").document(docId)
                val snap = runCatching { ref.get().await() }.getOrNull()
                if (snap != null && snap.exists()) {
                    val summary = snap.toBoardResultSummary()
                    if (summary != null) {
                        return Result.success(summary)
                    }
                }
            }
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "board_results/${sanitizeId(cleanRoll)}")
            Result.failure(e)
        }
    }

    // --- 5. Enterprise Modules Cloud CRUD & Self-Password Rotation ---

    suspend fun upsertCourseCloud(course: AcademyCourse, adminUid: String) {
        val cid = sanitizeId(course.id)
        val ref = db.collection("courses").document(cid)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(
                FirestoreCloudMappers.buildCoursePayload(
                    c = course.copy(id = cid),
                    adminUid = adminUid,
                    existingCreatedAt = createdAt,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteCourseCloud(courseId: String) {
        val cid = sanitizeId(courseId)
        val ref = db.collection("courses").document(cid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertBranchCloud(branch: AcademyBranch, adminUid: String) {
        val bid = sanitizeId(branch.id)
        val ref = db.collection("branches").document(bid)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(
                FirestoreCloudMappers.buildBranchPayload(
                    b = branch.copy(id = bid),
                    adminUid = adminUid,
                    existingCreatedAt = createdAt,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteBranchCloud(branchId: String) {
        val bid = sanitizeId(branchId)
        val ref = db.collection("branches").document(bid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertScheduleCloud(
        schedule: ScheduleItem,
        callerUid: String,
        actorRole: UserRole
    ) {
        val schId = sanitizeId(schedule.id)
        val cid = sanitizeId(schedule.classId)
        val ref = db.collection("schedules").document(schId)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists() && actorRole == UserRole.TEACHER) {
                ref.update(
                    mapOf(
                        "dayOfWeek" to schedule.dayOfWeek.trim().take(30).let { if (it.length < 2) "Monday" else it },
                        "startTime" to schedule.startTime.trim().take(30).let { if (it.length < 2) "07:30 AM" else it },
                        "endTime" to schedule.endTime.trim().take(30).let { if (it.length < 2) "09:30 AM" else it },
                        "subjectOrHalaqah" to schedule.subjectOrHalaqah.trim().take(120).ifBlank { "Quran Halaqah" },
                        "isRescheduled" to schedule.isRescheduled,
                        "rescheduleNote" to schedule.rescheduleNote.trim().take(250),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val createdAt = existing?.takeIf { it.exists() }
                    ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
                ref.set(
                    FirestoreCloudMappers.buildSchedulePayload(
                        s = schedule.copy(id = schId, classId = cid),
                        adminUid = effectiveAdminUid,
                        existingCreatedAt = createdAt,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteScheduleCloud(scheduleId: String) {
        val schId = sanitizeId(scheduleId)
        val ref = db.collection("schedules").document(schId)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertTeacherAttendanceCloud(record: TeacherAttendanceRecord, adminUid: String) {
        val rid = sanitizeId(record.id)
        val tid = sanitizeId(record.teacherId)
        val ref = db.collection("teacher_attendance").document(rid)
        try {
            val existing = runCatching { ref.get().await() }.getOrNull()
            val createdAt = existing?.takeIf { it.exists() }
                ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ref.set(
                FirestoreCloudMappers.buildTeacherAttendancePayload(
                    r = record.copy(id = rid, teacherId = tid),
                    adminUid = adminUid,
                    existingCreatedAt = createdAt,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun deleteTeacherAttendanceCloud(recordId: String) {
        val rid = sanitizeId(recordId)
        val ref = db.collection("teacher_attendance").document(rid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertDigitalHomeworkCloud(
        hw: DigitalHomework,
        callerUid: String,
        actorRole: UserRole
    ) {
        val hwId = sanitizeId(hw.id)
        val cid = sanitizeId(hw.classId)
        val ref = db.collection("digital_homework").document(hwId)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists() && actorRole == UserRole.TEACHER) {
                val safeStatus = hw.status.trim().uppercase(Locale.US).let {
                    if (it in listOf("ASSIGNED", "SUBMITTED", "GRADED")) it else "ASSIGNED"
                }
                ref.update(
                    mapOf(
                        "title" to hw.title.trim().take(160).ifBlank { "Quran Homework" },
                        "description" to hw.description.trim().take(1000).ifBlank { "Complete assigned Sabaq and Tajweed practice." },
                        "homeworkType" to hw.homeworkType.trim().take(80).ifBlank { "Quran Sabaq / Tajweed" },
                        "dueDate" to hw.dueDate.trim().take(25).let { if (it.length < 8) "2026-01-01" else it },
                        "status" to safeStatus,
                        "teacherFeedback" to hw.teacherFeedback.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val createdAt = existing?.takeIf { it.exists() }
                    ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
                ref.set(
                    FirestoreCloudMappers.buildDigitalHomeworkPayload(
                        hw = hw.copy(id = hwId, classId = cid),
                        adminUid = effectiveAdminUid,
                        existingCreatedAt = createdAt,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun submitDigitalHomeworkParentCloud(
        homeworkId: String,
        studentId: String,
        studentName: String,
        note: String
    ) {
        val hwId = sanitizeId(homeworkId)
        val sid = sanitizeId(studentId)
        val ref = db.collection("digital_homework").document(hwId)
        try {
            ref.update(
                mapOf(
                    "status" to "SUBMITTED",
                    "parentSubmitted" to true,
                    "parentSubmissionNote" to note.trim().take(500),
                    "submittedByStudentId" to sid,
                    "submittedByStudentName" to studentName.trim().take(120).ifBlank { "Student" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteDigitalHomeworkCloud(homeworkId: String) {
        val hwId = sanitizeId(homeworkId)
        val ref = db.collection("digital_homework").document(hwId)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun upsertRecitationCloud(
        rec: QuranRecitationSubmission,
        callerUid: String,
        actorRole: UserRole
    ) {
        val rid = sanitizeId(rec.id)
        val sid = sanitizeId(rec.studentId)
        val cid = sanitizeId(rec.classId)
        val ref = db.collection("recitations").document(rid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists() && actorRole == UserRole.TEACHER) {
                val safeStatus = rec.status.trim().uppercase(Locale.US).let {
                    if (it in listOf("SUBMITTED", "REVIEWED")) it else "REVIEWED"
                }
                val safeRating = rec.rating.trim().uppercase(Locale.US).let {
                    if (it in listOf("EXCELLENT", "VERY_GOOD", "GOOD", "AVERAGE", "NEEDS_REVISION")) it else "GOOD"
                }
                ref.update(
                    mapOf(
                        "status" to safeStatus,
                        "score" to rec.score.coerceIn(0.0, 100.0),
                        "maxScore" to rec.maxScore.coerceIn(1.0, 100.0),
                        "rating" to safeRating,
                        "teacherFeedback" to rec.teacherFeedback.trim().take(500),
                        "reviewedByName" to rec.reviewedByName.trim().take(120),
                        "reviewedAt" to rec.reviewedAt.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val normalized = if (actorRole == UserRole.PARENT || actorRole == UserRole.STUDENT) {
                    rec.copy(
                        id = rid,
                        studentId = sid,
                        classId = cid,
                        status = "SUBMITTED",
                        score = 0.0,
                        teacherFeedback = "",
                        reviewedByName = "",
                        reviewedAt = 0L
                    )
                } else {
                    rec.copy(id = rid, studentId = sid, classId = cid)
                }
                val createdAt = existing?.takeIf { it.exists() }
                    ?.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val effectiveAdminUid = existing?.takeIf { it.exists() }?.getString("adminUid")?.takeIf { it.isNotBlank() } ?: adminUid
                ref.set(
                    FirestoreCloudMappers.buildRecitationPayload(
                        r = normalized,
                        adminUid = effectiveAdminUid,
                        existingCreatedAt = createdAt,
                        academyId = currentAcademyId
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            throw e
        }
    }

    suspend fun reviewRecitationCloud(
        recitationId: String,
        score: Double,
        maxScore: Double,
        rating: String,
        teacherFeedback: String,
        reviewedByName: String,
        reviewedAt: Long
    ) {
        val rid = sanitizeId(recitationId)
        val ref = db.collection("recitations").document(rid)
        val safeRating = rating.trim().uppercase(Locale.US).let {
            if (it in listOf("EXCELLENT", "VERY_GOOD", "GOOD", "AVERAGE", "NEEDS_REVISION")) it else "GOOD"
        }
        try {
            ref.update(
                mapOf(
                    "status" to "REVIEWED",
                    "score" to score.coerceIn(0.0, 100.0),
                    "maxScore" to maxScore.coerceIn(1.0, 100.0),
                    "rating" to safeRating,
                    "teacherFeedback" to teacherFeedback.trim().take(500),
                    "reviewedByName" to reviewedByName.trim().take(120).ifBlank { "Teacher" },
                    "reviewedAt" to reviewedAt.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteRecitationCloud(recitationId: String) {
        val rid = sanitizeId(recitationId)
        val ref = db.collection("recitations").document(rid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun appendActivityLogCloud(log: ActivityLogRecord, callerUid: String) {
        val lid = sanitizeId(log.id)
        val ref = db.collection("activity_logs").document(lid)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            ref.set(
                FirestoreCloudMappers.buildActivityLogPayload(
                    log = log.copy(id = lid),
                    adminUid = adminUid,
                    actorUid = callerUid,
                    academyId = currentAcademyId
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
        }
    }

    suspend fun deleteActivityLogCloud(logId: String) {
        val lid = sanitizeId(logId)
        val ref = db.collection("activity_logs").document(lid)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun updateStudentHifazCloud(
        studentId: String,
        hifazStartDate: String,
        hifazCompletionDate: String,
        completedParasCsv: String
    ) {
        val sid = sanitizeId(studentId)
        val ref = db.collection("students").document(sid)
        try {
            ref.update(
                mapOf(
                    "hifazStartDate" to hifazStartDate.trim().take(30),
                    "hifazCompletionDate" to hifazCompletionDate.trim().take(30),
                    "completedParasCsv" to completedParasCsv.trim().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun changeOwnPasswordCloud(
        uid: String,
        username: String,
        currentPassword: String,
        newPassword: String,
        profile: CloudUserProfile
    ): Result<CloudUserProfile> {
        val cleanUser = username.trim()
        val cleanCurrent = currentPassword.trim()
        val cleanNew = newPassword.trim()
        if (cleanUser.isBlank()) {
            return Result.failure(IllegalArgumentException("Username is required."))
        }
        if (cleanCurrent.isBlank()) {
            return Result.failure(IllegalArgumentException("Current password is required."))
        }
        if (cleanNew.length < 4) {
            return Result.failure(IllegalArgumentException("New password must be at least 4 characters."))
        }
        if (cleanNew == cleanCurrent) {
            return Result.failure(IllegalArgumentException("New password must be different from current password."))
        }

        val plainCurrentHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanCurrent)
        val scopedCurrentHash = FirestoreCloudMappers.computeScopedTicketHash(profile.academyId, cleanUser, cleanCurrent)
        val currentMatches = profile.ticketHash == plainCurrentHash ||
            (profile.role == UserRole.ADMIN && profile.ticketHash == scopedCurrentHash)
        if (!currentMatches) {
            return Result.failure(IllegalArgumentException("Current username or password does not match this active session."))
        }

        return try {
            if (profile.role == UserRole.ADMIN) {
                val targetAcademyId = sanitizeId(profile.academyId.ifBlank { ACADEMY_ID })
                val adminVaultId = adminVaultDocId(targetAcademyId)
                val existingVault = runCatching {
                    db.collection("admin_vault").document(adminVaultId).get().await()
                }.getOrNull()
                val existingAccount = existingVault?.toUserAccount()
                val adminAcc = UserAccount(
                    id = adminVaultId,
                    name = existingAccount?.name?.ifBlank { profile.displayName } ?: profile.displayName.ifBlank { "Nazim-e-Aala (Admin)" },
                    username = cleanUser,
                    password = cleanNew,
                    email = existingAccount?.email ?: "",
                    role = UserRole.ADMIN,
                    phone = existingAccount?.phone ?: "",
                    isActive = true,
                    createdAt = existingAccount?.createdAt ?: System.currentTimeMillis()
                )
                val adminUid = resolveAcademyAdminUid(uid, targetAcademyId)
                val updatedProfile = upsertVaultAndTicket(
                    account = adminAcc,
                    adminUid = adminUid,
                    activeCallerUid = uid,
                    academyId = targetAcademyId
                ) ?: profile.copy(
                    ticketHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanNew)
                )
                return Result.success(updatedProfile)
            }

            // Teacher / Parent self-service password rotation strictly following /firestore.rules
            val oldTicketRef = db.collection("auth_tickets").document(profile.ticketHash)
            val oldTicketSnap = oldTicketRef.get().await()
            if (!oldTicketSnap.exists() || oldTicketSnap.getBoolean("isActive") == false) {
                return Result.failure(SecurityException("Active session ticket is missing or suspended."))
            }

            val accountId = oldTicketSnap.getString("accountId")?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("Account link missing on ticket."))
            val academyId = sanitizeId(oldTicketSnap.getString("academyId") ?: profile.academyId)
            val adminUid = oldTicketSnap.getString("adminUid")?.takeIf { it.isNotBlank() }
                ?: resolveAcademyAdminUid(uid, academyId)
            val displayName = oldTicketSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: profile.displayName
            val roleStr = oldTicketSnap.getString("role") ?: profile.role.name
            val teacherId = oldTicketSnap.getString("teacherId") ?: profile.teacherId
            val assignedClassIds = oldTicketSnap.getStringList("assignedClassIds")
            val linkedStudentIds = oldTicketSnap.getStringList("linkedStudentIds")
            val oldCreatedAt = oldTicketSnap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val newTicketHash = FirestoreCloudMappers.computeTicketHash(cleanUser, cleanNew)
            val existingNewSnap = runCatching { db.collection("auth_tickets").document(newTicketHash).get().await() }.getOrNull()
            if (existingNewSnap != null && existingNewSnap.exists()) {
                return Result.failure(IllegalStateException("Credentials collide with an existing login. Choose a stronger password."))
            }

            val newTicketPayload = mapOf<String, Any>(
                "ticketHash" to newTicketHash,
                "accountId" to accountId,
                "academyId" to academyId,
                "adminUid" to adminUid,
                "displayName" to displayName.take(120),
                "role" to roleStr,
                "teacherId" to teacherId.take(128),
                "assignedClassIds" to assignedClassIds.take(20),
                "linkedStudentIds" to linkedStudentIds.take(20),
                "isActive" to true,
                "createdAt" to (oldCreatedAt ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // 1. Create new auth_ticket
            db.collection("auth_tickets").document(newTicketHash).set(newTicketPayload).await()
            // 2. Update password + ticketHash in admin_vault (self-vault password rotation rule)
            db.collection("admin_vault").document(accountId).update(
                mapOf(
                    "password" to cleanNew,
                    "ticketHash" to newTicketHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // 3. Update users/{uid} active ticketHash
            db.collection("users").document(uid).update(
                mapOf(
                    "ticketHash" to newTicketHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // 4. Delete old auth_ticket
            runCatching { oldTicketRef.delete().await() }

            val updatedProfile = profile.copy(
                ticketHash = newTicketHash,
                academyId = academyId,
                assignedClassIds = assignedClassIds,
                linkedStudentIds = linkedStudentIds
            )
            Result.success(updatedProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "auth_tickets/${profile.ticketHash}")
            Result.failure(e)
        }
    }

    suspend fun createStudentPrayerCheckInOnceCloud(
        checkIn: StudentPrayerCheckIn,
        callerUid: String,
        failIfAlreadyExists: Boolean = true
    ): StudentPrayerCheckIn? {
        val checkId = sanitizeId(checkIn.id)
        val ref = db.collection("student_prayer_checkins").document(checkId)
        try {
            val adminUid = resolveAcademyAdminUid(callerUid)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                val existingRecord = existing.toStudentPrayerCheckIn()
                if (failIfAlreadyExists) {
                    throw IllegalStateException("${checkIn.prayerKey} is already marked & locked for ${checkIn.date}.")
                }
                return existingRecord
            }
            val normalized = checkIn.copy(
                id = checkId,
                studentId = sanitizeId(checkIn.studentId),
                classId = sanitizeId(checkIn.classId.ifBlank { "unassigned_class" }),
                status = "PRAYED"
            )
            ref.set(
                FirestoreCloudMappers.buildStudentPrayerCheckInPayload(
                    rec = normalized,
                    adminUid = adminUid,
                    academyId = currentAcademyId
                )
            ).await()
            return normalized
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is IllegalStateException) {
                handleFirestoreError(e, OperationType.WRITE, ref.path)
            }
            throw e
        }
    }
}

