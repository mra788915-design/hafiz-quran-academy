package com.example.util

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import com.example.R
import com.example.data.models.UserRole
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.FirestoreCloudRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AcademyNotificationSyncJobService : JobService() {

    private var jobScope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            jobFinished(params, false)
            return false
        }

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val roleName = prefs.getString("bg_sync_role_$uid", null)
        val role = roleName?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
        if (role == null) {
            jobFinished(params, false)
            return false
        }

        val profile = CloudUserProfile(
            userId = uid,
            displayName = prefs.getString("bg_sync_display_name_$uid", "Hafiz Quran Academy") ?: "Hafiz Quran Academy",
            role = role,
            teacherId = prefs.getString("bg_sync_teacher_id_$uid", "") ?: "",
            assignedClassIds = prefs.getStringSet("bg_sync_class_ids_$uid", emptySet())?.toList() ?: emptyList(),
            linkedStudentIds = prefs.getStringSet("bg_sync_student_ids_$uid", emptySet())?.toList() ?: emptyList()
        )

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        jobScope = scope
        scope.launch {
            try {
                val databaseId = applicationContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val cloudRepo = FirestoreCloudRepository(firestore)
                val fetched = cloudRepo.fetchLatestNotificationsForProfile(uid, profile)

                val readIds = prefs.getStringSet("read_notification_ids_$uid", emptySet())?.toSet() ?: emptySet()
                val seenIds = prefs.getStringSet("seen_notification_ids_$uid", emptySet())?.toMutableSet() ?: mutableSetOf()
                val localEmittedIds = prefs.getStringSet("local_emitted_ids_$uid", emptySet())?.toSet() ?: emptySet()
                val cutoffMillis = System.currentTimeMillis() - SEVEN_DAYS_MS

                val unseen = fetched.filter { n ->
                    !n.isRead &&
                        n.id !in readIds &&
                        n.id !in seenIds &&
                        n.id !in localEmittedIds &&
                        n.createdAt >= cutoffMillis
                }

                if (unseen.isNotEmpty()) {
                    unseen.take(5).reversed().forEach { n ->
                        AcademyNotificationHelper.showSystemNotification(applicationContext, n)
                    }
                    seenIds.addAll(unseen.map { it.id })
                    val bounded = if (seenIds.size > 300) seenIds.toList().takeLast(300).toSet() else seenIds
                    prefs.edit().putStringSet("seen_notification_ids_$uid", bounded).apply()
                }
            } catch (_: Exception) {
                // Silent resilience; next periodic run will retry cleanly
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        jobScope?.cancel()
        jobScope = null
        return true
    }

    companion object {
        const val PREFS_NAME = "hqa_single_portal_lock"
        private const val SEVEN_DAYS_MS = 7L * 24L * 3600_000L
    }
}
