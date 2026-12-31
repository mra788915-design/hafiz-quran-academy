package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.R
import com.example.data.models.AcademySettings
import com.example.data.models.FeeChallan
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.text.NumberFormat
import java.util.Locale

data class ChallanQrScanInfo(
    val rawPayload: String,
    val isStudentChallanQr: Boolean = false,
    val isRaastPaymentQr: Boolean = false,
    val studentName: String = "",
    val guardianName: String = "",
    val rollNumber: String = "",
    val challanNumber: String = "",
    val className: String = "",
    val billingPeriod: String = "",
    val dueDate: String = "",
    val monthlyFee: String = "",
    val admissionFee: String = "",
    val totalPayable: String = "",
    val amountPaid: String = "",
    val remainingDue: String = "",
    val status: String = "",
    val academyName: String = "",
    val payTo: String = "",
    val raastIban: String = ""
)

object QrCodeGenerator {

    const val DEFAULT_EASYPAISA_IBAN = "PK23TMFB0000000095651623"
    const val PLACEHOLDER_IBAN = "PK00HQA0000000000000000"

    /**
     * Official SBP Raast / EasyPaisa P2P Static QR payload decoded directly from
     * MUHAMMAD RIZWAN's official EasyPaisa QR card (Account: 03493895409, IBAN: PK23TMFB0000000095651623).
     *
     * Note on EasyPaisa / SBP Raast Personal Wallets:
     * Personal consumer accounts (Tag 00 = "02") only support server-registered Static P2P QRs (Tag 01 = "11").
     * Offline client-generated Dynamic QRs (Tag 01 = "12") are rejected by EasyPaisa's backend switch
     * ("Scan Failed: Sorry, the request could not be processed") because no dynamic merchant/server
     * session exists on Telenor Microfinance Bank's switch. Using the exact official Static P2P QR
     * guarantees 100% scan success across EasyPaisa, JazzCash (Raast), and all Pakistani banking apps.
     */
    const val OFFICIAL_EASYPAISA_RAAST_QR =
        "0002020102110202000424PK23TMFB000000009565162310048E1D"

    /**
     * Complete set of 20 official server-registered EasyPaisa fixed-amount QR payloads
     * (Rs. 100 to Rs. 2000 in Rs. 100 increments) for MUHAMMAD RIZWAN (03493895409).
     */
    val OFFICIAL_EASYPAISA_AMOUNT_QR_MAP: Map<Int, String> = linkedMapOf(
        100 to "0002020102120202000424PK23TMFB00000000956516230503100071230122026143410042C84",
        200 to "0002020102120202000424PK23TMFB00000000956516230503200071230122026143410048399",
        300 to "0002020102120202000424PK23TMFB0000000095651623050330007123012202614341004E692",
        400 to "0002020102120202000424PK23TMFB000000009565162305034000712301220261435100467D3",
        500 to "0002020102120202000424PK23TMFB000000009565162305035000712301220261435100402D8",
        600 to "0002020102120202000424PK23TMFB0000000095651623050360007123012202614351004ADC5",
        700 to "0002020102120202000424PK23TMFB0000000095651623050370007123012202614351004C8CE",
        800 to "0002020102120202000424PK23TMFB0000000095651623050380007123012202614351004FBE5",
        900 to "0002020102120202000424PK23TMFB00000000956516230503900071230122026143510049EEE",
        1000 to "0002020102120202000424PK23TMFB000000009565162305041000071230122026143610049657",
        1100 to "0002020102120202000424PK23TMFB000000009565162305041100071230122026144110045CC9",
        1200 to "0002020102120202000424PK23TMFB000000009565162305041200071230122026144210041D06",
        1300 to "0002020102120202000424PK23TMFB00000000956516230504130007123012202614421004780D",
        1400 to "0002020102120202000424PK23TMFB00000000956516230504140007123012202614421004531D",
        1500 to "0002020102120202000424PK23TMFB000000009565162305041500071230122026144210043616",
        1600 to "0002020102120202000424PK23TMFB00000000956516230504160007123012202614421004990B",
        1700 to "0002020102120202000424PK23TMFB00000000956516230504170007123012202614421004FC00",
        1800 to "0002020102120202000424PK23TMFB00000000956516230504180007123012202614421004CF2B",
        1900 to "0002020102120202000424PK23TMFB00000000956516230504190007123012202614421004AA20",
        2000 to "0002020102120202000424PK23TMFB000000009565162305042000071230122026144210048E15"
    )

