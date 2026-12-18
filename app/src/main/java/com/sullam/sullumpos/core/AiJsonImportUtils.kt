package com.sullam.sullumpos.core

import org.json.JSONArray
import org.json.JSONObject

data class AiItemPreviewRow(
    val rowIndex: Int,
    val name: String,
    val salePriceMinor: Long?,
    val costPriceMinor: Long,
    val qtyMilli: Long,
    val minQtyMilli: Long,
    val unit: String,
    val categoryName: String,
    val barcode: String?,
    val itemType: String, // GOODS or SERVICE
    val note: String,
    val error: String?
)

data class AiPersonPreviewRow(
    val rowIndex: Int,
    val name: String,
    val type: String, // CUSTOMER or SUPPLIER
    val phone: String,
    val address: String,
    val openingBalanceMinor: Long,
    val creditLimitMinor: Long,
    val note: String,
    val error: String?
)

object AiJsonImportUtils {

    fun buildItemsPrompt(shopName: String, currency: String): String {
        val label = shopName.ifBlank { "محلي" }
        return """
أنت مساعد إدخال بيانات لتطبيق «سُلّم» (Sullam) لإدارة المحلات ونقطة البيع والحسابات أوفلاين.
المحل اسمه: "$label" والعملة: "$currency".

المطلوب: حوّل قائمة الأصناف التي سأعطيك إياها إلى كود JSON فقط (بدون أي شرح قبل أو بعد الكود) بالشكل التالي بالضبط:

```json
{
  "items": [
    {
      "name": "سكر 1 كيلو",
      "salePrice": 35.0,
      "costPrice": 28.0,
      "qty": 50,
      "minQty": 10,
      "unit": "كيس",
      "category": "مواد غذائية",
      "barcode": "6221000000024",
      "itemType": "GOODS",
      "note": ""
    }
  ]
}
```

قواعد مهمة جداً:
1. استخدم أرقام إنجليزية فقط (0-9) داخل الـ JSON بدون رموز عملة.
2. الحقل `name` و`salePrice` إجباريان.
3. لو `costPrice` أو `qty` أو `minQty` غير مذكور ضع `0`.
4. لو `barcode` غير موجود ضع `null` ولا تخترع باركود.
5. `itemType` يكون `"GOODS"` للبضائع أو `"SERVICE"` للخدمات بدون مخزون.
6. `unit` تكون مثل: `"قطعة"`, `"كيس"`, `"علبة"`, `"زجاجة"`, `"كيلو"`.
7. اكتب الرد كود JSON صالح فقط داخل ```json ... ```.

الآن حوّل القائمة التالية:
(الصق هنا الأصناف أو الفاتورة أو صور الأسعار)
        """.trimIndent()
    }

    fun buildPeoplePrompt(shopName: String, currency: String): String {
        val label = shopName.ifBlank { "محلي" }
        return """
أنت مساعد إدخال بيانات لتطبيق «سُلّم» (Sullam) لإدارة حسابات العملاء والموردين أوفلاين.
المحل اسمه: "$label" والعملة: "$currency".

المطلوب: حوّل قائمة العملاء أو الموردين التي سأعطيك إياها إلى كود JSON فقط (بدون أي شرح قبل أو بعد الكود) بالشكل التالي بالضبط:

```json
{
  "people": [
    {
      "name": "أبو علي",
      "type": "CUSTOMER",
      "phone": "01012345678",
      "address": "شارع النيل",
      "openingBalance": 500.0,
      "creditLimit": 2000.0,
      "note": ""
    }
  ]
}
```

قواعد مهمة جداً:
1. `type` يكون `"CUSTOMER"` للعميل أو `"SUPPLIER"` للمورد.
2. `openingBalance` بالأرقام الإنجليزية فقط:
   - رقم موجب (+) يعني العميل «عليه» فلوس للمحل (أو المحل عليه للمورد).
   - رقم سالب (-) يعني العميل «له» فلوس زيادة عندنا.
   - لو الحساب خالص أو غير مذكور ضع `0`.
3. `phone` و`address` و`note` نصية فارغة `""` لو غير متوفرة.
4. `creditLimit` حد الدين الأقصى للعميل (`0` يعني بدون حد).
5. اكتب الرد كود JSON صالح فقط داخل ```json ... ```.

الآن حوّل القائمة التالية:
(الصق هنا أسماء العملاء أو الموردين وأرصدتهم)
        """.trimIndent()
    }

    /**
     * Extracts clean JSON object or array even if wrapped in markdown code fences or extra AI prose.
     */
    fun extractJsonPayload(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        val fenced = fenceRegex.find(trimmed)?.groupValues?.getOrNull(1)?.trim()
        val candidate = fenced ?: trimmed

        val firstObj = candidate.indexOf('{')
        val firstArr = candidate.indexOf('[')
        val start = when {
            firstObj == -1 && firstArr == -1 -> return candidate
            firstObj == -1 -> firstArr
            firstArr == -1 -> firstObj
            else -> minOf(firstObj, firstArr)
        }
        val endChar = if (candidate[start] == '{') '}' else ']'
        val end = candidate.lastIndexOf(endChar)
        return if (end > start) candidate.substring(start, end + 1).trim() else candidate
    }

