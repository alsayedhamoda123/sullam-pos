package com.sullam.sullumpos

import com.sullam.sullumpos.core.AiJsonImportUtils
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.SecurityUtils
import com.sullam.sullumpos.data.InvoiceEntity
import com.sullam.sullumpos.data.InvoiceLineEntity
import com.sullam.sullumpos.data.LedgerEntryEntity
import com.sullam.sullumpos.ui.screens.PersonTimelineEntry
import com.sullam.sullumpos.ui.screens.buildPersonDayGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests verifying Sullam's core financial, numeral, search, barcode, and security calculations
 * (scenarios T1–T12 from Sullam Requirements AR).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SullamCalculationsTest {

    @Test
    fun t1_lineTotalCostAndProfit_exactIntegerMath() {
        // 3 units * 45.00 EGP sale, 35.00 EGP cost -> revenue 135.00, cost 105.00, profit 30.00
        val revenue = MoneyUtils.calculateLineTotal(unitPriceMinor = 4500L, qtyMilli = 3000L)
        val cost = MoneyUtils.calculateLineCost(unitCostMinor = 3500L, qtyMilli = 3000L)
        val profit = MoneyUtils.calculateLineProfit(unitPriceMinor = 4500L, unitCostMinor = 3500L, qtyMilli = 3000L)

        assertEquals(13500L, revenue)
        assertEquals(10500L, cost)
        assertEquals(3000L, profit)
    }

    @Test
    fun t2_fractionalQuantity_halfKilo() {
        // 0.5 kg * 80.00 EGP = 40.00 EGP
        val qtyMilli = MoneyUtils.parseQtyToMilli("٠.٥")
        assertEquals(500L, qtyMilli)
        assertEquals(4000L, MoneyUtils.calculateLineTotal(8000L, qtyMilli!!))
    }

    @Test
    fun t3_weightedAverageCost_10Then10AtDifferentPrices() {
        // 10 units @ 10.00 + 10 units @ 12.00 => avg 11.00
        val avg = MoneyUtils.calculateWeightedAverageCost(
            oldQtyMilli = 10000L,
            oldCostMinor = 1000L,
            purchasedQtyMilli = 10000L,
            purchaseUnitCostMinor = 1200L
        )
        assertEquals(1100L, avg)
    }

    @Test
    fun t4_weightedAverageCost_fromZeroOrNegativeStock() {
        val avg = MoneyUtils.calculateWeightedAverageCost(
            oldQtyMilli = -2000L,
            oldCostMinor = 800L,
            purchasedQtyMilli = 5000L,
            purchaseUnitCostMinor = 1500L
        )
        assertEquals(1500L, avg)
    }

    @Test
    fun t5_percentDiscountAndRounding() {
        // 10% discount on 250.00 = 25.00
        assertEquals(2500L, MoneyUtils.calculatePercentDiscount(25000L, 1000))
        // Rounding 1024 to nearest 50 (0.50) => 1000; 1026 => 1050
        assertEquals(1000L, MoneyUtils.applyRounding(1024L, 50L))
        assertEquals(1050L, MoneyUtils.applyRounding(1026L, 50L))
    }

    @Test
    fun t6_taxExclusiveAndInclusive_14Percent() {
        // Exclusive: 100.00 * 14% = 14.00
        assertEquals(1400L, MoneyUtils.calculateTaxMinor(10000L, 1400, taxInclusive = false))
        // Inclusive: 114.00 contains 14.00 tax
        assertEquals(1400L, MoneyUtils.calculateTaxMinor(11400L, 1400, taxInclusive = true))
    }

    @Test
    fun t7_arabicIndicAndWesternNumeralFormattingAndParsing() {
        val formattedAr = MoneyUtils.formatMinor(4825000L, "ج", useArabicIndic = true)
        assertEquals("٤٨٬٢٥٠ ج", formattedAr)

        val formattedEn = MoneyUtils.formatMinor(4825000L, "ج", useArabicIndic = false)
        assertEquals("48,250 ج", formattedEn)

        assertEquals(12550L, MoneyUtils.parseMoneyToMinor("١٢٥.٥٠"))
        assertEquals(12550L, MoneyUtils.parseMoneyToMinor("125.5"))
        assertEquals("١٬٢٥٠.٧٥ ج", MoneyUtils.formatMinor(125075L, "ج", useArabicIndic = true))
    }

    @Test
    fun t8_arabicSearchNormalization() {
        assertEquals(MoneyUtils.normalizeArabic("أحمد"), MoneyUtils.normalizeArabic("احمد"))
        assertEquals(MoneyUtils.normalizeArabic("إبراهيم"), MoneyUtils.normalizeArabic("ابراهيم"))
        assertEquals(MoneyUtils.normalizeArabic("مدرسة"), MoneyUtils.normalizeArabic("مدرسه"))
        assertEquals(MoneyUtils.normalizeArabic("منى"), MoneyUtils.normalizeArabic("مني"))
        assertEquals(MoneyUtils.normalizeArabic("سُلّم"), MoneyUtils.normalizeArabic("سلم"))
    }

    @Test
    fun t9_internalEan13BarcodeGeneration() {
        val code = MoneyUtils.generateInternalBarcode(123L)
        assertEquals(13, code.length)
        assertTrue(code.startsWith("200"))
        assertTrue(code.all { it.isDigit() })
    }

    @Test
    fun t10_invoiceNumberFormatting() {
        assertEquals("S-000042", MoneyUtils.formatInvoiceNumber("S", 42L))
        assertEquals("P-000001", MoneyUtils.formatInvoiceNumber("P", 1L))
    }

    @Test
    fun t11_pinHashingAndVerification() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin("1234", salt)
        assertTrue(SecurityUtils.verifyPin("1234", salt, hash))
        assertFalse(SecurityUtils.verifyPin("9999", salt, hash))
    }

    @Test
    fun t12_backupAesGcmEncryptDecryptRoundTrip() {
        val sample = """{"shop":"سُلّم","items":[]}"""
        val encrypted = SecurityUtils.encryptPayload(sample, "secret123")
        assertTrue(encrypted.startsWith("SULLAM_ENC_V1:"))
        val decrypted = SecurityUtils.decryptPayload(encrypted, "secret123")
        assertEquals(sample, decrypted)
    }

    @Test
    fun t13_aiJsonImport_itemsWithMarkdownFences() {
        val raw = """
            إليك الأصناف المطلوبة:
            ```json
            {
              "items": [
                {
                  "name": "سكر 1 كيلو",
                  "salePrice": 35.5,
                  "costPrice": 28,
                  "qty": 50,
                  "minQty": 10,
                  "unit": "كيس",
                  "category": "مواد غذائية",
                  "barcode": "6221000000024",
                  "itemType": "GOODS"
                },
                {
                  "name": "توصيل للمنازل",
                  "salePrice": 15,
                  "itemType": "SERVICE"
                }
              ]
            }
            ```
        """.trimIndent()
        val parsed = AiJsonImportUtils.parseItemsJson(raw).getOrThrow()
        assertEquals(2, parsed.size)
        assertEquals("سكر 1 كيلو", parsed[0].name)
        assertEquals(3550L, parsed[0].salePriceMinor)
        assertEquals(2800L, parsed[0].costPriceMinor)
        assertEquals(50000L, parsed[0].qtyMilli)
        assertEquals("GOODS", parsed[0].itemType)
        assertEquals(null, parsed[0].error)
        assertEquals("SERVICE", parsed[1].itemType)
        assertEquals(1500L, parsed[1].salePriceMinor)
    }

    @Test
    fun t14_aiJsonImport_peopleParsing() {
        val raw = """
            {
              "people": [
                {"name": "أبو علي", "type": "CUSTOMER", "phone": "٠١٠١٢٣٤٥٦٧٨", "openingBalance": 500, "creditLimit": 2000},
                {"name": "شركة النور", "type": "SUPPLIER", "openingBalance": -250.5}
              ]
            }
        """.trimIndent()
        val parsed = AiJsonImportUtils.parsePeopleJson(raw).getOrThrow()
        assertEquals(2, parsed.size)
        assertEquals("CUSTOMER", parsed[0].type)
        assertEquals("01012345678", parsed[0].phone)
        assertEquals(50000L, parsed[0].openingBalanceMinor)
        assertEquals(200000L, parsed[0].creditLimitMinor)
        assertEquals(null, parsed[0].error)
        assertEquals("SUPPLIER", parsed[1].type)
        assertEquals(-25050L, parsed[1].openingBalanceMinor)
    }

    @Test
    fun t15_aiJsonImport_flagsInvalidRows() {
        val raw = """
            [
              {"name": "أ", "salePrice": 10},
              {"name": "شاي أحمر", "salePrice": -5},
              {"name": "زيت ذرة", "salePrice": 85}
            ]
        """.trimIndent()
        val parsed = AiJsonImportUtils.parseItemsJson(raw).getOrThrow()
        assertEquals(3, parsed.size)
        assertTrue(parsed[0].error != null)
        assertTrue(parsed[1].error != null)
        assertEquals(null, parsed[2].error)
    }

    @Test
    fun t16_personDayGroups_mergesCashInvoicesAndDeduplicatesLedger() {
        val today = MoneyUtils.startOfDay() + 10 * 3_600_000L
        val yesterday = MoneyUtils.addDays(today, -1) + 15 * 3_600_000L

        val invCash = InvoiceEntity(
            id = "inv1",
            number = "S-000001",
            type = "SALE",
            dateMillis = today,
            personId = "p1",
            personNameSnapshot = "أبو علي",
            totalMinor = 7000L,
            paidMinor = 7000L,
            dueMinor = 0L,
            paymentMethod = "CASH",
            status = "ACTIVE"
        )
        val invCredit = InvoiceEntity(
            id = "inv2",
            number = "S-000002",
            type = "SALE",
            dateMillis = yesterday,
            personId = "p1",
            personNameSnapshot = "أبو علي",
            totalMinor = 10000L,
            paidMinor = 4000L,
            dueMinor = 6000L,
            paymentMethod = "PARTIAL",
            status = "ACTIVE"
        )
        val line1 = InvoiceLineEntity(
            invoiceId = "inv1", itemId = "i1", nameSnapshot = "سكر",
            unit = "كيس", qtyMilli = 2000L, unitPriceMinor = 3500L,
            unitCostSnapshotMinor = 2800L, lineTotalMinor = 7000L
        )
        val ledgerInvoiceDup = LedgerEntryEntity(
            personId = "p1", dateMillis = yesterday, entryType = "INVOICE",
            refId = "inv2", description = "فاتورة آجلة", deltaMinor = 6000L, balanceAfterMinor = 6000L
        )
        val ledgerPayment = LedgerEntryEntity(
            personId = "p1", dateMillis = today + 60_000L, entryType = "PAYMENT",
            description = "دفعة نقدية", deltaMinor = -2000L, balanceAfterMinor = 4000L
        )

        val groups = buildPersonDayGroups(
            invoices = listOf(invCash, invCredit),
            allLines = listOf(line1),
            ledger = listOf(ledgerInvoiceDup, ledgerPayment)
        )
        assertEquals(2, groups.size)
        // Today group has payment + cash invoice (2 entries), newest first
        assertEquals(2, groups[0].entries.size)
        assertTrue(groups[0].entries[0] is PersonTimelineEntry.LedgerOnlyEntry)
        val cashInvEntry = groups[0].entries[1] as PersonTimelineEntry.InvoiceEntry
        assertEquals(1, cashInvEntry.lines.size)
        assertEquals("سكر", cashInvEntry.lines[0].nameSnapshot)
        // Yesterday group deduplicated ledgerInvoiceDup -> only 1 entry
        assertEquals(1, groups[1].entries.size)
    }

    @Test
    fun t17_dayHeaderAndTimeHelpers() {
        val today = System.currentTimeMillis()
        val yesterday = MoneyUtils.addDays(today, -1)
        assertTrue(MoneyUtils.formatDayHeader(today, true).startsWith("النهارده"))
        assertTrue(MoneyUtils.formatDayHeader(yesterday, true).startsWith("امبارح"))
        assertTrue(MoneyUtils.formatTimeOnly(today, true).isNotBlank())
    }
}
