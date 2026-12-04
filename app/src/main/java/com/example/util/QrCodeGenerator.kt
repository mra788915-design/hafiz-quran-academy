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
    val rollNumber: String = "",
    val challanNumber: String = "",
    val className: String = "",
    val billingPeriod: String = "",
    val dueDate: String = "",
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
     * Builds human-readable Fee Challan verification QR payload so scanning with ANY mobile
     * camera / QR scanner app immediately shows the Student's Name, Roll No. (Admission #),
     * Challan #, Class, Billing Month, Due Date, Payable, Paid, Remaining Balance & Status.
     */
    fun buildChallanInfoQrPayload(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US)
        val rollNo = challan.admissionNumber.trim().ifBlank { "N/A" }
        val student = challan.studentName.trim().ifBlank { "Student" }
        val ep = settings.easyPaisaNumber.trim().takeIf { it.isNotBlank() && it != "Not Set" }
        val jc = settings.jazzCashNumber.trim().takeIf { it.isNotBlank() && it != "Not Set" }
        val payLine = listOfNotNull(
            ep?.let { "EP:$it" },
            jc?.let { "JC:$it" }
        ).joinToString(" | ").ifBlank { settings.onlineAccountTitle }

        return buildString {
            appendLine("STUDENT: $student")
            appendLine("ROLL NO: $rollNo")
            appendLine("CHALLAN NO: ${challan.challanNumber}")
            appendLine("CLASS: ${challan.className}")
            appendLine("MONTH: ${challan.billingMonth} ${challan.billingYear}")
            appendLine("DUE DATE: ${challan.dueDate}")
            appendLine("TOTAL PAYABLE: PKR ${formatter.format(challan.totalPayable.toLong())}")
            if (challan.amountPaid > 0.0) {
                appendLine("PAID: PKR ${formatter.format(challan.amountPaid.toLong())}")
            }
            appendLine("REMAINING DUE: PKR ${formatter.format(challan.remainingBalance.toLong())}")
            appendLine("STATUS: ${challan.status.name}")
            appendLine("ACADEMY: ${settings.academyName.ifBlank { "Hafiz Quran Academy" }}")
            append("PAY TO: $payLine")
        }
    }

    /**
     * Parses any scanned Fee Challan QR or Raast Payment QR payload into structured display fields.
     */
    fun parseChallanQrDetails(rawPayload: String): ChallanQrScanInfo {
        val trimmed = rawPayload.trim()
        if (trimmed.isBlank()) return ChallanQrScanInfo(rawPayload = "")
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }
        val fields = mutableMapOf<String, String>()
        for (line in lines) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().uppercase(Locale.US)
                val value = line.substring(idx + 1).trim()
                fields[key] = value
            }
        }
        val hasStudentInfo = fields.containsKey("STUDENT") || fields.containsKey("ROLL NO")
        val ibanMatch = Regex("(PK\\d{2}[A-Z0-9]{12,30})").find(trimmed.uppercase(Locale.US))
        val isRaast = ibanMatch != null && trimmed.startsWith("000202")
        return ChallanQrScanInfo(
            rawPayload = trimmed,
            isStudentChallanQr = hasStudentInfo,
            isRaastPaymentQr = isRaast,
            studentName = fields["STUDENT"].orEmpty(),
            rollNumber = fields["ROLL NO"].orEmpty(),
            challanNumber = fields["CHALLAN NO"].orEmpty(),
            className = fields["CLASS"].orEmpty(),
            billingPeriod = fields["MONTH"].orEmpty(),
            dueDate = fields["DUE DATE"].orEmpty(),
            totalPayable = fields["TOTAL PAYABLE"].orEmpty(),
            amountPaid = fields["PAID"].orEmpty(),
            remainingDue = fields["REMAINING DUE"].orEmpty(),
            status = fields["STATUS"].orEmpty(),
            academyName = fields["ACADEMY"].orEmpty(),
            payTo = fields["PAY TO"].orEmpty(),
            raastIban = ibanMatch?.value.orEmpty()
        )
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
     * Loads the verified EasyPaisa / Raast QR bitmap for the given Challan.
     * Uses the bundled EasyPaisa QR bitmap ONLY when the account matches MUHAMMAD RIZWAN's official
     * EasyPaisa payload; otherwise generates a fresh QR for the current Admin's custom account/IBAN.
     */
    fun loadChallanQrBitmap(
        context: Context?,
        challan: FeeChallan? = null,
        settings: AcademySettings = AcademySettings(),
        sizePx: Int = 380
    ): Bitmap {
        val payload = buildEasyPaisaPayload(challan, settings)
        if (context != null && payload == OFFICIAL_EASYPAISA_RAAST_QR) {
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

    /**
     * Returns the SBP Raast P2P Static QR payload for the active Admin's EasyPaisa / Raast IBAN.
     * For the main academy (`PK23TMFB0000000095651623`), returns the exact official EasyPaisa QR.
     * For custom academies that haven't set an IBAN yet, falls back to the student's Challan Info QR.
     */
    fun buildEasyPaisaPayload(
        challan: FeeChallan? = null,
        settings: AcademySettings = AcademySettings()
    ): String {
        val iban = settings.easyPaisaIban.trim().uppercase(Locale.US)
        val explicitPayload = settings.easyPaisaRaastQrPayload.trim()
        if (explicitPayload.isNotBlank() &&
            (explicitPayload != OFFICIAL_EASYPAISA_RAAST_QR || iban == DEFAULT_EASYPAISA_IBAN)
        ) {
            return explicitPayload
        }
        if (iban.startsWith("PK") && iban.length >= 16 && iban != PLACEHOLDER_IBAN) {
            return buildRaastStaticIbanQr(iban)
        }
        if (challan != null) {
            return buildChallanInfoQrPayload(challan, settings)
        }
        return buildRaastStaticIbanQr(DEFAULT_EASYPAISA_IBAN)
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