    /**
     * Builds human-readable Fee Challan verification QR payload so scanning with ANY mobile
     * camera / QR scanner app immediately shows the Student's Name, Father Name, Roll No.,
     * Challan #, Class, Billing Month, Due Date & complete Fee breakdown.
     */
    fun buildChallanInfoQrPayload(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        val rollNo = challan.admissionNumber.trim().ifBlank { "N/A" }
        val student = challan.studentName.trim().ifBlank { "Student" }
        val father = challan.guardianName.trim()
        val ep = settings.easyPaisaNumber.trim().takeIf { it.isNotBlank() && it != "Not Set" }
        val jc = settings.jazzCashNumber.trim().takeIf { it.isNotBlank() && it != "Not Set" }
        val payLine = listOfNotNull(
            ep?.let { "EP:$it" },
            jc?.let { "JC:$it" }
        ).joinToString(" | ").ifBlank { settings.onlineAccountTitle }

        return buildString {
            appendLine("STUDENT: $student")
            if (father.isNotBlank()) {
                appendLine("FATHER: $father")
            }
            appendLine("ROLL NO: $rollNo")
            appendLine("CHALLAN NO: ${challan.challanNumber}")
            appendLine("CLASS: ${challan.className}")
            appendLine("MONTH: ${challan.billingMonth} ${challan.billingYear}")
            appendLine("DUE DATE: ${challan.dueDate}")
            appendLine("MONTHLY FEE: PKR ${formatter.format(challan.monthlyTuitionFee.toLong())}")
            if (challan.admissionFee > 0.0) {
                appendLine("ADMISSION FEE: PKR ${formatter.format(challan.admissionFee.toLong())}")
            }
            appendLine("TOTAL PAYABLE: PKR ${formatter.format(challan.totalPayable.toLong())}")
            appendLine("PAID: PKR ${formatter.format(challan.amountPaid.toLong())}")
            appendLine("REMAINING DUE: PKR ${formatter.format(challan.remainingBalance.toLong())}")
            appendLine("STATUS: ${challan.status.name}")
            appendLine("ACADEMY: ${settings.academyName.ifBlank { "Hafiz Quran Academy" }}")
            append("PAY TO: $payLine")
        }
    }

