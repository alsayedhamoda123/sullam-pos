package com.sullam.sullumpos.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

object MoneyUtils {
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    private val westernDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')

    fun newId(): String = UUID.randomUUID().toString()

    fun toArabicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(arabicDigits[ch - '0'])
            else if (ch == '.') sb.append('.')
            else sb.append(ch)
        }
        return sb.toString()
    }

    fun toWesternDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = arabicDigits.indexOf(ch)
            if (idx >= 0) sb.append(westernDigits[idx])
            else if (ch == '،') sb.append(',')
            else if (ch == '٫') sb.append('.')
            else sb.append(ch)
        }
        return sb.toString()
    }

    fun formatDigits(raw: String, useArabicIndic: Boolean): String =
        if (useArabicIndic) toArabicDigits(raw) else raw

    /**
     * Parses a user-entered money string (supporting Arabic or Western digits) into integer minor units (piasters).
     */
    fun parseMoneyToMinor(input: String): Long? {
        val clean = toWesternDigits(input)
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (clean.isEmpty()) return null
        val negative = clean.startsWith("-")
        val body = if (negative) clean.substring(1) else clean
        if (body.isEmpty()) return null
        val parts = body.split(".")
        if (parts.size > 2) return null
        val major = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null
        val minorStr = if (parts.size == 2) {
            val f = parts[1]
            if (!f.all { it.isDigit() }) return null
            when {
                f.isEmpty() -> "00"
                f.length == 1 -> "${f}0"
                else -> f.substring(0, 2)
            }
        } else "00"
        val minor = minorStr.toLongOrNull() ?: return null
        val total = major * 100L + minor
        return if (negative) -total else total
    }

    /**
     * Quantities are stored as Long milli-units (1 piece = 1000L, 0.5 kg = 500L) to avoid Float/Double errors.
     */
    fun parseQtyToMilli(input: String): Long? {
        val clean = toWesternDigits(input)
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (clean.isEmpty()) return null
        val parts = clean.split(".")
        if (parts.size > 2) return null
        val whole = parts[0].ifEmpty { "0" }.toLongOrNull() ?: return null
        val fracStr = if (parts.size == 2) {
            val f = parts[1]
            if (!f.all { it.isDigit() }) return null
            f.padEnd(3, '0').substring(0, 3)
        } else "000"
        val frac = fracStr.toLongOrNull() ?: return null
        return whole * 1000L + frac
    }

    fun formatQty(qtyMilli: Long, useArabicIndic: Boolean): String {
        val sign = if (qtyMilli < 0) "-" else ""
        val absVal = abs(qtyMilli)
        val whole = absVal / 1000L
        val frac = absVal % 1000L
        val raw = if (frac == 0L) {
            "$sign$whole"
        } else {
            val fracTrimmed = frac.toString().padStart(3, '0').trimEnd('0')
            "$sign$whole.$fracTrimmed"
        }
        return formatDigits(raw, useArabicIndic)
    }

    fun formatMinor(
        minor: Long,
        currency: String = "ج",
        useArabicIndic: Boolean = true,
        showCurrency: Boolean = true,
        forceDecimals: Boolean = false,
        hideValue: Boolean = false
    ): String {
        if (hideValue) return "••••"
        val negative = minor < 0
        val absVal = abs(minor)
        val major = absVal / 100L
        val frac = absVal % 100L

        val majorStr = major.toString()
        val withCommas = buildString {
            val len = majorStr.length
            for (i in majorStr.indices) {
                if (i > 0 && (len - i) % 3 == 0) append(if (useArabicIndic) '٬' else ',')
                append(majorStr[i])
            }
        }
        val numStr = if (forceDecimals || frac != 0L) {
            "$withCommas.${frac.toString().padStart(2, '0')}"
        } else {
            withCommas
        }
        val localized = if (useArabicIndic) toArabicDigits(numStr) else numStr
        val signed = if (negative) "− $localized" else localized
        return if (showCurrency && currency.isNotEmpty()) "$signed $currency" else signed
    }

    /**
     * Exact integer line total: (unitPriceMinor * qtyMilli) rounded half-up / 1000.
     */
    fun calculateLineTotal(unitPriceMinor: Long, qtyMilli: Long, discountMinor: Long = 0L): Long {
        val gross = (unitPriceMinor * qtyMilli + (if (unitPriceMinor * qtyMilli >= 0) 500L else -500L)) / 1000L
        return (gross - discountMinor).coerceAtLeast(0L)
    }

    /**
     * Exact integer line cost: (unitCostMinor * qtyMilli) / 1000.
     */
    fun calculateLineCost(unitCostMinor: Long, qtyMilli: Long): Long {
        val prod = unitCostMinor * qtyMilli
        return (prod + (if (prod >= 0) 500L else -500L)) / 1000L
    }

    /**
     * Exact integer line profit = lineTotal - lineCost.
     */
    fun calculateLineProfit(unitPriceMinor: Long, unitCostMinor: Long, qtyMilli: Long, discountMinor: Long = 0L): Long {
        return calculateLineTotal(unitPriceMinor, qtyMilli, discountMinor) - calculateLineCost(unitCostMinor, qtyMilli)
    }

    /**
     * Weighted Average Cost in minor units.
     * Example: oldQty=10 (10000L), oldCost=1000L (10.00), newQty=10 (10000L), newCost=1200L (12.00) -> 1100L (11.00).
     */
    fun calculateWeightedAverageCost(
        oldQtyMilli: Long,
        oldCostMinor: Long,
        purchasedQtyMilli: Long,
        purchaseUnitCostMinor: Long
    ): Long {
        if (purchasedQtyMilli <= 0L) return oldCostMinor
        val effectiveOldQty = oldQtyMilli.coerceAtLeast(0L)
        val totalQty = effectiveOldQty + purchasedQtyMilli
        if (totalQty <= 0L) return purchaseUnitCostMinor
        val oldValue = effectiveOldQty * oldCostMinor
        val newValue = purchasedQtyMilli * purchaseUnitCostMinor
        return ((oldValue + newValue) + totalQty / 2L) / totalQty
    }

    /**
     * Tax computation in basis points (e.g., 14% = 1400 bps).
     */
    fun calculateTaxMinor(amountAfterDiscount: Long, taxRateBps: Int, taxInclusive: Boolean): Long {
        if (taxRateBps <= 0 || amountAfterDiscount <= 0L) return 0L
        return if (taxInclusive) {
            // Included tax = total * rate / (10000 + rate)
            (amountAfterDiscount * taxRateBps + (10000L + taxRateBps) / 2L) / (10000L + taxRateBps)
        } else {
            (amountAfterDiscount * taxRateBps + 5000L) / 10000L
        }
    }

    fun calculatePercentDiscount(subtotal: Long, percentBps: Int): Long {
        if (subtotal <= 0L || percentBps <= 0) return 0L
        return (subtotal * percentBps + 5000L) / 10000L
    }

    fun applyRounding(amountMinor: Long, roundToMinor: Long): Long {
        if (roundToMinor <= 1L) return amountMinor
        val half = roundToMinor / 2L
        return ((amountMinor + half) / roundToMinor) * roundToMinor
    }

    fun formatPercent(part: Long, total: Long, useArabicIndic: Boolean): String {
        if (total <= 0L) return formatDigits("0%", useArabicIndic)
        val pct = ((part.toDouble() / total.toDouble()) * 100.0).roundToLong()
        return formatDigits("$pct%", useArabicIndic)
    }

    fun normalizeArabic(text: String): String {
        return text
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[\u064B-\u065F\u0670]"), "") // diacritics
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace("ـ", "")
    }

    fun formatInvoiceNumber(prefix: String, sequence: Long): String {
        return "$prefix-${sequence.toString().padStart(6, '0')}"
    }

    fun generateInternalBarcode(seed: Long): String {
        val body = "200" + seed.toString().padStart(9, '0').takeLast(9)
        var sum = 0
        for (i in body.indices) {
            val digit = body[i] - '0'
            sum += if (i % 2 == 0) digit else digit * 3
        }
        val check = (10 - (sum % 10)) % 10
        return body + check
    }

    fun startOfDay(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDay(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun startOfWeek(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(millis)
        cal.add(Calendar.DAY_OF_YEAR, -6)
        return cal.timeInMillis
    }

    fun startOfMonth(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(millis)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    fun startOfYear(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(millis)
        cal.set(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun formatDate(millis: Long, useArabicIndic: Boolean): String {
        val sdf = SimpleDateFormat("d MMM yyyy", Locale("ar", "EG"))
        val raw = sdf.format(millis)
        return if (useArabicIndic) toArabicDigits(raw) else toWesternDigits(raw)
    }

    fun formatShortDate(millis: Long, useArabicIndic: Boolean): String {
        val sdf = SimpleDateFormat("d MMM", Locale("ar", "EG"))
        val raw = sdf.format(millis)
        return if (useArabicIndic) toArabicDigits(raw) else toWesternDigits(raw)
    }

    fun formatDateTime(millis: Long, useArabicIndic: Boolean): String {
        val sdf = SimpleDateFormat("d MMM yyyy · h:mm a", Locale("ar", "EG"))
        val raw = sdf.format(millis)
        return if (useArabicIndic) toArabicDigits(raw) else toWesternDigits(raw)
    }

    fun formatTimeOnly(millis: Long, useArabicIndic: Boolean): String {
        val sdf = SimpleDateFormat("h:mm a", Locale("ar", "EG"))
        val raw = sdf.format(millis)
        return if (useArabicIndic) toArabicDigits(raw) else toWesternDigits(raw)
    }

    fun formatDayName(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الإثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            Calendar.FRIDAY -> "الجمعة"
            else -> ""
        }
    }

    fun formatDayHeader(millis: Long, useArabicIndic: Boolean): String {
        val today = startOfDay()
        val target = startOfDay(millis)
        val diffDays = ((today - target) / 86_400_000L).toInt()
        val dayName = formatDayName(millis)
        val dateStr = formatDate(millis, useArabicIndic)
        return when (diffDays) {
            0 -> "النهارده · $dayName $dateStr"
            1 -> "امبارح · $dayName $dateStr"
            else -> "$dayName · $dateStr"
        }
    }

    fun addDays(millis: Long, deltaDays: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(millis)
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return cal.timeInMillis
    }

    fun formatMonthName(monthIndex0: Int): String {
        val months = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        return months.getOrElse(monthIndex0.coerceIn(0, 11)) { "" }
    }

    fun relativeArabicTime(millis: Long, useArabicIndic: Boolean): String {
        if (millis <= 0L) return "لا توجد حركات"
        val now = System.currentTimeMillis()
        val diffDays = ((startOfDay(now) - startOfDay(millis)) / 86_400_000L).toInt()
        return when {
            diffDays <= 0 -> "النهارده"
            diffDays == 1 -> "امبارح"
            diffDays == 2 -> "من يومين"
            diffDays in 3..10 -> "من ${formatDigits(diffDays.toString(), useArabicIndic)} أيام"
            else -> "من ${formatDigits(diffDays.toString(), useArabicIndic)} يوم"
        }
    }

    fun daysSince(millis: Long): Int {
        if (millis <= 0L) return 0
        return ((startOfDay(System.currentTimeMillis()) - startOfDay(millis)) / 86_400_000L).toInt().coerceAtLeast(0)
    }

    fun daysUntil(millis: Long): Int {
        return ((startOfDay(millis) - startOfDay(System.currentTimeMillis())) / 86_400_000L).toInt()
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 4..11 -> "صباح الخير"
            hour in 12..17 -> "مساء النور"
            else -> "مساء الخير"
        }
    }
}