    private fun JSONObject.optMoneyMinor(vararg keys: String): Long? {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val v = opt(k) ?: continue
            val minor = when (v) {
                is Number -> MoneyUtils.parseMoneyToMinor(v.toString())
                is String -> MoneyUtils.parseMoneyToMinor(v)
                else -> null
            }
            if (minor != null) return minor
        }
        return null
    }

    private fun JSONObject.optQtyMilli(vararg keys: String): Long? {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val v = opt(k) ?: continue
            val q = when (v) {
                is Number -> MoneyUtils.parseQtyToMilli(v.toString())
                is String -> MoneyUtils.parseQtyToMilli(v)
                else -> null
            }
            if (q != null) return q
        }
        return null
    }

    private fun JSONObject.optCleanString(vararg keys: String): String {
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val s = optString(k, "").trim()
            if (s.isNotEmpty() && s.lowercase() != "null") return s
        }
        return ""
    }

    fun parseItemsJson(rawInput: String): Result<List<AiItemPreviewRow>> = runCatching {
        val clean = extractJsonPayload(rawInput)
        require(clean.isNotBlank()) { "مفيش نص JSON لقراءته" }
        val arr: JSONArray = if (clean.startsWith("[")) {
            JSONArray(clean)
        } else {
            val root = JSONObject(clean)
            when {
                root.has("items") -> root.getJSONArray("items")
                root.has("products") -> root.getJSONArray("products")
                root.has("data") -> root.getJSONArray("data")
                else -> throw IllegalArgumentException("ملقيناش قائمة items داخل الـ JSON")
            }
        }
        val rows = mutableListOf<AiItemPreviewRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optCleanString("name", "title", "الاسم")
            val saleMinor = o.optMoneyMinor("salePrice", "price", "sale_price", "سعر_البيع")
            val costMinor = o.optMoneyMinor("costPrice", "cost", "buyPrice", "cost_price", "سعر_الشراء") ?: 0L
            val qtyMilli = o.optQtyMilli("qty", "quantity", "stock", "الكمية") ?: 0L
            val minQtyMilli = o.optQtyMilli("minQty", "min_qty", "minStock", "حد_الطلب") ?: 0L
            val unit = o.optCleanString("unit", "الوحدة").ifBlank { "قطعة" }
            val cat = o.optCleanString("category", "categoryName", "التصنيف")
            val barcode = o.optCleanString("barcode", "sku", "الباركود").takeIf { it.isNotBlank() }
                ?.let { MoneyUtils.toWesternDigits(it) }
            val rawType = o.optCleanString("itemType", "type").uppercase()
            val itemType = if (rawType == "SERVICE" || rawType == "خدمة") "SERVICE" else "GOODS"
            val note = o.optCleanString("note", "notes", "ملاحظة")

            val err = when {
                name.length < 2 -> "الاسم قصير أو ناقص"
                saleMinor == null || saleMinor < 0L -> "سعر البيع غير صحيح"
                else -> null
            }
            rows.add(
                AiItemPreviewRow(
                    rowIndex = i + 1,
                    name = name.ifBlank { "صنف ${i + 1}" },
                    salePriceMinor = saleMinor,
                    costPriceMinor = costMinor.coerceAtLeast(0L),
                    qtyMilli = qtyMilli,
                    minQtyMilli = minQtyMilli.coerceAtLeast(0L),
                    unit = unit,
                    categoryName = cat,
                    barcode = barcode,
                    itemType = itemType,
                    note = note,
                    error = err
                )
            )
        }
        require(rows.isNotEmpty()) { "القائمة فاضية" }
        rows
    }

    fun parsePeopleJson(rawInput: String): Result<List<AiPersonPreviewRow>> = runCatching {
        val clean = extractJsonPayload(rawInput)
        require(clean.isNotBlank()) { "مفيش نص JSON لقراءته" }
        val arr: JSONArray = if (clean.startsWith("[")) {
            JSONArray(clean)
        } else {
            val root = JSONObject(clean)
            when {
                root.has("people") -> root.getJSONArray("people")
                root.has("customers") -> root.getJSONArray("customers")
                root.has("suppliers") -> root.getJSONArray("suppliers")
                root.has("data") -> root.getJSONArray("data")
                else -> throw IllegalArgumentException("ملقيناش قائمة people أو customers داخل الـ JSON")
            }
        }
        val rows = mutableListOf<AiPersonPreviewRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optCleanString("name", "fullName", "الاسم")
            val rawType = o.optCleanString("type", "role", "النوع").uppercase()
            val type = if (rawType == "SUPPLIER" || rawType == "مورد") "SUPPLIER" else "CUSTOMER"
            val phone = MoneyUtils.toWesternDigits(o.optCleanString("phone", "mobile", "الهاتف"))
            val address = o.optCleanString("address", "العنوان")
            val openingMinor = o.optMoneyMinor("openingBalance", "balance", "debt", "الرصيد") ?: 0L
            val creditLimit = (o.optMoneyMinor("creditLimit", "limit", "حد_الدين") ?: 0L).coerceAtLeast(0L)
            val note = o.optCleanString("note", "notes", "ملاحظة")

            val err = if (name.length < 2) "الاسم قصير أو ناقص" else null
            rows.add(
                AiPersonPreviewRow(
                    rowIndex = i + 1,
                    name = name.ifBlank { "شخص ${i + 1}" },
                    type = type,
                    phone = phone,
                    address = address,
                    openingBalanceMinor = openingMinor,
                    creditLimitMinor = creditLimit,
                    note = note,
                    error = err
                )
            )
        }
        require(rows.isNotEmpty()) { "القائمة فاضية" }
        rows
    }
}