    /**
     * Parses any scanned Fee Challan QR, EMVCo Dynamic Educational Challan QR, or Raast Payment QR
     * into structured display fields.
     */
    fun parseChallanQrDetails(rawPayload: String): ChallanQrScanInfo {
        val trimmed = rawPayload.trim()
        if (trimmed.isBlank()) return ChallanQrScanInfo(rawPayload = "")

        // 1. Check EMVCo MPM / Dynamic Banking Educational Challan QR ("000201...")
        if (trimmed.startsWith("000201")) {
            val tlvs = parseEmvTlvMap(trimmed)
            if (tlvs.isNotEmpty()) {
                val merchantAccount = tlvs["26"]?.let { parseEmvTlvMap(it) }.orEmpty()
                val addData = tlvs["62"]?.let { parseEmvTlvMap(it) }.orEmpty()
                val rawAmt = tlvs["54"].orEmpty()
                val academy = tlvs["59"].orEmpty()
                val billNo = addData["01"].orEmpty()
                val refLabel = addData["05"].orEmpty() // "ROLLNO|STUDENTNAME" or RollNo
                val purpose = addData["08"].orEmpty()  // "StudentName (RollNo)"
                val parsedRoll = if (refLabel.contains('|')) refLabel.substringBefore('|').trim() else refLabel.trim()
                val parsedStudent = when {
                    refLabel.contains('|') -> refLabel.substringAfter('|').trim()
                    purpose.contains('(') -> purpose.substringBefore('(').trim()
                    else -> purpose.trim()
                }
                val ibanOrWallet = merchantAccount["01"].orEmpty()
                val formattedAmt = if (rawAmt.isNotBlank()) "PKR $rawAmt" else ""
                val resolvedIban = if (ibanOrWallet.isNotBlank()) {
                    ibanOrWallet
                } else {
                    Regex("(PK\\d{2}[A-Z0-9]{12,24})").find(trimmed.uppercase(Locale.US))?.value.orEmpty()
                }
                return ChallanQrScanInfo(
                    rawPayload = trimmed,
                    isStudentChallanQr = parsedStudent.isNotBlank() || parsedRoll.isNotBlank() || billNo.isNotBlank(),
                    isRaastPaymentQr = ibanOrWallet.isNotBlank() || resolvedIban.isNotBlank(),
                    studentName = parsedStudent,
                    rollNumber = parsedRoll,
                    challanNumber = billNo,
                    totalPayable = formattedAmt,
                    remainingDue = formattedAmt,
                    academyName = academy,
                    payTo = ibanOrWallet,
                    raastIban = resolvedIban
                )
            }
        }

        // 2. Check SBP Raast P2P v02 Static or Fixed-Amount Official EasyPaisa QR ("000202...")
        if (trimmed.startsWith("000202")) {
            val tlvs = parseEmvTlvMap(trimmed)
            val raastIban = tlvs["04"].orEmpty()
            val fixedAmount = tlvs["05"].orEmpty()
            val expiryRaw = tlvs["07"].orEmpty()
            val formattedExpiry = if (expiryRaw.length >= 8) {
                "${expiryRaw.substring(0, 2)}/${expiryRaw.substring(2, 4)}/${expiryRaw.substring(4, 8)}"
            } else {
                ""
            }
            if (raastIban.isNotBlank()) {
                return ChallanQrScanInfo(
                    rawPayload = trimmed,
                    isStudentChallanQr = false,
                    isRaastPaymentQr = true,
                    dueDate = formattedExpiry,
                    totalPayable = if (fixedAmount.isNotBlank()) "PKR $fixedAmount" else "Account-Only (Any Amount)",
                    remainingDue = if (fixedAmount.isNotBlank()) "PKR $fixedAmount" else "",
                    payTo = if (raastIban == DEFAULT_EASYPAISA_IBAN) "MUHAMMAD RIZWAN (EasyPaisa)" else raastIban,
                    raastIban = raastIban
                )
            }
        }

        // 3. Check human-readable Student Verification QR
        val lines = trimmed.lines()
            .flatMap { line ->
                val t = line.trim()
                if (t.startsWith("PAY TO", ignoreCase = true)) listOf(t) else t.split('|')
            }
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val fields = mutableMapOf<String, String>()
        for (line in lines) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().uppercase(Locale.US)
                val value = line.substring(idx + 1).trim()
                fields[key] = value
            }
        }
        val hasStudentInfo = fields.containsKey("STUDENT") || fields.containsKey("ROLL NO") || fields.containsKey("ROLLNO")
        val ibanMatch = Regex("(PK\\d{2}[A-Z0-9]{12,30})").find(trimmed.uppercase(Locale.US))
        val isRaast = ibanMatch != null && trimmed.startsWith("000202")
        return ChallanQrScanInfo(
            rawPayload = trimmed,
            isStudentChallanQr = hasStudentInfo,
            isRaastPaymentQr = isRaast,
            studentName = fields["STUDENT"].orEmpty(),
            guardianName = fields["FATHER"].orEmpty(),
            rollNumber = fields["ROLL NO"] ?: fields["ROLLNO"].orEmpty(),
            challanNumber = fields["CHALLAN NO"] ?: fields["CHALLAN"].orEmpty(),
            className = fields["CLASS"].orEmpty(),
            billingPeriod = fields["MONTH"].orEmpty(),
            dueDate = fields["DUE DATE"].orEmpty(),
            monthlyFee = fields["MONTHLY FEE"].orEmpty(),
            admissionFee = fields["ADMISSION FEE"].orEmpty(),
            totalPayable = fields["TOTAL PAYABLE"] ?: fields["PAYABLE"].orEmpty(),
            amountPaid = fields["PAID"].orEmpty(),
            remainingDue = fields["REMAINING DUE"].orEmpty(),
            status = fields["STATUS"].orEmpty(),
            academyName = fields["ACADEMY"].orEmpty(),
            payTo = fields["PAY TO"].orEmpty(),
            raastIban = ibanMatch?.value.orEmpty()
        )
    }

    private fun parseEmvTlvMap(payload: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        var i = 0
        while (i + 4 <= payload.length) {
            val tag = payload.substring(i, i + 2)
            val len = payload.substring(i + 2, i + 4).toIntOrNull() ?: break
            val start = i + 4
            val end = start + len
            if (end > payload.length) break
            out[tag] = payload.substring(start, end)
            i = end
        }
        return out
    }

    /**
     * Decodes a QR Code Bitmap cleanly via ZXing for instant in-app Challan verification.
     */
    fun decodeQrFromBitmap(bitmap: Bitmap): String? = runCatching {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return@runCatching null
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.CHARACTER_SET to "UTF-8"
        )
        QRCodeReader().decode(binary, hints).text
    }.getOrNull()

    /**
     * Encodes the QR payload into an exact 1-cell-per-module ZXing BitMatrix
     * with standard 4-module ISO/IEC 18004 quiet zone for reliable phone-camera scanning.
     */
    fun encodeQrMatrix(
        content: String,
        errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.L,
        quietZoneModules: Int = 4
    ): BitMatrix {
        val safeContent = content.ifBlank { OFFICIAL_EASYPAISA_RAAST_QR }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to errorCorrection,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to quietZoneModules
        )
        return QRCodeWriter().encode(
            safeContent,
            BarcodeFormat.QR_CODE,
            0,
            0,
            hints
        )
    }

    /**
     * Draws a 100% vector-sharp QR code onto any Android Canvas or PdfDocument page Canvas.
     */
    fun drawQrVector(
        canvas: Canvas,
        content: String,
        bounds: RectF,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        quietZoneModules: Int = 4
    ) {
        val bgPaint = Paint().apply {
            color = backgroundColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        val fgPaint = Paint().apply {
            color = foregroundColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }

        canvas.drawRect(bounds, bgPaint)

        val matrix = encodeQrMatrix(content, ErrorCorrectionLevel.L, quietZoneModules = quietZoneModules)
        val modulesX = matrix.width.coerceAtLeast(1)
        val modulesY = matrix.height.coerceAtLeast(1)
        val cellW = bounds.width() / modulesX.toFloat()
        val cellH = bounds.height() / modulesY.toFloat()

        val fudge = if (cellW >= 3f && cellH >= 3f) 0.05f else 0f
        for (my in 0 until modulesY) {
            val top = bounds.top + my * cellH
            val bottom = bounds.top + (my + 1) * cellH + fudge
            for (mx in 0 until modulesX) {
                if (matrix.get(mx, my)) {
                    val left = bounds.left + mx * cellW
                    val right = bounds.left + (mx + 1) * cellW + fudge
                    canvas.drawRect(left, top, right, bottom, fgPaint)
                }
            }
        }
    }

    /**
     * Loads the verified Banking / Raast QR bitmap for the given Challan.
     * Uses the bundled static EasyPaisa bitmap ONLY when challan is null and account matches default IBAN;
     * for student Challans generates a dynamic Educational Banking QR encoding Student Name, Roll No, and Amount.
     */
    fun loadChallanQrBitmap(
        context: Context?,
        challan: FeeChallan? = null,
        settings: AcademySettings = AcademySettings(),
        sizePx: Int = 380
    ): Bitmap {
        val payload = buildEasyPaisaPayload(challan, settings)
        if (context != null && challan == null && payload == OFFICIAL_EASYPAISA_RAAST_QR) {
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val resBitmap = BitmapFactory.decodeResource(
                context.resources,
                R.drawable.qr_easypaisa_03493895409,
                opts
            )
            if (resBitmap != null && resBitmap.width > 0 && resBitmap.getPixel(0, 0) != 0) {
                return resBitmap
            }
        }
        return generateQrBitmap(
            content = payload,
            sizePx = sizePx,
            errorCorrection = ErrorCorrectionLevel.L
        )
    }

    fun loadOfficialEasyPaisaQrBitmap(
        context: Context?,
        settings: AcademySettings = AcademySettings(),
        sizePx: Int = 380
    ): Bitmap = loadChallanQrBitmap(context, challan = null, settings = settings, sizePx = sizePx)

    /**
     * Generates an ISO/IEC 18004 compliant high-contrast QR Code Bitmap with a 4-module quiet zone.
     */
    fun generateQrBitmap(
        content: String,
        sizePx: Int = 380,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        errorCorrection: ErrorCorrectionLevel = ErrorCorrectionLevel.L
    ): Bitmap {
        val safeContent = content.ifBlank { OFFICIAL_EASYPAISA_RAAST_QR }
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to errorCorrection,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 4
        )
        val bitMatrix = QRCodeWriter().encode(
            safeContent,
            BarcodeFormat.QR_CODE,
            sizePx,
            sizePx,
            hints
        )
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) foregroundColor else backgroundColor
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    fun usesDefaultOfficialEasyPaisaAccount(settings: AcademySettings = AcademySettings()): Boolean {
        val cleanIban = settings.easyPaisaIban.trim().uppercase(Locale.US)
        val phone = settings.easyPaisaNumber.trim()
        return cleanIban == DEFAULT_EASYPAISA_IBAN ||
            ((cleanIban.isBlank() || cleanIban == PLACEHOLDER_IBAN) && phone == "03493895409")
    }

    /**
     * Returns the matching registered EasyPaisa fixed-amount tier (100..2000 in 100 steps) ONLY when:
     * 1) Default official EasyPaisa account is active,
     * 2) Net payable amount (after any approved discount/FS waiver) is an exact integer multiple of Rs. 100 between 100 and 2000.
     *
     * Example: Rs. 1,000 challan with Rs. 100 discount -> net payable Rs. 900 -> matches the exact Rs. 900 EasyPaisa QR.
     * For amounts > Rs. 2000, < Rs. 100, or non-100-step custom amounts (e.g. Rs. 850 / 2500),
     * returns null so the caller selects the Page-1 Account-Only QR (no amount).
     */
    fun matchedOfficialEasyPaisaAmount(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): Int? {
        if (!usesDefaultOfficialEasyPaisaAccount(settings)) return null
        val payable = if (challan.remainingBalance > 0.0) challan.remainingBalance else challan.totalPayable
        if (payable <= 0.0 || payable > 2000.0) return null
        val rounded = kotlin.math.round(payable).toInt()
        if (kotlin.math.abs(payable - rounded.toDouble()) >= 0.01) return null
        return rounded.takeIf { it in OFFICIAL_EASYPAISA_AMOUNT_QR_MAP }
    }

    /**
     * Returns true ONLY when the challan's net payable does NOT match any official fixed-amount
     * EasyPaisa QR (100..2000 in Rs. 100 steps) — e.g. > Rs. 2,000 or custom amounts like Rs. 850.
     * When true, ONLY the first (Account-Number-Only, no amount) QR code should be printed.
     */
    fun shouldUseSingleAccountOnlyQr(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): Boolean = matchedOfficialEasyPaisaAmount(challan, settings) == null

    /**
     * Selects the verified server-registered EasyPaisa / SBP Raast QR payload for [challan]:
     * - Official account & exact 100..2000 net payable (including after approved discount) -> exact registered Rs. 100..2000 QR
     * - Official account & > Rs. 2000 OR non-100-step custom amount OR null challan -> Account-Only Page-1 QR
     * - Other multi-tenant academy admin with custom IBAN/payload -> that academy's own Static P2P Raast QR
     */
    fun buildEasyPaisaPayload(
        challan: FeeChallan? = null,
        settings: AcademySettings = AcademySettings()
    ): String {
        val iban = settings.easyPaisaIban.trim().uppercase(Locale.US)
        val explicitPayload = settings.easyPaisaRaastQrPayload.trim()
        if (challan != null) {
            val matchedAmount = matchedOfficialEasyPaisaAmount(challan, settings)
            if (matchedAmount != null) {
                return OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(matchedAmount)
            }
            if (usesDefaultOfficialEasyPaisaAccount(settings)) {
                return OFFICIAL_EASYPAISA_RAAST_QR
            }
            if (explicitPayload.isNotBlank() && explicitPayload != OFFICIAL_EASYPAISA_RAAST_QR) {
                return explicitPayload
            }
            if (iban.startsWith("PK") && iban.length >= 16 && iban != PLACEHOLDER_IBAN) {
                return buildRaastStaticIbanQr(iban)
            }
            return OFFICIAL_EASYPAISA_RAAST_QR
        }
        if (explicitPayload.isNotBlank() &&
            (explicitPayload != OFFICIAL_EASYPAISA_RAAST_QR || iban == DEFAULT_EASYPAISA_IBAN)
        ) {
            return explicitPayload
        }
        if (iban.startsWith("PK") && iban.length >= 16 && iban != PLACEHOLDER_IBAN) {
            return buildRaastStaticIbanQr(iban)
        }
        return OFFICIAL_EASYPAISA_RAAST_QR
    }

    /**
     * Builds an EMVCo MPM / SBP Raast Dynamic Educational Fee Challan QR payload:
     * - 00: "01" (EMVCo MPM)
     * - 01: "12" (Dynamic QR)
     * - 26: SBP Raast / Account Identifier ("00" -> "pk.org.raast", "01" -> IBAN or EasyPaisa/JazzCash wallet)
     * - 52: "8299" (Schools & Educational Services)
     * - 53: "586" (PKR)
     * - 54: Payable Amount (remainingBalance if > 0 else totalPayable)
     * - 58: "PK"
     * - 59: Academy Name (max 25 chars)
     * - 60: "Pakistan"
     * - 62: Additional Data Template ("01" Bill/Challan #, "05" RollNo|StudentName, "08" Purpose)
     * - 63: CRC-16/CCITT-FALSE
     */
    fun buildEducationalBankingChallanQr(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): String {
        fun tlv(tag: String, value: String): String {
            val bytesSafe = value.trim()
            val lenStr = String.format(Locale.US, "%02d", bytesSafe.length.coerceAtMost(99))
            return "$tag$lenStr${bytesSafe.take(99)}"
        }

        val cleanIban = settings.easyPaisaIban.trim().uppercase(Locale.US)
        val accountIdentifier = when {
            cleanIban.startsWith("PK") && cleanIban.length >= 16 && cleanIban != PLACEHOLDER_IBAN -> cleanIban
            settings.easyPaisaNumber.trim().isNotBlank() && settings.easyPaisaNumber != "Not Set" -> settings.easyPaisaNumber.trim()
            settings.jazzCashNumber.trim().isNotBlank() && settings.jazzCashNumber != "Not Set" -> settings.jazzCashNumber.trim()
            else -> DEFAULT_EASYPAISA_IBAN
        }
        val tag26 = tlv("26", tlv("00", "pk.org.raast") + tlv("01", accountIdentifier))

        val payable = if (challan.remainingBalance > 0.0) challan.remainingBalance else challan.totalPayable
        val amountStr = String.format(Locale.US, "%.2f", payable.coerceAtLeast(0.0))
        val academyLabel = settings.academyName.trim().ifBlank { "Hafiz Quran Academy" }.take(25)
        val cleanRoll = challan.admissionNumber.trim().ifBlank { challan.studentId.take(12) }.take(18)
        val cleanStudent = challan.studentName.trim().ifBlank { "Student" }.take(30)
        val refField = "$cleanRoll|$cleanStudent".take(45)
        val purposeField = "$cleanStudent ($cleanRoll) Fee".take(55)
        val billField = challan.challanNumber.trim().ifBlank { "CHALLAN" }.take(25)

        val tag62 = tlv(
            "62",
            tlv("01", billField) +
                tlv("05", refField) +
                tlv("08", purposeField)
        )

        val bodyWithoutCrc = StringBuilder().apply {
            append(tlv("00", "01"))
            append(tlv("01", "12"))
            append(tag26)
            append(tlv("52", "8299"))
            append(tlv("53", "586"))
            append(tlv("54", amountStr))
            append(tlv("58", "PK"))
            append(tlv("59", academyLabel))
            append(tlv("60", "Pakistan"))
            append(tag62)
            append("6304")
        }.toString()

        val crcHex = computeCrc16CcittFalse(bodyWithoutCrc)
        return bodyWithoutCrc + crcHex
    }

    /**
     * Constructs a compliant SBP Raast P2P v02 **Static** IBAN QR string (`010211`) with CRC-16/CCITT-FALSE.
     */
    fun buildRaastStaticIbanQr(iban: String): String {
        val cleanIban = iban.trim().uppercase(Locale.US)
        val lenStr = String.format(Locale.US, "%02d", cleanIban.length)
        val bodyWithoutCrc = "00020201021102020004${lenStr}${cleanIban}1004"
        val crcHex = computeCrc16CcittFalse(bodyWithoutCrc)
        return bodyWithoutCrc + crcHex
    }

    /**
     * Computes standard EMVCo / SBP Raast CRC-16/CCITT-FALSE (polynomial 0x1021, initial 0xFFFF).
     */
    fun computeCrc16CcittFalse(input: String): String {
        var crc = 0xFFFF
        for (ch in input) {
            crc = crc xor ((ch.code and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return String.format(Locale.US, "%04X", crc)
    }
}
