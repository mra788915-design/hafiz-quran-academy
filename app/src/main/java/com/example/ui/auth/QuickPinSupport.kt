package com.example.ui.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberCounterGlow
import com.example.ui.theme.DeepTealHeroEnd
import com.example.ui.theme.DeepTealHeroStart
import com.example.ui.theme.GoldChampagne
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore vault for storing a Quick-PIN-gated portal credential
 * so returning Students/Parents/Teachers/Admins can unlock with a 4-digit PIN without saving
 * plaintext passwords on disk.
 */
object QuickPinSessionVault {
    private const val PREFS = "hqa_quick_pin_vault_v1"
    private const val KEY_ALIAS = "hqa_quick_pin_aes_key"
    private const val KEY_BLOB_PREFIX = "cred_blob_"
    private const val KEY_IV_PREFIX = "cred_iv_"

    private fun getOrCreateKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            kg.init(spec)
            kg.generateKey()
        }
    }.getOrNull()

    fun saveCredentialForRole(context: Context, roleName: String, username: String, password: String) {
        val key = getOrCreateKey() ?: return
        runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val payload = "$username\n$password".toByteArray(Charsets.UTF_8)
            val encrypted = cipher.doFinal(payload)
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_BLOB_PREFIX + roleName, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_IV_PREFIX + roleName, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .apply()
        }
    }

    fun readCredentialForRole(context: Context, roleName: String): Pair<String, String>? {
        val key = getOrCreateKey() ?: return null
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val blobB64 = prefs.getString(KEY_BLOB_PREFIX + roleName, null) ?: return null
            val ivB64 = prefs.getString(KEY_IV_PREFIX + roleName, null) ?: return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP)))
            val decoded = String(cipher.doFinal(Base64.decode(blobB64, Base64.NO_WRAP)), Charsets.UTF_8)
            val parts = decoded.split("\n", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0] to parts[1]
            } else null
        }.getOrNull()
    }

    fun clearForRole(context: Context, roleName: String) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_BLOB_PREFIX + roleName)
            .remove(KEY_IV_PREFIX + roleName)
            .apply()
    }
}

@Composable
fun QuickPinPadDialog(
    title: String,
    subtitle: String,
    errorMessage: String? = null,
    onPinComplete: (String) -> Unit,
    onDismiss: () -> Unit,
    onForgotPin: (() -> Unit)? = null
) {
    var entered by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepTealHeroStart,
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = GoldChampagne, modifier = Modifier.size(28.dp))
                Text(title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 4 PIN Dots
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) AmberCounterGlow else Color.White.copy(alpha = 0.25f))
                        )
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }

                // Numeric keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = DeepTealHeroEnd.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, GoldChampagne.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            when (key) {
                                                "C" -> entered = ""
                                                "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                else -> {
                                                    if (entered.length < 4) {
                                                        entered += key
                                                        if (entered.length == 4) {
                                                            val pin = entered
                                                            entered = ""
                                                            onPinComplete(pin)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("quick_pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete",
                                                tint = GoldChampagne,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                fontSize = if (key == "C") 14.sp else 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (key == "C") GoldChampagne else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GoldChampagne)
            }
        },
        dismissButton = if (onForgotPin != null) {
            {
                TextButton(onClick = onForgotPin) {
                    Text("Reset PIN", color = Color.White.copy(alpha = 0.8f))
                }
            }
        } else null
    )
}
