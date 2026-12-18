package com.sullam.sullumpos.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import androidx.core.content.res.ResourcesCompat
import com.sullam.sullumpos.R
import com.sullam.sullumpos.data.InvoiceEntity
import com.sullam.sullumpos.data.InvoiceLineEntity
import com.sullam.sullumpos.data.ItemEntity
import com.sullam.sullumpos.data.LedgerEntryEntity
import com.sullam.sullumpos.data.PersonEntity
import com.sullam.sullumpos.data.ShopConfig
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.ReceiptSize
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    fun generateBarcodeBitmap(content: String, width: Int = 420, height: Int = 120): Bitmap? {
        return try {
            val matrix: BitMatrix = MultiFormatWriter().encode(
                content,
                BarcodeFormat.CODE_128,
                width,
                height
            )
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun generateQrBitmap(content: String, size: Int = 180): Bitmap? {
        return try {
            val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bmp.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap?): String? {
        bitmap ?: return null
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun esc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun wrapHtml(title: String, body: String, size: ReceiptSize, accentHex: String): String {
        val pageWidth = when (size) {
            ReceiptSize.THERMAL_58 -> "58mm"
            ReceiptSize.THERMAL_80 -> "80mm"
            ReceiptSize.A5 -> "148mm"
            ReceiptSize.A4 -> "210mm"
        }
        return """
            <!DOCTYPE html>
            <html dir="rtl" lang="ar">
            <head>
              <meta charset="utf-8" />
              <title>${esc(title)}</title>
              <style>
                @font-face {
                  font-family: 'PlexArabic';
                  src: url('file:///android_res/font/ibm_plex_sans_arabic_400.ttf');
                  font-weight: 400;
                }
                @font-face {
                  font-family: 'PlexArabic';
                  src: url('file:///android_res/font/ibm_plex_sans_arabic_700.ttf');
                  font-weight: 700;
                }
                * { box-sizing: border-box; font-family: 'PlexArabic', 'IBM Plex Sans Arabic', Tahoma, sans-serif; }
                body { margin: 0; padding: 12px; background: #fff; color: #1D2B22; direction: rtl; width: $pageWidth; max-width: 100%; }
                .header { text-align: center; border-bottom: 2px solid $accentHex; padding-bottom: 8px; margin-bottom: 10px; }
                .shop { font-size: 20px; font-weight: 800; color: $accentHex; margin: 0; }
                .muted { font-size: 12px; color: #4A5A50; }
                .badge { display: inline-block; padding: 3px 10px; border-radius: 12px; font-size: 12px; font-weight: 700; background: #E4F0E9; color: $accentHex; }
                .cancelled { position: fixed; top: 35%; left: 15%; transform: rotate(-25deg); font-size: 48px; font-weight: 900; color: rgba(179, 38, 30, 0.22); border: 4px solid rgba(179, 38, 30, 0.22); padding: 8px 24px; }
                table { width: 100%; border-collapse: collapse; margin-top: 8px; font-size: 12px; }
                th { background: $accentHex; color: #fff; padding: 6px 4px; text-align: right; }
                td { padding: 6px 4px; border-bottom: 1px solid #E6E1D0; }
                .totals { margin-top: 10px; border-top: 2px dashed #DAD5C4; padding-top: 8px; font-size: 13px; }
                .row { display: flex; justify-content: space-between; margin: 3px 0; }
                .grand { font-size: 17px; font-weight: 800; color: $accentHex; }
                .footer { text-align: center; margin-top: 14px; font-size: 11px; color: #5C6B62; border-top: 1px solid #E6E1D0; padding-top: 8px; }
                .debt { color: #B3261E; font-weight: 700; }
                .credit { color: #1E6B3F; font-weight: 700; }
                .qr { text-align: center; margin-top: 10px; }
              </style>
            </head>
            <body>$body</body>
            </html>
        """.trimIndent()
    }

    fun buildInvoiceHtml(
        shop: ShopConfig,
        invoice: InvoiceEntity,
        lines: List<InvoiceLineEntity>,
        size: ReceiptSize
    ): String {
        val ar = shop.useArabicIndicDigits
        val cur = shop.currency
        val fmt = { m: Long -> MoneyUtils.formatMinor(m, cur, ar) }
        val qrImg = if (shop.invoiceShowQr) {
            bitmapToBase64(generateQrBitmap("SULLAM|${invoice.number}|${invoice.totalMinor}|${invoice.dateMillis}"))
        } else null
        val rows = lines.joinToString("") { l ->
            """
            <tr>
              <td>${esc(l.nameSnapshot)}</td>
              <td>${MoneyUtils.formatQty(l.qtyMilli, ar)}</td>
              <td>${fmt(l.unitPriceMinor)}</td>
              <td><strong>${fmt(l.lineTotalMinor)}</strong></td>
            </tr>
            """.trimIndent()
        }
        val watermark = if (invoice.status == InvoiceStatus.CANCELLED.name) """<div class="cancelled">ملغاة</div>""" else ""
        val body = """
            $watermark
            <div class="header">
              <p class="shop">${esc(shop.name.ifBlank { "سُلّم" })}</p>
              ${if (shop.address.isNotBlank()) "<div class='muted'>${esc(shop.address)}</div>" else ""}
              ${if (shop.invoiceShowPhone && shop.phone.isNotBlank()) "<div class='muted'>${esc(MoneyUtils.formatDigits(shop.phone, ar))}</div>" else ""}
              ${if (shop.taxNo.isNotBlank()) "<div class='muted'>الرقم الضريبي: ${esc(MoneyUtils.formatDigits(shop.taxNo, ar))}</div>" else ""}
              ${if (shop.invoiceHeaderNote.isNotBlank()) "<div class='muted'>${esc(shop.invoiceHeaderNote)}</div>" else ""}
              <div style="margin-top:6px"><span class="badge">${esc(invoice.number)}</span></div>
            </div>
            <div class="row"><span>التاريخ:</span><span>${MoneyUtils.formatDateTime(invoice.dateMillis, ar)}</span></div>
            <div class="row"><span>العميل/المورد:</span><span>${esc(invoice.personNameSnapshot)}</span></div>
            <table>
              <thead><tr><th>الصنف</th><th>الكمية</th><th>السعر</th><th>الإجمالي</th></tr></thead>
              <tbody>$rows</tbody>
            </table>
            <div class="totals">
              <div class="row"><span>المجموع:</span><span>${fmt(invoice.subtotalMinor)}</span></div>
              ${if (shop.invoiceShowDiscount && invoice.discountMinor > 0L) "<div class='row'><span>الخصم:</span><span>− ${fmt(invoice.discountMinor)}</span></div>" else ""}
              ${if (shop.invoiceShowTax && invoice.taxMinor > 0L) "<div class='row'><span>الضريبة:</span><span>${fmt(invoice.taxMinor)}</span></div>" else ""}
              <div class="row grand"><span>الإجمالي النهائي:</span><span>${fmt(invoice.totalMinor)}</span></div>
              <div class="row"><span>المدفوع:</span><span class="credit">${fmt(invoice.paidMinor)}</span></div>
              ${if (invoice.dueMinor > 0L) "<div class='row'><span>المتبقي:</span><span class='debt'>${fmt(invoice.dueMinor)}</span></div>" else ""}
              ${if (invoice.changeMinor > 0L) "<div class='row'><span>الباقي للعميل:</span><span>${fmt(invoice.changeMinor)}</span></div>" else ""}
            </div>
            ${if (invoice.note.isNotBlank()) "<div class='muted' style='margin-top:6px'>ملاحظة: ${esc(invoice.note)}</div>" else ""}
            ${if (qrImg != null) "<div class='qr'><img src='$qrImg' width='110' height='110'/></div>" else ""}
            <div class="footer">${esc(shop.invoiceFooterNote)}<br/>أداة تنظيم داخلية — تطبيق سُلّم</div>
        """.trimIndent()
        return wrapHtml(invoice.number, body, size, shop.invoiceAccentHex)
    }

    fun buildStatementHtml(
        shop: ShopConfig,
        person: PersonEntity,
        entries: List<LedgerEntryEntity>,
        periodLabel: String
    ): String {
        val ar = shop.useArabicIndicDigits
        val cur = shop.currency
        val fmt = { m: Long -> MoneyUtils.formatMinor(m, cur, ar) }
        val balText = when {
            person.currentBalanceMinor > 0L -> if (person.type == "CUSTOMER") "عليه ${fmt(person.currentBalanceMinor)}" else "علينا له ${fmt(person.currentBalanceMinor)}"
            person.currentBalanceMinor < 0L -> if (person.type == "CUSTOMER") "له ${fmt(-person.currentBalanceMinor)}" else "المورد مدين لنا ${fmt(-person.currentBalanceMinor)}"
            else -> "خالص"
        }
        val rows = entries.joinToString("") { e ->
            val cls = if (e.deltaMinor >= 0L) "debt" else "credit"
            val sign = if (e.deltaMinor >= 0L) "+" else "−"
            val absVal = kotlin.math.abs(e.deltaMinor)
            """
            <tr>
              <td>${MoneyUtils.formatShortDate(e.dateMillis, ar)}</td>
              <td>${esc(e.description)}</td>
              <td class="$cls">$sign ${fmt(absVal)}</td>
              <td>${fmt(e.balanceAfterMinor)}</td>
            </tr>
            """.trimIndent()
        }
        val body = """
            <div class="header">
              <p class="shop">${esc(shop.name.ifBlank { "سُلّم" })}</p>
              <div class="muted">كشف حساب: <strong>${esc(person.name)}</strong> ${if (person.phone.isNotBlank()) "· ${esc(MoneyUtils.formatDigits(person.phone, ar))}" else ""}</div>
              <div class="muted">الفترة: ${esc(periodLabel)}</div>
              <div style="margin-top:8px"><span class="badge">الرصيد الحالي: $balText</span></div>
            </div>
            <table>
              <thead><tr><th>التاريخ</th><th>البيان</th><th>المبلغ</th><th>الرصيد</th></tr></thead>
              <tbody>$rows</tbody>
            </table>
            <div class="footer">${esc(shop.invoiceFooterNote)}</div>
        """.trimIndent()
        return wrapHtml("كشف حساب ${person.name}", body, ReceiptSize.A4, shop.invoiceAccentHex)
    }

    fun buildReportHtml(
        shop: ShopConfig,
        title: String,
        periodLabel: String,
        rows: List<Pair<String, String>>,
        tableHeaders: List<String> = emptyList(),
        tableRows: List<List<String>> = emptyList()
    ): String {
        val summaryHtml = rows.joinToString("") { (k, v) ->
            """<div class="row"><span>${esc(k)}</span><strong>${esc(v)}</strong></div>"""
        }
        val tableHtml = if (tableHeaders.isNotEmpty() && tableRows.isNotEmpty()) {
            val th = tableHeaders.joinToString("") { "<th>${esc(it)}</th>" }
            val trs = tableRows.joinToString("") { r ->
                "<tr>" + r.joinToString("") { "<td>${esc(it)}</td>" } + "</tr>"
            }
            "<table><thead><tr>$th</tr></thead><tbody>$trs</tbody></table>"
        } else ""
        val body = """
            <div class="header">
              <p class="shop">${esc(shop.name.ifBlank { "سُلّم" })}</p>
              <div style="font-size:16px;font-weight:700;margin-top:4px">${esc(title)}</div>
              <div class="muted">${esc(periodLabel)} · ${MoneyUtils.formatDate(System.currentTimeMillis(), shop.useArabicIndicDigits)}</div>
            </div>
            <div class="totals">$summaryHtml</div>
            $tableHtml
            <div class="footer">تم إنشاء التقرير محليًا عبر تطبيق سُلّم</div>
        """.trimIndent()
        return wrapHtml(title, body, ReceiptSize.A4, shop.invoiceAccentHex)
    }

    fun buildBarcodeLabelsHtml(shop: ShopConfig, items: List<ItemEntity>): String {
        val ar = shop.useArabicIndicDigits
        val cards = items.filter { !it.barcode.isNullOrBlank() }.joinToString("") { item ->
            val b64 = bitmapToBase64(generateBarcodeBitmap(item.barcode!!, 340, 80))
            val price = MoneyUtils.formatMinor(item.salePriceMinor, shop.currency, ar)
            """
            <div style="display:inline-block;width:47%;border:1px dashed #DAD5C4;border-radius:8px;padding:8px;margin:4px;text-align:center;vertical-align:top;">
              <div style="font-weight:700;font-size:13px">${esc(item.name)}</div>
              <div style="font-weight:800;font-size:15px;color:#1B5E3B">$price</div>
              ${if (b64 != null) "<img src='$b64' style='width:100%;height:auto;margin-top:4px;'/>" else ""}
              <div style="font-size:10px;color:#4A5A50">${esc(item.barcode!!)}</div>
            </div>
            """.trimIndent()
        }
        return wrapHtml("ملصقات الباركود", cards.ifBlank { "<p style='text-align:center'>مفيش أصناف ليها باركود</p>" }, ReceiptSize.A4, shop.invoiceAccentHex)
    }

    fun printWebView(context: Context, webView: WebView, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = webView.createPrintDocumentAdapter(jobName)
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    /**
     * Generates a real standalone PDF file saved in internal exports/ dir for direct sharing (WhatsApp/System)
     * without waiting for the print dialog. Uses Cairo typeface and native RTL text alignment.
     */
    fun exportTextLinesToPdfFile(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        lines: List<String>,
        footer: String
    ): File {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]"), "_")
        val file = File(dir, "$safeName.pdf")

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val typeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_400) ?: Typeface.DEFAULT
        val boldTypeface = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_700) ?: Typeface.create(typeface, Typeface.BOLD)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = boldTypeface
            color = Color.parseColor("#1B5E3B")
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#4A5A50")
            textSize = 13f
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#1D2B22")
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E6E1D0")
            strokeWidth = 1.2f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 52f

        canvas.drawText(title, pageWidth / 2f, y, titlePaint)
        y += 22f
        canvas.drawText(subtitle, pageWidth / 2f, y, subPaint)
        y += 18f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 24f

        for (line in lines) {
            if (y > pageHeight - 70f) {
                canvas.drawText(footer, pageWidth / 2f, pageHeight - 30f, subPaint)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
            if (line == "---") {
                canvas.drawLine(36f, y - 6f, pageWidth - 36f, y - 6f, linePaint)
                y += 10f
            } else {
                canvas.drawText(line, pageWidth - 40f, y, bodyPaint)
                y += 22f
            }
        }
        canvas.drawText(footer, pageWidth / 2f, pageHeight - 30f, subPaint)
        doc.finishPage(page)

        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
