package com.sullam.sullumpos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.domain.AlertKind
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.PeriodFilter
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.BalanceTextBlock
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.PersonAvatar
import com.sullam.sullumpos.ui.components.PillActionButton
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel

/** S06 — Home Dashboard (closely matching image_467b57fc.png!) */
@Composable
fun HomeScreen(
    vm: SullamViewModel,
    onNavigate: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    val people by vm.activePeople.collectAsState()
    val invoices by vm.invoices.collectAsState()
    val alerts by vm.smartAlerts.collectAsState()
    val hideNumbers by vm.hideNumbers.collectAsState()
    val hasDraft by vm.hasRestorableDraft.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    val customers = remember(people) { people.filter { it.type == PersonType.CUSTOMER.name } }
    val suppliers = remember(people) { people.filter { it.type == PersonType.SUPPLIER.name } }
    val debtors = remember(customers) { customers.filter { it.currentBalanceMinor > 0L }.sortedByDescending { it.currentBalanceMinor } }
    val totalToCollect = remember(debtors) { debtors.sumOf { it.currentBalanceMinor } }
    val creditors = remember(suppliers) { suppliers.filter { it.currentBalanceMinor > 0L } }
    val totalToPay = remember(creditors) { creditors.sumOf { it.currentBalanceMinor } }

    val todayRange = vm.periodRange(PeriodFilter.TODAY)
    val monthRange = vm.periodRange(PeriodFilter.MONTH)
    val todaySummary = remember(invoices, todayRange) { vm.computeProfitSummary(todayRange.first, todayRange.second) }
    val monthSummary = remember(invoices, monthRange) { vm.computeProfitSummary(monthRange.first, monthRange.second) }

    val overdueCount = remember(debtors, cfg.alertOverdueDays) {
        debtors.count {
            val ref = if (it.lastPaymentAt > 0L) it.lastPaymentAt else it.lastActivityAt
            ref > 0L && MoneyUtils.daysSince(ref) >= cfg.alertOverdueDays
        }
    }
    val lowStockCount = remember(items) { items.count { it.itemType == "GOODS" && it.minQtyMilli > 0L && it.qtyMilli <= it.minQtyMilli } }
    val recentInvoices = remember(invoices) { invoices.filter { it.status != InvoiceStatus.HELD.name }.take(5) }
    val canProfit = vm.canViewProfit()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header matching image_467b57fc.png
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = MoneyUtils.greetingByHour(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.inkSecondary
                    )
                    Text(
                        text = cfg.name.ifBlank { "محلي" },
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = { onNavigate("search") }, modifier = Modifier.testTag("home_search_btn")) {
                        Icon(Icons.Rounded.Search, contentDescription = "بحث", tint = c.ink)
                    }
                    IconButton(onClick = { onNavigate("alerts") }, modifier = Modifier.testTag("home_alerts_btn")) {
                        BadgedBox(badge = {
                            if (alerts.isNotEmpty()) {
                                Badge(containerColor = c.debtRed, contentColor = Color.White) {
                                    Text(MoneyUtils.formatDigits(alerts.size.toString(), ar))
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "التنبيهات", tint = c.ink)
                        }
                    }
                    PillActionButton(
                        text = "إعدادات",
                        onClick = { onNavigate("settings") },
                        testTag = "home_settings_btn"
                    )
                }
            }
        }

        // Restorable draft prompt (NFR-USA-12)
        if (hasDraft) {
            item {
                SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("كان فيه فاتورة مفتوحة", style = MaterialTheme.typography.titleSmall, color = c.goldText)
                            Text("تحب تكمّلها؟", style = MaterialTheme.typography.bodyMedium, color = c.ink)
                        }
                        Row {
                            TextButton(onClick = { vm.discardSavedDraft() }) { Text("إلغاء", color = c.inkSecondary) }
                            TextButton(onClick = { vm.restoreSavedDraft(); onNavigate("pos") }) {
                                Text("كمّل", color = c.greenHero, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // Dual top tinted KPI cards: المطلوب تحصيله / المطلوب سداده (exact match to image_467b57fc.png)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.weight(1f).testTag("home_collect_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = c.debtRedSoft,
                    onClick = { onNavigate("people?tab=0&filter=owing") }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("المطلوب تحصيله", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = MoneyUtils.formatMinor(totalToCollect, cur, ar, hideValue = hideNumbers),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
                            color = c.debtRed,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "عليهم · ${MoneyUtils.formatDigits(debtors.size.toString(), ar)} عميل",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).testTag("home_pay_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = c.greenSoft,
                    onClick = { onNavigate("people?tab=1&filter=owing") }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("المطلوب سداده", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = MoneyUtils.formatMinor(totalToPay, cur, ar, hideValue = hideNumbers),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 24.sp),
                            color = c.greenText,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "لهم · ${MoneyUtils.formatDigits(creditors.size.toString(), ar)} موردين",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary
                        )
                    }
                }
            }
        }

        // Profit Hero Card (exact match to deep forest green card in image_467b57fc.png!)
        if (canProfit) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("home_profit_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = c.greenHero,
                    onClick = { onNavigate("reports/profit") }
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("مكسب النهارده", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.88f))
                                Text(
                                    text = MoneyUtils.formatMinor(todaySummary.netProfitMinor, cur, ar, hideValue = hideNumbers),
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
                                    color = c.gold,
                                    maxLines = 1
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("مكسب الشهر", style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.88f))
                                Text(
                                    text = MoneyUtils.formatMinor(monthSummary.netProfitMinor, cur, ar, hideValue = hideNumbers),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "مبيعات اليوم ${MoneyUtils.formatMinor(todaySummary.totalSalesMinor, cur, ar, hideValue = hideNumbers)} · ${MoneyUtils.formatDigits(todaySummary.invoiceCount.toString(), ar)} فاتورة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            IconButton(
                                onClick = { vm.toggleHideNumbers() },
                                modifier = Modifier.testTag("toggle_privacy_eye")
                            ) {
                                Icon(
                                    imageVector = if (hideNumbers) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (hideNumbers) "إظهار الأرقام" else "إخفاء الأرقام",
                                    tint = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Yellow Alert Banner (matching image_467b57fc.png!)
        if (overdueCount > 0 || lowStockCount > 0 || alerts.isNotEmpty()) {
            item {
                val bannerText = when {
                    overdueCount > 0 -> "${MoneyUtils.formatDigits(overdueCount.toString(), ar)} عملاء عدّى عليهم أكثر من ${MoneyUtils.formatDigits(cfg.alertOverdueDays.toString(), ar)} يوم من غير سداد"
                    lowStockCount > 0 -> "${MoneyUtils.formatDigits(lowStockCount.toString(), ar)} أصناف قربت تخلص من المخزون"
                    else -> alerts.first().title
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().testTag("home_alert_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = c.goldSoft,
                    onClick = { onNavigate("alerts") }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = c.goldText, modifier = Modifier.size(20.dp))
                        Text(bannerText, style = MaterialTheme.typography.titleSmall, color = c.goldText, maxLines = 2)
                    }
                }
            }
        }

        // Empty First-Run Prompt (when database starts completely empty!)
        if (items.isEmpty() && invoices.isEmpty()) {
            item {
                SullamCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text("أهلاً بيك في سُلّم!", style = MaterialTheme.typography.titleLarge, color = c.ink)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "المحل جاهز ولسه فاضي. ابدأ بإضافة أول صنف علشان تبيع وتتابع مكسبك.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        AccentGoldButton(
                            text = "أضف أول صنف",
                            icon = Icons.Rounded.Add,
                            onClick = { onNavigate("items/edit") },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "home_add_first_item"
                        )
                    }
                }
            }
        }

        // Quick Actions 2x2 grid
        item {
            Text("إجراءات سريعة", style = MaterialTheme.typography.titleMedium, color = c.ink)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    label = "مصروف جديد",
                    icon = Icons.Rounded.Payments,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("expenses/edit") }
                )
                QuickActionTile(
                    label = "فاتورة شراء",
                    icon = Icons.Rounded.AddShoppingCart,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("purchase/new") }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    label = "قائمة الفواتير",
                    icon = Icons.Rounded.ReceiptLong,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("invoices") }
                )
                QuickActionTile(
                    label = "قفل اليوم",
                    icon = Icons.Rounded.LockClock,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("dayclose") }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionTile(
                    label = "سجل اليوم",
                    icon = Icons.Rounded.Today,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("day_detail") }
                )
                QuickActionTile(
                    label = "تقرير الأسبوع",
                    icon = Icons.Rounded.CalendarViewWeek,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("reports/weekly") }
                )
            }
        }

        // Top debtors section matching image_467b57fc.png
        if (debtors.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("أكثر ناس عليهم فلوس", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp), color = c.ink)
                    TextButton(onClick = { onNavigate("people?tab=0&filter=owing") }) {
                        Text("عرض الكل", color = c.greenText, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(debtors.take(5), key = { it.id }) { person ->
                SullamCard(onClick = { onNavigate("people/${person.id}") }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PersonAvatar(person.name)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.name, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (person.lastPaymentAt > 0L) "آخر دفعة ${MoneyUtils.relativeArabicTime(person.lastPaymentAt, ar)}"
                                else "آخر حركة ${MoneyUtils.relativeArabicTime(person.lastActivityAt, ar)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.inkSecondary
                            )
                        }
                        BalanceTextBlock(person.currentBalanceMinor, isCustomer = true, currency = cur, useArabicIndic = ar, hideValue = hideNumbers)
                    }
                }
            }
        }

        // Recent invoices section
        if (recentInvoices.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("آخر العمليات", style = MaterialTheme.typography.titleLarge, color = c.ink)
                    TextButton(onClick = { onNavigate("invoices") }) {
                        Text("عرض الكل", color = c.greenText, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(recentInvoices, key = { it.id }) { inv ->
                val typeLabel = InvoiceType.entries.firstOrNull { it.name == inv.type }?.label ?: inv.type
                SullamCard(onClick = { onNavigate("invoices/${inv.id}") }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${inv.number} · $typeLabel", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text("${inv.personNameSnapshot} · ${MoneyUtils.relativeArabicTime(inv.dateMillis, ar)}", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                        }
                        Text(
                            MoneyUtils.formatMinor(inv.totalMinor, cur, ar, hideValue = hideNumbers),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (inv.status == InvoiceStatus.CANCELLED.name) c.inkSecondary else c.greenText
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = SullamThemeTokens.colors
    Surface(
        modifier = modifier.heightIn(min = 58.dp),
        shape = RoundedCornerShape(16.dp),
        color = c.card,
        border = BorderStroke(1.dp, c.cardBorder),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(c.greenSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.greenText, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1)
        }
    }
}

/** S07 — Alerts Center */
@Composable
fun AlertsCenterScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val alerts by vm.smartAlerts.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(
            title = "التنبيهات",
            subtitle = if (alerts.isEmpty()) "كل حاجة تمام" else "عندك تنبيهات مهمة النهارده",
            onBack = onBack
        )
        if (alerts.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.CheckCircle,
                title = "كله تمام، مفيش تنبيهات",
                subtitle = "أول ما ينقص صنف أو تتأخر دفعة أو مفيش نسخة احتياطية هتظهر هنا."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(alerts, key = { it.id }) { alert ->
                    val bg = if (alert.isUrgent) c.debtRedSoft else c.goldSoft
                    val fg = if (alert.isUrgent) c.debtRed else c.goldText
                    SullamCard(containerColor = bg, borderColor = fg.copy(alpha = 0.25f)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.kind.label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
                                Text(alert.title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                                if (alert.subtitle.isNotBlank()) {
                                    Text(alert.subtitle, style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PillActionButton(
                                        text = alert.actionLabel,
                                        onClick = { onNavigate(alert.targetRoute) },
                                        textColor = c.greenHero
                                    )
                                    TextButton(onClick = { vm.dismissAlert(alert.id) }) {
                                        Text("تجاهل", color = c.inkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** S08 — Global Search */
@Composable
fun GlobalSearchScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    val people by vm.activePeople.collectAsState()
    val invoices by vm.invoices.collectAsState()
    var query by remember { mutableStateOf("") }
    val normQ = remember(query) { MoneyUtils.normalizeArabic(query) }

    val matchedItems = remember(normQ, items) {
        if (normQ.isEmpty()) emptyList()
        else items.filter { it.normalizedName.contains(normQ) || (it.barcode?.contains(query.trim()) == true) }.take(8)
    }
    val matchedPeople = remember(normQ, people) {
        if (normQ.isEmpty()) emptyList()
        else people.filter { it.normalizedName.contains(normQ) || it.phone.contains(MoneyUtils.toWesternDigits(query).trim()) }.take(8)
    }
    val matchedInvoices = remember(normQ, invoices) {
        if (normQ.isEmpty()) emptyList()
        else invoices.filter {
            it.number.lowercase().contains(query.trim().lowercase()) ||
                MoneyUtils.normalizeArabic(it.personNameSnapshot).contains(normQ)
        }.take(8)
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "بحث عام", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("دوّر على صنف أو شخص أو فاتورة أو باركود") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "مسح") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = c.card, unfocusedContainerColor = c.card),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("global_search_input")
        )
        Spacer(Modifier.height(10.dp))
        if (normQ.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Search,
                title = "ابدأ بالكتابة للبحث",
                subtitle = "تقدر تبحث باسم الصنف أو الباركود أو اسم العميل أو رقم الفاتورة."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (matchedItems.isNotEmpty()) {
                    item { Text("الأصناف", style = MaterialTheme.typography.titleMedium, color = c.greenText) }
                    items(matchedItems, key = { "i_${it.id}" }) { item ->
                        SullamCard(onClick = { onNavigate("items/${item.id}") }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text(MoneyUtils.formatMinor(item.salePriceMinor, cfg.currency, cfg.useArabicIndicDigits), fontWeight = FontWeight.Bold, color = c.greenText)
                            }
                        }
                    }
                }
                if (matchedPeople.isNotEmpty()) {
                    item { Text("الأشخاص", style = MaterialTheme.typography.titleMedium, color = c.greenText) }
                    items(matchedPeople, key = { "p_${it.id}" }) { person ->
                        SullamCard(onClick = { onNavigate("people/${person.id}") }) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(person.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                BalanceTextBlock(person.currentBalanceMinor, person.type == PersonType.CUSTOMER.name, cfg.currency, cfg.useArabicIndicDigits)
                            }
                        }
                    }
                }
                if (matchedInvoices.isNotEmpty()) {
                    item { Text("الفواتير", style = MaterialTheme.typography.titleMedium, color = c.greenText) }
                    items(matchedInvoices, key = { "v_${it.id}" }) { inv ->
                        SullamCard(onClick = { onNavigate("invoices/${inv.id}") }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${inv.number} · ${inv.personNameSnapshot}", style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text(MoneyUtils.formatMinor(inv.totalMinor, cfg.currency, cfg.useArabicIndicDigits), fontWeight = FontWeight.Bold, color = c.ink)
                            }
                        }
                    }
                }
                if (matchedItems.isEmpty() && matchedPeople.isEmpty() && matchedInvoices.isEmpty()) {
                    item {
                        EmptyStateView(icon = Icons.Rounded.Search, title = "مفيش نتائج", subtitle = "جرّب تكتب كلمة تانية.")
                    }
                }
            }
        }
    }
}
