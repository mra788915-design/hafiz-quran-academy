package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.models.Student
import java.util.Locale

enum class CredentialDispatchChannel(val label: String) {
    WHATSAPP("WhatsApp"),
    SMS("SMS"),
    CHOOSE("Choose App")
}

object ParentCredentialMessenger {

    fun normalizePhoneForWhatsApp(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isBlank()) return ""
        val digitsOnly = buildString {
            for (ch in trimmed) {
                if (ch.isDigit()) append(ch)
            }
        }
        if (digitsOnly.isBlank()) return ""
        val withoutZeroZero = if (digitsOnly.startsWith("00") && digitsOnly.length > 4) {
            digitsOnly.drop(2)
        } else {
            digitsOnly
        }
        return when {
            withoutZeroZero.startsWith("03") && withoutZeroZero.length in 10..11 ->
                "92" + withoutZeroZero.drop(1)
            withoutZeroZero.startsWith("0") && withoutZeroZero.length in 10..11 ->
                "92" + withoutZeroZero.drop(1)
            else -> withoutZeroZero
        }
    }

    fun sanitizePhoneForSms(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isBlank()) return ""
        return buildString {
            trimmed.forEachIndexed { idx, ch ->
                if (ch.isDigit() || (ch == '+' && idx == 0)) append(ch)
            }
        }
    }

    fun buildAutoParentUsername(guardianName: String, studentName: String): String {
        val source = guardianName.ifBlank { studentName }
        val base = source.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
            .take(8)
            .ifBlank { "parent" }
        val suffix = (10..99).random()
        return "p.$base$suffix"
    }

    fun buildAdmissionWelcomeMessage(
        academyName: String,
        student: Student,
        parentUsername: String,
        parentPassword: String
    ): String {
        val cleanAcademy = academyName.trim().ifBlank { "Hafiz Quran Academy" }
        return buildString {
            appendLine("Assalam-o-Alaikum ${student.guardianName}!")
            appendLine("*$cleanAcademy — Admission Confirmed (MashaAllah)*")
            appendLine("Student: ${student.fullName}")
            appendLine("Roll No: ${student.admissionNumber}")
            appendLine("Class / Halaqah: ${student.className} (${student.quranLevel})")
            if (student.monthlyFee > 0) {
                appendLine("Monthly Fee: Rs. ${student.monthlyFee.toInt()}")
            }
            appendLine()
            if (parentUsername.isNotBlank() && parentPassword.isNotBlank()) {
                appendLine("*Parent Portal Login Credentials:*")
                appendLine("Username: $parentUsername")
                appendLine("Password: $parentPassword")
                appendLine()
                append("$cleanAcademy app open karein -> Parent Portal mein yeh Username aur Password darj kar ke rozana Sabaq, Hazri, Namaz aur Fee Challan dekh sakte hain.")
            } else {
                append("Roll No ${student.admissionNumber} se app mein Result aur details check ki ja sakti hain.")
            }
        }
    }

    fun buildCredentialShareMessage(
        academyName: String,
        portalLabel: String,
        accountName: String,
        username: String,
        password: String
    ): String {
        val cleanAcademy = academyName.trim().ifBlank { "Hafiz Quran Academy" }
        return buildString {
            appendLine("Assalam-o-Alaikum!")
            appendLine("*$cleanAcademy — $portalLabel Login*")
            appendLine("Account: $accountName")
            appendLine("Username: $username")
            appendLine("Password: $password")
            appendLine()
            append("App open karein aur $portalLabel mein yeh Username aur Password darj karein.")
        }
    }

    fun launchWhatsAppMessage(
        context: Context,
        rawPhone: String,
        message: String
    ): Boolean {
        val normalized = normalizePhoneForWhatsApp(rawPhone)
        val encodedText = Uri.encode(message)
        val url = if (normalized.isNotBlank()) {
            "https://wa.me/$normalized?text=$encodedText"
        } else {
            "https://api.whatsapp.com/send?text=$encodedText"
        }

        val packagesToTry = listOf("com.whatsapp", "com.whatsapp.w4b", null)
        for (pkg in packagesToTry) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) setPackage(pkg)
            }
            val started = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (started) return true
        }
        return false
    }

    fun launchSmsMessage(
        context: Context,
        rawPhone: String,
        message: String
    ): Boolean {
        val phone = sanitizePhoneForSms(rawPhone)
        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(smsIntent)
            true
        }.getOrDefault(false)
        if (launched) return true

        return shareViaChooser(context, "Parent Portal Login Credentials", message)
    }

    fun shareViaChooser(
        context: Context,
        subject: String,
        message: String
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        return runCatching {
            val chooser = Intent.createChooser(sendIntent, "Send Credentials via WhatsApp / SMS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
    }
}
