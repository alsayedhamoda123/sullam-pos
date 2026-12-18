package com.sullam.sullumpos.ui.screens

import android.app.DatePickerDialog
import android.provider.ContactsContract
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.PdfExporter
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.data.PersonEntity
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.domain.PaymentMethod
import com.sullam.sullumpos.domain.PersonType
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.BalanceTextBlock
import com.sullam.sullumpos.ui.components.ConfirmDangerDialog
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PersonAvatar
import com.sullam.sullumpos.ui.components.PillActionButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SimpleBarChart
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel
import java.util.Calendar
import kotlin.math.abs

/** S21 — People List Screen (full-page scroll, rich filters, asc/desc sort & quick call) */
@Composable
fun PeopleListScreen(
    vm: SullamViewModel,
    initialTab: Int = 0,
    initialFilter: String = "all",
    onAddPerson: (PersonType) -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenAiImport: () -> Unit = {}
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val people by vm.activePeople.collectAsState()
    val invoices by vm.invoices.collectAsState()
    val hideNumbers by vm.hideNumbers.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var tab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Customers, 1=Suppliers
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember(initialFilter) { mutableStateOf(initialFilter) } // all, owing, credit, settled, overdue, today, week, has_phone, over_limit
    var sortField by remember { mutableStateOf("balance") } // balance, last_activity, last_invoice, total_volume, invoice_count, name
    var sortDescending by remember { mutableStateOf(true) }

    val activeType = if (tab == 0) PersonType.CUSTOMER else PersonType.SUPPLIER
    val listForType = remember(people, activeType) { people.filter { it.type == activeType.name } }
    val totalOwing = remember(listForType) { listForType.filter { it.currentBalanceMinor > 0L }.sumOf { it.currentBalanceMinor } }

    // Precompute invoice stats per person for rich sorting & subtitles
    val personStats = remember(invoices, activeType) {
        val targetInvType = if (activeType == PersonType.CUSTOMER) InvoiceType.SALE.name else InvoiceType.PURCHASE.name
        invoices
            .filter { it.status == InvoiceStatus.ACTIVE.name && it.personId != null && it.type == targetInvType }
            .groupBy { it.personId!! }
            .mapValues { (_, list) ->
                Triple(
                    list.maxOfOrNull { it.dateMillis } ?: 0L, // last invoice millis
                    list.sumOf { it.totalMinor },             // total purchase/sale volume
                    list.size                                 // invoice count
                )
            }
    }

    val startToday = remember { MoneyUtils.startOfDay() }
    val startWeek = remember { MoneyUtils.startOfWeek() }

    val displayed = remember(listForType, personStats, searchQuery, filter, sortField, sortDescending, cfg.alertOverdueDays) {
        val norm = MoneyUtils.normalizeArabic(searchQuery)
        val filtered = listForType.filter { p ->
            val qOk = norm.isEmpty() || p.normalizedName.contains(norm) || p.phone.contains(MoneyUtils.toWesternDigits(searchQuery).trim())
            val lastInvAt = personStats[p.id]?.first ?: 0L
            val fOk = when (filter) {
                "owing" -> p.currentBalanceMinor > 0L
                "credit" -> p.currentBalanceMinor < 0L
                "settled" -> p.currentBalanceMinor == 0L
                "overdue" -> p.currentBalanceMinor > 0L && (if (p.lastPaymentAt > 0L) p.lastPaymentAt else p.lastActivityAt).let { ref -> ref > 0L && MoneyUtils.daysSince(ref) >= cfg.alertOverdueDays }
                "today" -> p.lastActivityAt >= startToday || lastInvAt >= startToday
                "week" -> p.lastActivityAt >= startWeek || lastInvAt >= startWeek
                "has_phone" -> p.phone.isNotBlank()
                "over_limit" -> p.creditLimitMinor > 0L && p.currentBalanceMinor > p.creditLimitMinor
                else -> true
            }
            qOk && fOk
        }

        val comparator = when (sortField) {
            "last_activity" -> compareBy<PersonEntity> { it.lastActivityAt }.thenBy { it.currentBalanceMinor }
            "last_invoice" -> compareBy<PersonEntity> { personStats[it.id]?.first ?: 0L }.thenBy { it.lastActivityAt }
            "total_volume" -> compareBy<PersonEntity> { personStats[it.id]?.second ?: 0L }.thenBy { it.currentBalanceMinor }
            "invoice_count" -> compareBy<PersonEntity> { personStats[it.id]?.third ?: 0 }.thenBy { it.lastActivityAt }
            "name" -> compareBy<PersonEntity> { it.normalizedName }
            else -> compareBy<PersonEntity> { it.currentBalanceMinor }.thenBy { it.lastActivityAt }
        }
        if (sortDescending) filtered.sortedWith(comparator.reversed()) else filtered.sortedWith(comparator)
    }

    Box(modifier = Modifier.fillMaxSize().background(c.bg)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "الأشخاص",
                        style = MaterialTheme.typography.headlineLarge,
                        color = c.ink
                    )
                    PillActionButton(
                        text = "استيراد AI",
                        icon = Icons.Rounded.AutoAwesome,
                        textColor = c.greenText,
                        onClick = onOpenAiImport,
                        testTag = "people_ai_import_btn"
                    )
                }
            }

            // Segmented toggle: العملاء / الموردين
            item {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    SegmentedToggle(
                        options = listOf("العملاء", "الموردين"),
                        selectedIndex = tab,
                        onSelected = {
                            tab = it
                            if (it == 1 && (filter == "overdue" || filter == "over_limit")) filter = "all"
                        }
                    )
                }
            }

            // Search input
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (tab == 0) "دوّر باسم العميل أو التليفون" else "دوّر باسم المورد أو التليفون") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = c.card,
                        unfocusedContainerColor = c.card,
                        unfocusedBorderColor = c.borderStrong
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("people_search_input")
                )
            }

            // Rich Filter Chips row
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { FilterPillChip("الكل", filter == "all", { filter = "all" }) }
                    item { FilterPillChip(if (tab == 0) "عليهم" else "علينا لهم", filter == "owing", { filter = "owing" }, selectedBg = c.debtRed) }
                    item { FilterPillChip(if (tab == 0) "لهم" else "لنا عندهم", filter == "credit", { filter = "credit" }) }
                    item { FilterPillChip("خالصين", filter == "settled", { filter = "settled" }) }
                    if (tab == 0) {
                        item { FilterPillChip("متأخرين", filter == "overdue", { filter = "overdue" }, selectedBg = c.goldText) }
                        item { FilterPillChip("تجاوز الحد", filter == "over_limit", { filter = "over_limit" }, selectedBg = c.debtRed) }
                    }
                    item { FilterPillChip("تعامل اليوم", filter == "today", { filter = "today" }) }
                    item { FilterPillChip("هذا الأسبوع", filter == "week", { filter = "week" }) }
                    item { FilterPillChip("عنده رقم", filter == "has_phone", { filter = "has_phone" }) }
                }
            }

            // Sort Chips + Ascending/Descending Toggle
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Surface(
                            onClick = { sortDescending = !sortDescending },
                            shape = RoundedCornerShape(20.dp),
                            color = c.greenHero,
                            modifier = Modifier.testTag("people_sort_dir_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (sortDescending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                    contentDescription = "تبديل اتجاه الترتيب",
                                    tint = c.gold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (sortDescending) "تنازلي" else "تصاعدي",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    val sortOptions = listOf(
                        "balance" to (if (tab == 0) "أكثر عليه" else "علينا له"),
                        "last_activity" to "آخر تعامل",
                        "last_invoice" to (if (tab == 0) "آخر شراء" else "آخر توريد"),
                        "total_volume" to (if (tab == 0) "إجمالي الشراء" else "إجمالي التوريد"),
                        "invoice_count" to "عدد الفواتير",
                        "name" to "الاسم"
                    )
                    items(sortOptions, key = { it.first }) { (key, label) ->
                        FilterPillChip(
                            label = label,
                            selected = sortField == key,
                            onClick = {
                                if (sortField == key) {
                                    sortDescending = !sortDescending
                                } else {
                                    sortField = key
                                    sortDescending = key != "name"
                                }
                            },
                            selectedBg = c.greenText,
                            unselectedBg = c.card,
                            unselectedFg = c.inkSecondary
                        )
                    }
                }
            }

            // Summary line
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${MoneyUtils.formatDigits(displayed.size.toString(), ar)} من ${MoneyUtils.formatDigits(listForType.size.toString(), ar)} ${if (tab == 0) "عميل" else "مورد"} · ${if (tab == 0) "عليهم" else "علينا لهم"} ${MoneyUtils.formatMinor(totalOwing, cur, ar, hideValue = hideNumbers)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.inkSecondary
                    )
                }
            }

            if (displayed.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.People,
                            title = if (listForType.isEmpty()) {
                                if (tab == 0) "لسه مفيش عملاء" else "لسه مفيش موردين"
                            } else "مفيش نتائج",
                            subtitle = if (listForType.isEmpty()) {
                                if (tab == 0) "هيتضافوا تلقائي لما تبيع بالأجل، أو ضيف عميل جديد دلوقتي."
                                else "ضيف الموردين علشان تسجل فواتير الشراء وحساباتهم."
                            } else "جرّب تغير الفلتر أو الترتيب أو البحث.",
                            actionText = if (listForType.isEmpty()) (if (tab == 0) "إضافة عميل جديد" else "إضافة مورد جديد") else null,
                            onAction = if (listForType.isEmpty()) { { onAddPerson(activeType) } } else null,
                            secondaryActionText = if (listForType.isEmpty()) "استيراد بالذكاء الاصطناعي (JSON)" else null,
                            onSecondaryAction = if (listForType.isEmpty()) onOpenAiImport else null
                        )
                    }
                }
            } else {
                items(displayed, key = { it.id }) { person ->
                    val stats = personStats[person.id]
                    val lastInv = stats?.first ?: 0L
                    val totalVol = stats?.second ?: 0L
                    val invCount = stats?.third ?: 0
                    val subLine = buildString {
                        when {
                            lastInv > 0L -> append("آخر ${if (tab == 0) "شراء" else "توريد"}: ${MoneyUtils.relativeArabicTime(lastInv, ar)}")
                            person.lastActivityAt > 0L -> append("آخر حركة: ${MoneyUtils.relativeArabicTime(person.lastActivityAt, ar)}")
                            person.currentBalanceMinor < 0L -> append(if (tab == 0) "دفعت زيادة" else "رصيد لنا")
                            else -> append(person.phone.ifBlank { "لا توجد حركات بعد" })
                        }
                        if (invCount > 0) {
                            append(" · ${MoneyUtils.formatDigits(invCount.toString(), ar)} فاتورة")
                        }
                        if (sortField == "total_volume" && totalVol > 0L) {
                            append(" (${MoneyUtils.formatMinor(totalVol, cur, ar, hideValue = hideNumbers)})")
                        }
                    }

                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SullamCard(onClick = { onOpenPerson(person.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PersonAvatar(person.name)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(person.name, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(subLine, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (person.phone.isNotBlank()) {
                                    IconButton(
                                        onClick = { ShareUtils.dialPhone(context, person.phone) },
                                        modifier = Modifier.testTag("call_person_${person.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "اتصال بـ ${person.name}",
                                            tint = c.greenHero,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                BalanceTextBlock(person.currentBalanceMinor, isCustomer = tab == 0, currency = cur, useArabicIndic = ar, hideValue = hideNumbers)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Gold CTA button floating cleanly with clearance above circular POS button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
        ) {
            AccentGoldButton(
                text = if (tab == 0) "إضافة عميل جديد" else "إضافة مورد جديد",
                onClick = { onAddPerson(activeType) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "people_add_btn"
            )
        }
    }
}

/** S22 — Add / Edit Person Screen */
@Composable
fun AddEditPersonScreen(
    vm: SullamViewModel,
    personId: String?,
    defaultType: PersonType,
    onBack: () -> Unit,
    onSaved: (PersonEntity) -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val existing by if (personId != null) vm.observePerson(personId).collectAsState(initial = null) else remember { mutableStateOf(null) }
    val cur = cfg.currency

    var type by remember { mutableStateOf(defaultType) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var creditLimitText by remember { mutableStateOf("") }
    var openingText by remember { mutableStateOf("") }
    var openingIsOwing by remember { mutableStateOf(true) }
    var initialized by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existing) {
        val p = existing
        if (p != null && !initialized) {
            type = if (p.type == PersonType.SUPPLIER.name) PersonType.SUPPLIER else PersonType.CUSTOMER
            name = p.name
            phone = p.phone
            address = p.address
            note = p.note
            creditLimitText = if (p.creditLimitMinor > 0L) MoneyUtils.formatMinor(p.creditLimitMinor, "", false, false) else ""
            initialized = true
        }
    }

    // Zero-permission system Contacts Picker Intent
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.Contacts._ID), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val cName = cursor.getString(0) ?: ""
                        val id = cursor.getString(1) ?: ""
                        if (name.isBlank()) name = cName
                        context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                            arrayOf(id),
                            null
                        )?.use { pc ->
                            if (pc.moveToFirst()) phone = pc.getString(0) ?: ""
                        }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = if (personId == null) "إضافة ${type.label}" else "تعديل بيانات ${type.label}", onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (personId == null) {
                SegmentedToggle(listOf("عميل", "مورد"), if (type == PersonType.CUSTOMER) 0 else 1, {
                    type = if (it == 0) PersonType.CUSTOMER else PersonType.SUPPLIER
                })
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("الاسم (إجباري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("person_name_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم التليفون") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("person_phone_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                IconButton(onClick = { contactPicker.launch(null) }) {
                    Icon(Icons.Rounded.Contacts, contentDescription = "من جهات الاتصال", tint = c.greenHero)
                }
            }
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("العنوان (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            if (type == PersonType.CUSTOMER) {
                OutlinedTextField(
                    value = creditLimitText,
                    onValueChange = { creditLimitText = it },
                    label = { Text("حد الائتمان الأقصى ($cur) - اختياري") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            if (personId == null) {
                Text("رصيد افتتاحي / دين قديم (اختياري)", style = MaterialTheme.typography.titleSmall, color = c.ink)
                SegmentedToggle(
                    options = if (type == PersonType.CUSTOMER) listOf("عليه", "له") else listOf("علينا له", "لنا عنده"),
                    selectedIndex = if (openingIsOwing) 0 else 1,
                    onSelected = { openingIsOwing = it == 0 }
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it },
                    label = { Text("المبلغ الافتتاحي ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            errorMsg?.let { Text(it, color = c.debtRed, fontWeight = FontWeight.Bold) }
        }
        Box(modifier = Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "حفظ",
                onClick = {
                    if (name.trim().length < 2) {
                        errorMsg = "اكتب الاسم الأول (حرفين على الأقل)"
                        return@PrimaryGreenButton
                    }
                    val openAbs = MoneyUtils.parseMoneyToMinor(openingText) ?: 0L
                    val openingDelta = if (openingIsOwing) openAbs else -openAbs
                    val entity = PersonEntity(
                        id = existing?.id ?: MoneyUtils.newId(),
                        type = type.name,
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        creditLimitMinor = MoneyUtils.parseMoneyToMinor(creditLimitText) ?: 0L,
                        note = note.trim(),
                        createdAt = existing?.createdAt ?: System.currentTimeMillis()
                    )
                    vm.savePerson(entity, if (personId == null) openingDelta else null, onSaved)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "person_save_btn"
            )
        }
    }
}

/** S23 — Person Statement Detail Screen (Complete Day/Hour History + Direct Sale/Purchase & Call) */
@Composable
fun PersonDetailScreen(
    vm: SullamViewModel,
    personId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onRecordPayment: () -> Unit,
    onManualAdjust: () -> Unit,
    onOpenStatementPdf: () -> Unit,
    onOpenInvoice: (String) -> Unit,
    onSellToCustomer: (String) -> Unit = {},
    onBuyFromSupplier: (String) -> Unit = {}
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val person by vm.observePerson(personId).collectAsState(initial = null)
    val ledger by vm.observePersonLedger(personId).collectAsState(initial = emptyList())
    val personInvoices by vm.observePersonInvoices(personId).collectAsState(initial = emptyList())
    val allLines by vm.allInvoiceLines.collectAsState()
    val hideNumbers by vm.hideNumbers.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var detailTab by remember { mutableIntStateOf(0) } // 0=السجل الكامل, 1=الفواتير, 2=ملخص

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        person?.let { p ->
            val isCustomer = p.type == PersonType.CUSTOMER.name
            val activeInvs = remember(personInvoices) {
                personInvoices.filter { it.status == InvoiceStatus.ACTIVE.name }.sortedByDescending { it.dateMillis }
            }
            val dayGroups = remember(personInvoices, allLines, ledger) {
                buildPersonDayGroups(personInvoices, allLines, ledger)
            }
            val linesByInvoice = remember(allLines) { allLines.groupBy { it.invoiceId } }
            val totalPull = remember(ledger, activeInvs) {
                val fromInvs = activeInvs.filter { it.type == InvoiceType.SALE.name || it.type == InvoiceType.PURCHASE.name }.sumOf { it.totalMinor }
                val fromLedger = ledger.filter { it.deltaMinor > 0L }.sumOf { it.deltaMinor }
                maxOf(fromInvs, fromLedger)
            }
            val totalPaid = remember(ledger, activeInvs) {
                val invPaid = activeInvs.filter { it.type == InvoiceType.SALE.name || it.type == InvoiceType.PURCHASE.name }.sumOf { it.paidMinor }
                val ledgerPay = ledger.filter { it.entryType == "PAYMENT" && it.deltaMinor < 0L }.sumOf { abs(it.deltaMinor) }
                invPaid + ledgerPay
            }
            val delayDays = if (p.lastPaymentAt > 0L) MoneyUtils.daysSince(p.lastPaymentAt) else MoneyUtils.daysSince(p.lastActivityAt)

            // Header: back | Name+phone+invoices | Call icon | WhatsApp | ⋮
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PillActionButton(text = "رجوع", onClick = onBack)
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(p.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${if (p.phone.isNotBlank()) MoneyUtils.formatDigits(p.phone, ar) + " · " else ""}${MoneyUtils.formatDigits(activeInvs.size.toString(), ar)} فاتورة",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (p.phone.isNotBlank()) {
                    IconButton(
                        onClick = { ShareUtils.dialPhone(context, p.phone) },
                        modifier = Modifier.testTag("person_call_btn")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "اتصال", tint = c.greenHero)
                    }
                }
                PillActionButton(
                    text = "واتساب",
                    textColor = c.greenText,
                    onClick = {
                        val balStr = when {
                            p.currentBalanceMinor > 0L -> if (isCustomer) "عليك ${MoneyUtils.formatMinor(p.currentBalanceMinor, cur, ar)}" else "علينا لكم ${MoneyUtils.formatMinor(p.currentBalanceMinor, cur, ar)}"
                            p.currentBalanceMinor < 0L -> if (isCustomer) "لك ${MoneyUtils.formatMinor(abs(p.currentBalanceMinor), cur, ar)}" else "لنا عندكم ${MoneyUtils.formatMinor(abs(p.currentBalanceMinor), cur, ar)}"
                            else -> "حسابكم خالص"
                        }
                        ShareUtils.openWhatsAppMessage(context, p.phone, "السلام عليكم ${p.name}، تحياتنا من ${cfg.name.ifBlank { "المحل" }}.\nرصيدكم الحالي: $balStr")
                    }
                )
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "المزيد", tint = c.ink)
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (p.phone.isNotBlank()) {
                            DropdownMenuItem(text = { Text("اتصال") }, onClick = { showMenu = false; ShareUtils.dialPhone(context, p.phone) })
                        }
                        DropdownMenuItem(text = { Text("تعديل البيانات") }, onClick = { showMenu = false; onEdit() })
                        DropdownMenuItem(text = { Text("حركة يدوية / تعديل رصيد") }, onClick = { showMenu = false; onManualAdjust() })
                        DropdownMenuItem(text = { Text("كشف حساب PDF") }, onClick = { showMenu = false; onOpenStatementPdf() })
                        DropdownMenuItem(text = { Text(if (p.archived) "إلغاء الأرشفة" else "أرشفة") }, onClick = { showMenu = false; vm.archivePerson(p.id, !p.archived) })
                        DropdownMenuItem(text = { Text("حذف", color = c.debtRed) }, onClick = { showMenu = false; showDeleteConfirm = true })
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Big Balance Banner
                item {
                    val isOwing = p.currentBalanceMinor > 0L
                    val isCredit = p.currentBalanceMinor < 0L
                    val bg = when {
                        isOwing -> c.debtRedSoft
                        isCredit -> c.greenSoft
                        else -> c.segmentTrack
                    }
                    val fg = when {
                        isOwing -> c.debtRed
                        isCredit -> c.greenText
                        else -> c.inkSecondary
                    }
                    val word = when {
                        isOwing -> if (isCustomer) "عليه" else "علينا له"
                        isCredit -> if (isCustomer) "له" else "لنا عنده"
                        else -> "خالص ✓"
                    }
                    SullamCard(containerColor = bg, borderColor = null, cornerRadius = 20.dp) {
                        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الرصيد الحالي", style = MaterialTheme.typography.titleSmall, color = c.ink)
                                Text(
                                    MoneyUtils.formatMinor(abs(p.currentBalanceMinor), cur, ar, hideValue = hideNumbers),
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                                    color = fg
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(word, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = fg)
                                TextButton(onClick = onOpenStatementPdf) {
                                    Text("كشف PDF", color = c.greenText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 3 Stats Boxes
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniStatCard(if (isCustomer) "إجمالي الشراء" else "إجمالي التوريد", MoneyUtils.formatMinor(totalPull, "", ar, false, hideValue = hideNumbers), Modifier.weight(1f))
                        MiniStatCard("إجمالي المدفوع", MoneyUtils.formatMinor(totalPaid, "", ar, false, hideValue = hideNumbers), Modifier.weight(1f))
                        MiniStatCard("آخر حركة", if (p.lastActivityAt <= 0L) "لا يوجد" else if (delayDays == 0) "اليوم" else "${MoneyUtils.formatDigits(delayDays.toString(), ar)} يوم", Modifier.weight(1f))
                    }
                }

                // 6-Month Debt Bar Chart
                item {
                    val cal = Calendar.getInstance()
                    val bars = remember(ledger) {
                        (5 downTo 0).map { offset ->
                            val mCal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
                            val yr = mCal.get(Calendar.YEAR)
                            val mo = mCal.get(Calendar.MONTH)
                            val sum = ledger.filter {
                                cal.timeInMillis = it.dateMillis
                                cal.get(Calendar.YEAR) == yr && cal.get(Calendar.MONTH) == mo && it.deltaMinor > 0L
                            }.sumOf { it.deltaMinor }
                            MoneyUtils.formatMonthName(mo) to sum
                        }
                    }
                    SullamCard {
                        Text(if (isCustomer) "المشتريات / السحب آخر ٦ شهور" else "التوريدات آخر ٦ شهور", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        Spacer(Modifier.height(8.dp))
                        SimpleBarChart(bars = bars, highlightLast = true, useMutedRed = true)
                    }
                }

                item {
                    SegmentedToggle(listOf("السجل الكامل", "الفواتير", "ملخص"), detailTab, { detailTab = it })
                }

                when (detailTab) {
                    0 -> {
                        if (dayGroups.isEmpty()) {
                            item {
                                SullamCard {
                                    Text(
                                        text = "لسه ما حصلش تعامل مع ${p.name}. ابدأ ب${if (isCustomer) "عملية بيع" else "عملية شراء"} أو سجل دفعة من الأزرار تحت.",
                                        color = c.inkSecondary
                                    )
                                }
                            }
                        } else {
                            dayGroups.forEach { group ->
                                item(key = "day_hdr_${group.dayStartMillis}") {
                                    PersonDayHeaderRow(group, cur, ar, hideNumbers)
                                }
                                items(group.entries, key = { it.key }) { entry ->
                                    when (entry) {
                                        is PersonTimelineEntry.InvoiceEntry -> PersonInvoiceTimelineCard(
                                            invoice = entry.invoice,
                                            lines = entry.lines,
                                            isCustomer = isCustomer,
                                            currency = cur,
                                            useArabicIndic = ar,
                                            hideNumbers = hideNumbers,
                                            onClick = { onOpenInvoice(entry.invoice.id) }
                                        )
                                        is PersonTimelineEntry.LedgerOnlyEntry -> PersonLedgerTimelineCard(
                                            entry = entry.entry,
                                            currency = cur,
                                            useArabicIndic = ar,
                                            hideNumbers = hideNumbers
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (activeInvs.isEmpty()) {
                            item {
                                SullamCard {
                                    Text("مفيش فواتير مسجلة لـ ${p.name} لسه.", color = c.inkSecondary)
                                }
                            }
                        } else {
                            items(activeInvs, key = { "invtab_${it.id}" }) { inv ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = MoneyUtils.formatDayHeader(inv.dateMillis, ar),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = c.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    PersonInvoiceTimelineCard(
                                        invoice = inv,
                                        lines = linesByInvoice[inv.id].orEmpty(),
                                        isCustomer = isCustomer,
                                        currency = cur,
                                        useArabicIndic = ar,
                                        hideNumbers = hideNumbers,
                                        onClick = { onOpenInvoice(inv.id) }
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        item {
                            val totalProfitFromPerson = activeInvs.filter { it.type == InvoiceType.SALE.name }.sumOf { it.profitMinor }
                            val totalCreditDue = activeInvs.sumOf { it.dueMinor }
                            SullamCard {
                                Text("ملخص الحساب الكامل", style = MaterialTheme.typography.titleMedium, color = c.ink)
                                Spacer(Modifier.height(8.dp))
                                SummaryRow("عدد الفواتير", MoneyUtils.formatDigits(activeInvs.size.toString(), ar))
                                SummaryRow("عدد الأيام التي تعامل فيها", MoneyUtils.formatDigits(dayGroups.size.toString(), ar))
                                SummaryRow(if (isCustomer) "إجمالي الشراء" else "إجمالي التوريد", MoneyUtils.formatMinor(totalPull, cur, ar, hideValue = hideNumbers))
                                SummaryRow("إجمالي المدفوع", MoneyUtils.formatMinor(totalPaid, cur, ar, hideValue = hideNumbers))
                                SummaryRow("إجمالي الآجل بالفواتير", MoneyUtils.formatMinor(totalCreditDue, cur, ar, hideValue = hideNumbers), valueColor = if (totalCreditDue > 0) c.debtRed else c.ink)
                                if (isCustomer && vm.canViewProfit()) {
                                    SummaryRow("مكسبك من العميل", MoneyUtils.formatMinor(totalProfitFromPerson, cur, ar, hideValue = hideNumbers), valueColor = c.greenText)
                                }
                                if (p.address.isNotBlank()) {
                                    SummaryRow("العنوان", p.address)
                                }
                                if (p.note.isNotBlank()) {
                                    SummaryRow("ملاحظات", p.note)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }

            // Sticky Bottom Dual Action Bar: Sell / Buy + Record Payment
            Surface(
                color = c.card,
                border = BorderStroke(1.dp, c.borderStrong),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentGoldButton(
                        text = if (isCustomer) "عملية بيع" else "عملية شراء",
                        icon = if (isCustomer) Icons.Rounded.PointOfSale else Icons.Rounded.ShoppingBag,
                        onClick = {
                            if (isCustomer) onSellToCustomer(p.id) else onBuyFromSupplier(p.id)
                        },
                        modifier = Modifier.weight(1f),
                        testTag = if (isCustomer) "person_new_sale_btn" else "person_new_purchase_btn"
                    )
                    PrimaryGreenButton(
                        text = "تسجيل دفعة",
                        onClick = onRecordPayment,
                        modifier = Modifier.weight(1f),
                        testTag = "person_record_payment_btn"
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && person != null) {
        ConfirmDangerDialog(
            title = "حذف ${person!!.name}",
            message = "متأكد؟ تقدر ترجع البيانات من سلة المحذوفات خلال ٣٠ يوم.",
            confirmText = "امسح",
            onConfirm = {
                vm.trashPerson(person!!.id)
                showDeleteConfirm = false
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val c = SullamThemeTokens.colors
    SullamCard(modifier = modifier, contentPadding = PaddingValues(10.dp), cornerRadius = 16.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = c.inkSecondary, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink, maxLines = 1)
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, valueColor: Color = SullamThemeTokens.colors.ink) {
    val c = SullamThemeTokens.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = c.inkSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = valueColor)
    }
}

/** S24 — Record Payment Screen */
@Composable
fun RecordPaymentScreen(
    vm: SullamViewModel,
    personId: String,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val person by vm.observePerson(personId).collectAsState(initial = null)
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var doneAmount by remember { mutableStateOf<Long?>(null) }
    var overpaymentWarn by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        person?.let { p ->
            val isCustomer = p.type == PersonType.CUSTOMER.name
            SullamTopBar(title = if (isCustomer) "استلام دفعة من العميل" else "سداد دفعة للمورد", subtitle = p.name, onBack = onBack)

            if (doneAmount != null) {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("تم تسجيل الدفعة ✓", style = MaterialTheme.typography.headlineLarge, color = c.greenText)
                    Spacer(Modifier.height(8.dp))
                    Text(MoneyUtils.formatMinor(doneAmount!!, cur, ar), style = MaterialTheme.typography.displayMedium, color = c.ink)
                    Spacer(Modifier.height(24.dp))
                    PillActionButton(
                        text = "إرسال إيصال على واتساب",
                        icon = Icons.Rounded.Share,
                        textColor = c.greenText,
                        onClick = {
                            val msg = "إيصال دفعة من ${cfg.name}\nالاسم: ${p.name}\nالمبلغ: ${MoneyUtils.formatMinor(doneAmount!!, cur, ar)}\nالرصيد بعد الدفعة: ${MoneyUtils.formatMinor(p.currentBalanceMinor, cur, ar)}"
                            ShareUtils.openWhatsAppMessage(context, p.phone, msg)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryGreenButton(text = "رجوع لصفحة ${p.name}", onClick = onBack, modifier = Modifier.fillMaxWidth())
                }
            } else {
                val amountMinor = MoneyUtils.parseMoneyToMinor(amountText) ?: 0L
                val afterBal = p.currentBalanceMinor - amountMinor
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SullamCard(containerColor = if (p.currentBalanceMinor > 0L) c.debtRedSoft else c.greenSoft, borderColor = null) {
                        Text("الرصيد الحالي: ${MoneyUtils.formatMinor(abs(p.currentBalanceMinor), cur, ar)} ${if (p.currentBalanceMinor > 0) (if (isCustomer) "عليه" else "علينا له") else "خالص"}", color = c.ink, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        label = { Text("المبلغ ($cur)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (p.currentBalanceMinor > 0L) {
                        PillActionButton(
                            text = "المبلغ كله (${MoneyUtils.formatMinor(p.currentBalanceMinor, cur, ar)})",
                            onClick = { amountText = MoneyUtils.formatMinor(p.currentBalanceMinor, "", false, false) },
                            textColor = c.greenText
                        )
                    }
                    Text("طريقة الدفع", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(PaymentMethod.CASH, PaymentMethod.WALLET, PaymentMethod.TRANSFER).forEach { pm ->
                            item { FilterPillChip(pm.label, method == pm, { method = pm }) }
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    if (amountMinor > 0L) {
                        SullamCard(containerColor = c.greenSoft, borderColor = null) {
                            Text("الرصيد بعد الدفعة: ${MoneyUtils.formatMinor(abs(afterBal), cur, ar)} ${if (afterBal > 0) "عليه" else if (afterBal < 0) "له" else "خالص"}", color = c.greenText, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    errorMsg?.let { Text(it, color = c.debtRed, fontWeight = FontWeight.Bold) }
                }
                Box(Modifier.padding(16.dp)) {
                    PrimaryGreenButton(
                        text = "تأكيد الدفعة",
                        onClick = {
                            if (amountMinor <= 0L) {
                                errorMsg = "اكتب مبلغ أكبر من صفر"
                                return@PrimaryGreenButton
                            }
                            if (p.currentBalanceMinor > 0L && amountMinor > p.currentBalanceMinor) {
                                overpaymentWarn = true
                                return@PrimaryGreenButton
                            }
                            vm.recordPayment(p.id, amountMinor, method, System.currentTimeMillis(), note) {
                                doneAmount = amountMinor
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "confirm_payment_btn"
                    )
                }

                if (overpaymentWarn) {
                    AlertDialog(
                        onDismissRequest = { overpaymentWarn = false },
                        containerColor = c.card,
                        title = { Text("المبلغ أكبر من الدين", color = c.ink) },
                        text = { Text("الباقي هيتسجل له في رصيده. تحب تكمّل؟", color = c.inkSecondary) },
                        confirmButton = {
                            TextButton(onClick = {
                                overpaymentWarn = false
                                vm.recordPayment(p.id, amountMinor, method, System.currentTimeMillis(), note) {
                                    doneAmount = amountMinor
                                }
                            }) { Text("كمّل", color = c.greenText, fontWeight = FontWeight.Bold) }
                        },
                        dismissButton = { TextButton(onClick = { overpaymentWarn = false }) { Text("إلغاء") } }
                    )
                }
            }
        }
    }
}

/** S25 — Statement PDF Preview */
@Composable
fun StatementPdfPreviewScreen(vm: SullamViewModel, personId: String, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val person by vm.observePerson(personId).collectAsState(initial = null)
    val ledger by vm.observePersonLedger(personId).collectAsState(initial = emptyList())
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var periodIdx by remember { mutableIntStateOf(0) } // 0=الكل, 1=آخر شهر, 2=السنة

    val filtered = remember(ledger, periodIdx) {
        when (periodIdx) {
            1 -> ledger.filter { it.dateMillis >= MoneyUtils.startOfMonth() }
            2 -> ledger.filter { it.dateMillis >= MoneyUtils.startOfYear() }
            else -> ledger
        }
    }
    val periodLabel = when (periodIdx) { 1 -> "هذا الشهر"; 2 -> "هذا العام"; else -> "كل الحركات" }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "كشف حساب PDF", subtitle = person?.name, onBack = onBack)
        Box(Modifier.padding(horizontal = 16.dp)) {
            SegmentedToggle(listOf("الكل", "هذا الشهر", "السنة"), periodIdx, { periodIdx = it })
        }
        Spacer(Modifier.height(10.dp))
        person?.let { p ->
            val html = remember(p, filtered, periodLabel, cfg) { PdfExporter.buildStatementHtml(cfg, p, filtered, periodLabel) }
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
                        val lines = filtered.map {
                            "${MoneyUtils.formatShortDate(it.dateMillis, cfg.useArabicIndicDigits)} | ${it.description} | ${MoneyUtils.formatMinor(it.deltaMinor, cfg.currency, cfg.useArabicIndicDigits)}"
                        }
                        val pdfFile = PdfExporter.exportTextLinesToPdfFile(
                            context,
                            "statement_${p.name}",
                            "كشف حساب: ${p.name}",
                            "${cfg.name} — $periodLabel",
                            lines,
                            cfg.invoiceFooterNote
                        )
                        ShareUtils.shareFileToWhatsApp(context, pdfFile, "application/pdf", "كشف حساب ${p.name}")
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlineGreenButton(
                    text = "طباعة",
                    icon = Icons.Rounded.PictureAsPdf,
                    onClick = { webViewRef?.let { PdfExporter.printWebView(context, it, "كشف_${p.name}") } },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** S26 — Manual Balance Adjustment */
@Composable
fun ManualBalanceAdjustScreen(vm: SullamViewModel, personId: String, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val person by vm.observePerson(personId).collectAsState(initial = null)
    var isIncreaseDebt by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "حركة يدوية / تعديل رصيد", subtitle = person?.name, onBack = onBack)
        Column(Modifier.weight(1f).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                Text("تنبيه: ده هيغير رصيد الحساب وهيتسجل في سجل التدقيق.", color = c.goldText, fontWeight = FontWeight.Bold)
            }
            SegmentedToggle(listOf("دين قديم (عليه / علينا)", "تخفيض (له / دفع)"), if (isIncreaseDebt) 0 else 1, { isIncreaseDebt = it == 0 })
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("المبلغ (${cfg.currency})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it; errorMsg = null },
                label = { Text("السبب (إجباري)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            errorMsg?.let { Text(it, color = c.debtRed, fontWeight = FontWeight.Bold) }
        }
        Box(Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "حفظ التعديل",
                onClick = {
                    val amt = MoneyUtils.parseMoneyToMinor(amountText) ?: 0L
                    if (amt <= 0L) { errorMsg = "اكتب مبلغ صحيح"; return@PrimaryGreenButton }
                    if (reason.trim().length < 2) { errorMsg = "اكتب السبب"; return@PrimaryGreenButton }
                    val delta = if (isIncreaseDebt) amt else -amt
                    vm.addManualEntry(personId, delta, reason.trim()) { onBack() }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** S27 — New Purchase Invoice Screen */
@Composable
fun PurchaseInvoiceScreen(
    vm: SullamViewModel,
    initialSupplierId: String? = null,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val people by vm.activePeople.collectAsState()
    val items by vm.activeItems.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    val suppliers = remember(people) { people.filter { it.type == PersonType.SUPPLIER.name } }
    var selectedSupplierId by remember(initialSupplierId) { mutableStateOf(initialSupplierId) }
    var supplierRef by remember { mutableStateOf("") }
    var paidNowText by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }
    val lines = remember { mutableStateListOf<CartItem>() }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showAddSupplier by remember { mutableStateOf(false) }

    val totalMinor = lines.sumOf { MoneyUtils.calculateLineTotal(it.unitCostMinor, it.qtyMilli, it.discountMinor) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "فاتورة شراء جديدة", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("اختار المورد", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    TextButton(onClick = { showAddSupplier = true }) { Text("+ مورد جديد", color = c.greenText, fontWeight = FontWeight.Bold) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suppliers, key = { it.id }) { s ->
                        FilterPillChip(s.name, selectedSupplierId == s.id, { selectedSupplierId = s.id; errorMsg = null })
                    }
                }
            }
            item {
                OutlinedTextField(value = supplierRef, onValueChange = { supplierRef = it }, label = { Text("رقم فاتورة المورد (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            }
            item {
                Text("أضف أصناف للفاتورة", style = MaterialTheme.typography.titleMedium, color = c.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(items.filter { it.itemType == "GOODS" }.take(20), key = { it.id }) { it ->
                        FilterPillChip(it.name, false, {
                            val idx = lines.indexOfFirst { l -> l.itemId == it.id }
                            if (idx >= 0) lines[idx] = lines[idx].copy(qtyMilli = lines[idx].qtyMilli + 1000L)
                            else lines.add(CartItem(it.id, it.name, it.unit, it.salePriceMinor, it.avgCostMinor, 1000L, it.qtyMilli))
                        })
                    }
                }
            }
            items(lines.indices.toList(), key = { idx -> "${lines[idx].itemId}_$idx" }) { idx ->
                val l = lines[idx]
                var costInput by remember(l.itemId) { mutableStateOf(MoneyUtils.formatMinor(l.unitCostMinor, "", false, false)) }
                var qtyInput by remember(l.itemId) { mutableStateOf(MoneyUtils.formatQty(l.qtyMilli, false)) }
                SullamCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(l.name, style = MaterialTheme.typography.titleSmall, color = c.ink)
                        IconButton(onClick = { lines.removeAt(idx) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = c.debtRed) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyInput,
                            onValueChange = {
                                qtyInput = it
                                MoneyUtils.parseQtyToMilli(it)?.let { q -> lines[idx] = lines[idx].copy(qtyMilli = q) }
                            },
                            label = { Text("الكمية") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = costInput,
                            onValueChange = {
                                costInput = it
                                MoneyUtils.parseMoneyToMinor(it)?.let { p -> lines[idx] = lines[idx].copy(unitCostMinor = p) }
                            },
                            label = { Text("سعر الشراء") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = paidNowText,
                    onValueChange = { paidNowText = it },
                    label = { Text("المدفوع الآن للمورد ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                errorMsg?.let { Text(it, color = c.debtRed, fontWeight = FontWeight.Bold) }
            }
        }
        Surface(color = c.card, border = BorderStroke(1.dp, c.borderStrong), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("إجمالي الفاتورة", style = MaterialTheme.typography.titleMedium, color = c.inkSecondary)
                    Text(MoneyUtils.formatMinor(totalMinor, cur, ar), style = MaterialTheme.typography.headlineMedium, color = c.greenHero)
                }
                PrimaryGreenButton(
                    text = "حفظ فاتورة الشراء",
                    onClick = {
                        val sid = selectedSupplierId
                        if (sid == null) { errorMsg = "اختار المورد الأول"; return@PrimaryGreenButton }
                        if (lines.isEmpty()) { errorMsg = "أضف صنف واحد على الأقل"; return@PrimaryGreenButton }
                        val paid = MoneyUtils.parseMoneyToMinor(paidNowText) ?: 0L
                        vm.completePurchase(sid, lines.toList(), paid, supplierRef, note, { onDone() }, { errorMsg = it })
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showAddSupplier) {
        var sName by remember { mutableStateOf("") }
        var sPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSupplier = false },
            containerColor = c.card,
            title = { Text("مورد جديد", color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("اسم المورد") }, singleLine = true)
                    OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("التليفون") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (sName.trim().length >= 2) {
                        vm.savePerson(PersonEntity(type = PersonType.SUPPLIER.name, name = sName.trim(), phone = sPhone.trim())) { saved ->
                            selectedSupplierId = saved.id
                            showAddSupplier = false
                        }
                    }
                }) { Text("حفظ", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text("إلغاء") } }
        )
    }
}
