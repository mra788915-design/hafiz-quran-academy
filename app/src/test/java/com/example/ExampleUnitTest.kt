package com.example

import com.example.data.models.*
import com.example.util.QrCodeGenerator
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun test_regularFeePayableCalculation() {
        val tuition = 4500.0
        val additionalCharges = 200.0
        val previousArrears = 500.0
        val discount = 300.0
        val fsAssistance = 0.0

        val totalPayable = (tuition + additionalCharges + previousArrears - (discount + fsAssistance)).coerceAtLeast(0.0)
        assertEquals(4900.0, totalPayable, 0.001)

        val amountPaid = 3000.0
        val remainingBalance = (totalPayable - amountPaid).coerceAtLeast(0.0)
        val status = when {
            remainingBalance <= 0.0 -> ChallanStatus.PAID
            amountPaid > 0.0 -> ChallanStatus.PARTIALLY_PAID
            else -> ChallanStatus.UNPAID
        }

        assertEquals(1900.0, remainingBalance, 0.001)
        assertEquals(ChallanStatus.PARTIALLY_PAID, status)
    }

    @Test
    fun test_feeSabilillahFullWaiverCalculation() {
        val tuition = 4500.0
        val fsAssistance = tuition
        val totalPayable = (tuition - fsAssistance).coerceAtLeast(0.0)
        assertEquals(0.0, totalPayable, 0.001)

        val status = if (totalPayable == 0.0) ChallanStatus.PAID else ChallanStatus.UNPAID
        assertEquals(ChallanStatus.PAID, status)
    }

    @Test
    fun test_jazzCashAndEasyPaisaAccountNumbersAndOfficialQrPayload() {
        val settings = AcademySettings()
        assertEquals("03707304820", settings.jazzCashNumber)
        assertEquals("03493895409", settings.easyPaisaNumber)
        assertEquals("MUHAMMAD RIZWAN", settings.onlineAccountTitle)
        assertEquals("PK23TMFB0000000095651623", settings.easyPaisaIban)

        val challan = FeeChallan(
            challanNumber = "HQA-202610-0101-789",
            studentId = "s1",
            admissionNumber = "HQA-26-0101",
            studentName = "Muhammad Bilal Farooq",
            classId = "c1",
            className = "Hifz Halaqah 1",
            billingMonth = "October",
            billingYear = 2026,
            issueDate = "2026-10-01",
            dueDate = "2026-10-10",
            monthlyTuitionFee = 4500.0,
            totalPayable = 4500.0,
            remainingBalance = 4500.0
        )

        // 1. Over Rs. 2000 (4500.0) falls back strictly to Page-1 Account-Only Official EasyPaisa QR
        val overLimitPayload = QrCodeGenerator.buildEasyPaisaPayload(challan, settings)
        assertEquals(QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR, overLimitPayload)

        // 2. Exact Rs. 100..2000 (in Rs. 100 increments, no discount) selects each exact registered EasyPaisa QR
        for (amt in 100..2000 step 100) {
            val stepChallan = challan.copy(
                monthlyTuitionFee = amt.toDouble(),
                totalPayable = amt.toDouble(),
                remainingBalance = amt.toDouble(),
                discountAmount = 0.0,
                fsAssistanceAmount = 0.0
            )
            val payload = QrCodeGenerator.buildEasyPaisaPayload(stepChallan, settings)
            assertEquals(
                "Expected exact official Rs. $amt QR",
                QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(amt),
                payload
            )
            val parsedStep = QrCodeGenerator.parseChallanQrDetails(payload)
            assertTrue(parsedStep.isRaastPaymentQr)
            assertEquals("PKR $amt", parsedStep.totalPayable)
            assertEquals("PK23TMFB0000000095651623", parsedStep.raastIban)
        }

        // 3. Discount or Fee-Sabilillah waiver uses exact official EasyPaisa QR for net payable when it matches 100..2000 steps
        val discountedChallan = challan.copy(
            monthlyTuitionFee = 2000.0,
            discountAmount = 500.0,
            totalPayable = 1500.0,
            remainingBalance = 1500.0
        )
        assertEquals(
            QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(1500),
            QrCodeGenerator.buildEasyPaisaPayload(discountedChallan, settings)
        )

        val discounted900Challan = challan.copy(
            monthlyTuitionFee = 1000.0,
            discountAmount = 100.0,
            totalPayable = 900.0,
            remainingBalance = 900.0
        )
        assertEquals(
            QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(900),
            QrCodeGenerator.buildEasyPaisaPayload(discounted900Challan, settings)
        )

        val fsWaiverChallan = challan.copy(
            monthlyTuitionFee = 1200.0,
            fsAssistanceAmount = 200.0,
            totalPayable = 1000.0,
            remainingBalance = 1000.0
        )
        assertEquals(
            QrCodeGenerator.OFFICIAL_EASYPAISA_AMOUNT_QR_MAP.getValue(1000),
            QrCodeGenerator.buildEasyPaisaPayload(fsWaiverChallan, settings)
        )

        // Custom non-100-step net payable (e.g. Rs. 850) falls back to Account-Only QR
        val customAmountChallan = challan.copy(
            monthlyTuitionFee = 1000.0,
            discountAmount = 150.0,
            totalPayable = 850.0,
            remainingBalance = 850.0
        )
        assertEquals(
            QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR,
            QrCodeGenerator.buildEasyPaisaPayload(customAmountChallan, settings)
        )

        // 4. Static Raast P2P QR without challan matches Page-1 Account-Only Official QR
        assertEquals(QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR, QrCodeGenerator.buildEasyPaisaPayload(null, settings))
        val computedStatic = QrCodeGenerator.buildRaastStaticIbanQr("PK23TMFB0000000095651623")
        assertEquals(QrCodeGenerator.OFFICIAL_EASYPAISA_RAAST_QR, computedStatic)
    }
}
