package com.example.ui.admin

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.*
import com.example.ui.AcademyViewModel
import com.example.ui.components.AnimatedPillTabRow
import com.example.ui.components.ChallanQrScanResultCard
import com.example.ui.components.ChallanStatusBadge
import com.example.ui.components.EmptyPlaceholderCard
import com.example.ui.components.OnlinePaymentQrDialog
import com.example.ui.components.PortalTabSpec
import com.example.ui.components.PremiumGradientHeroCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.adaptiveAccentInk
import com.example.ui.theme.adaptiveSuccessBg
import com.example.ui.theme.adaptiveSuccessFg
import com.example.util.ChallanPdfGenerator
import com.example.util.ChallanQrScanInfo
import com.example.util.QrCodeGenerator
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeeChallanManagementScreen(
    viewModel: AcademyViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val challans by viewModel.challans.collectAsState(initial = emptyList())
    val payments by viewModel.payments.collectAsState(initial = emptyList())
    val students by viewModel.activeStudents.collectAsState(initial = emptyList())
    val classes by viewModel.classes.collectAsState(initial = emptyList())
    val settings by viewModel.academySettings.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ChallanStatus?>(null) }

    var showBulkDialog by remember { mutableStateOf(false) }
    var showSingleDialog by remember { mutableStateOf(false) }
    var showPaymentSettingsDialog by remember { mutableStateOf(false) }
    var scannedQrInfo by remember { mutableStateOf<ChallanQrScanInfo?>(null) }
    var scanQrError by remember { mutableStateOf<String?>(null) }

    val qrVerifyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { QrCodeGenerator.decodeQrFromBitmap(it) }
                }
            }.getOrNull()
            if (decoded.isNullOrBlank()) {
                scannedQrInfo = null
                scanQrError = "Could not detect a QR code in the selected image. Try zooming or cropping to the QR square."
            } else {
                scanQrError = null
                scannedQrInfo = QrCodeGenerator.parseChallanQrDetails(decoded)
            }
        }
    }

    var challanToPay by remember { mutableStateOf<FeeChallan?>(null) }
    var challanForQrModal by remember { mutableStateOf<FeeChallan?>(null) }
    var editingChallan by remember { mutableStateOf<FeeChallan?>(null) }
    var deletingChallan by remember { mutableStateOf<FeeChallan?>(null) }
    var editingPayment by remember { mutableStateOf<FeePayment?>(null) }
    var deletingPayment by remember { mutableStateOf<FeePayment?>(null) }

    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    val filteredChallans = remember(challans, searchQuery, statusFilter) {
        challans.filter { ch ->
            val matchQuery = ch.studentName.contains(searchQuery, ignoreCase = true) ||
                    ch.challanNumber.contains(searchQuery, ignoreCase = true) ||
                    ch.admissionNumber.contains(searchQuery, ignoreCase = true)
            val matchStatus = statusFilter == null || ch.status == statusFilter
            matchQuery && matchStatus
        }
    }

    val filteredPayments = remember(payments, searchQuery) {
        payments.filter { p ->
            p.studentName.contains(searchQuery, ignoreCase = true) ||
                    p.challanNumber.contains(searchQuery, ignoreCase = true) ||
                    p.receiptNumber.contains(searchQuery, ignoreCase = true)
        }
    }

    val totalBilled = remember(challans) { challans.sumOf { it.totalPayable } }
    val totalCollected = remember(challans) { challans.sumOf { it.amountPaid } }
    val totalOutstanding = remember(challans) { challans.sumOf { it.remainingBalance } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (selectedTab == 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallFloatingActionButton(
                        onClick = { showSingleDialog = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Individual Challan")
                    }
                    ExtendedFloatingActionButton(
                        onClick = { showBulkDialog = true },
                        icon = { Icon(Icons.Default.AutoMode, contentDescription = null) },
                        text = { Text("Generate Challans") },
                        modifier = Modifier.testTag("bulk_challan_fab")
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Luxury Financial Summary Banner
            PremiumGradientHeroCard(cornerRadius = 18.dp) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Total Billed",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                "Rs. ${formatter.format(totalBilled)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                "Collected",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                "Rs. ${formatter.format(totalCollected)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = GoldChampagne
                                )
                            )
                        }
                        Column {
                            Text(
                                "Outstanding",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                "Rs. ${formatter.format(totalOutstanding)}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFCA5A5)
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "JazzCash: ${settings.jazzCashNumber} • EasyPaisa: ${settings.easyPaisaNumber}" +
                            if (settings.bankName.isNotBlank() && settings.bankAccountNumber.isNotBlank()) " • ${settings.bankName}" else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPaymentSettingsDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("challan_edit_payment_settings_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Payment Setup", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                qrVerifyLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("challan_verify_qr_btn")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Scan QR Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (scanQrError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = scanQrError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            scannedQrInfo?.let { info ->
                Spacer(modifier = Modifier.height(8.dp))
                ChallanQrScanResultCard(
                    info = info,
                    onClear = { scannedQrInfo = null }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedPillTabRow(
                tabs = listOf(
                    PortalTabSpec(
                        label = "Fee Challans",
                        icon = Icons.Default.ReceiptLong,
                        testTag = "admin_tab_fee_challans",
                        badgeCount = challans.size
                    ),
                    PortalTabSpec(
                        label = "Payment Receipts",
                        icon = Icons.Default.Payments,
                        testTag = "admin_tab_fee_receipts",
                        badgeCount = payments.size
                    )
                ),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("challan_search_input"),
                placeholder = {
                    Text(
                        if (selectedTab == 0) "Search challan #, student name, admission #..."
                        else "Search receipt #, TID, student name..."
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All (${challans.size})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == ChallanStatus.UNPAID,
                            onClick = { statusFilter = if (statusFilter == ChallanStatus.UNPAID) null else ChallanStatus.UNPAID },
                            label = { Text("Unpaid") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == ChallanStatus.PARTIALLY_PAID,
                            onClick = { statusFilter = if (statusFilter == ChallanStatus.PARTIALLY_PAID) null else ChallanStatus.PARTIALLY_PAID },
                            label = { Text("Partial") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = statusFilter == ChallanStatus.PAID,
                            onClick = { statusFilter = if (statusFilter == ChallanStatus.PAID) null else ChallanStatus.PAID },
                            label = { Text("Paid") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (filteredChallans.isEmpty()) {
                    EmptyPlaceholderCard(
                        title = "No fee challans found",
                        subtitle = "Tap 'Generate Challans' to issue monthly billing with JazzCash & EasyPaisa QR codes.",
                        icon = Icons.Default.ReceiptLong
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredChallans, key = { it.id }) { challan ->
                            val studentPhone = remember(students, challan.studentId) {
                                students.firstOrNull { it.id == challan.studentId }?.contactNumber.orEmpty()
                            }
                            ChallanCardItem(
                                challan = challan,
                                guardianPhone = studentPhone,
                                academyName = settings.academyName,
                                onQrClick = { challanForQrModal = challan },
                                onPayClick = { challanToPay = challan },
                                onPdfClick = {
                                    val file = ChallanPdfGenerator.generateThreeCopyChallanPdf(
                                        context,
                                        challan,
                                        settings
                                    )
                                    ChallanPdfGenerator.printOrOpenPdf(context, file)
                                },
                                onEditClick = { editingChallan = challan },
                                onDeleteClick = { deletingChallan = challan }
                            )
                        }
                    }
                }
            } else {
                if (filteredPayments.isEmpty()) {
                    EmptyPlaceholderCard(
                        title = "No payment receipts found",
                        subtitle = "Recorded fee payments and online QR payments appear here.",
                        icon = Icons.Default.Payments
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredPayments, key = { it.id }) { payment ->
                            PaymentReceiptCardItem(
                                payment = payment,
                                onPrintReceiptClick = {
                                    val linkedChallan = challans.firstOrNull { it.id == payment.challanId }
                                    val file = ChallanPdfGenerator.generatePaymentReceiptPdf(
                                        context = context,
                                        payment = payment,
                                        challan = linkedChallan,
                                        settings = settings
                                    )
                                    ChallanPdfGenerator.printOrOpenPdf(context, file)
                                },
                                onEditClick = { editingPayment = payment },
                                onDeleteClick = { deletingPayment = payment }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBulkDialog) {
        BulkChallanDialog(
            classes = classes,
            settings = settings,
            onDismiss = { showBulkDialog = false },
            onGenerate = { classId, month, year, dueDate ->
                viewModel.generateBulkChallans(classId, month, year, dueDate) {
                    showBulkDialog = false
                }
            }
        )
    }

    if (showPaymentSettingsDialog) {
        AcademyPaymentSettingsDialog(
            initialSettings = settings,
            onDismiss = { showPaymentSettingsDialog = false },
            onSave = { updated, onDone ->
                viewModel.saveAcademySettings(updated, onDone)
            }
        )
    }

    if (showSingleDialog) {
        SingleChallanDialog(
            students = students,
            defaultAdmissionFee = settings.defaultAdmissionFee,
            onDismiss = { showSingleDialog = false },
            onGenerateWithAdmission = { studentId, month, year, dueDate, additional, discount, admissionFee ->
                viewModel.generateChallan(
                    studentId = studentId,
                    billingMonth = month,
                    billingYear = year,
                    dueDate = dueDate,
                    additionalCharges = additional,
                    manualDiscount = discount,
                    admissionFee = admissionFee
                ) {
                    showSingleDialog = false
                }
            }
        )
    }

    challanToPay?.let { ch ->
        RecordPaymentDialog(
            challan = ch,
            settings = settings,
            onDismiss = { challanToPay = null },
            onConfirm = { amount, method, tid, remarks ->
                viewModel.recordPayment(ch.id, amount, method, remarks, tid) {
                    challanToPay = null
                }
            }
        )
    }

    challanForQrModal?.let { ch ->
        OnlinePaymentQrDialog(
            challan = ch,
            settings = settings,
            allowSubmitPayment = true,
            onDismiss = { challanForQrModal = null },
            onSubmitOnlinePayment = { amount, method, tid, remarks ->
                viewModel.recordPayment(ch.id, amount, method, remarks, tid) {
                    challanForQrModal = null
                }
            }
        )
    }

    editingChallan?.let { ch ->
        EditChallanDialog(
            challan = ch,
            onDismiss = { editingChallan = null },
            onSave = { updated ->
                viewModel.updateChallanDetails(updated) {
                    editingChallan = null
                }
            }
        )
    }

    deletingChallan?.let { ch ->
        AlertDialog(
            onDismissRequest = { deletingChallan = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Delete Fee Challan?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Delete Challan #${ch.challanNumber} for ${ch.studentName} (${ch.billingMonth} ${ch.billingYear}) and any linked payment receipts?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteChallan(ch.id)
                        deletingChallan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_delete_challan_btn")
                ) {
                    Text("Delete Challan")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingChallan = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    editingPayment?.let { pay ->
        EditPaymentDialog(
            payment = pay,
            settings = settings,
            onDismiss = { editingPayment = null },
            onSave = { updated ->
                viewModel.updatePaymentDetails(updated) {
                    editingPayment = null
                }
            }
        )
    }

    deletingPayment?.let { pay ->
        AlertDialog(
            onDismissRequest = { deletingPayment = null },
            icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
            title = { Text("Remove Payment Receipt?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove Receipt ${pay.receiptNumber} (Rs. ${pay.amount.toInt()}) for ${pay.studentName}? The linked Challan #${pay.challanNumber} balance will automatically recalculate."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePayment(pay.id)
                        deletingPayment = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("confirm_delete_payment_btn")
                ) {
                    Text("Remove Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPayment = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ChallanCardItem(
    challan: FeeChallan,
    guardianPhone: String = "",
    academyName: String = "Hafiz Quran Academy",
    onQrClick: () -> Unit,
    onPayClick: () -> Unit,
    onPdfClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = challan.studentName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (challan.guardianName.isNotBlank()) {
                        Text(
                            text = "Father: ${challan.guardianName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Roll No: ${challan.admissionNumber} • #${challan.challanNumber} • ${challan.billingMonth} ${challan.billingYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChallanStatusBadge(challan.status)
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            val isDark = LocalIsDarkTheme.current
            val dueInk = adaptiveAccentInk(isDark, Color(0xFFC62828), Color(0xFFFCA5A5))
            val paidInk = adaptiveAccentInk(isDark, Color(0xFF15803D), Color(0xFF6EE7B7))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Due Date: ${challan.dueDate}", style = MaterialTheme.typography.bodySmall, color = dueInk)
                    if (challan.admissionFee > 0) {
                        Text(
                            "Adm Fee: Rs. ${formatter.format(challan.admissionFee)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (challan.fsAssistanceAmount > 0) {
                        Text(
                            "FS Sabilillah: -Rs. ${formatter.format(challan.fsAssistanceAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (challan.transactionRef.isNotBlank()) {
                        Text(
                            "Ref: ${challan.transactionRef} (${challan.paymentMethod})",
                            style = MaterialTheme.typography.bodySmall,
                            color = paidInk
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Payable: Rs. ${formatter.format(challan.totalPayable)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (challan.remainingBalance > 0) {
                        Text(
                            text = "Due: Rs. ${formatter.format(challan.remainingBalance)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = dueInk)
                        )
                    } else {
                        Text(
                            text = "Fully Paid",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = paidInk)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("edit_challan_${challan.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Challan",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_challan_${challan.id}")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete Challan",
                            tint = Color(0xFFDC2626)
                        )
                    }
                    IconButton(
                        onClick = {
                            val cleanDigits = guardianPhone.filter { it.isDigit() }
                            val waPhone = when {
                                cleanDigits.startsWith("03") && cleanDigits.length >= 11 -> "92" + cleanDigits.drop(1)
                                cleanDigits.isNotBlank() -> cleanDigits
                                else -> ""
                            }
                            val msg = buildString {
                                append("Assalam-o-Alaikum, Fee Reminder from $academyName.\n")
                                append("Student: ${challan.studentName} (Roll No: ${challan.admissionNumber})\n")
                                if (challan.guardianName.isNotBlank()) append("Father: ${challan.guardianName}\n")
                                append("Challan #${challan.challanNumber} (${challan.billingMonth} ${challan.billingYear})\n")
                                append("Remaining Due: Rs. ${formatter.format(challan.remainingBalance)} • Due Date: ${challan.dueDate}.\n")
                                append("JazakAllah Khair.")
                            }
                            val url = if (waPhone.isNotBlank()) {
                                "https://wa.me/$waPhone?text=${Uri.encode(msg)}"
                            } else {
                                "https://wa.me/?text=${Uri.encode(msg)}"
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }.onFailure {
                                Toast.makeText(context, "Unable to open WhatsApp", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("whatsapp_challan_${challan.id}")
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "WhatsApp Fee Reminder",
                            tint = Color(0xFF16A34A)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onQrClick,
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("QR", fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onPdfClick,
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontSize = 11.sp)
                    }

                    if (challan.remainingBalance > 0) {
                        Button(
                            onClick = onPayClick,
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pay", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentReceiptCardItem(
    payment: FeePayment,
    onPrintReceiptClick: (() -> Unit)? = null,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        payment.studentName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Receipt / TID: ${payment.receiptNumber}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                val isDark = LocalIsDarkTheme.current
                StatusBadge(
                    "Rs. ${formatter.format(payment.amount)}",
                    adaptiveSuccessBg(isDark),
                    adaptiveSuccessFg(isDark)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Text("Challan #${payment.challanNumber} • ${payment.paymentDate}", style = MaterialTheme.typography.bodySmall)
            Text("Method: ${payment.paymentMethod} • By: ${payment.receivedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (payment.remarks.isNotBlank()) {
                Text("Remarks: ${payment.remarks}", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                if (onPrintReceiptClick != null) {
                    OutlinedButton(
                        onClick = onPrintReceiptClick,
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("print_receipt_${payment.id}"),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Receipt PDF", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Receipt PDF", fontSize = 11.sp)
                    }
                }
                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("edit_payment_${payment.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Payment", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("delete_payment_${payment.id}"),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Payment", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", fontSize = 12.sp)
                }
            }
        }
    }
}
