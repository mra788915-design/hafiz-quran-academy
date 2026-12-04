package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.models.AcademySettings
import com.example.ui.theme.EmeraldDeep
import com.example.util.QrCodeGenerator

@Composable
fun AcademyPaymentSettingsDialog(
    initialSettings: AcademySettings,
    onDismiss: () -> Unit,
    onSave: (AcademySettings, onComplete: (Boolean, String?) -> Unit) -> Unit
) {
    var academyName by remember(initialSettings) { mutableStateOf(initialSettings.academyName) }
    var tagline by remember(initialSettings) { mutableStateOf(initialSettings.tagline) }
    var phone by remember(initialSettings) { mutableStateOf(initialSettings.phone) }
    var email by remember(initialSettings) { mutableStateOf(initialSettings.email) }
    var address by remember(initialSettings) { mutableStateOf(initialSettings.address) }

    var onlineAccountTitle by remember(initialSettings) { mutableStateOf(initialSettings.onlineAccountTitle) }
    var easyPaisaNumber by remember(initialSettings) {
        mutableStateOf(if (initialSettings.easyPaisaNumber == "Not Set") "" else initialSettings.easyPaisaNumber)
    }
    var jazzCashNumber by remember(initialSettings) {
        mutableStateOf(if (initialSettings.jazzCashNumber == "Not Set") "" else initialSettings.jazzCashNumber)
    }
    var easyPaisaIban by remember(initialSettings) {
        mutableStateOf(
            if (initialSettings.easyPaisaIban == QrCodeGenerator.PLACEHOLDER_IBAN) "" else initialSettings.easyPaisaIban
        )
    }
    var bankName by remember(initialSettings) { mutableStateOf(initialSettings.bankName) }
    var bankAccountTitle by remember(initialSettings) { mutableStateOf(initialSettings.bankAccountTitle) }
    var bankAccountNumber by remember(initialSettings) { mutableStateOf(initialSettings.bankAccountNumber) }
    var paymentInstructions by remember(initialSettings) { mutableStateOf(initialSettings.paymentInstructions) }
    var authorizedSignatory by remember(initialSettings) { mutableStateOf(initialSettings.authorizedSignatory) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldDeep.copy(alpha = 0.14f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmeraldDeep,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Academy & Payment Settings",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "اپنی اکیڈمی کا نام، ایزی پیسہ، جیز کیش اور بینک تفصیلات سیٹ کریں",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { if (!isSaving) onDismiss() }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "Academy Profile • اکیڈمی کی معلومات",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                )

                OutlinedTextField(
                    value = academyName,
                    onValueChange = { academyName = it; errorMessage = null },
                    label = { Text("Academy Name *") },
                    leadingIcon = { Icon(Icons.Default.Mosque, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_academy_name_input")
                )

                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Academy Tagline / Motto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Office Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = authorizedSignatory,
                        onValueChange = { authorizedSignatory = it },
                        label = { Text("Signatory") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Academy Email") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("City / Address") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Online Payment Accounts • ادائیگی کے اکاؤنٹس",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = EmeraldDeep)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Yeh payment accounts sirf aap ki Academy ke Fee Challans, QR Codes aur Parents Portal par show honge.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = onlineAccountTitle,
                    onValueChange = { onlineAccountTitle = it },
                    label = { Text("Account Holder Title (e.g. QARI SALMAN)") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_account_title_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = easyPaisaNumber,
                        onValueChange = { easyPaisaNumber = it; errorMessage = null },
                        label = { Text("EasyPaisa Number") },
                        placeholder = { Text("03XXXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_easypaisa_input")
                    )
                    OutlinedTextField(
                        value = jazzCashNumber,
                        onValueChange = { jazzCashNumber = it; errorMessage = null },
                        label = { Text("JazzCash Number") },
                        placeholder = { Text("03XXXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("settings_jazzcash_input")
                    )
                }

                OutlinedTextField(
                    value = easyPaisaIban,
                    onValueChange = { easyPaisaIban = it.uppercase(); errorMessage = null },
                    label = { Text("Raast / EasyPaisa IBAN (Optional — generates Bank QR)") },
                    placeholder = { Text("PKXXXXXXXXXXXXXXXXXXXXXX") },
                    singleLine = true,
                    supportingText = {
                        Text("If entered (PK...), challans automatically encode your live SBP Raast payment QR alongside Student Info QR.")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_iban_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it },
                        label = { Text("Bank / Wallet Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bankAccountNumber,
                        onValueChange = { bankAccountNumber = it },
                        label = { Text("Bank A/C # / Summary") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = bankAccountTitle,
                    onValueChange = { bankAccountTitle = it },
                    label = { Text("Bank Account Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = paymentInstructions,
                    onValueChange = { paymentInstructions = it },
                    label = { Text("Parent Payment Instructions") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { if (!isSaving) onDismiss() }) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (academyName.trim().length < 2) {
                                errorMessage = "Academy Name kam az kam 2 huroof ka hona chahiye."
                                return@Button
                            }
                            isSaving = true
                            errorMessage = null
                            val cleanEp = easyPaisaNumber.trim().ifBlank { "Not Set" }
                            val cleanJc = jazzCashNumber.trim().ifBlank { "Not Set" }
                            val cleanTitle = onlineAccountTitle.trim().ifBlank { academyName.trim() }
                            val cleanIban = easyPaisaIban.trim().uppercase().ifBlank { QrCodeGenerator.PLACEHOLDER_IBAN }
                            val updated = AcademySettings(
                                academyName = academyName.trim(),
                                tagline = tagline.trim().ifBlank { "Excellence in Quran Memorization, Tajweed & Tarbiyah" },
                                phone = phone.trim().ifBlank {
                                    listOf(cleanEp, cleanJc).filter { it != "Not Set" }.distinct().joinToString(" / ")
                                },
                                email = email.trim(),
                                address = address.trim(),
                                currencyCode = "PKR",
                                jazzCashNumber = cleanJc,
                                easyPaisaNumber = cleanEp,
                                easyPaisaIban = cleanIban,
                                easyPaisaRaastQrPayload = initialSettings.easyPaisaRaastQrPayload,
                                onlineAccountTitle = cleanTitle,
                                bankAccountTitle = bankAccountTitle.trim().ifBlank { cleanTitle },
                                bankName = bankName.trim().ifBlank { "EasyPaisa / JazzCash / Bank" },
                                bankAccountNumber = bankAccountNumber.trim().ifBlank {
                                    buildString {
                                        if (cleanEp != "Not Set") append("EP: $cleanEp")
                                        if (cleanJc != "Not Set") {
                                            if (isNotEmpty()) append(" | ")
                                            append("JC: $cleanJc")
                                        }
                                    }
                                },
                                paymentInstructions = paymentInstructions.trim().ifBlank {
                                    "Pay via EasyPaisa ($cleanEp), JazzCash ($cleanJc), or Bank Transfer to $cleanTitle."
                                },
                                authorizedSignatory = authorizedSignatory.trim().ifBlank { "Principal / Nazim-e-Aala" }
                            )
                            onSave(updated) { ok, err ->
                                isSaving = false
                                if (ok) onDismiss() else errorMessage = err ?: "Unable to save settings."
                            }
                        },
                        modifier = Modifier.testTag("save_academy_payment_settings_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Save Settings")
                    }
                }
            }
        }
    }
}
