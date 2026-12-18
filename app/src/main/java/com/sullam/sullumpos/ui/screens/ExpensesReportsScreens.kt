package com.sullam.sullumpos.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sullam.sullumpos.core.CsvUtils
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.PdfExporter
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.data.ExpenseEntity
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.PeriodFilter
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PillActionButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SimpleBarChart
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel
import java.io.File
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

// ===========================
// S32 — Expenses List
// ===========================
@Composable
fun ExpensesListScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onAddExpense: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val hide by vm.hideNumbers.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    var periodIdx by remember { mutableIntStateOf(2) } // Month default

    val period = when (periodIdx) {
        0 -> PeriodFilter.TODAY
        1 -> PeriodFilter.WEEK
        2 -> PeriodFilter.MONTH
        else -> PeriodFilter.YEAR
    }
    val (startMs, endMs) = remember(period) { vm.periodRange(period) }
    val filtered = remember(expenses, startMs, endMs) {
        expenses.filter { it.dateMillis in startMs..endMs }
    }
    val totalOperating = filtered.filter { !it.isOwnerWithdrawal }.sumOf { it.amountMinor }
    val totalWithdrawals = filtered.filter { it.isOwnerWithdrawal }.sumOf { it.amountMinor }

    val byCategory = remember(filtered) {
        filtered.filter { !it.isOwnerWithdrawal }
            .groupBy { it.categoryNameSnapshot }
            .map { (name, list) -> name to list.sumOf { it.amountMinor } }
            .sortedByDescending { it.second }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "المصروفات", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf("اليوم", "الأسبوع", "الشهر", "السنة"),
                    selectedIndex = periodIdx,
                    onSelected = { periodIdx = it }
                )
            }

            item {
                SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed.copy(alpha = 0.25f)) {
                    Text("إجمالي مصروفات التشغيل", style = MaterialTheme.typography.bodyMedium, color = c.debtRed)
                    Text(
                        text = MoneyUtils.formatMinor(totalOperating, shop.currency, ar, hideValue = hide),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.debtRed
                    )
                    if (totalWithdrawals > 0L) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "مسحوبات المالك (خارج الربح): ${MoneyUtils.formatMinor(totalWithdrawals, shop.currency, ar, hideValue = hide)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSecondary
                        )
                    }
                }
            }

            if (byCategory.isNotEmpty()) {
                item {
                    SullamCard {
                        Text("توزيع المصروفات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        SimpleBarChart(bars = byCategory.take(6), highlightLast = false, useMutedRed = true)
                        Spacer(Modifier.height(10.dp))
                        byCategory.forEach { (catName, amt) ->
                            val pct = if (totalOperating > 0L) ((amt * 100) / totalOperating).toInt() else 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(catName, style = MaterialTheme.typography.bodyMedium, color = c.ink)
                                Text(
                                    text = "${MoneyUtils.formatMinor(amt, shop.currency, ar, hideValue = hide)} (${MoneyUtils.formatDigits("$pct%", ar)})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = c.debtRed
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "مفيش مصروفات في الفترة دي",
                        subtitle = "سجّل الإيجار والكهرباء والمرتبات علشان صافي مكسبك يطلع مظبوط",
                        actionText = "+ مصروف جديد",
                        onAction = onAddExpense
                    )
                }
            } else {
                items(filtered, key = { it.id }) { exp ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (exp.isOwnerWithdrawal) c.goldSoft else c.debtRedSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (exp.isOwnerWithdrawal) Icons.Rounded.AccountBalanceWallet else Icons.Rounded.TrendingDown,
                                    contentDescription = null,
                                    tint = if (exp.isOwnerWithdrawal) c.goldText else c.debtRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(exp.categoryNameSnapshot, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                    if (exp.isOwnerWithdrawal) {
                                        Surface(color = c.goldSoft, shape = RoundedCornerShape(8.dp)) {
                                            Text("سحب شخصي", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = c.goldText)
                                        }
                                    }
                                    if (exp.recurringType != "NONE") {
                                        Surface(color = c.greenSoft, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                if (exp.recurringType == "DAILY") "يومي" else "شهري",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.greenText
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append(MoneyUtils.formatDate(exp.dateMillis, ar))
                                        if (exp.note.isNotBlank()) append(" · ${exp.note}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = MoneyUtils.formatMinor(exp.amountMinor, shop.currency, ar, hideValue = hide),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (exp.isOwnerWithdrawal) c.goldText else c.debtRed
                            )
                            IconButton(onClick = { vm.trashExpense(exp.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المصروف", tint = c.inkSecondary)
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.bg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AccentGoldButton(
                text = "+ مصروف جديد",
                onClick = onAddExpense,
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_expense_button"
            )
        }
    }
}

// ===========================
// S33 — Add / Edit Expense
// ===========================
@Composable
fun AddEditExpenseScreen(
    vm: SullamViewModel,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val categories by vm.expenseCategories.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits

    var amountText by remember { mutableStateOf("") }
    var selectedCatId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id ?: "") }
    var note by remember { mutableStateOf("") }
    var isOwnerWithdrawal by remember { mutableStateOf(false) }
    var recurringType by remember { mutableStateOf("NONE") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "مصروف جديد", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SullamCard {
                    Text("المبلغ (${shop.currency})", style = MaterialTheme.typography.labelLarge, color = c.inkSecondary)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        placeholder = { Text(MoneyUtils.formatDigits("0", ar)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_amount_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (errorMsg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(errorMsg!!, color = c.debtRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                SullamCard {
                    Text("البند", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    val rows = categories.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { cat ->
                                    val selected = cat.id == selectedCatId
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) c.greenHero else c.bg,
                                        border = if (selected) null else BorderStroke(1.dp, c.cardBorder),
                                        onClick = { selectedCatId = cat.id }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                cat.name,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) Color.White else c.ink,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            item {
                SullamCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مسحوبات شخصية للمالك", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            Text("متتخصمش من صافي مكسب المحل", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                        }
                        Switch(
                            checked = isOwnerWithdrawal,
                            onCheckedChange = { isOwnerWithdrawal = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = c.greenHero)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = c.cardBorder)
                    Text("التكرار", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("NONE" to "مرة واحدة", "DAILY" to "يومي", "MONTHLY" to "شهري").forEach { (key, label) ->
                            FilterPillChip(
                                label = label,
                                selected = recurringType == key,
                                onClick = { recurringType = key }
                            )
                        }
                    }
                }
            }

            item {
                SullamCard {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        minLines = 2
                    )
                }
            }
        }

        Box(modifier = Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "حفظ المصروف",
                onClick = {
                    val amountMinor = MoneyUtils.parseMoneyToMinor(amountText)
                    if (amountMinor == null || amountMinor <= 0L) {
                        errorMsg = "اكتب مبلغ صحيح أكبر من صفر"
                        return@PrimaryGreenButton
                    }
                    val cat = categories.firstOrNull { it.id == selectedCatId }
                    vm.saveExpense(
                        ExpenseEntity(
                            categoryId = cat?.id ?: "other",
                            categoryNameSnapshot = if (isOwnerWithdrawal) "مسحوبات المالك" else (cat?.name ?: "أخرى"),
                            amountMinor = amountMinor,
                            note = note.trim(),
                            isOwnerWithdrawal = isOwnerWithdrawal,
                            recurringType = recurringType
                        )
                    ) { onBack() }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_expense_button"
            )
        }
    }
}

// ===========================
// S34 — Reports Hub
// ===========================
@Composable
fun ReportsHubScreen(
    vm: SullamViewModel,
    onOpenProfit: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenInvoices: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenDayClose: () -> Unit,
    onOpenPreview: (String) -> Unit,
    onOpenDayDetail: () -> Unit = {},
    onOpenWeekly: () -> Unit = {}
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val allLines by vm.allInvoiceLines.collectAsStateWithLifecycle()
    val hide by vm.hideNumbers.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val canViewProfit = vm.canViewProfit()

    var periodIdx by remember { mutableIntStateOf(2) } // Month default
    val period = when (periodIdx) {
        0 -> PeriodFilter.TODAY
        1 -> PeriodFilter.WEEK
        2 -> PeriodFilter.MONTH
        else -> PeriodFilter.YEAR
    }
    val (startMs, endMs) = remember(period) { vm.periodRange(period) }
    val summary = remember(invoices, expenses, startMs, endMs) {
        vm.computeProfitSummary(startMs, endMs)
    }
    val monthly = remember(invoices, expenses) { vm.computeMonthlyStats() }
    val topItems = remember(invoices, allLines, startMs, endMs) { vm.computeTopItems(startMs, endMs, byProfit = false) }
    val topProfitItems = remember(invoices, allLines, startMs, endMs) { vm.computeTopItems(startMs, endMs, byProfit = true) }
    val topCustomers = remember(invoices, startMs, endMs) { vm.computeTopCustomers(startMs, endMs) }
    val peakHours = remember(invoices, startMs, endMs) { vm.computePeakHours(startMs, endMs) }

    val fmt = { m: Long -> MoneyUtils.formatMinor(m, shop.currency, ar, hideValue = hide) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("التقارير", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                PillActionButton(text = "كل التقارير", onClick = onOpenCatalog, icon = Icons.Rounded.Assessment, testTag = "reports_catalog_button")
            }
        }

        item {
            SegmentedToggle(
                options = listOf("اليوم", "الأسبوع", "الشهر", "السنة"),
                selectedIndex = periodIdx,
                onSelected = { periodIdx = it }
            )
        }

        // Quick navigation pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillActionButton(text = "سجل اليوم", onClick = onOpenDayDetail, icon = Icons.Rounded.Today, textColor = c.greenHero, testTag = "open_day_detail_button")
                PillActionButton(text = "الأسبوع (٧ أيام)", onClick = onOpenWeekly, icon = Icons.Rounded.CalendarViewWeek, textColor = c.greenHero, testTag = "open_weekly_report_button")
                PillActionButton(text = "قفل اليوم", onClick = onOpenDayClose, icon = Icons.Rounded.Lock, testTag = "open_dayclose_button")
                PillActionButton(text = "المصروفات", onClick = onOpenExpenses, icon = Icons.Rounded.ReceiptLong, testTag = "open_expenses_button")
                PillActionButton(text = "الفواتير", onClick = onOpenInvoices, icon = Icons.Rounded.Inventory2, testTag = "open_invoices_button")
                if (canViewProfit) {
                    PillActionButton(text = "تفاصيل المكسب", onClick = onOpenProfit, icon = Icons.Rounded.TrendingUp, testTag = "open_profit_button")
                }
            }
        }

        // 4 KPI Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(
                    label = "المبيعات",
                    value = fmt(summary.totalSalesMinor),
                    changeText = pctChangeText(summary.totalSalesMinor, summary.previousSalesMinor, ar),
                    containerColor = c.greenSoft,
                    valueColor = c.greenText,
                    modifier = Modifier.weight(1f)
                )
                KpiMiniCard(
                    label = "عدد الفواتير",
                    value = MoneyUtils.formatDigits(summary.invoiceCount.toString(), ar),
                    changeText = "متوسط: ${fmt(summary.averageInvoiceMinor)}",
                    containerColor = c.card,
                    valueColor = c.ink,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMiniCard(
                    label = "المصروفات",
                    value = fmt(summary.totalExpensesMinor),
                    changeText = "خارج مسحوبات المالك",
                    containerColor = c.debtRedSoft,
                    valueColor = c.debtRed,
                    modifier = Modifier.weight(1f)
                )
                if (canViewProfit) {
                    KpiMiniCard(
                        label = "صافي المكسب",
                        value = fmt(summary.netProfitMinor),
                        changeText = pctChangeText(summary.netProfitMinor, summary.previousNetProfitMinor, ar),
                        containerColor = c.greenHero,
                        valueColor = c.gold,
                        labelColor = Color.White.copy(alpha = 0.85f),
                        subColor = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenProfit
                    )
                }
            }
        }

        if (summary.missingCostItemsCount > 0 && canViewProfit) {
            item {
                SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = c.goldText)
                        Text(
                            text = "في ${MoneyUtils.formatDigits(summary.missingCostItemsCount.toString(), ar)} أصناف اتباعت من غير سعر شراء — مكسبها محسوب كامل.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = c.goldText
                        )
                    }
                }
            }
        }

        // Payment breakdown
        item {
            SullamCard {
                Text("توزيع طرق الدفع", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                Spacer(Modifier.height(10.dp))
                SummaryRow("نقدي", fmt(summary.cashSalesMinor), c.greenText)
                SummaryRow("آجل (على الحساب)", fmt(summary.creditSalesMinor), c.debtRed)
                SummaryRow("محفظة / تحويل", fmt(summary.walletSalesMinor), c.ink)
            }
        }

        // Monthly sales chart
        item {
            val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
            val window = monthly.drop((currentMonth - 5).coerceAtLeast(0)).take(6)
            SullamCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("المبيعات الشهرية", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    PillActionButton(text = "تصدير PDF", onClick = { onOpenPreview("annual") }, icon = Icons.Rounded.Share)
                }
                Spacer(Modifier.height(12.dp))
                SimpleBarChart(bars = window.map { it.label to it.salesMinor.coerceAtLeast(0L) })
            }
        }

        // Top items by sales
        if (topItems.isNotEmpty()) {
            item {
                SullamCard {
                    Text("أكثر الأصناف مبيعًا", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    topItems.take(5).forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${MoneyUtils.formatDigits((idx + 1).toString(), ar)}. ${item.name} (${MoneyUtils.formatQty(item.qtyMilli, ar)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(fmt(item.revenueMinor), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = c.greenText)
                        }
                    }
                }
            }
        }

        // Top items by profit
        if (canViewProfit && topProfitItems.isNotEmpty()) {
            item {
                SullamCard {
                    Text("أعلى الأصناف مكسبًا", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    topProfitItems.take(5).forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${MoneyUtils.formatDigits((idx + 1).toString(), ar)}. ${item.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(fmt(item.profitMinor), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = c.greenText)
                        }
                    }
                }
            }
        }

        // Top customers
        if (topCustomers.isNotEmpty()) {
            item {
                SullamCard {
                    Text("أفضل العملاء", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    topCustomers.take(5).forEach { cust ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${cust.name} (${MoneyUtils.formatDigits(cust.invoiceCount.toString(), ar)} فاتورة)", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                            Text(fmt(cust.totalMinor), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = c.greenText)
                        }
                    }
                }
            }
        }

        // Peak hours
        if (peakHours.any { it.second > 0L }) {
            item {
                SullamCard {
                    Text("أوقات الذروة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    SimpleBarChart(bars = peakHours, highlightLast = false)
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    changeText: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    labelColor: Color = SullamThemeTokens.colors.inkSecondary,
    subColor: Color = SullamThemeTokens.colors.inkSecondary,
    onClick: (() -> Unit)? = null
) {
    SullamCard(
        modifier = modifier,
        containerColor = containerColor,
        borderColor = null,
        onClick = onClick
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = labelColor)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(changeText, style = MaterialTheme.typography.labelSmall, color = subColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun pctChangeText(current: Long, previous: Long, ar: Boolean): String {
    if (previous <= 0L) return if (current > 0L) "بداية جديدة" else "—"
    val diff = ((current - previous).toDouble() / previous.toDouble() * 100.0).roundToLong()
    val sign = if (diff >= 0) "+" else "−"
    return "$sign${MoneyUtils.formatDigits("${abs(diff)}%", ar)} عن الفترة السابقة"
}

// ===========================
// S35 — Profit Breakdown
// ===========================
@Composable
fun ProfitBreakdownScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onExportPdf: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    var periodIdx by remember { mutableIntStateOf(2) }
    val period = when (periodIdx) {
        0 -> PeriodFilter.TODAY
        1 -> PeriodFilter.WEEK
        2 -> PeriodFilter.MONTH
        else -> PeriodFilter.YEAR
    }
    val (sMs, eMs) = remember(period) { vm.periodRange(period) }
    val summary = remember(invoices, expenses, sMs, eMs) { vm.computeProfitSummary(sMs, eMs) }
    val monthly = remember(invoices, expenses) { vm.computeMonthlyStats() }
    val fmt = { m: Long -> MoneyUtils.formatMinor(m, shop.currency, ar) }
    val marginPct = if (summary.totalSalesMinor > 0L) {
        MoneyUtils.formatPercent(summary.netProfitMinor.coerceAtLeast(0L), summary.totalSalesMinor, ar)
    } else MoneyUtils.formatDigits("0%", ar)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(
            title = "تفاصيل المكسب",
            onBack = onBack,
            actions = { PillActionButton(text = "PDF", onClick = onExportPdf, icon = Icons.Rounded.Share) }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf("اليوم", "الأسبوع", "الشهر", "السنة"),
                    selectedIndex = periodIdx,
                    onSelected = { periodIdx = it }
                )
            }

            if (summary.missingCostItemsCount > 0) {
                item {
                    SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                        Text(
                            "تنبيه: فيه ${MoneyUtils.formatDigits(summary.missingCostItemsCount.toString(), ar)} أصناف اتباعت بدون تكلفة شراء مسجلة.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = c.goldText
                        )
                    }
                }
            }

            // Waterfall card
            item {
                SullamCard(containerColor = c.greenHero, borderColor = null) {
                    Text("صافي المكسب (${period.label})", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    Text(
                        fmt(summary.netProfitMinor),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (summary.netProfitMinor >= 0L) c.gold else Color(0xFFFFB4AB)
                    )
                    Text("هامش الربح الصافي: $marginPct", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                }
            }

            item {
                SullamCard {
                    Text("معادلة الربح الكاملة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    SummaryRow("إجمالي المبيعات (بعد المرتجعات)", fmt(summary.totalSalesMinor), c.greenText)
                    SummaryRow("− تكلفة البضاعة المباعة", fmt(summary.totalCostMinor), c.debtRed)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = c.cardBorder)
                    SummaryRow("= مجمل الربح", fmt(summary.grossProfitMinor), c.ink)
                    SummaryRow("− مصروفات التشغيل", fmt(summary.totalExpensesMinor), c.debtRed)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = c.cardBorder)
                    SummaryRow("= صافي المكسب", fmt(summary.netProfitMinor), if (summary.netProfitMinor >= 0L) c.greenText else c.debtRed)
                }
            }

            // Annual 12-month table
            item {
                SullamCard {
                    Text("ملخص السنة شهر بشهر", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("الشهر", Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                        Text("المبيعات", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                        Text("المصروف", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                        Text("الصافي", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                    }
                    HorizontalDivider(color = c.cardBorder)
                    monthly.forEach { m ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(m.label, Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            Text(MoneyUtils.formatMinor(m.salesMinor, "", ar), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = c.ink)
                            Text(MoneyUtils.formatMinor(m.expensesMinor, "", ar), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = c.debtRed)
                            Text(
                                MoneyUtils.formatMinor(m.netProfitMinor, "", ar),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = if (m.netProfitMinor >= 0L) c.greenText else c.debtRed
                            )
                        }
                    }
                }
            }
        }
    }
}

// ===========================
// S36 — Reports Catalog
// ===========================
@Composable
fun ReportsCatalogScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onSelectReport: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val reports = listOf(
        Triple("sales_daily", "تقرير المبيعات اليومي", "ملخص المبيعات والفواتير وطرق الدفع"),
        Triple("profit_monthly", "تقرير الأرباح الشهري", "المبيعات والتكلفة والمصروفات وصافي المكسب"),
        Triple("annual", "التقرير السنوي الشامل", "مقارنة الـ ١٢ شهر في جدول واحد جاهز للطباعة"),
        Triple("inventory_value", "جرد وتقييم المخزون", "الكميات وقيمة المخزون بسعر الشراء وسعر البيع"),
        Triple("low_stock", "النواقص والأصناف المنتهية", "الأصناف اللي قربت تخلص أو تنتهي صلاحيتها"),
        Triple("debts_aging", "أعمار الديون والمتأخرات", "توزيع ديون العملاء حسب ٣٠ / ٦٠ / ٩٠+ يوم"),
        Triple("suppliers_balances", "أرصدة الموردين", "إجمالي المستحقات لكل مورد"),
        Triple("expenses_summary", "تقرير المصروفات", "تجميع المصروفات حسب البند"),
        Triple("day_closes", "سجل تقفيل الأيام", "تاريخ كل يوم اتقفل والعجز أو الزيادة"),
        Triple("barcode_labels", "ملصقات الباركود (PDF)", "طباعة ملصقات الأسعار والباركود للأصناف")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "مكتبة التقارير", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(reports) { (key, title, desc) ->
                SullamCard(onClick = { onSelectReport(key) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.greenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = c.greenText)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                        }
                    }
                }
            }
        }
    }
}

// ===========================
// S37 — Report Preview (WebView HTML + PDF + CSV)
// ===========================
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ReportPreviewScreen(
    vm: SullamViewModel,
    reportKey: String,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val items by vm.activeItems.collectAsStateWithLifecycle()
    val people by vm.activePeople.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val dayCloses by vm.dayCloses.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val fmt = { m: Long -> MoneyUtils.formatMinor(m, shop.currency, ar) }

    var hideCostProfit by remember { mutableStateOf(!vm.canViewCost()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val (title, html, plainLines) = remember(reportKey, shop, items, people, expenses, dayCloses, hideCostProfit) {
        when (reportKey) {
            "barcode_labels" -> {
                Triple(
                    "ملصقات الباركود",
                    PdfExporter.buildBarcodeLabelsHtml(shop, items),
                    items.filter { !it.barcode.isNullOrBlank() }.map { "${it.name} — ${fmt(it.salePriceMinor)} — ${it.barcode}" }
                )
            }
            "inventory_value" -> {
                val goods = items.filter { it.itemType == "GOODS" }
                val costVal = goods.sumOf { MoneyUtils.calculateLineCost(it.avgCostMinor, it.qtyMilli) }
                val saleVal = goods.sumOf { MoneyUtils.calculateLineTotal(it.salePriceMinor, it.qtyMilli) }
                val summaryRows = buildList {
                    add("عدد الأصناف" to MoneyUtils.formatDigits(goods.size.toString(), ar))
                    if (!hideCostProfit) add("قيمة المخزون بالتكلفة" to fmt(costVal))
                    add("قيمة المخزون بسعر البيع" to fmt(saleVal))
                }
                val headers = if (hideCostProfit) listOf("الصنف", "الكمية", "سعر البيع") else listOf("الصنف", "الكمية", "التكلفة", "البيع")
                val rows = goods.map {
                    if (hideCostProfit) listOf(it.name, MoneyUtils.formatQty(it.qtyMilli, ar), fmt(it.salePriceMinor))
                    else listOf(it.name, MoneyUtils.formatQty(it.qtyMilli, ar), fmt(it.avgCostMinor), fmt(it.salePriceMinor))
                }
                Triple(
                    "جرد وتقييم المخزون",
                    PdfExporter.buildReportHtml(shop, "جرد وتقييم المخزون", "الوضع الحالي", summaryRows, headers, rows),
                    summaryRows.map { "${it.first}: ${it.second}" } + listOf("---") + rows.map { it.joinToString(" | ") }
                )
            }
            "low_stock" -> {
                val low = items.filter { it.itemType == "GOODS" && it.minQtyMilli > 0L && it.qtyMilli <= it.minQtyMilli }
                val expiring = items.filter { it.expiryDate != null && MoneyUtils.daysUntil(it.expiryDate) <= shop.alertExpiryDays }
                val combined = (low + expiring).distinctBy { it.id }
                val rows = combined.map {
                    listOf(it.name, MoneyUtils.formatQty(it.qtyMilli, ar), it.expiryDate?.let { d -> MoneyUtils.formatDate(d, ar) } ?: "—")
                }
                Triple(
                    "النواقص والصلاحية",
                    PdfExporter.buildReportHtml(shop, "النواقص والأصناف قرب الانتهاء", "تنبيهات المخزون", listOf("العدد" to MoneyUtils.formatDigits(combined.size.toString(), ar)), listOf("الصنف", "الكمية", "الصلاحية"), rows),
                    rows.map { it.joinToString(" | ") }
                )
            }
            "debts_aging" -> {
                val buckets = vm.computeAgingBuckets()
                val debtors = people.filter { it.type == PersonType.CUSTOMER.name && it.currentBalanceMinor > 0L }
                    .sortedByDescending { it.currentBalanceMinor }
                val rows = debtors.map {
                    val days = MoneyUtils.daysSince(if (it.lastPaymentAt > 0) it.lastPaymentAt else it.lastActivityAt)
                    listOf(it.name, fmt(it.currentBalanceMinor), "${MoneyUtils.formatDigits(days.toString(), ar)} يوم")
                }
                Triple(
                    "أعمار الديون",
                    PdfExporter.buildReportHtml(shop, "تقرير أعمار الديون", "العملاء المدينون", buckets.map { "${it.label} (${it.count})" to fmt(it.totalMinor) }, listOf("العميل", "المبلغ", "متأخر منذ"), rows),
                    buckets.map { "${it.label}: ${fmt(it.totalMinor)}" } + listOf("---") + rows.map { it.joinToString(" | ") }
                )
            }
            "suppliers_balances" -> {
                val suppliers = people.filter { it.type == PersonType.SUPPLIER.name }.sortedByDescending { it.currentBalanceMinor }
                val rows = suppliers.map { listOf(it.name, it.phone.ifBlank { "—" }, fmt(it.currentBalanceMinor)) }
                Triple(
                    "أرصدة الموردين",
                    PdfExporter.buildReportHtml(shop, "أرصدة الموردين", "إجمالي المستحقات", listOf("إجمالي علينا للموردين" to fmt(suppliers.filter { it.currentBalanceMinor > 0 }.sumOf { it.currentBalanceMinor })), listOf("المورد", "التليفون", "الرصيد"), rows),
                    rows.map { it.joinToString(" | ") }
                )
            }
            "expenses_summary" -> {
                val (s, e) = vm.periodRange(PeriodFilter.MONTH)
                val list = expenses.filter { it.dateMillis in s..e }
                val rows = list.map { listOf(MoneyUtils.formatShortDate(it.dateMillis, ar), it.categoryNameSnapshot, fmt(it.amountMinor)) }
                Triple(
                    "تقرير المصروفات",
                    PdfExporter.buildReportHtml(shop, "تقرير المصروفات", "الشهر الحالي", listOf("الإجمالي" to fmt(list.filter { !it.isOwnerWithdrawal }.sumOf { it.amountMinor })), listOf("التاريخ", "البند", "المبلغ"), rows),
                    rows.map { it.joinToString(" | ") }
                )
            }
            "day_closes" -> {
                val rows = dayCloses.map {
                    listOf(MoneyUtils.formatDate(it.dateMillis, ar), fmt(it.expectedCashMinor), fmt(it.actualCashMinor), fmt(it.differenceMinor))
                }
                Triple(
                    "سجل تقفيل الأيام",
                    PdfExporter.buildReportHtml(shop, "سجل تقفيل الأيام", "كل الجلسات", listOf("عدد الأيام" to MoneyUtils.formatDigits(dayCloses.size.toString(), ar)), listOf("التاريخ", "المتوقع", "الفعلي", "الفرق"), rows),
                    rows.map { it.joinToString(" | ") }
                )
            }
            "annual" -> {
                val monthly = vm.computeMonthlyStats()
                val headers = if (hideCostProfit) listOf("الشهر", "المبيعات", "المصروفات") else listOf("الشهر", "المبيعات", "التكلفة", "المصروفات", "الصافي")
                val rows = monthly.map {
                    if (hideCostProfit) listOf(it.label, fmt(it.salesMinor), fmt(it.expensesMinor))
                    else listOf(it.label, fmt(it.salesMinor), fmt(it.costMinor), fmt(it.expensesMinor), fmt(it.netProfitMinor))
                }
                val sumRows = buildList {
                    add("مبيعات السنة" to fmt(monthly.sumOf { it.salesMinor }))
                    if (!hideCostProfit) add("صافي ربح السنة" to fmt(monthly.sumOf { it.netProfitMinor }))
                }
                Triple("التقرير السنوي", PdfExporter.buildReportHtml(shop, "التقرير السنوي", "آخر ١٢ شهر", sumRows, headers, rows), rows.map { it.joinToString(" | ") })
            }
            else -> {
                val period = if (reportKey == "sales_daily") PeriodFilter.TODAY else PeriodFilter.MONTH
                val (s, e) = vm.periodRange(period)
                val sum = vm.computeProfitSummary(s, e)
                val sumRows = buildList {
                    add("إجمالي المبيعات" to fmt(sum.totalSalesMinor))
                    add("عدد الفواتير" to MoneyUtils.formatDigits(sum.invoiceCount.toString(), ar))
                    add("المصروفات" to fmt(sum.totalExpensesMinor))
                    if (!hideCostProfit) {
                        add("تكلفة البضاعة" to fmt(sum.totalCostMinor))
                        add("صافي المكسب" to fmt(sum.netProfitMinor))
                    }
                }
                Triple(
                    if (reportKey == "sales_daily") "تقرير المبيعات اليومي" else "تقرير الأرباح الشهري",
                    PdfExporter.buildReportHtml(shop, if (reportKey == "sales_daily") "تقرير المبيعات اليومي" else "تقرير الأرباح الشهري", period.label, sumRows),
                    sumRows.map { "${it.first}: ${it.second}" }
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(
            title = title,
            onBack = onBack,
            actions = {
                IconButton(onClick = { hideCostProfit = !hideCostProfit }) {
                    Icon(
                        if (hideCostProfit) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "إخفاء أو إظهار التكلفة والربح",
                        tint = c.ink
                    )
                }
            }
        )

        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = true
                    webViewRef = this
                }
            },
            update = { wv ->
                wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.card)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrimaryGreenButton(
                text = "مشاركة PDF",
                onClick = {
                    val file = PdfExporter.exportTextLinesToPdfFile(
                        context = context,
                        fileName = "sullam_$reportKey",
                        title = "${shop.name.ifBlank { "سُلّم" }} — $title",
                        subtitle = MoneyUtils.formatDateTime(System.currentTimeMillis(), ar),
                        lines = plainLines.ifEmpty { listOf("لا توجد بيانات") },
                        footer = "تطبيق سُلّم — حسابات أوفلاين"
                    )
                    ShareUtils.shareFileToWhatsApp(context, file, "application/pdf", title)
                },
                icon = Icons.Rounded.Share,
                modifier = Modifier.weight(1f)
            )
            OutlineGreenButton(
                text = "طباعة",
                onClick = { webViewRef?.let { PdfExporter.printWebView(context, it, title) } },
                icon = Icons.Rounded.Print,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val csv = CsvUtils.exportItemsToCsv(items)
                    val dir = File(context.filesDir, "exports").apply { mkdirs() }
                    val f = File(dir, "sullam_$reportKey.csv")
                    f.writeText(csv, Charsets.UTF_8)
                    ShareUtils.shareFile(context, f, "text/csv", "تصدير CSV")
                }
            ) {
                Icon(Icons.Rounded.Download, contentDescription = "تصدير CSV", tint = c.greenText)
            }
        }
    }
}

// ===========================
// S38 — Day Close
// ===========================
@Composable
fun DayCloseScreen(
    vm: SullamViewModel,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val dayCloses by vm.dayCloses.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val fmt = { m: Long -> MoneyUtils.formatMinor(m, shop.currency, ar) }

    val lastOpening = dayCloses.firstOrNull()?.actualCashMinor ?: 0L
    var openingText by remember(lastOpening) {
        mutableStateOf(if (lastOpening > 0L) (lastOpening / 100L).toString() else "")
    }
    var actualText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val openingMinor = MoneyUtils.parseMoneyToMinor(openingText) ?: 0L
    val summary = remember(openingMinor, dayCloses) { vm.computeDayCloseSummary(openingMinor) }
    val actualMinor = MoneyUtils.parseMoneyToMinor(actualText)
    val diffMinor = if (actualMinor != null) actualMinor - summary.expectedCashMinor else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "قفل اليوم والدرج", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SullamCard {
                    OutlinedTextField(
                        value = openingText,
                        onValueChange = { openingText = it },
                        label = { Text("رصيد بداية اليوم في الدرج (${shop.currency})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    SummaryRow("+ مبيعات نقدية اليوم", fmt(summary.cashSalesMinor), c.greenText)
                    SummaryRow("+ تحصيلات من العملاء", fmt(summary.customerCollectionsMinor), c.greenText)
                    SummaryRow("− مصروفات نقدية اليوم", fmt(summary.cashExpensesMinor), c.debtRed)
                    SummaryRow("− مدفوعات للموردين", fmt(summary.supplierPaymentsMinor), c.debtRed)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = c.cardBorder)
                    SummaryRow("= المفروض يكون في الدرج", fmt(summary.expectedCashMinor), c.greenText)
                }
            }

            item {
                SullamCard {
                    OutlinedTextField(
                        value = actualText,
                        onValueChange = { actualText = it },
                        label = { Text("المبلغ الفعلي اللي عدّيته (${shop.currency})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dayclose_actual_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (diffMinor != null) {
                        Spacer(Modifier.height(10.dp))
                        val bg = when {
                            diffMinor == 0L -> c.greenSoft
                            diffMinor > 0L -> c.goldSoft
                            else -> c.debtRedSoft
                        }
                        val fg = when {
                            diffMinor == 0L -> c.greenText
                            diffMinor > 0L -> c.goldText
                            else -> c.debtRed
                        }
                        val label = when {
                            diffMinor == 0L -> "الدرج مظبوط ١٠٠٪ ✓"
                            diffMinor > 0L -> "زيادة: ${fmt(diffMinor)}"
                            else -> "عجز: ${fmt(abs(diffMinor))}"
                        }
                        Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = fg
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة (اختياري)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            if (dayCloses.isNotEmpty()) {
                item {
                    Text("أيام سابقة متقفلة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.ink)
                }
                items(dayCloses.take(10), key = { it.id }) { dc ->
                    SullamCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(MoneyUtils.formatDate(dc.dateMillis, ar), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                Text("مبيعات: ${fmt(dc.totalSalesMinor)} · فواتير: ${MoneyUtils.formatDigits(dc.invoiceCount.toString(), ar)}", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("فعلي: ${fmt(dc.actualCashMinor)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                Text(
                                    text = if (dc.differenceMinor == 0L) "مظبوط" else "فرق: ${fmt(dc.differenceMinor)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (dc.differenceMinor >= 0L) c.greenText else c.debtRed
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlineGreenButton(
                text = "مشاركة PDF",
                onClick = {
                    val lines = listOf(
                        "رصيد البداية: ${fmt(summary.openingCashMinor)}",
                        "مبيعات نقدية: ${fmt(summary.cashSalesMinor)}",
                        "تحصيلات عملاء: ${fmt(summary.customerCollectionsMinor)}",
                        "مصروفات نقدية: ${fmt(summary.cashExpensesMinor)}",
                        "مدفوعات موردين: ${fmt(summary.supplierPaymentsMinor)}",
                        "---",
                        "المتوقع بالدرج: ${fmt(summary.expectedCashMinor)}",
                        "الفعلي بالدرج: ${fmt(actualMinor ?: summary.expectedCashMinor)}",
                        "الفرق: ${fmt(diffMinor ?: 0L)}"
                    )
                    val file = PdfExporter.exportTextLinesToPdfFile(
                        context, "sullam_dayclose", "ملخص قفل اليوم — ${shop.name}",
                        MoneyUtils.formatDateTime(System.currentTimeMillis(), ar), lines, "تطبيق سُلّم"
                    )
                    ShareUtils.shareFileToWhatsApp(context, file, "application/pdf", "قفل اليوم")
                },
                icon = Icons.Rounded.Share,
                modifier = Modifier.weight(0.9f)
            )
            PrimaryGreenButton(
                text = "قفل اليوم",
                enabled = actualMinor != null,
                onClick = {
                    vm.submitDayClose(summary, actualMinor ?: 0L, note.trim()) {
                        onBack()
                    }
                },
                icon = Icons.Rounded.Lock,
                modifier = Modifier.weight(1.1f),
                testTag = "submit_dayclose_button"
            )
        }
    }
}
