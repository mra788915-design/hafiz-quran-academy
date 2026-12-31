package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.models.AcademySettings
import com.example.data.models.FeeChallan
import com.example.data.models.FeePayment
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ChallanPdfGenerator {

    const val PAGE_WIDTH = 842
    const val PAGE_HEIGHT = 595

    fun generateThreeCopyChallanPdf(
        context: Context,
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings()
    ): File {
        val outputDir = File(context.cacheDir, "challans").apply { if (!exists()) mkdirs() }
        val outputFile = File(outputDir, "Challan_${challan.challanNumber}.pdf")
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            renderThreeCopyChallanCanvas(page.canvas, challan, settings, context)
            document.finishPage(page)
            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
                fos.flush()
            }
            document.close()
        } catch (_: IllegalStateException) {
            runCatching { document.close() }
            val bmp = renderThreeCopyChallanBitmap(challan, settings, context, scale = 2f)
            writeBitmapsAsPdf14(outputFile, listOf(bmp), PAGE_WIDTH, PAGE_HEIGHT)
        }
        return outputFile
    }

    fun renderThreeCopyChallanBitmap(
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings(),
        context: Context? = null,
        scale: Float = 1f
    ): Bitmap {
        val safeScale = scale.coerceIn(1f, 4f)
        val bitmap = Bitmap.createBitmap(
            (PAGE_WIDTH * safeScale).toInt(),
            (PAGE_HEIGHT * safeScale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        if (safeScale != 1f) {
            canvas.scale(safeScale, safeScale)
        }
        renderThreeCopyChallanCanvas(canvas, challan, settings, context)
        return bitmap
    }

    fun renderThreeCopyChallanCanvas(
        canvas: Canvas,
        challan: FeeChallan,
        settings: AcademySettings = AcademySettings(),
        context: Context? = null
    ) {
        canvas.drawColor(Color.WHITE)

        // Official SBP Raast / EasyPaisa QR payload (03493895409 - MUHAMMAD RIZWAN)
        val officialQrPayload = QrCodeGenerator.buildEasyPaisaPayload(challan, settings)
        // Dedicated Student Verification QR payload (Student Name, Roll No., Challan #, Class, Payable & Due)
        val studentInfoQrPayload = QrCodeGenerator.buildChallanInfoQrPayload(challan, settings)

        val copyTitles = listOf("STUDENT COPY", "OFFICE COPY", "ACADEMY COPY")
        val copyWidth = 260
        val gap = 16
        val startX = 20

        val jameelTypeface = context?.let {
            runCatching { ResourcesCompat.getFont(it, R.font.jameel_noori_nastaleeq) }.getOrNull()
        }
        val copyPaints = SetupPaints(jameelTypeface)

        for (i in 0 until 3) {
            val left = startX + i * (copyWidth + gap)
            drawChallanColumn(
                canvas = canvas,
                left = left.toFloat(),
                width = copyWidth.toFloat(),
                copyTitle = copyTitles[i],
                challan = challan,
                settings = settings,
                officialQrPayload = officialQrPayload,
                studentInfoQrPayload = studentInfoQrPayload,
                paints = copyPaints
            )

            // Draw vertical dashed cut line between copies
            if (i < 2) {
                val cutX = left + copyWidth + (gap / 2f)
                canvas.drawLine(cutX, 20f, cutX, 575f, copyPaints.cutLinePaint)
                canvas.drawText("✂ cut", cutX - 10f, 290f, copyPaints.smallItalicPaint)
            }
        }
    }

    private fun drawChallanColumn(
        canvas: Canvas,
        left: Float,
        width: Float,
        copyTitle: String,
        challan: FeeChallan,
        settings: AcademySettings,
        officialQrPayload: String,
        studentInfoQrPayload: String,
        paints: SetupPaints
    ) {
        val right = left + width
        val padding = 8f

        // Outer Border
        val borderRect = RectF(left, 16f, right, 580f)
        canvas.drawRoundRect(borderRect, 6f, 6f, paints.borderPaint)

        // Header Background (16..64)
        val headerRect = RectF(left, 16f, right, 64f)
        canvas.drawRoundRect(headerRect, 6f, 6f, paints.headerBgPaint)
        canvas.drawRect(left, 48f, right, 64f, paints.headerBgPaint)

        // Academy Title
        val shortAcademyTitle = settings.academyName.uppercase(Locale.US).let {
            if (it.length > 30) it.take(28) + ".." else it
        }
        val shortTagline = ("حفظ قرآن اکیڈمی • " + settings.tagline).let {
            if (it.length > 44) it.take(42) + ".." else it
        }
        val contactSummary = "EP: ${settings.easyPaisaNumber} • JC: ${settings.jazzCashNumber}".let {
            if (it.length > 44) it.take(42) + ".." else it
        }
        canvas.drawText(shortAcademyTitle, left + width / 2f, 32f, paints.titlePaint)
        canvas.drawText(shortTagline, left + width / 2f, 44f, paints.subtitlePaint)
        canvas.drawText(contactSummary, left + width / 2f, 56f, paints.contactPaint)

        // Copy Title Banner (68..84)
        val bannerRect = RectF(left + 16f, 68f, right - 16f, 84f)
        canvas.drawRoundRect(bannerRect, 4f, 4f, paints.copyBannerPaint)
        canvas.drawText(copyTitle, left + width / 2f, 79f, paints.copyTitlePaint)

        // Challan Metadata (compact 10.5pt spacing so Father Name + Admission Fee never push QR box down)
        var y = 96f
        canvas.drawText("Challan No:", left + padding, y, paints.labelBoldPaint)
        canvas.drawText(challan.challanNumber, right - padding, y, paints.valueBoldRightPaint)

        y += 10.5f
        canvas.drawText("Billing Month:", left + padding, y, paints.labelPaint)
        canvas.drawText("${challan.billingMonth} ${challan.billingYear} (Iss: ${challan.issueDate})", right - padding, y, paints.valueRightPaint)

        y += 10.5f
        canvas.drawText("Due Date:", left + padding, y, paints.labelBoldPaint)
        canvas.drawText(challan.dueDate, right - padding, y, paints.dueDatePaint)

        // Separator
        y += 5f
        canvas.drawLine(left + padding, y, right - padding, y, paints.dividerPaint)

        // Student Details
        y += 10.5f
        canvas.drawText("Student Name:", left + padding, y, paints.labelPaint)
        val shortStudent = if (challan.studentName.length > 24) challan.studentName.take(22) + ".." else challan.studentName
        canvas.drawText(shortStudent, right - padding, y, paints.valueBoldRightPaint)

        if (challan.guardianName.isNotBlank()) {
            y += 10.5f
            canvas.drawText("Father Name:", left + padding, y, paints.labelPaint)
            val shortGuardian = if (challan.guardianName.length > 24) challan.guardianName.take(22) + ".." else challan.guardianName
            canvas.drawText(shortGuardian, right - padding, y, paints.valueRightPaint)
        }

        y += 10.5f
        canvas.drawText("Admission No:", left + padding, y, paints.labelPaint)
        canvas.drawText(challan.admissionNumber, right - padding, y, paints.valueRightPaint)

        y += 10.5f
        canvas.drawText("Class / Halaqah:", left + padding, y, paints.labelPaint)
        val shortClass = if (challan.className.length > 22) challan.className.take(20) + ".." else challan.className
        canvas.drawText(shortClass, right - padding, y, paints.valueRightPaint)

        // Fee Table Header
        y += 8f
        val tableHeaderRect = RectF(left + padding, y, right - padding, y + 13f)
        canvas.drawRect(tableHeaderRect, paints.tableHeaderPaint)
        canvas.drawText("PARTICULARS", left + padding + 4f, y + 9.5f, paints.tableHeaderText)
        canvas.drawText("AMOUNT (PKR)", right - padding - 4f, y + 9.5f, paints.tableHeaderTextRight)

        val formatter = NumberFormat.getNumberInstance(Locale.US)

        y += 22f
        drawRow(canvas, "Monthly Tuition Fee", "Rs. ${formatter.format(challan.monthlyTuitionFee)}", left, right, padding, y, paints)

        if (challan.admissionFee > 0) {
            y += 10.5f
            drawRow(canvas, "Admission Fee", "Rs. ${formatter.format(challan.admissionFee)}", left, right, padding, y, paints)
        }

        if (challan.additionalCharges > 0) {
            y += 10.5f
            drawRow(canvas, "Additional Charges", "Rs. ${formatter.format(challan.additionalCharges)}", left, right, padding, y, paints)
        }

        if (challan.fsAssistanceAmount > 0) {
            y += 10.5f
            drawRow(canvas, "Fee Sabilillah (FS) Waiver", "- Rs. ${formatter.format(challan.fsAssistanceAmount)}", left, right, padding, y, paints, isNegative = true)
        }

        if (challan.discountAmount > 0) {
            y += 10.5f
            drawRow(canvas, "Approved Discount", "- Rs. ${formatter.format(challan.discountAmount)}", left, right, padding, y, paints, isNegative = true)
        }

        if (challan.previousBalance > 0) {
            y += 10.5f
            drawRow(canvas, "Previous Arrears", "Rs. ${formatter.format(challan.previousBalance)}", left, right, padding, y, paints)
        }

        // Total Payable Highlight Box
        y += 7f
        val payableBox = RectF(left + padding, y, right - padding, y + 19f)
        canvas.drawRoundRect(payableBox, 4f, 4f, paints.payableBoxPaint)
        canvas.drawText("TOTAL PAYABLE:", left + padding + 6f, y + 13f, paints.payableLabel)
        canvas.drawText("Rs. ${formatter.format(challan.totalPayable)}", right - padding - 6f, y + 13f, paints.payableValue)

        y += 26f
        drawRow(canvas, "Amount Paid:", "Rs. ${formatter.format(challan.amountPaid)}", left, right, padding, y, paints)

        y += 10.5f
        drawRow(canvas, "Remaining Due (${challan.status.name}):", "Rs. ${formatter.format(challan.remainingBalance)}", left, right, padding, y, paints, isBold = true)

        // --- OFFICIAL EASYPAISA / RAAST QR + STUDENT VERIFICATION QR SECTION ---
        val qrBoxTop = maxOf(y + 10f, 326f)
        val qrBoxBottom = 536f
        val qrBoxRect = RectF(left + padding, qrBoxTop, right - padding, qrBoxBottom)
        canvas.drawRoundRect(qrBoxRect, 5f, 5f, paints.qrSectionBgPaint)
        canvas.drawRoundRect(qrBoxRect, 5f, 5f, paints.qrSectionBorderPaint)

        // QR Box Header Strip
        val qrHeaderRect = RectF(left + padding, qrBoxTop, right - padding, qrBoxTop + 15f)
        canvas.drawRoundRect(qrHeaderRect, 5f, 5f, paints.headerBgPaint)
        canvas.drawRect(left + padding, qrBoxTop + 8f, right - padding, qrBoxTop + 15f, paints.headerBgPaint)
        canvas.drawText("PAYMENT QR • STUDENT CHALLAN VERIFICATION", left + width / 2f, qrBoxTop + 10.5f, paints.qrBannerTitlePaint)

        // Sub-caption
        canvas.drawText(
            "Pay via EasyPaisa/JazzCash/Bank • Right QR Shows Student Name & Roll No.",
            left + width / 2f,
            qrBoxTop + 25f,
            paints.qrSubtitlePaint
        )

        // Left Half: Large Official EasyPaisa / Raast QR Code (104 x 104 pt — fixed for bank scanning)
        val qrSize = 104f
        val qrLeft = left + padding + 6f
        val qrTop = qrBoxTop + 32f
        val qrCenterX = qrLeft + qrSize / 2f

        val qrRect = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        QrCodeGenerator.drawQrVector(canvas, officialQrPayload, qrRect)
        canvas.drawRect(qrRect, paints.qrBorderPaint)

        val shortAccountTitle = settings.onlineAccountTitle.trim().ifBlank { settings.academyName }.let {
            if (it.length > 22) it.take(20) + ".." else it
        }
        canvas.drawText(
            shortAccountTitle,
            qrCenterX,
            qrTop + qrSize + 9.5f,
            paints.qrCaptionPaint
        )
        val matchedQrAmount = QrCodeGenerator.matchedOfficialEasyPaisaAmount(challan, settings)
        val payableForCaption = if (challan.remainingBalance > 0.0) challan.remainingBalance else challan.totalPayable
        val hasDiscountOrWaiver = challan.discountAmount > 0.0 || challan.fsAssistanceAmount > 0.0
        val qrSubLabel = when {
            matchedQrAmount != null && hasDiscountOrWaiver -> "EasyPaisa QR: Rs. ${formatter.format(matchedQrAmount)} (After Disc.)"
            matchedQrAmount != null -> "EasyPaisa QR: Rs. ${formatter.format(matchedQrAmount)}"
            payableForCaption > 2000.0 -> "Account-Only QR (Over 2,000)"
            payableForCaption > 0.0 -> "Account-Only QR (Custom Amt)"
            else -> "EasyPaisa Account QR"
        }
        canvas.drawText(
            qrSubLabel,
            qrCenterX,
            qrTop + qrSize + 18f,
            paints.payableQrSubCaptionPaint
        )
        canvas.drawText(
            if (matchedQrAmount != null) "Auto-Amount • ${shortStudent.take(14)}" else "Pay: Rs. ${formatter.format(payableForCaption)} • ${shortStudent.take(12)}",
            qrCenterX,
            qrTop + qrSize + 27f,
            paints.qrSmallSubCaptionPaint
        )

        // Right Half: Compact Account Numbers + Dedicated Student & Roll No. Verification QR
        val detailsLeft = qrLeft + qrSize + 8f
        val detailsRight = right - padding - 5f
        val detailsCenterX = (detailsLeft + detailsRight) / 2f

        // 1. EasyPaisa Account Block
        val epPillTop = qrTop - 1f
        val epPill = RectF(detailsLeft + 4f, epPillTop, detailsRight - 4f, epPillTop + 11f)
        canvas.drawRoundRect(epPill, 3f, 3f, paints.easyPaisaBadgePaint)
        canvas.drawText("EASYPAISA", detailsCenterX, epPillTop + 8f, paints.walletBadgeTextPaint)

        canvas.drawText(settings.easyPaisaNumber.take(16), detailsCenterX, epPillTop + 19f, paints.accountNumberCompactPaint)
        canvas.drawText("Title: ${shortAccountTitle.take(18)}", detailsCenterX, epPillTop + 27.5f, paints.qrSmallSubCaptionPaint)

        // Divider between EasyPaisa and JazzCash
        val midDivY = epPillTop + 31.5f
        canvas.drawLine(detailsLeft + 4f, midDivY, detailsRight - 4f, midDivY, paints.dividerPaint)

        // 2. JazzCash Account Block
        val jcPillTop = midDivY + 3.5f
        val jcPill = RectF(detailsLeft + 4f, jcPillTop, detailsRight - 4f, jcPillTop + 11f)
        canvas.drawRoundRect(jcPill, 3f, 3f, paints.jazzCashBadgePaint)
        canvas.drawText("JAZZCASH", detailsCenterX, jcPillTop + 8f, paints.walletBadgeTextPaint)

        canvas.drawText(settings.jazzCashNumber.take(16), detailsCenterX, jcPillTop + 19f, paints.accountNumberCompactPaint)
        canvas.drawText(
            "Pay: Rs. ${formatter.format(challan.remainingBalance)}",
            detailsCenterX,
            jcPillTop + 28f,
            paints.payableRightMiniPaint
        )

        // Divider above Student Info QR
        val infoQrDivY = jcPillTop + 31f
        canvas.drawLine(detailsLeft + 4f, infoQrDivY, detailsRight - 4f, infoQrDivY, paints.dividerPaint)

        val useSingleAccountOnlyQr = QrCodeGenerator.shouldUseSingleAccountOnlyQr(challan, settings)
        if (useSingleAccountOnlyQr) {
            // Per Academy Rule: when net payable does not match a fixed EasyPaisa QR (e.g. > Rs. 2,000 or custom amount), print ONLY Account-Only QR #1
            val noteBoxRect = RectF(detailsLeft + 4f, infoQrDivY + 10f, detailsRight - 4f, infoQrDivY + 86f)
            canvas.drawRoundRect(noteBoxRect, 5f, 5f, paints.qrSectionBgPaint)
            canvas.drawRoundRect(noteBoxRect, 5f, 5f, paints.qrBorderPaint)
            canvas.drawText(
                "SINGLE QR RULE",
                detailsCenterX,
                infoQrDivY + 26f,
                paints.payableQrSubCaptionPaint
            )
            canvas.drawText(
                "Scan LEFT QR Only",
                detailsCenterX,
                infoQrDivY + 40f,
                paints.qrCaptionPaint
            )
            canvas.drawText(
                "(Account # Only • No Amt)",
                detailsCenterX,
                infoQrDivY + 52f,
                paints.qrSmallSubCaptionPaint
            )
            canvas.drawText(
                "Enter Rs. ${formatter.format(payableForCaption)}",
                detailsCenterX,
                infoQrDivY + 66f,
                paints.payableRightMiniPaint
            )
            canvas.drawText(
                "Roll: ${challan.admissionNumber.ifBlank { challan.challanNumber }}",
                detailsCenterX,
                infoQrDivY + 78f,
                paints.qrSmallSubCaptionPaint
            )
        } else {
            // 3. Student Name & Fee Info Verification QR Code (scannable with any phone camera)
            canvas.drawText(
                "SCAN: STUDENT & FEE INFO",
                detailsCenterX,
                infoQrDivY + 7f,
                paints.qrCaptionMiniPaint
            )
            val infoQrSize = 78f
            val infoQrTop = infoQrDivY + 9.5f
            val infoQrLeft = detailsCenterX - infoQrSize / 2f
            val infoQrRect = RectF(infoQrLeft, infoQrTop, infoQrLeft + infoQrSize, infoQrTop + infoQrSize)
            QrCodeGenerator.drawQrVector(
                canvas = canvas,
                content = studentInfoQrPayload,
                bounds = infoQrRect,
                quietZoneModules = 2
            )

            val rollCaption = challan.admissionNumber.ifBlank { challan.challanNumber }
            canvas.drawText(
                "Roll: $rollCaption",
                detailsCenterX,
                infoQrTop + infoQrSize + 8f,
                paints.payableQrSubCaptionPaint
            )
        }

        val footerNoteY = qrBoxBottom - 5f
        canvas.drawText(
            "Keep TID after transfer • #${challan.challanNumber}",
            left + width / 2f,
            footerNoteY,
            paints.smallCenteredPaint
        )

        // Signature Lines (558f)
        val sigY = 558f
        canvas.drawLine(left + padding + 8f, sigY, left + padding + 82f, sigY, paints.signatureLinePaint)
        canvas.drawText("Depositor / TID", left + padding + 45f, sigY + 10f, paints.signLabel)

        canvas.drawLine(right - padding - 88f, sigY, right - padding - 8f, sigY, paints.signatureLinePaint)
        canvas.drawText(settings.authorizedSignatory, right - padding - 48f, sigY + 10f, paints.signLabel)
    }

    private fun drawRow(
        canvas: Canvas,
        label: String,
        value: String,
        left: Float,
        right: Float,
        padding: Float,
        y: Float,
        paints: SetupPaints,
        isNegative: Boolean = false,
        isBold: Boolean = false
    ) {
        val labelP = if (isBold) paints.labelBoldPaint else paints.labelPaint
        val valueP = when {
            isNegative -> paints.negativeValueRightPaint
            isBold -> paints.valueBoldRightPaint
            else -> paints.valueRightPaint
        }
        canvas.drawText(label, left + padding, y, labelP)
        canvas.drawText(value, right - padding, y, valueP)
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "com.aistudio.hafizquran.acdm.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Challan PDF"))
    }

    fun printOrOpenPdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "com.aistudio.hafizquran.acdm.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            sharePdf(context, file)
        }
    }

    /**
     * Digital Fee Payment Receipt PDF (A4 Portrait 595 x 842).
     */
    fun generatePaymentReceiptPdf(
        context: Context,
        payment: FeePayment,
        challan: FeeChallan?,
        settings: AcademySettings = AcademySettings()
    ): File {
        val pageW = 595
        val pageH = 842
        val dir = File(context.cacheDir, "receipts").apply { if (!exists()) mkdirs() }
        val safeId = payment.receiptNumber.replace("[^A-Za-z0-9_-]".toRegex(), "_")
        val file = File(dir, "Receipt_${safeId}.pdf")
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            drawPaymentReceiptCanvas(page.canvas, pageW, pageH, payment, challan, settings)
            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it); it.flush() }
            document.close()
        } catch (_: IllegalStateException) {
            runCatching { document.close() }
            val bmp = Bitmap.createBitmap(pageW * 2, pageH * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp).apply { scale(2f, 2f) }
            drawPaymentReceiptCanvas(canvas, pageW, pageH, payment, challan, settings)
            writeBitmapsAsPdf14(file, listOf(bmp), pageW, pageH)
        }
        return file
    }

    private fun drawPaymentReceiptCanvas(
        canvas: Canvas,
        pageW: Int,
        pageH: Int,
        payment: FeePayment,
        challan: FeeChallan?,
        settings: AcademySettings
    ) {
        canvas.drawColor(Color.WHITE)

        val emerald = Color.parseColor("#0B4F32")
        val gold = Color.parseColor("#C59B27")
        val formatter = NumberFormat.getNumberInstance(Locale.US)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        canvas.drawRect(24f, 24f, pageW - 24f, pageH - 24f, borderPaint)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(36f, 36f, pageW - 36f, 134f), 10f, 10f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 20f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A"); textSize = 11.5f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText(settings.academyName.uppercase(Locale.US), pageW / 2f, 74f, titlePaint)
        canvas.drawText("OFFICIAL DIGITAL FEE RECEIPT", pageW / 2f, 96f, subPaint)
        canvas.drawText("${settings.address} • ${settings.phone}", pageW / 2f, 116f, subPaint)

        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569"); textSize = 11f }
        val valBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A"); textSize = 12f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.RIGHT
        }
        val div = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 1f }

        var y = 175f
        val rows = listOf(
            "Receipt Number" to payment.receiptNumber,
            "Payment Date" to payment.paymentDate,
            "Challan Number" to payment.challanNumber,
            "Student Name" to payment.studentName,
            "Father Name" to (challan?.guardianName?.ifBlank { "-" } ?: "-"),
            "Roll / Admission #" to (challan?.admissionNumber ?: "-"),
            "Class / Halaqah" to (challan?.className ?: "-"),
            "Billing Period" to (challan?.let { "${it.billingMonth} ${it.billingYear}" } ?: "-"),
            "Payment Method" to payment.paymentMethod,
            "Received By" to payment.receivedBy,
            "Amount Paid (PKR)" to "Rs. ${formatter.format(payment.amount)}",
            "Challan Total Payable" to (challan?.let { "Rs. ${formatter.format(it.totalPayable)}" } ?: "-"),
            "Remaining Balance" to (challan?.let { "Rs. ${formatter.format(it.remainingBalance)}" } ?: "Rs. 0")
        )
        rows.forEach { (k, v) ->
            canvas.drawText(k, 52f, y, lbl)
            canvas.drawText(v, pageW - 52f, y, valBold)
            y += 10f
            canvas.drawLine(52f, y, pageW - 52f, y, div)
            y += 22f
        }

        if (challan != null) {
            val qrPayload = QrCodeGenerator.buildChallanInfoQrPayload(challan, settings)
            QrCodeGenerator.drawQrVector(canvas, qrPayload, RectF(52f, y + 10f, 162f, y + 120f))
            val qrCap = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
            canvas.drawText("Scan QR to verify Student & Fee Receipt", 176f, y + 55f, qrCap)
            canvas.drawText("Generated on ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}", 176f, y + 73f, lbl)
        }

        val goldLine = Paint().apply { color = gold; strokeWidth = 1.5f }
        canvas.drawLine(pageW - 220f, 755f, pageW - 52f, 755f, goldLine)
        canvas.drawText(settings.authorizedSignatory, pageW - 52f, 772f, valBold)
    }

    /**
     * General Multi-Row Printable Report PDF (A4 Landscape 842 x 595).
     */
    fun generateGeneralReportPdf(
        context: Context,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        settings: AcademySettings = AcademySettings()
    ): File {
        val rowCap = 18
        val chunks = if (rows.isEmpty()) listOf(emptyList()) else rows.chunked(rowCap)
        val dir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
        val safeTitle = title.replace("[^A-Za-z0-9_-]".toRegex(), "_").take(24)
        val file = File(dir, "Report_${safeTitle}.pdf")
        val document = PdfDocument()
        try {
            chunks.forEachIndexed { pageIdx, pageRows ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIdx + 1).create())
                drawGeneralReportPage(page.canvas, title, subtitle, headers, pageRows, pageIdx, chunks.size, settings)
                document.finishPage(page)
            }
            FileOutputStream(file).use { document.writeTo(it); it.flush() }
            document.close()
        } catch (_: IllegalStateException) {
            runCatching { document.close() }
            val bitmaps = chunks.mapIndexed { pageIdx, pageRows ->
                Bitmap.createBitmap(PAGE_WIDTH * 2, PAGE_HEIGHT * 2, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp).apply { scale(2f, 2f) }
                    drawGeneralReportPage(canvas, title, subtitle, headers, pageRows, pageIdx, chunks.size, settings)
                }
            }
            writeBitmapsAsPdf14(file, bitmaps, PAGE_WIDTH, PAGE_HEIGHT)
        }
        return file
    }

    private fun drawGeneralReportPage(
        canvas: Canvas,
        title: String,
        subtitle: String,
        headers: List<String>,
        pageRows: List<List<String>>,
        pageIdx: Int,
        totalPages: Int,
        settings: AcademySettings
    ) {
        val emerald = Color.parseColor("#0B4F32")
        val colCount = headers.size.coerceAtLeast(1)
        val usableW = PAGE_WIDTH - 64f
        val colW = usableW / colCount.toFloat()

        canvas.drawColor(Color.WHITE)
        val hdrFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(28f, 24f, PAGE_WIDTH - 28f, 92f), 8f, 8f, hdrFill)
        val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 15f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE68A"); textSize = 10f }
        canvas.drawText("${settings.academyName} — $title", 42f, 52f, tPaint)
        canvas.drawText("$subtitle • Page ${pageIdx + 1}/$totalPages", 42f, 74f, sPaint)

        var y = 112f
        val tblHdr = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F6841"); style = Paint.Style.FILL }
        canvas.drawRect(32f, y, PAGE_WIDTH - 32f, y + 22f, tblHdr)
        val hTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 8.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        headers.forEachIndexed { i, h ->
            canvas.drawText(h.take(18), 36f + i * colW, y + 14f, hTxt)
        }
        y += 22f
        val cTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B"); textSize = 8.2f }
        val altBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val line = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.7f }
        pageRows.forEachIndexed { rIdx, r ->
            if (rIdx % 2 == 1) canvas.drawRect(32f, y, PAGE_WIDTH - 32f, y + 22f, altBg)
            for (i in 0 until colCount) {
                canvas.drawText(r.getOrNull(i).orEmpty().take(22), 36f + i * colW, y + 14f, cTxt)
            }
            y += 22f
            canvas.drawLine(32f, y, PAGE_WIDTH - 32f, y, line)
        }
    }

    /**
     * Printable Student / Teacher ID Card PDF (A4 Portrait with Front & Verification QR Card).
     */
    fun generateIdCardPdf(
        context: Context,
        isTeacher: Boolean,
        fullName: String,
        secondaryLabel: String,
        idNumber: String,
        classOrSubjects: String,
        phone: String,
        branchName: String,
        issuedDate: String,
        photoPath: String = "",
        settings: AcademySettings = AcademySettings()
    ): File {
        val pageW = 595
        val pageH = 842
        val dir = File(context.cacheDir, "idcards").apply { if (!exists()) mkdirs() }
        val safeId = idNumber.replace("[^A-Za-z0-9_-]".toRegex(), "_").ifBlank { "card" }
        val file = File(dir, "IDCard_${safeId}.pdf")
        val document = PdfDocument()
        try {
            val page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
            drawIdCardCanvas(
                page.canvas, isTeacher, fullName, secondaryLabel, idNumber,
                classOrSubjects, phone, branchName, issuedDate, photoPath, settings
            )
            document.finishPage(page)
            FileOutputStream(file).use { document.writeTo(it); it.flush() }
            document.close()
        } catch (_: IllegalStateException) {
            runCatching { document.close() }
            val bmp = Bitmap.createBitmap(pageW * 2, pageH * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp).apply { scale(2f, 2f) }
            drawIdCardCanvas(
                canvas, isTeacher, fullName, secondaryLabel, idNumber,
                classOrSubjects, phone, branchName, issuedDate, photoPath, settings
            )
            writeBitmapsAsPdf14(file, listOf(bmp), pageW, pageH)
        }
        return file
    }

    private fun drawIdCardCanvas(
        canvas: Canvas,
        isTeacher: Boolean,
        fullName: String,
        secondaryLabel: String,
        idNumber: String,
        classOrSubjects: String,
        phone: String,
        branchName: String,
        issuedDate: String,
        photoPath: String,
        settings: AcademySettings
    ) {
        canvas.drawColor(Color.WHITE)

        val emerald = Color.parseColor("#0B4F32")
        val gold = Color.parseColor("#C59B27")
        val cardW = 340f
        val cardH = 215f
        val left = (595f - cardW) / 2f
        val top = 90f

        val cardRect = RectF(left, top, left + cardW, top + cardH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFCF5"); style = Paint.Style.FILL }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; style = Paint.Style.STROKE; strokeWidth = 2.5f }
        canvas.drawRoundRect(cardRect, 14f, 14f, bgPaint)
        canvas.drawRoundRect(cardRect, 14f, 14f, borderPaint)

        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; style = Paint.Style.FILL }
        canvas.drawRoundRect(RectF(left, top, left + cardW, top + 52f), 14f, 14f, hdrPaint)
        canvas.drawRect(left, top + 36f, left + cardW, top + 52f, hdrPaint)

        val hTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 13f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        val hSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE68A"); textSize = 9f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); textAlign = Paint.Align.CENTER }
        canvas.drawText(settings.academyName.uppercase(Locale.US), left + cardW / 2f, top + 24f, hTitle)
        canvas.drawText(if (isTeacher) "TEACHER / USTADH IDENTITY CARD" else "STUDENT IDENTITY CARD", left + cardW / 2f, top + 40f, hSub)

        val photoRect = RectF(left + 16f, top + 66f, left + 96f, top + 150f)
        val loadedPhoto = photoPath.takeIf { it.isNotBlank() }?.let { path ->
            runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
        }
        if (loadedPhoto != null) {
            canvas.drawBitmap(loadedPhoto, null, photoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val phFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6F4EE"); style = Paint.Style.FILL }
            canvas.drawRoundRect(photoRect, 8f, 8f, phFill)
            val initPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; textSize = 28f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); textAlign = Paint.Align.CENTER }
            canvas.drawText(fullName.take(1).uppercase(Locale.US), photoRect.centerX(), photoRect.centerY() + 10f, initPaint)
        }
        val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; style = Paint.Style.STROKE; strokeWidth = 1.5f }
        canvas.drawRoundRect(photoRect, 8f, 8f, goldStroke)

        val nameP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald; textSize = 13.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val infoP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B"); textSize = 9.5f }
        val xInfo = left + 108f
        canvas.drawText(fullName.take(24), xInfo, top + 80f, nameP)
        canvas.drawText(secondaryLabel.take(30), xInfo, top + 96f, infoP)
        canvas.drawText("ID / Roll: $idNumber", xInfo, top + 112f, infoP)
        canvas.drawText("Class: ${classOrSubjects.take(26)}", xInfo, top + 128f, infoP)
        canvas.drawText("Phone: $phone", xInfo, top + 144f, infoP)
        canvas.drawText("Branch: ${branchName.take(22)} • Valid: $issuedDate", xInfo, top + 160f, infoP)

        val qrPayload = "HQA ID\nNAME: $fullName\nROLE: ${if (isTeacher) "TEACHER" else "STUDENT"}\nID: $idNumber\nCLASS: $classOrSubjects\nPHONE: $phone\nACADEMY: ${settings.academyName}"
        QrCodeGenerator.drawQrVector(canvas, qrPayload, RectF(left + cardW - 76f, top + 132f, left + cardW - 14f, top + 194f))

        canvas.drawText("Principal / ${settings.authorizedSignatory}", left + 16f, top + 194f, infoP)
    }

    private fun writeBitmapsAsPdf14(
        outputFile: File,
        bitmaps: List<Bitmap>,
        pageW: Int,
        pageH: Int
    ) {
        if (bitmaps.isEmpty()) return
        FileOutputStream(outputFile).use { fos ->
            var offset = 0
            val pageCount = bitmaps.size
            val totalObjs = 2 + pageCount * 3
            val offsets = IntArray(totalObjs + 1)

            fun writeAscii(text: String) {
                val bytes = text.toByteArray(Charsets.US_ASCII)
                fos.write(bytes)
                offset += bytes.size
            }

            writeAscii("%PDF-1.4\n")
            offsets[1] = offset
            writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

            val kidRefs = (0 until pageCount).joinToString(" ") { "${3 + it * 3} 0 R" }
            offsets[2] = offset
            writeAscii("2 0 obj\n<< /Type /Pages /Kids [$kidRefs] /Count $pageCount >>\nendobj\n")

            bitmaps.forEachIndexed { idx, bitmap ->
                val pageObj = 3 + idx * 3
                val imgObj = pageObj + 1
                val contentObj = pageObj + 2

                val imgStream = java.io.ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, imgStream)
                val jpegBytes = imgStream.toByteArray()
                val contentStream = "q $pageW 0 0 $pageH 0 0 cm /Im0 Do Q\n"

                offsets[pageObj] = offset
                writeAscii(
                    "$pageObj 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageW $pageH] " +
                        "/Resources << /XObject << /Im0 $imgObj 0 R >> >> /Contents $contentObj 0 R >>\nendobj\n"
                )
                offsets[imgObj] = offset
                writeAscii(
                    "$imgObj 0 obj\n<< /Type /XObject /Subtype /Image /Width ${bitmap.width} /Height ${bitmap.height} " +
                        "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.size} >>\nstream\n"
                )
                fos.write(jpegBytes)
                offset += jpegBytes.size
                writeAscii("\nendstream\nendobj\n")

                offsets[contentObj] = offset
                writeAscii("$contentObj 0 obj\n<< /Length ${contentStream.length} >>\nstream\n$contentStream\nendstream\nendobj\n")
            }

            val xrefOffset = offset
            writeAscii("xref\n0 ${totalObjs + 1}\n0000000000 65535 f \n")
            for (i in 1..totalObjs) {
                writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[i]))
            }
            writeAscii("trailer\n<< /Size ${totalObjs + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
            fos.flush()
        }
    }

    private class SetupPaints(jameelTypeface: Typeface? = null) {
        val borderPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#FFDF9B")
            textSize = if (jameelTypeface != null) 7.8f else 6.5f
            typeface = jameelTypeface ?: Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val contactPaint = Paint().apply {
            color = Color.parseColor("#E0E4DF")
            textSize = 6.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val copyBannerPaint = Paint().apply {
            color = Color.parseColor("#916B00")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val copyTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#333333")
            textSize = 7.2f
            isAntiAlias = true
        }
        val labelBoldPaint = Paint().apply {
            color = Color.BLACK
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val valueRightPaint = Paint().apply {
            color = Color.parseColor("#222222")
            textSize = 7.2f
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val valueBoldRightPaint = Paint().apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val negativeValueRightPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val dueDatePaint = Paint().apply {
            color = Color.parseColor("#C62828")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#EAEAEA")
            style = Paint.Style.FILL
        }
        val tableHeaderText = Paint().apply {
            color = Color.parseColor("#444444")
            textSize = 6.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val tableHeaderTextRight = Paint().apply {
            color = Color.parseColor("#444444")
            textSize = 6.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val payableBoxPaint = Paint().apply {
            color = Color.parseColor("#DFF3E8")
            style = Paint.Style.FILL
        }
        val payableLabel = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val payableValue = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            isAntiAlias = true
        }
        val qrSectionBgPaint = Paint().apply {
            color = Color.parseColor("#F5FBF8")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val qrSectionBorderPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            isAntiAlias = true
        }
        val qrBorderPaint = Paint().apply {
            color = Color.parseColor("#15803D")
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val qrBannerTitlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val qrSubtitlePaint = Paint().apply {
            color = Color.parseColor("#1E3A2F")
            textSize = 5.9f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val jazzCashBadgePaint = Paint().apply {
            color = Color.parseColor("#B91C1C")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val easyPaisaBadgePaint = Paint().apply {
            color = Color.parseColor("#15803D")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        val walletBadgeTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 6.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val accountNumberPaint = Paint().apply {
            color = Color.BLACK
            textSize = 8.4f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val accountNumberCompactPaint = Paint().apply {
            color = Color.BLACK
            textSize = 7.6f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val qrCaptionMiniPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 5.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val payableRightMiniPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 6.7f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val whiteFillPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val qrBitmapPaint = Paint().apply {
            isFilterBitmap = false
            isAntiAlias = false
        }
        val qrCaptionPaint = Paint().apply {
            color = Color.BLACK
            textSize = 6.1f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val qrSmallSubCaptionPaint = Paint().apply {
            color = Color.parseColor("#444444")
            textSize = 5.6f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val payableQrSubCaptionPaint = Paint().apply {
            color = Color.parseColor("#0F6841")
            textSize = 5.9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CCCCCC")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val cutLinePaint = Paint().apply {
            color = Color.parseColor("#888888")
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
        }
        val smallItalicPaint = Paint().apply {
            color = Color.parseColor("#888888")
            textSize = 6.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            isAntiAlias = true
        }
        val smallCenteredPaint = Paint().apply {
            color = Color.parseColor("#555555")
            textSize = 5.6f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val signatureLinePaint = Paint().apply {
            color = Color.parseColor("#444444")
            strokeWidth = 0.8f
        }
        val signLabel = Paint().apply {
            color = Color.parseColor("#444444")
            textSize = 6.2f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }
}
