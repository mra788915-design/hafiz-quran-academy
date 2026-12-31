package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.models.AcademySettings
import com.example.data.models.FeeChallan
import com.example.util.ChallanPdfGenerator
import com.example.util.ChallanQrScanInfo
import com.example.util.QrCodeGenerator
import java.text.NumberFormat
import java.util.Locale

@Composable
fun OnlinePaymentQrDialog(
    challan: FeeChallan,
    settings: AcademySettings = AcademySettings(),
    allowSubmitPayment: Boolean = true,
    initialMode: Int = 0, // 0 = Student & Roll No. QR, 1 = Online Payment QR
    onDismiss: () -> Unit,
    onSubmitOnlinePayment: (amount: Double, method: String, transactionId: String, remarks: String) -> Unit
) {
    val context = LocalContext.current
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    // 0 = Student Name & Roll No. Verification QR, 1 = Online Payment QR (EasyPaisa / JazzCash / Bank)
    var selectedQrMode by remember { mutableStateOf(initialMode) }
    // Inside Payment mode: 0 = EasyPaisa / Raast Banking QR, 1 = JazzCash / Bank
    var selectedWalletIndex by remember { mutableStateOf(0) }
    var showFullEasyPaisaCard by remember { mutableStateOf(false) }

    var transactionId by remember { mutableStateOf("") }
    var amountStr by remember {
        mutableStateOf(
            if (challan.remainingBalance > 0) String.format(Locale.US, "%.0f", challan.remainingBalance) else "0"
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var decodedScanResult by remember { mutableStateOf<ChallanQrScanInfo?>(null) }
    var scanErrorMsg by remember { mutableStateOf<String?>(null) }

    val qrPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decodedText = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    bmp?.let { QrCodeGenerator.decodeQrFromBitmap(it) }
                }
            }.getOrNull()
            if (decodedText.isNullOrBlank()) {
                decodedScanResult = null
                scanErrorMsg = "Could not detect a clear QR code in the selected image. Please select a cropped or crisp challan QR image."
            } else {
                scanErrorMsg = null
                decodedScanResult = QrCodeGenerator.parseChallanQrDetails(decodedText)
            }
        }
    }

    val isDefaultOfficialEasyPaisaCard = remember(settings) {
        settings.easyPaisaNumber.trim() == "03493895409" &&
            settings.easyPaisaIban.trim().equals(QrCodeGenerator.DEFAULT_EASYPAISA_IBAN, ignoreCase = true) &&
            settings.onlineAccountTitle.trim().equals("MUHAMMAD RIZWAN", ignoreCase = true)
    }

    val hasValidIban = remember(settings) {
        val clean = settings.easyPaisaIban.trim().uppercase(Locale.US)
        clean.startsWith("PK") && clean.length >= 16 && clean != QrCodeGenerator.PLACEHOLDER_IBAN
    }

    val isEasyPaisaSelected = selectedWalletIndex == 0
    val activeWalletName = if (isEasyPaisaSelected) "EasyPaisa" else "JazzCash"
    val activeAccountNumber = if (isEasyPaisaSelected) settings.easyPaisaNumber else settings.jazzCashNumber
    val activeAccentColor = if (isEasyPaisaSelected) Color(0xFF15803D) else Color(0xFFB91C1C)

    val studentInfoPayload = remember(challan, settings) {
        QrCodeGenerator.buildChallanInfoQrPayload(challan, settings)
    }
    val studentInfoQrBitmap = remember(studentInfoPayload) {
        QrCodeGenerator.generateQrBitmap(studentInfoPayload, sizePx = 400)
    }
    val paymentQrBitmap = remember(challan, settings) {
        QrCodeGenerator.loadChallanQrBitmap(context, challan = challan, settings = settings, sizePx = 380)
    }
    val matchedFixedQrAmount = remember(challan, settings) {
        QrCodeGenerator.matchedOfficialEasyPaisaAmount(challan, settings)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("online_payment_qr_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Challan QR & Fee Payment",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${settings.academyName} • Challan #${challan.challanNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Top Mode Switcher: Student Info QR vs Online Payment QR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedQrMode == 0,
                        onClick = { selectedQrMode = 0 },
                        label = { Text("Student & Roll QR", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challan_student_qr_mode_tab")
                    )
                    FilterChip(
                        selected = selectedQrMode == 1,
                        onClick = { selectedQrMode = 1 },
                        label = { Text("Pay Online QR", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("challan_payment_qr_mode_tab")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Highlighted Challan Payable Amount Banner with 1-tap Copy Amount
                if (challan.remainingBalance > 0.0) {
                    Surface(
                        color = Color(0xFFDFF3E8),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${challan.studentName} (${challan.admissionNumber})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1E3A2F)
                                )
                                Text(
                                    text = "Due: Rs. ${formatter.format(challan.remainingBalance)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF0F6841)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    val cleanAmt = String.format(Locale.US, "%.0f", challan.remainingBalance)
                                    copyToClipboard(context, "Challan Amount", cleanAmt)
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Payable Amount", modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy Rs.", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (selectedQrMode == 0) {
                    // MODE 0: Scannable Student Name & Roll No. Verification QR
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                color = Color(0xFF0F6841),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "STUDENT & ROLL NO. VERIFICATION QR",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .size(215.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(2.dp, Color(0xFF0F6841), RoundedCornerShape(14.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = studentInfoQrBitmap.asImageBitmap(),
                                    contentDescription = "Challan Verification QR for ${challan.studentName} (${challan.admissionNumber})",
                                    filterQuality = FilterQuality.None,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("student_info_qr_image")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Scan with any mobile camera to see:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Student Name: ${challan.studentName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    if (challan.guardianName.isNotBlank()) {
                                        Text(
                                            text = "Father Name: ${challan.guardianName}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    Text(
                                        text = "Roll No / Adm #: ${challan.admissionNumber}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Class: ${challan.className} • ${challan.billingMonth} ${challan.billingYear}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Monthly: Rs. ${formatter.format(challan.monthlyTuitionFee)}" +
                                            if (challan.admissionFee > 0.0) " • Adm Fee: Rs. ${formatter.format(challan.admissionFee)}" else "",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Challan #${challan.challanNumber} • Status: ${challan.status.name} • Due: Rs. ${formatter.format(challan.remainingBalance)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { copyToClipboard(context, "Challan Info", studentInfoPayload) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Info", fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { selectedQrMode = 1 },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Payment QR", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    // MODE 1: Online Payment QR & Custom Admin Account Details
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = isEasyPaisaSelected,
                            onClick = { selectedWalletIndex = 0; errorMsg = null },
                            label = {
                                Text(
                                    "EasyPaisa (${settings.easyPaisaNumber})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_easypaisa_tab")
                        )
                        FilterChip(
                            selected = !isEasyPaisaSelected,
                            onClick = { selectedWalletIndex = 1; errorMsg = null },
                            label = {
                                Text(
                                    "JazzCash (${settings.jazzCashNumber})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_jazzcash_tab")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                color = activeAccentColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isEasyPaisaSelected) {
                                        when {
                                            matchedFixedQrAmount != null ->
                                                "EasyPaisa Official QR • Rs. ${formatter.format(matchedFixedQrAmount)}"
                                            hasValidIban -> "EasyPaisa / Raast Account-Only QR"
                                            else -> "EasyPaisa Payment Account"
                                        }
                                    } else {
                                        "JazzCash & Bank Account"
                                    },
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = activeAccountNumber,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                                IconButton(
                                    onClick = {
                                        copyToClipboard(context, "$activeWalletName Account", activeAccountNumber)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Account Number",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Account Title: ${settings.onlineAccountTitle}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            if (hasValidIban) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "IBAN: ${settings.easyPaisaIban}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, "Raast IBAN", settings.easyPaisaIban)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Raast IBAN",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            if (settings.bankName.isNotBlank() && settings.bankAccountNumber.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Bank: ${settings.bankName}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                            )
                                            if (settings.bankAccountTitle.isNotBlank()) {
                                                Text(
                                                    text = "Title: ${settings.bankAccountTitle}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            Text(
                                                text = settings.bankAccountNumber,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                copyToClipboard(context, "${settings.bankName} A/C", settings.bankAccountNumber)
                                            }
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Bank Account", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            if (isEasyPaisaSelected) {
                                if (isDefaultOfficialEasyPaisaCard) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = showFullEasyPaisaCard,
                                            onClick = { showFullEasyPaisaCard = true },
                                            label = { Text("Official EasyPaisa Card", fontSize = 11.sp) }
                                        )
                                        FilterChip(
                                            selected = !showFullEasyPaisaCard,
                                            onClick = { showFullEasyPaisaCard = false },
                                            label = { Text("Zoom QR Only", fontSize = 11.sp) }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (isDefaultOfficialEasyPaisaCard && showFullEasyPaisaCard) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                            .border(2.dp, activeAccentColor, RoundedCornerShape(14.dp))
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.easypaisa_card_03493895409),
                                            contentDescription = "Official EasyPaisa QR Card - ${settings.onlineAccountTitle} (${settings.easyPaisaNumber})",
                                            contentScale = ContentScale.FillWidth,
                                            modifier = Modifier
                                                .widthIn(max = 260.dp)
                                                .fillMaxWidth()
                                                .testTag("payment_qr_image")
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(215.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                            .border(2.dp, activeAccentColor, RoundedCornerShape(14.dp))
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = paymentQrBitmap.asImageBitmap(),
                                            contentDescription = "Academy Payment QR Code - ${settings.onlineAccountTitle}",
                                            filterQuality = FilterQuality.None,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .testTag("payment_qr_image")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                val payableDisplay = if (challan.remainingBalance > 0.0) challan.remainingBalance else challan.totalPayable
                                Text(
                                    text = when {
                                        matchedFixedQrAmount != null ->
                                            "Scan in EasyPaisa App — Rs. ${formatter.format(matchedFixedQrAmount)} auto-selects for ${settings.onlineAccountTitle} (${settings.easyPaisaNumber})."
                                        challan.discountAmount > 0.0 || challan.fsAssistanceAmount > 0.0 ->
                                            "Discount applied: Account-Only EasyPaisa QR is active. Scan & enter Rs. ${formatter.format(payableDisplay)} for ${settings.onlineAccountTitle}."
                                        payableDisplay > 2000.0 ->
                                            "Amount exceeds Rs. 2,000: Account-Only EasyPaisa QR is active. Scan & enter Rs. ${formatter.format(payableDisplay)} for ${settings.onlineAccountTitle}."
                                        hasValidIban ->
                                            "Scan via EasyPaisa / Raast & enter Rs. ${formatter.format(payableDisplay)} for ${settings.onlineAccountTitle} (${settings.easyPaisaNumber})."
                                        else ->
                                            "Send Rs. ${formatter.format(payableDisplay)} to ${settings.onlineAccountTitle} (${settings.easyPaisaNumber}) and enter your TID below."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(context, "JazzCash Account", settings.jazzCashNumber)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy JazzCash Number (${settings.jazzCashNumber})")
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Box(
                                    modifier = Modifier
                                        .size(190.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(2.dp, Color(0xFF15803D), RoundedCornerShape(12.dp))
                                        .padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = paymentQrBitmap.asImageBitmap(),
                                        contentDescription = "Academy Raast / Challan QR Code",
                                        filterQuality = FilterQuality.None,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("payment_qr_image")
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                val payableJazzDisplay = if (challan.remainingBalance > 0.0) challan.remainingBalance else challan.totalPayable
                                Text(
                                    text = if (matchedFixedQrAmount != null) {
                                        "Registered Raast QR (Rs. ${formatter.format(matchedFixedQrAmount)}) • Pay to ${settings.onlineAccountTitle}"
                                    } else {
                                        "Raast Account QR • Enter Rs. ${formatter.format(payableJazzDisplay)} -> ${settings.onlineAccountTitle}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (settings.paymentInstructions.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = settings.paymentInstructions,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Actions: Print 3-Copy Challan & Verify/Scan QR Photo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val pdfFile = ChallanPdfGenerator.generateThreeCopyChallanPdf(context, challan, settings)
                            ChallanPdfGenerator.printOrOpenPdf(context, pdfFile)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print 3-Copy", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            qrPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verify_qr_photo_btn")
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Verify QR Image", fontSize = 12.sp)
                    }
                }

                if (scanErrorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = scanErrorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                decodedScanResult?.let { info ->
                    Spacer(modifier = Modifier.height(8.dp))
                    ChallanQrScanResultCard(
                        info = info,
                        onClear = { decodedScanResult = null }
                    )
                }

                if (allowSubmitPayment && challan.remainingBalance > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Paid Online? Submit Transaction ID (TID)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it; errorMsg = null },
                            label = { Text("Paid PKR *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.42f)
                        )
                        OutlinedTextField(
                            value = transactionId,
                            onValueChange = { transactionId = it; errorMsg = null },
                            label = { Text("$activeWalletName TID *") },
                            placeholder = { Text("e.g. 08491234567") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("online_tid_input")
                        )
                    }

                    if (errorMsg != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            val amt = amountStr.toDoubleOrNull() ?: 0.0
                            if (amt <= 0.0) {
                                errorMsg = "Enter a valid paid amount."
                                return@Button
                            }
                            if (transactionId.trim().length < 5) {
                                errorMsg = "Please enter the valid $activeWalletName / Bank Transaction ID (TID)."
                                return@Button
                            }
                            val methodLabel = "$activeWalletName ($activeAccountNumber)"
                            onSubmitOnlinePayment(
                                amt,
                                methodLabel,
                                transactionId.trim(),
                                "Online QR transfer via $methodLabel"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_online_tid_btn")
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Submit $activeWalletName Payment", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ChallanQrScanResultCard(
    info: ChallanQrScanInfo,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFDFF3E8),
        border = BorderStroke(1.dp, Color(0xFF0F6841)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("challan_qr_scan_result_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF0F6841), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (info.isStudentChallanQr) "Scanned Challan Student Details" else if (info.isRaastPaymentQr) "Scanned SBP Raast Payment QR" else "Scanned QR Content",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F6841)
                    )
                }
                IconButton(onClick = onClear, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss scan result", tint = Color(0xFF0F6841), modifier = Modifier.size(16.dp))
                }
            }
            if (info.isStudentChallanQr) {
                if (info.studentName.isNotBlank()) {
                    Text(
                        text = "Student Name: ${info.studentName}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF102A20)
                    )
                }
                if (info.guardianName.isNotBlank()) {
                    Text(
                        text = "Father Name: ${info.guardianName}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1E3A2F)
                    )
                }
                if (info.rollNumber.isNotBlank()) {
                    Text(
                        text = "Roll No / Adm #: ${info.rollNumber}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = Color(0xFF0F6841)
                    )
                }
                if (info.challanNumber.isNotBlank() || info.className.isNotBlank()) {
                    Text(
                        text = "Challan #${info.challanNumber} • ${info.className} • ${info.billingPeriod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1E3A2F)
                    )
                }
                val feeSummaryParts = buildList {
                    if (info.monthlyFee.isNotBlank()) add("Monthly: ${info.monthlyFee}")
                    if (info.admissionFee.isNotBlank()) add("Admission: ${info.admissionFee}")
                    if (info.totalPayable.isNotBlank()) add("Payable: ${info.totalPayable}")
                    if (info.amountPaid.isNotBlank()) add("Paid: ${info.amountPaid}")
                }
                if (feeSummaryParts.isNotEmpty()) {
                    Text(
                        text = feeSummaryParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1E3A2F)
                    )
                }
                if (info.remainingDue.isNotBlank() || info.status.isNotBlank() || info.dueDate.isNotBlank()) {
                    Text(
                        text = "Remaining Due: ${info.remainingDue} • Status: ${info.status}" +
                            if (info.dueDate.isNotBlank()) " • Due: ${info.dueDate}" else "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F6841)
                    )
                }
                if (info.academyName.isNotBlank()) {
                    Text(
                        text = "Academy: ${info.academyName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1E3A2F)
                    )
                }
            } else if (info.isRaastPaymentQr) {
                if (info.payTo.isNotBlank()) {
                    Text(
                        text = "Receiver: ${info.payTo}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF102A20)
                    )
                }
                if (info.totalPayable.isNotBlank()) {
                    Text(
                        text = "QR Amount: ${info.totalPayable}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F6841)
                    )
                }
                Text(
                    text = "Valid SBP Raast IBAN: ${info.raastIban}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace),
                    color = Color(0xFF102A20)
                )
                if (info.dueDate.isNotBlank()) {
                    Text(
                        text = "Valid Till: ${info.dueDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1E3A2F)
                    )
                }
            } else {
                Text(
                    text = info.rawPayload,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF102A20)
                )
            }
        }
    }
}

@Composable
fun PublicChallanQrVerifierDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var rawTextInput by remember { mutableStateOf("") }
    var decodedInfo by remember { mutableStateOf<ChallanQrScanInfo?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }

    val qrPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { QrCodeGenerator.decodeQrFromBitmap(it) }
                }
            }.getOrNull()
            if (decoded.isNullOrBlank()) {
                decodedInfo = null
                scanError = "Could not detect a clear Challan QR in this photo. Please crop around the QR code and retry."
            } else {
                scanError = null
                rawTextInput = decoded
                decodedInfo = QrCodeGenerator.parseChallanQrDetails(decoded)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("public_challan_qr_verifier_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Challan QR Fee Verifier",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Instant Student Name, Roll No. & Fee Details",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Verifier")
                    }
                }

                Button(
                    onClick = {
                        qrPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("public_pick_challan_qr_btn")
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Challan QR Screenshot / Photo", fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = rawTextInput,
                    onValueChange = {
                        rawTextInput = it
                        scanError = null
                        decodedInfo = if (it.isNotBlank()) QrCodeGenerator.parseChallanQrDetails(it) else null
                    },
                    label = { Text("Or Paste Scanned Challan QR Text") },
                    placeholder = { Text("Paste text scanned from Student Fee Challan QR...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("public_challan_qr_text_input")
                )

                if (scanError != null) {
                    Text(
                        text = scanError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                decodedInfo?.let { info ->
                    ChallanQrScanResultCard(
                        info = info,
                        onClear = {
                            decodedInfo = null
                            rawTextInput = ""
                        }
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    Toast.makeText(context, "$label copied: $value", Toast.LENGTH_SHORT).show()
}
