package com.sullam.sullumpos.core

import com.sullam.sullumpos.data.ItemEntity

data class CsvImportPreviewRow(
    val rowIndex: Int,
    val name: String,
    val salePriceMinor: Long?,
    val costMinor: Long,
    val qtyMilli: Long,
    val barcode: String?,
    val unit: String,
    val error: String?
)

object CsvUtils {
    private const val UTF8_BOM = "\uFEFF"

    fun buildItemsTemplateCsv(): String {
        return UTF8_BOM + buildString {
            appendLine("الاسم,سعر البيع,سعر الشراء,الكمية,الباركود,الوحدة")
            appendLine("زيت عباد الشمس 1 لتر,65,54,40,6221000000017,زجاجة")
            appendLine("سكر 1 كيلو,30,25,100,6221000000024,كيس")
        }
    }

    fun exportItemsToCsv(items: List<ItemEntity>): String {
        return UTF8_BOM + buildString {
            appendLine("الاسم,سعر البيع,سعر الشراء,الكمية,الباركود,الوحدة,النوع")
            items.forEach { item ->
                val safeName = "\"${item.name.replace("\"", "\"\"")}\""
                val sale = MoneyUtils.formatMinor(item.salePriceMinor, "", useArabicIndic = false, showCurrency = false)
                val cost = MoneyUtils.formatMinor(item.avgCostMinor, "", useArabicIndic = false, showCurrency = false)
                val qty = MoneyUtils.formatQty(item.qtyMilli, useArabicIndic = false)
                val barcode = item.barcode.orEmpty()
                val unit = item.unit
                appendLine("$safeName,$sale,$cost,$qty,$barcode,$unit,${item.itemType}")
            }
        }
    }

    fun parseItemsCsv(csvContent: String): List<CsvImportPreviewRow> {
        val clean = csvContent.removePrefix(UTF8_BOM).trim()
        if (clean.isEmpty()) return emptyList()
        val lines = clean.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        // Skip header if first row contains Arabic header words
        val startIndex = if (lines.first().contains("الاسم") || lines.first().lowercase().contains("name")) 1 else 0
        return lines.drop(startIndex).mapIndexed { idx, line ->
            val cols = splitCsvLine(line)
            val name = cols.getOrNull(0)?.trim().orEmpty()
            val saleStr = cols.getOrNull(1)?.trim().orEmpty()
            val costStr = cols.getOrNull(2)?.trim().orEmpty()
            val qtyStr = cols.getOrNull(3)?.trim().orEmpty()
            val barcode = cols.getOrNull(4)?.trim()?.takeIf { it.isNotEmpty() }
            val unit = cols.getOrNull(5)?.trim().takeIf { !it.isNullOrEmpty() } ?: "قطعة"

            val saleMinor = MoneyUtils.parseMoneyToMinor(saleStr)
            val costMinor = MoneyUtils.parseMoneyToMinor(costStr) ?: 0L
            val qtyMilli = MoneyUtils.parseQtyToMilli(qtyStr) ?: 0L

            val error = when {
                name.length < 2 -> "الاسم قصير أو فارغ"
                saleMinor == null || saleMinor < 0L -> "سعر البيع غير صحيح"
                else -> null
            }
            CsvImportPreviewRow(
                rowIndex = idx + 1,
                name = name,
                salePriceMinor = saleMinor,
                costMinor = costMinor.coerceAtLeast(0L),
                qtyMilli = qtyMilli,
                barcode = barcode,
                unit = unit,
                error = error
            )
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }
}
