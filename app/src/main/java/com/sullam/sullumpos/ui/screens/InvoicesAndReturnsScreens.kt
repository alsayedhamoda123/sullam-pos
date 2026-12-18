package com.sullam.sullumpos.ui.screens

import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.PdfExporter
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.ReceiptSize
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PillActionButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel

/** S28 — Invoices List Screen */
@Composable
fun InvoicesListScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onOpenInvoice: (String) -> Unit,
    onOpenNewReturn: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val invoices by vm.invoices.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var tab by remember { mutableIntStateOf(0) } // 0=بيع, 1=شراء, 2=مرتجعات, 3=الكل
    var query by remember { mutableStateOf("") }

    val filtered = remember(invoices, tab, query) {
        val norm = MoneyUtils.normalizeArabic(query)
        invoices.filter { inv ->
            if (inv.status == InvoiceStatus.HELD.name) return@filter false
            val typeOk = when (tab) {
                0 -> inv.type == InvoiceType.SALE.name
                1 -> inv.type == InvoiceType.PURCHASE.name
                2 -> inv.type == InvoiceType.SALE_RETURN.name || inv.type == InvoiceType.PURCHASE_RETURN.name
                else -> true
            }
            val qOk = norm.isEmpty() || inv.number.lowercase().contains(query.lowercase()) || MoneyUtils.normalizeArabic(inv.personNameSnapshot).contains(norm)
            typeOk && qOk
        }
    }
    val totalFiltered = remember(filtered) { filtered.filter { it.status == InvoiceStatus.ACTIVE.name }.sumOf { it.totalMinor } }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(
            title = "الفواتير",
            onBack = onBack,
            actions = {
                PillActionButton(text = "مرتجع جديد", icon = Icons.Rounded.AssignmentReturn, onClick = onOpenNewReturn, textColor = c.greenText)
            }
        )
        Box(Modifier.padding(horizontal = 16.dp)) {
            SegmentedToggle(listOf("بيع", "شراء", "مرتجع", "الكل"), tab, { tab = it })
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("دوّر برقم الفاتورة أو اسم العميل") },
            leadingIcon = { androidx.compose.material3.Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = c.card, unfocusedContainerColor = c.card),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        Text(
            "الإجمالي: ${MoneyUtils.formatMinor(totalFiltered, cur, ar)} · ${MoneyUtils.formatDigits(filtered.size.toString(), ar)} فاتورة",
            style = MaterialTheme.typography.titleSmall,
            color = c.inkSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        )
        if (filtered.isEmpty()) {
            EmptyStateView(icon = Icons.Rounded.ReceiptLong, title = "مفيش فواتير هنا لسه", subtitle = "أي عملية بيع أو شراء أو مرتجع هتظهر هنا تلقائي.")
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { inv ->
                    val statusColor = when {
                        inv.status == InvoiceStatus.CANCELLED.name -> c.inkSecondary
                        inv.dueMinor > 0L -> c.debtRed
                        else -> c.greenText
                    }
                    val statusText = when {
                        inv.status == InvoiceStatus.CANCELLED.name -> "ملغاة"
                        inv.dueMinor > 0L && inv.paidMinor > 0L -> "جزئية"
                        inv.dueMinor > 0L -> "آجلة"
                        else -> "مدفوعة"
                    }
                    SullamCard(onClick = { onOpenInvoice(inv.id) }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${inv.number} · ${inv.personNameSnapshot}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text(MoneyUtils.formatDateTime(inv.dateMillis, ar), style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(MoneyUtils.formatMinor(inv.totalMinor, cur, ar), fontWeight = FontWeight.ExtraBold, color = c.ink)
                                Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp)) {
                                    Text(statusText, color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** S29 — Invoice Detail Screen */
@Composable
fun InvoiceDetailScreen(
    vm: SullamViewModel,
    invoiceId: String,
    onBack: () -> Unit,
    onOpenPdf: () -> Unit,
    onOpenReturn: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val inv by vm.observeInvoice(invoiceId).collectAsState(initial = null)
    val lines by vm.observeInvoiceLines(invoiceId).collectAsState(initial = emptyList())
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = inv?.number ?: "تفاصيل الفاتورة", subtitle = inv?.personNameSnapshot, onBack = onBack)
        inv?.let { invoice ->
            LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (invoice.status == InvoiceStatus.CANCELLED.name) {
                    item {
                        SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed) {
                            Text("فاتورة ملغاة — السبب: ${invoice.cancelReason}", color = c.debtRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                item {
                    SullamCard {
                        SummaryRow("التاريخ", MoneyUtils.formatDateTime(invoice.dateMillis, ar))
                        SummaryRow("العميل / المورد", invoice.personNameSnapshot)
                        SummaryRow("المجموع", MoneyUtils.formatMinor(invoice.subtotalMinor, cur, ar))
                        if (invoice.discountMinor > 0L) SummaryRow("الخصم", "− ${MoneyUtils.formatMinor(invoice.discountMinor, cur, ar)}")
                        if (invoice.taxMinor > 0L) SummaryRow("الضريبة", MoneyUtils.formatMinor(invoice.taxMinor, cur, ar))
                        SummaryRow("الإجمالي النهائي", MoneyUtils.formatMinor(invoice.totalMinor, cur, ar), c.greenHero)
                        SummaryRow("المدفوع", MoneyUtils.formatMinor(invoice.paidMinor, cur, ar), c.greenText)
                        if (invoice.dueMinor > 0L) SummaryRow("المتبقي", MoneyUtils.formatMinor(invoice.dueMinor, cur, ar), c.debtRed)
                        if (vm.canViewProfit() && invoice.type == InvoiceType.SALE.name) {
                            SummaryRow("ربح الفاتورة", MoneyUtils.formatMinor(invoice.profitMinor, cur, ar), c.greenText)
                        }
                    }
                }
                item { Text("الأصناف (${MoneyUtils.formatDigits(lines.size.toString(), ar)})", style = MaterialTheme.typography.titleMedium, color = c.ink) }
                items(lines, key = { it.id }) { l ->
                    SullamCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(l.nameSnapshot, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text("${MoneyUtils.formatQty(l.qtyMilli, ar)} × ${MoneyUtils.formatMinor(l.unitPriceMinor, cur, ar)}", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            }
                            Text(MoneyUtils.formatMinor(l.lineTotalMinor, cur, ar), fontWeight = FontWeight.ExtraBold, color = c.ink)
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryGreenButton(text = "معاينة PDF / طباعة", icon = Icons.Rounded.PictureAsPdf, onClick = onOpenPdf, modifier = Modifier.weight(1f))
                        PillActionButton(
                            text = "واتساب",
                            icon = Icons.Rounded.Share,
                            textColor = c.greenText,
                            onClick = {
                                val text = "فاتورة ${invoice.number} - ${cfg.name}\nالإجمالي: ${MoneyUtils.formatMinor(invoice.totalMinor, cur, ar)}\nالمدفوع: ${MoneyUtils.formatMinor(invoice.paidMinor, cur, ar)}"
                                ShareUtils.openWhatsAppMessage(context, null, text)
                            }
                        )
                    }
                    if (invoice.status == InvoiceStatus.ACTIVE.name) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (invoice.type == InvoiceType.SALE.name || invoice.type == InvoiceType.PURCHASE.name) {
                                OutlineGreenButton(
                                    text = "عمل مرتجع",
                                    icon = Icons.Rounded.AssignmentReturn,
                                    onClick = { onOpenReturn(invoice.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (vm.canCancelInvoices()) {
                                PillActionButton(
                                    text = "إلغاء الفاتورة",
                                    icon = Icons.Rounded.Cancel,
                                    textColor = c.debtRed,
                                    onClick = { showCancelDialog = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog && inv != null) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = c.card,
            title = { Text("إلغاء الفاتورة ${inv!!.number}", color = c.debtRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("هنرجع الأصناف للمخزون، ونعدل حساب العميل والأرباح.", color = c.inkSecondary)
                    OutlinedTextField(value = cancelReason, onValueChange = { cancelReason = it }, label = { Text("سبب الإلغاء") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.cancelInvoice(inv!!.id, cancelReason.ifBlank { "إلغاء يدوي" }) {
                        showCancelDialog = false
                    }
                }) { Text("تأكيد الإلغاء", color = c.debtRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text("رجوع") } }
        )
    }
}

/** S30 — Invoice PDF Preview / Share / Print */
@Composable
fun InvoicePdfPreviewScreen(vm: SullamViewModel, invoiceId: String, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val inv by vm.observeInvoice(invoiceId).collectAsState(initial = null)
    val lines by vm.observeInvoiceLines(invoiceId).collectAsState(initial = emptyList())
    var size by remember { mutableStateOf(ReceiptSize.entries.firstOrNull { it.name == cfg.receiptSize } ?: ReceiptSize.THERMAL_80) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "معاينة PDF وطباعة", subtitle = inv?.number, onBack = onBack)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ReceiptSize.entries) { rs ->
                FilterPillChip(rs.label, size == rs, { size = rs })
            }
        }
        Spacer(Modifier.height(8.dp))
        inv?.let { invoice ->
            val html = remember(invoice, lines, size, cfg) { PdfExporter.buildInvoiceHtml(cfg, invoice, lines, size) }
            AndroidView(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp)),
                factory = { ctx ->
                    WebView(ctx).apply {
                        loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                update = { it.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null) }
            )
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryGreenButton(
                    text = "واتساب PDF",
                    icon = Icons.Rounded.Share,
                    onClick = {
                        val txtLines = buildList {
                            add("العميل: ${invoice.personNameSnapshot}")
                            add("التاريخ: ${MoneyUtils.formatDateTime(invoice.dateMillis, cfg.useArabicIndicDigits)}")
                            add("---")
                            lines.forEach { l ->
                                add("${l.nameSnapshot}  ×  ${MoneyUtils.formatQty(l.qtyMilli, cfg.useArabicIndicDigits)}  =  ${MoneyUtils.formatMinor(l.lineTotalMinor, cfg.currency, cfg.useArabicIndicDigits)}")
                            }
                            add("---")
                            add("الإجمالي: ${MoneyUtils.formatMinor(invoice.totalMinor, cfg.currency, cfg.useArabicIndicDigits)}")
                            add("المدفوع: ${MoneyUtils.formatMinor(invoice.paidMinor, cfg.currency, cfg.useArabicIndicDigits)}")
                            if (invoice.dueMinor > 0L) add("المتبقي: ${MoneyUtils.formatMinor(invoice.dueMinor, cfg.currency, cfg.useArabicIndicDigits)}")
                        }
                        val pdfFile = PdfExporter.exportTextLinesToPdfFile(context, invoice.number, cfg.name.ifBlank { "سُلّم" }, "فاتورة رقم ${invoice.number}", txtLines, cfg.invoiceFooterNote)
                        ShareUtils.shareFileToWhatsApp(context, pdfFile, "application/pdf", "فاتورة ${invoice.number}")
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlineGreenButton(
                    text = "طباعة / حفظ",
                    icon = Icons.Rounded.Print,
                    onClick = { webViewRef?.let { PdfExporter.printWebView(context, it, invoice.number) } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** S31 — Returns Screen (Sale / Purchase Return) */
@Composable
fun ReturnScreen(
    vm: SullamViewModel,
    originalInvoiceId: String?,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    val originalInv by if (originalInvoiceId != null) vm.observeInvoice(originalInvoiceId).collectAsState(initial = null) else remember { mutableStateOf(null) }
    val origLines by if (originalInvoiceId != null) vm.observeInvoiceLines(originalInvoiceId).collectAsState(initial = emptyList()) else remember { mutableStateOf(emptyList()) }
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var isSaleReturn by remember { mutableStateOf(true) }
    var settleOnBalance by remember { mutableStateOf(true) }
    var restockGoods by remember { mutableStateOf(true) }
    var reason by remember { mutableStateOf("") }
    val selectedLines = remember { mutableStateListOf<CartItem>() }
    var loadedOrig by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    if (originalInv != null && origLines.isNotEmpty() && !loadedOrig) {
        isSaleReturn = originalInv!!.type == InvoiceType.SALE.name
        origLines.forEach { ol ->
            selectedLines.add(
                CartItem(
                    itemId = ol.itemId,
                    name = ol.nameSnapshot,
                    unit = ol.unit,
                    unitPriceMinor = ol.unitPriceMinor,
                    unitCostMinor = ol.unitCostSnapshotMinor,
                    qtyMilli = ol.qtyMilli,
                    availableQtyMilli = ol.qtyMilli
                )
            )
        }
        loadedOrig = true
    }

    val total = selectedLines.sumOf { if (isSaleReturn) it.lineTotalMinor else MoneyUtils.calculateLineTotal(it.unitCostMinor, it.qtyMilli, it.discountMinor) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "تسجيل مرتجع", subtitle = originalInv?.number ?: "مرتجع حر", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (originalInvoiceId == null) {
                item {
                    SegmentedToggle(listOf("مرتجع بيع (من عميل)", "مرتجع شراء (لمورد)"), if (isSaleReturn) 0 else 1, { isSaleReturn = it == 0 })
                }
                item {
                    Text("اختار الأصناف المرتجعة", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items.take(20), key = { it.id }) { it ->
                            FilterPillChip(it.name, false, {
                                if (selectedLines.none { l -> l.itemId == it.id }) {
                                    selectedLines.add(CartItem(it.id, it.name, it.unit, it.salePriceMinor, it.avgCostMinor, 1000L, 999000L))
                                }
                            })
                        }
                    }
                }
            }
            items(selectedLines.indices.toList(), key = { idx -> "${selectedLines[idx].itemId}_$idx" }) { idx ->
                val l = selectedLines[idx]
                SullamCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(l.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text(MoneyUtils.formatMinor(if (isSaleReturn) l.unitPriceMinor else l.unitCostMinor, cur, ar), color = c.inkSecondary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                if (l.qtyMilli > 1000L) selectedLines[idx] = l.copy(qtyMilli = l.qtyMilli - 1000L)
                                else selectedLines.removeAt(idx)
                            }) { Text("−", color = c.debtRed, fontWeight = FontWeight.ExtraBold) }
                            Text(MoneyUtils.formatQty(l.qtyMilli, ar), fontWeight = FontWeight.ExtraBold, color = c.ink)
                            TextButton(onClick = {
                                val maxQ = if (originalInvoiceId != null) l.availableQtyMilli else Long.MAX_VALUE
                                if (l.qtyMilli + 1000L <= maxQ) selectedLines[idx] = l.copy(qtyMilli = l.qtyMilli + 1000L)
                            }) { Text("+", color = c.greenText, fontWeight = FontWeight.ExtraBold) }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("خصم من رصيد الحساب (بدل رد نقدي)", color = c.ink)
                    Switch(checked = settleOnBalance, onCheckedChange = { settleOnBalance = it })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("إرجاع البضاعة للمخزون (صالحة للبيع)", color = c.ink)
                    Switch(checked = restockGoods, onCheckedChange = { restockGoods = it })
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("سبب المرتجع") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                errorMsg?.let { Text(it, color = c.debtRed, fontWeight = FontWeight.Bold) }
            }
        }
        Surface(color = c.card, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("إجمالي المرتجع", color = c.inkSecondary)
                    Text(MoneyUtils.formatMinor(total, cur, ar), style = MaterialTheme.typography.headlineMedium, color = c.debtRed)
                }
                PrimaryGreenButton(
                    text = "تأكيد المرتجع",
                    onClick = {
                        vm.completeReturn(
                            isSaleReturn = isSaleReturn,
                            originalInvoiceId = originalInvoiceId,
                            personId = originalInv?.personId,
                            lines = selectedLines.toList(),
                            settleOnBalance = settleOnBalance && originalInv?.personId != null,
                            restockGoods = restockGoods,
                            reason = reason,
                            onSuccess = { onDone() },
                            onError = { errorMsg = it }
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
