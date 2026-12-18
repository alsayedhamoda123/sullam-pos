package com.sullam.sullumpos.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.data.ExpenseEntity
import com.sullam.sullumpos.data.InvoiceEntity
import com.sullam.sullumpos.data.InvoiceLineEntity
import com.sullam.sullumpos.data.PaymentEntity
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel
import java.util.Calendar

private sealed class DayEvent(val timestamp: Long, val key: String, val filterType: String) {
    class SaleOrPurchaseOrReturn(
        val invoice: InvoiceEntity,
        val lines: List<InvoiceLineEntity>,
        category: String
    ) : DayEvent(invoice.dateMillis, "ev_inv_${invoice.id}", category)

    class PaymentEvent(val payment: PaymentEntity) :
        DayEvent(payment.dateMillis, "ev_pay_${payment.id}", "payment")

    class ExpenseEvent(val expense: ExpenseEntity) :
        DayEvent(expense.dateMillis, "ev_exp_${expense.id}", "expense")
}

private data class DayAggregate(
    val dayStartMillis: Long,
    val salesMinor: Long,
    val purchasesMinor: Long,
    val returnsMinor: Long,
    val netProfitMinor: Long,
    val collectionsMinor: Long,
    val supplierPaidMinor: Long,
    val expensesMinor: Long,
    val cashSalesMinor: Long,
    val walletSalesMinor: Long,
    val creditSalesMinor: Long,
    val invoiceCount: Int,
    val customerCount: Int
)

private fun computeDayAggregate(
    dayStartMillis: Long,
    invoices: List<InvoiceEntity>,
    payments: List<PaymentEntity>,
    expenses: List<ExpenseEntity>
): DayAggregate {
    val start = MoneyUtils.startOfDay(dayStartMillis)
    val end = MoneyUtils.endOfDay(dayStartMillis)

    val dayInvs = invoices.filter { it.status == InvoiceStatus.ACTIVE.name && it.dateMillis in start..end }
    val salesInvs = dayInvs.filter { it.type == InvoiceType.SALE.name }
    val purchaseInvs = dayInvs.filter { it.type == InvoiceType.PURCHASE.name }
    val saleReturnInvs = dayInvs.filter { it.type == InvoiceType.SALE_RETURN.name }

    val salesMinor = salesInvs.sumOf { it.totalMinor }
    val purchasesMinor = purchaseInvs.sumOf { it.totalMinor }
    val returnsMinor = saleReturnInvs.sumOf { it.totalMinor }
    val grossProfit = salesInvs.sumOf { it.profitMinor } - saleReturnInvs.sumOf { it.profitMinor }

    val dayPays = payments.filter { it.dateMillis in start..end }
    val collectionsMinor = dayPays.filter { it.direction == "IN" }.sumOf { it.amountMinor } +
        salesInvs.sumOf { it.paidMinor }
    val supplierPaidMinor = dayPays.filter { it.direction == "OUT" }.sumOf { it.amountMinor } +
        purchaseInvs.sumOf { it.paidMinor }

    val dayExps = expenses.filter { it.deletedAt == null && !it.isOwnerWithdrawal && it.dateMillis in start..end }
    val expensesMinor = dayExps.sumOf { it.amountMinor }

    val cashSalesMinor = salesInvs.filter { it.paymentMethod == "CASH" || it.paymentMethod == "PARTIAL" }.sumOf { it.paidMinor }
    val walletSalesMinor = salesInvs.filter { it.paymentMethod == "WALLET" || it.paymentMethod == "TRANSFER" }.sumOf { it.paidMinor }
    val creditSalesMinor = salesInvs.sumOf { it.dueMinor }

    val uniqueCustomers = salesInvs.map { it.personId ?: it.personNameSnapshot }.toSet().size

    return DayAggregate(
        dayStartMillis = start,
        salesMinor = salesMinor,
        purchasesMinor = purchasesMinor,
        returnsMinor = returnsMinor,
        netProfitMinor = grossProfit - expensesMinor,
        collectionsMinor = collectionsMinor,
        supplierPaidMinor = supplierPaidMinor,
        expensesMinor = expensesMinor,
        cashSalesMinor = cashSalesMinor,
        walletSalesMinor = walletSalesMinor,
        creditSalesMinor = creditSalesMinor,
        invoiceCount = salesInvs.size,
        customerCount = uniqueCustomers
    )
}

/** Complete Day Detail Screen: Full stats + hour-by-hour activity log for any chosen day */
@Composable
fun DayDetailScreen(
    vm: SullamViewModel,
    initialDayMillis: Long = System.currentTimeMillis(),
    onBack: () -> Unit,
    onOpenInvoice: (String) -> Unit,
    onOpenPerson: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val allLines by vm.allInvoiceLines.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val hide by vm.hideNumbers.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val cur = shop.currency
    val canProfit = vm.canViewProfit()

    var selectedDayStart by remember(initialDayMillis) { mutableLongStateOf(MoneyUtils.startOfDay(initialDayMillis)) }
    var eventFilter by remember { mutableStateOf("all") } // all, sale, payment, purchase, expense, return
    var newestFirst by remember { mutableStateOf(true) }

    val todayStart = remember { MoneyUtils.startOfDay() }
    val agg = remember(selectedDayStart, invoices, payments, expenses) {
        computeDayAggregate(selectedDayStart, invoices, payments, expenses)
    }

    val events = remember(selectedDayStart, invoices, allLines, payments, expenses, eventFilter, newestFirst) {
        val start = MoneyUtils.startOfDay(selectedDayStart)
        val end = MoneyUtils.endOfDay(selectedDayStart)
        val linesByInv = allLines.groupBy { it.invoiceId }
        val list = mutableListOf<DayEvent>()

        invoices.filter { it.status == InvoiceStatus.ACTIVE.name && it.dateMillis in start..end }.forEach { inv ->
            val cat = when (inv.type) {
                InvoiceType.SALE.name -> "sale"
                InvoiceType.PURCHASE.name -> "purchase"
                else -> "return"
            }
            list.add(DayEvent.SaleOrPurchaseOrReturn(inv, linesByInv[inv.id].orEmpty(), cat))
        }
        payments.filter { it.dateMillis in start..end }.forEach { p ->
            list.add(DayEvent.PaymentEvent(p))
        }
        expenses.filter { it.deletedAt == null && it.dateMillis in start..end }.forEach { e ->
            list.add(DayEvent.ExpenseEvent(e))
        }

        val filtered = if (eventFilter == "all") list else list.filter { it.filterType == eventFilter }
        if (newestFirst) filtered.sortedByDescending { it.timestamp } else filtered.sortedBy { it.timestamp }
    }

    val fmt = { m: Long -> MoneyUtils.formatMinor(m, cur, ar, hideValue = hide) }

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDayStart }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                selectedDayStart = MoneyUtils.startOfDay(picked.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "سجل وإحصائيات اليوم", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Day Navigator Bar
            item {
                SullamCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { selectedDayStart = MoneyUtils.addDays(selectedDayStart, -1) },
                            modifier = Modifier.testTag("day_prev_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "اليوم السابق", tint = c.ink)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { openDatePicker() }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = c.greenHero, modifier = Modifier.size(16.dp))
                                Text(
                                    text = MoneyUtils.formatDayHeader(selectedDayStart, ar),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (selectedDayStart != todayStart) {
                                TextButton(onClick = { selectedDayStart = todayStart }) {
                                    Text("رجوع لليوم", color = c.greenText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = MoneyUtils.addDays(selectedDayStart, 1)
                                if (next <= todayStart) selectedDayStart = next
                            },
                            enabled = selectedDayStart < todayStart,
                            modifier = Modifier.testTag("day_next_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "اليوم التالي",
                                tint = if (selectedDayStart < todayStart) c.ink else c.inkSecondary.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }

            // Hero Daily Summary Card
            item {
                Surface(
                    color = c.greenHero,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("إجمالي مبيعات اليوم", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                                Text(
                                    text = fmt(agg.salesMinor),
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.gold
                                )
                            }
                            if (canProfit) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("صافي المكسب", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                                    Text(
                                        text = fmt(agg.netProfitMinor),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (agg.netProfitMinor >= 0L) Color.White else c.debtRedSoft
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "فواتير البيع: ${MoneyUtils.formatDigits(agg.invoiceCount.toString(), ar)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "عدد العملاء: ${MoneyUtils.formatDigits(agg.customerCount.toString(), ar)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "الحركات: ${MoneyUtils.formatDigits(events.size.toString(), ar)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.gold
                            )
                        }
                    }
                }
            }

            // 2x2 Breakdown Grid
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DayMiniStatCard("تحصيلات / مدفوعات", fmt(agg.collectionsMinor), c.greenSoft, c.greenText, Modifier.weight(1f))
                    DayMiniStatCard("المشتريات", fmt(agg.purchasesMinor), c.card, c.ink, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DayMiniStatCard("المصروفات", fmt(agg.expensesMinor), c.debtRedSoft, c.debtRed, Modifier.weight(1f))
                    DayMiniStatCard("المرتجعات", fmt(agg.returnsMinor), c.goldSoft, c.goldText, Modifier.weight(1f))
                }
            }

            // Cash vs Credit Breakdown Bar
            if (agg.salesMinor > 0L) {
                item {
                    val total = (agg.cashSalesMinor + agg.walletSalesMinor + agg.creditSalesMinor).coerceAtLeast(1L)
                    val cashFrac = (agg.cashSalesMinor.toFloat() / total).coerceIn(0f, 1f)
                    val walletFrac = (agg.walletSalesMinor.toFloat() / total).coerceIn(0f, 1f)
                    val creditFrac = (agg.creditSalesMinor.toFloat() / total).coerceIn(0f, 1f)
                    SullamCard(contentPadding = PaddingValues(14.dp)) {
                        Text("توزيع المبيعات (كاش / تحويل / آجل)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(c.segmentTrack)
                        ) {
                            if (cashFrac > 0f) Box(Modifier.weight(cashFrac).fillMaxHeight().background(c.greenHero))
                            if (walletFrac > 0f) Box(Modifier.weight(walletFrac).fillMaxHeight().background(c.gold))
                            if (creditFrac > 0f) Box(Modifier.weight(creditFrac).fillMaxHeight().background(c.debtRed))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("كاش: ${fmt(agg.cashSalesMinor)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.greenText)
                            Text("تحويل: ${fmt(agg.walletSalesMinor)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.goldText)
                            Text("آجل: ${fmt(agg.creditSalesMinor)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.debtRed)
                        }
                    }
                }
            }

            // Timeline Header + Order Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("السجل الزمني لليوم", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    TextButton(onClick = { newestFirst = !newestFirst }) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp), tint = c.greenText)
                        Spacer(Modifier.width(4.dp))
                        Text(if (newestFirst) "الأحدث أولاً" else "الأقدم أولاً", color = c.greenText, fontWeight = FontWeight.Bold)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterPillChip("الكل", eventFilter == "all", { eventFilter = "all" }) }
                    item { FilterPillChip("المبيعات", eventFilter == "sale", { eventFilter = "sale" }) }
                    item { FilterPillChip("الدفعات", eventFilter == "payment", { eventFilter = "payment" }) }
                    item { FilterPillChip("المشتريات", eventFilter == "purchase", { eventFilter = "purchase" }) }
                    item { FilterPillChip("المصروفات", eventFilter == "expense", { eventFilter = "expense" }, selectedBg = c.debtRed) }
                    item { FilterPillChip("المرتجعات", eventFilter == "return", { eventFilter = "return" }, selectedBg = c.goldText) }
                }
            }

            if (events.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Today,
                        title = "مفيش حركات في اليوم ده",
                        subtitle = "جرّب تختار يوم تاني أو تغير فلتر السجل."
                    )
                }
            } else {
                items(events, key = { it.key }) { event ->
                    when (event) {
                        is DayEvent.SaleOrPurchaseOrReturn -> DayInvoiceEventCard(
                            invoice = event.invoice,
                            lines = event.lines,
                            currency = cur,
                            ar = ar,
                            hide = hide,
                            onClick = { onOpenInvoice(event.invoice.id) },
                            onPersonClick = event.invoice.personId?.let { pid -> { onOpenPerson(pid) } }
                        )
                        is DayEvent.PaymentEvent -> DayPaymentEventCard(
                            payment = event.payment,
                            currency = cur,
                            ar = ar,
                            hide = hide,
                            onClick = { onOpenPerson(event.payment.personId) }
                        )
                        is DayEvent.ExpenseEvent -> DayExpenseEventCard(
                            expense = event.expense,
                            currency = cur,
                            ar = ar,
                            hide = hide
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun DayMiniStatCard(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, SullamThemeTokens.colors.borderStrong)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = SullamThemeTokens.colors.inkSecondary, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun DayInvoiceEventCard(
    invoice: InvoiceEntity,
    lines: List<InvoiceLineEntity>,
    currency: String,
    ar: Boolean,
    hide: Boolean,
    onClick: () -> Unit,
    onPersonClick: (() -> Unit)?
) {
    val c = SullamThemeTokens.colors
    val isSale = invoice.type == InvoiceType.SALE.name
    val isPurchase = invoice.type == InvoiceType.PURCHASE.name
    val isReturn = !isSale && !isPurchase
    val icon: ImageVector = when {
        isReturn -> Icons.Rounded.AssignmentReturn
        isPurchase -> Icons.Rounded.ShoppingBag
        else -> Icons.Rounded.ShoppingCart
    }
    val tintBg = when {
        isReturn -> c.goldSoft
        isPurchase -> c.segmentTrack
        else -> c.greenSoft
    }
    val tintFg = when {
        isReturn -> c.goldText
        isPurchase -> c.ink
        else -> c.greenText
    }
    val actionWord = when {
        isReturn -> if (invoice.type == InvoiceType.PURCHASE_RETURN.name) "مرتجع شراء من" else "مرتجع من"
        isPurchase -> "شراء من"
        else -> "اشترى"
    }
    val itemsSummary = if (lines.isEmpty()) "بدون تفاصيل أصناف" else lines.joinToString("، ") {
        "${it.nameSnapshot} × ${MoneyUtils.formatQty(it.qtyMilli, ar)}"
    }

    SullamCard(onClick = onClick, contentPadding = PaddingValues(13.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(tintBg), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tintFg, modifier = Modifier.size(19.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${invoice.personNameSnapshot} · $actionWord (${paymentMethodLabelAr(invoice.paymentMethod)})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${MoneyUtils.formatTimeOnly(invoice.dateMillis, ar)} · #${MoneyUtils.formatDigits(invoice.number, ar)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSecondary
                        )
                    }
                }
                Text(
                    text = MoneyUtils.formatMinor(invoice.totalMinor, currency, ar, hideValue = hide),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = tintFg
                )
            }
            Text(
                text = itemsSummary,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = c.inkSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "مدفوع: ${MoneyUtils.formatMinor(invoice.paidMinor, currency, ar, hideValue = hide)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.greenText
                    )
                    if (invoice.dueMinor > 0L) {
                        Text(
                            text = "آجل: ${MoneyUtils.formatMinor(invoice.dueMinor, currency, ar, hideValue = hide)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = c.debtRed
                        )
                    }
                }
                if (onPersonClick != null) {
                    Text(
                        text = "فتح الحساب ‹",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.greenHero,
                        modifier = Modifier.clickable { onPersonClick() }.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayPaymentEventCard(
    payment: PaymentEntity,
    currency: String,
    ar: Boolean,
    hide: Boolean,
    onClick: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val isIn = payment.direction == "IN"
    val bg = if (isIn) c.greenSoft else c.debtRedSoft
    val fg = if (isIn) c.greenText else c.debtRed
    SullamCard(onClick = onClick, contentPadding = PaddingValues(13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (isIn) "دفعة من ${payment.personNameSnapshot}" else "سداد للمورد ${payment.personNameSnapshot}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${MoneyUtils.formatTimeOnly(payment.dateMillis, ar)} · ${paymentMethodLabelAr(payment.method)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary
                    )
                }
                if (payment.note.isNotBlank()) {
                    Text(payment.note, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                }
            }
            Text(
                text = "${if (isIn) "+" else "−"} ${MoneyUtils.formatMinor(payment.amountMinor, currency, ar, hideValue = hide)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = fg
            )
        }
    }
}

@Composable
private fun DayExpenseEventCard(
    expense: ExpenseEntity,
    currency: String,
    ar: Boolean,
    hide: Boolean
) {
    val c = SullamThemeTokens.colors
    SullamCard(contentPadding = PaddingValues(13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(c.debtRedSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MoneyOff, contentDescription = null, tint = c.debtRed, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (expense.isOwnerWithdrawal) "مسحوب مالك: ${expense.categoryNameSnapshot}" else "مصروف: ${expense.categoryNameSnapshot}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.ink
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(13.dp))
                    Text(
                        text = MoneyUtils.formatTimeOnly(expense.dateMillis, ar) + (if (expense.note.isNotBlank()) " · ${expense.note}" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "− ${MoneyUtils.formatMinor(expense.amountMinor, currency, ar, hideValue = hide)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = c.debtRed
            )
        }
    }
}

/** 7-Day Weekly Report Screen: Overview + interactive 7-day bar chart + tap any day to drill down */
@Composable
fun WeeklyReportScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onOpenDay: (Long) -> Unit
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val payments by vm.payments.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val hide by vm.hideNumbers.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val cur = shop.currency
    val canProfit = vm.canViewProfit()

    var weekEndDayStart by remember { mutableLongStateOf(MoneyUtils.startOfDay()) }
    val todayStart = remember { MoneyUtils.startOfDay() }

    val daysAgg = remember(weekEndDayStart, invoices, payments, expenses) {
        (6 downTo 0).map { offset ->
            val dayMs = MoneyUtils.addDays(weekEndDayStart, -offset)
            computeDayAggregate(dayMs, invoices, payments, expenses)
        }
    }

    val weekSales = remember(daysAgg) { daysAgg.sumOf { it.salesMinor } }
    val weekProfit = remember(daysAgg) { daysAgg.sumOf { it.netProfitMinor } }
    val weekCollections = remember(daysAgg) { daysAgg.sumOf { it.collectionsMinor } }
    val weekExpenses = remember(daysAgg) { daysAgg.sumOf { it.expensesMinor } }
    val weekInvoices = remember(daysAgg) { daysAgg.sumOf { it.invoiceCount } }
    val maxDaySales = remember(daysAgg) { daysAgg.maxOfOrNull { it.salesMinor }?.coerceAtLeast(1L) ?: 1L }

    val fmt = { m: Long -> MoneyUtils.formatMinor(m, cur, ar, hideValue = hide) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "تقرير الأسبوع (٧ أيام)", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Week Navigator
            item {
                SullamCard(contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(
                            onClick = { weekEndDayStart = MoneyUtils.addDays(weekEndDayStart, -7) },
                            modifier = Modifier.testTag("week_prev_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "الأسبوع السابق", tint = c.ink)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${MoneyUtils.formatShortDate(daysAgg.first().dayStartMillis, ar)}  ←  ${MoneyUtils.formatShortDate(daysAgg.last().dayStartMillis, ar)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.ink
                            )
                            Text(
                                text = if (weekEndDayStart == todayStart) "آخر ٧ أيام" else "أسبوع سابق",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = MoneyUtils.addDays(weekEndDayStart, 7)
                                weekEndDayStart = if (next > todayStart) todayStart else next
                            },
                            enabled = weekEndDayStart < todayStart,
                            modifier = Modifier.testTag("week_next_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "الأسبوع التالي",
                                tint = if (weekEndDayStart < todayStart) c.ink else c.inkSecondary.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }

            // Hero Weekly Summary
            item {
                Surface(color = c.greenHero, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("مبيعات الأسبوع", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                                Text(fmt(weekSales), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold), color = c.gold)
                            }
                            if (canProfit) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("صافي مكسب الأسبوع", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                                    Text(fmt(weekProfit), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                                }
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("تحصيلات: ${fmt(weekCollections)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            Text("مصروفات: ${fmt(weekExpenses)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.debtRedSoft)
                            Text("${MoneyUtils.formatDigits(weekInvoices.toString(), ar)} فاتورة", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.gold)
                        }
                    }
                }
            }

            // Interactive 7-Day Bar Chart (tap any day column!)
            item {
                SullamCard(contentPadding = PaddingValues(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("مقارنة الـ ٧ أيام", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                        Text("اضغط على أي يوم لفتح سجله", style = MaterialTheme.typography.labelSmall, color = c.greenText)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(148.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        daysAgg.forEach { d ->
                            val frac = (d.salesMinor.toFloat() / maxDaySales.toFloat()).coerceIn(0f, 1f)
                            val isToday = d.dayStartMillis == todayStart
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenDay(d.dayStartMillis) }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = if (d.salesMinor > 0L) MoneyUtils.formatMinor(d.salesMinor, "", ar, false, hideValue = hide) else "٠",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = c.inkSecondary,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .height((frac * 92f).dp.coerceAtLeast(if (d.salesMinor > 0L) 10.dp else 4.dp))
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            when {
                                                isToday -> c.gold
                                                d.salesMinor > 0L -> c.greenHero
                                                else -> c.segmentTrack
                                            }
                                        )
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = MoneyUtils.formatDayName(d.dayStartMillis).take(5),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 10.sp),
                                    color = if (isToday) c.greenHero else c.inkSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("تفاصيل كل يوم", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink, modifier = Modifier.padding(top = 4.dp))
            }

            // 7 clickable Day cards (newest first)
            items(daysAgg.reversed(), key = { it.dayStartMillis }) { d ->
                val isToday = d.dayStartMillis == todayStart
                val hasActivity = d.invoiceCount > 0 || d.collectionsMinor > 0L || d.expensesMinor > 0L || d.purchasesMinor > 0L
                SullamCard(
                    onClick = { onOpenDay(d.dayStartMillis) },
                    borderColor = if (isToday) c.greenHero.copy(alpha = 0.6f) else c.borderStrong,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isToday) c.goldSoft else if (hasActivity) c.greenSoft else c.segmentTrack),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = MoneyUtils.formatDayName(d.dayStartMillis).take(2),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isToday) c.goldText else if (hasActivity) c.greenHero else c.inkSecondary
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = MoneyUtils.formatDayHeader(d.dayStartMillis, ar),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.ink
                            )
                            Text(
                                text = if (hasActivity) {
                                    "${MoneyUtils.formatDigits(d.invoiceCount.toString(), ar)} فاتورة · تحصيلات ${fmt(d.collectionsMinor)} · مصروف ${fmt(d.expensesMinor)}"
                                } else {
                                    "لا توجد حركات مسجلة في هذا اليوم"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = fmt(d.salesMinor),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (d.salesMinor > 0L) c.greenHero else c.inkSecondary
                            )
                            if (canProfit && d.salesMinor > 0L) {
                                Text(
                                    text = "ربح: ${fmt(d.netProfitMinor)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (d.netProfitMinor >= 0L) c.greenText else c.debtRed
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
