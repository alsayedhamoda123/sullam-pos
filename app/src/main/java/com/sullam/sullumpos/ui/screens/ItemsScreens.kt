package com.sullam.sullumpos.ui.screens

import android.app.DatePickerDialog
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sullam.sullumpos.core.CsvImportPreviewRow
import com.sullam.sullumpos.core.CsvUtils
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.PdfExporter
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.data.ItemEntity
import com.sullam.sullumpos.domain.ItemType
import com.sullam.sullumpos.domain.StockAdjustReason
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.ConfirmDangerDialog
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
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

/** S15 — Items List Screen (matching the attached HTML mockup!) */
@Composable
fun ItemsListScreen(
    vm: SullamViewModel,
    initialFilter: String = "all",
    onOpenScanner: () -> Unit,
    onAddItem: () -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenAiImport: () -> Unit = {}
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    val archivedItems by vm.archivedItems.collectAsState()
    val categories by vm.categories.collectAsState()
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember(initialFilter) { mutableStateOf(initialFilter) } // all, ok, low, out, expiry, archived
    var selectedCatId by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf("name") } // name, qty, price, newest

    val catMap = remember(categories) { categories.associateBy { it.id } }

    val lowCount = remember(items) { items.count { it.itemType == "GOODS" && it.minQtyMilli > 0L && it.qtyMilli <= it.minQtyMilli } }
    val expiryCount = remember(items, cfg.alertExpiryDays) { items.count { it.expiryDate != null && MoneyUtils.daysUntil(it.expiryDate) <= cfg.alertExpiryDays } }
    val totalValueAtSale = remember(items) { items.filter { it.itemType == "GOODS" && it.qtyMilli > 0L }.sumOf { MoneyUtils.calculateLineTotal(it.salePriceMinor, it.qtyMilli) } }

    val displayed = remember(items, archivedItems, searchQuery, statusFilter, selectedCatId, sortMode) {
        val base = if (statusFilter == "archived") archivedItems else items
        val norm = MoneyUtils.normalizeArabic(searchQuery)
        base.filter { item ->
            val qOk = norm.isEmpty() || item.normalizedName.contains(norm) || (item.barcode?.contains(searchQuery.trim()) == true)
            val catOk = selectedCatId == null || item.categoryId == selectedCatId
            val stOk = when (statusFilter) {
                "ok" -> item.qtyMilli > item.minQtyMilli
                "low" -> item.itemType == "GOODS" && item.minQtyMilli > 0L && item.qtyMilli <= item.minQtyMilli
                "out" -> item.itemType == "GOODS" && item.qtyMilli <= 0L
                "expiry" -> item.expiryDate != null && MoneyUtils.daysUntil(item.expiryDate) <= cfg.alertExpiryDays
                else -> true
            }
            qOk && catOk && stOk
        }.let { list ->
            when (sortMode) {
                "qty" -> list.sortedBy { it.qtyMilli }
                "price" -> list.sortedByDescending { it.salePriceMinor }
                "newest" -> list.sortedByDescending { it.createdAt }
                else -> list.sortedBy { it.name }
            }
        }
    }

    var showNewCatDialog by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newCatColor by remember { mutableStateOf("#1B5E3B") }
    var newCatError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(c.bg)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الأصناف", style = MaterialTheme.typography.headlineLarge, color = c.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenAiImport, modifier = Modifier.testTag("items_ai_import_btn")) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "استيراد بالذكاء الاصطناعي", tint = c.greenHero)
                        }
                        IconButton(onClick = onOpenCategories, modifier = Modifier.testTag("items_categories_btn")) {
                            Icon(Icons.Rounded.Category, contentDescription = "التصنيفات", tint = c.ink)
                        }
                        IconButton(onClick = onOpenImportExport, modifier = Modifier.testTag("items_import_export_btn")) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = "استيراد وتصدير", tint = c.ink)
                        }
                        PillActionButton(
                            text = "باركود",
                            onClick = onOpenScanner,
                            icon = Icons.Rounded.QrCodeScanner,
                            testTag = "items_scan_btn"
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("دوّر باسم الصنف أو الباركود") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = c.card,
                        unfocusedContainerColor = c.card,
                        unfocusedBorderColor = c.borderStrong
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).testTag("items_search_input")
                )
            }

            // Status filter chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { FilterPillChip("الكل", statusFilter == "all", { statusFilter = "all" }) }
                    item {
                        FilterPillChip(
                            label = "ناقص ${MoneyUtils.formatDigits(lowCount.toString(), ar)}",
                            selected = statusFilter == "low",
                            onClick = { statusFilter = "low" },
                            selectedBg = c.debtRed,
                            unselectedBg = c.debtRedSoft,
                            unselectedFg = c.debtRed
                        )
                    }
                    item {
                        FilterPillChip(
                            label = "صلاحية قربت ${if (expiryCount > 0) MoneyUtils.formatDigits(expiryCount.toString(), ar) else ""}".trim(),
                            selected = statusFilter == "expiry",
                            onClick = { statusFilter = "expiry" },
                            selectedBg = c.goldText,
                            unselectedBg = c.goldSoft,
                            unselectedFg = c.goldText
                        )
                    }
                    item { FilterPillChip("خلصان", statusFilter == "out", { statusFilter = "out" }) }
                    item { FilterPillChip("مؤرشف", statusFilter == "archived", { statusFilter = "archived" }) }
                }
            }

            // Category tabs row with inline "+ تصنيف" button right beside the category tabs
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Surface(
                            onClick = {
                                newCatName = ""
                                newCatError = null
                                showNewCatDialog = true
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = c.greenSoft,
                            border = BorderStroke(1.dp, c.greenHero.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("items_quick_add_category_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "إضافة تصنيف جديد",
                                    tint = c.greenHero,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "تصنيف",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.greenHero
                                )
                            }
                        }
                    }
                    item { FilterPillChip("كل التصنيفات", selectedCatId == null, { selectedCatId = null }) }
                    items(categories, key = { it.id }) { cat ->
                        FilterPillChip(cat.name, selectedCatId == cat.id, { selectedCatId = cat.id })
                    }
                }
            }

            // Summary + sort row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عدد الأصناف: ${MoneyUtils.formatDigits(displayed.size.toString(), ar)} · القيمة: ${MoneyUtils.formatMinor(totalValueAtSale, cur, ar)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkSecondary
                    )
                    TextButton(onClick = {
                        sortMode = when (sortMode) {
                            "name" -> "qty"
                            "qty" -> "price"
                            "price" -> "newest"
                            else -> "name"
                        }
                    }) {
                        val lbl = when (sortMode) {
                            "qty" -> "الأقل كمية"
                            "price" -> "الأعلى سعر"
                            "newest" -> "الأحدث"
                            else -> "أبجدي"
                        }
                        Text("ترتيب: $lbl", color = c.greenText, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // List body
            if (displayed.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.Inventory2,
                            title = if (items.isEmpty()) "لسه مفيش أصناف" else "مفيش نتائج مطابقة",
                            subtitle = if (items.isEmpty()) "ضيف أول صنف علشان تبدأ البيع وتتابع مخزونك ومكسبك." else "جرّب تغير كلمة البحث أو الفلتر.",
                            actionText = if (items.isEmpty()) "ضيف أول صنف" else null,
                            onAction = if (items.isEmpty()) onAddItem else null,
                            secondaryActionText = if (items.isEmpty()) "استيراد بالذكاء الاصطناعي (JSON)" else null,
                            onSecondaryAction = if (items.isEmpty()) onOpenAiImport else null
                        )
                    }
                }
            } else {
                items(displayed, key = { it.id }) { item ->
                    val catName = item.categoryId?.let { catMap[it]?.name } ?: "بدون تصنيف"
                    val isLow = item.itemType == "GOODS" && item.minQtyMilli > 0L && item.qtyMilli <= item.minQtyMilli
                    val isOut = item.itemType == "GOODS" && item.qtyMilli <= 0L
                    val stockColor = when {
                        isOut || isLow -> c.debtRed
                        else -> c.greenText
                    }
                    val stockText = when {
                        item.itemType == "SERVICE" -> "صنف خدمي (بدون مخزون)"
                        isOut -> "خلصان — المتاح: ${MoneyUtils.formatQty(item.qtyMilli, ar)}"
                        isLow -> "ناقص — المتاح: ${MoneyUtils.formatQty(item.qtyMilli, ar)} بس"
                        else -> "المتاح: ${MoneyUtils.formatQty(item.qtyMilli, ar)} ${item.unit}"
                    }

                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SullamCard(onClick = { onOpenItem(item.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = buildString {
                                            append(catName)
                                            if (!item.barcode.isNullOrBlank()) {
                                                append(" · ")
                                                append(MoneyUtils.formatDigits(item.barcode, ar))
                                            }
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.inkSecondary
                                    )
                                    Text(stockText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = stockColor)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        if (item.isOpenPrice) "مفتوح" else MoneyUtils.formatMinor(item.salePriceMinor, cur, ar),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
                                        color = c.ink
                                    )
                                    Text("سعر البيع", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                                }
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
                text = "إضافة صنف جديد",
                onClick = onAddItem,
                modifier = Modifier.fillMaxWidth(),
                testTag = "items_add_btn"
            )
        }
    }

    if (showNewCatDialog) {
        val swatches = listOf("#1B5E3B", "#C0392B", "#D9A412", "#2980B9", "#8E44AD", "#16A085")
        AlertDialog(
            onDismissRequest = { showNewCatDialog = false },
            containerColor = c.card,
            title = { Text("إضافة تصنيف جديد", color = c.ink, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it; newCatError = null },
                        label = { Text("اسم التصنيف (مثال: مشروبات)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("quick_category_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        swatches.forEach { hex ->
                            val parsedColor = Color(android.graphics.Color.parseColor(hex))
                            val selected = newCatColor == hex
                            Surface(
                                onClick = { newCatColor = hex },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = parsedColor,
                                        border = if (selected) BorderStroke(3.dp, c.ink) else null,
                                        modifier = Modifier.size(30.dp)
                                    ) {}
                                }
                            }
                        }
                    }
                    newCatError?.let {
                        Text(it, color = c.debtRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newCatName.trim()
                        if (trimmed.length < 2) {
                            newCatError = "اكتب اسم التصنيف (حرفين على الأقل)"
                            return@TextButton
                        }
                        vm.saveCategory(name = trimmed, colorHex = newCatColor) { created ->
                            selectedCatId = created.id
                        }
                        showNewCatDialog = false
                    },
                    modifier = Modifier.testTag("quick_category_save_btn")
                ) { Text("حفظ", color = c.greenHero, fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCatDialog = false }) { Text("إلغاء", color = c.inkSecondary) }
            }
        )
    }
}

/** S16 — Add / Edit Item Screen */
@Composable
fun AddEditItemScreen(
    vm: SullamViewModel,
    itemId: String?,
    prefilledBarcode: String?,
    onBack: () -> Unit,
    onOpenScanner: () -> Unit,
    onSavedAndNew: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val categories by vm.categories.collectAsState()
    val existingItem by if (itemId != null) vm.observeItem(itemId).collectAsState(initial = null) else remember { mutableStateOf(null) }
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var salePriceText by remember { mutableStateOf("") }
    var costPriceText by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("0") }
    var barcode by remember { mutableStateOf(prefilledBarcode.orEmpty()) }
    var selectedCatId by remember { mutableStateOf<String?>(null) }
    var unit by remember { mutableStateOf("قطعة") }
    var minQtyText by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf<Long?>(null) }
    var isService by remember { mutableStateOf(false) }
    var isOpenPrice by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var showMore by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var dupWarning by remember { mutableStateOf<String?>(null) }

    val pendingScan by vm.pendingBarcode.collectAsState()
    LaunchedEffect(pendingScan) {
        if (!pendingScan.isNullOrBlank()) {
            barcode = pendingScan!!
            vm.setPendingBarcode(null)
        }
    }

    LaunchedEffect(existingItem) {
        val it = existingItem
        if (it != null && !initialized) {
            name = it.name
            salePriceText = if (it.salePriceMinor > 0L) MoneyUtils.formatMinor(it.salePriceMinor, "", false, false) else ""
            costPriceText = if (it.avgCostMinor > 0L) MoneyUtils.formatMinor(it.avgCostMinor, "", false, false) else ""
            qtyText = MoneyUtils.formatQty(it.qtyMilli, false)
            barcode = it.barcode.orEmpty()
            selectedCatId = it.categoryId
            unit = it.unit
            minQtyText = if (it.minQtyMilli > 0L) MoneyUtils.formatQty(it.minQtyMilli, false) else ""
            expiryDate = it.expiryDate
            isService = it.itemType == ItemType.SERVICE.name
            isOpenPrice = it.isOpenPrice
            isFavorite = it.isFavorite
            imageUri = it.imageUri
            note = it.note
            initialized = true
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri.toString()
    }

    val saleMinor = MoneyUtils.parseMoneyToMinor(salePriceText) ?: 0L
    val costMinor = MoneyUtils.parseMoneyToMinor(costPriceText) ?: 0L
    val marginMinor = saleMinor - costMinor

    fun doSave(addAnother: Boolean) {
        if (name.trim().length < 2) {
            errorMsg = "اكتب اسم الصنف الأول"
            return
        }
        if (!isOpenPrice && salePriceText.isBlank()) {
            errorMsg = "اكتب سعر البيع"
            return
        }
        scope.launch {
            if (barcode.isNotBlank()) {
                val dup = vm.repository.findItemByBarcode(barcode.trim())
                if (dup != null && dup.id != itemId) {
                    dupWarning = "الباركود ده مسجل لصنف (${dup.name})"
                    return@launch
                }
            }
            val entity = ItemEntity(
                id = existingItem?.id ?: MoneyUtils.newId(),
                name = name.trim(),
                barcode = barcode.trim().takeIf { it.isNotEmpty() },
                categoryId = selectedCatId,
                unit = unit.ifBlank { "قطعة" },
                allowsFraction = unit in listOf("كيلو", "متر", "لتر", "جرام"),
                salePriceMinor = saleMinor,
                avgCostMinor = costMinor,
                qtyMilli = if (isService) 0L else (MoneyUtils.parseQtyToMilli(qtyText) ?: 0L),
                minQtyMilli = MoneyUtils.parseQtyToMilli(minQtyText) ?: 0L,
                expiryDate = expiryDate,
                itemType = if (isService) ItemType.SERVICE.name else ItemType.GOODS.name,
                isOpenPrice = isOpenPrice,
                isFavorite = isFavorite,
                imageUri = imageUri,
                note = note,
                createdAt = existingItem?.createdAt ?: System.currentTimeMillis()
            )
            vm.saveItem(entity) {
                if (addAnother) {
                    name = ""
                    salePriceText = ""
                    costPriceText = ""
                    qtyText = "0"
                    barcode = ""
                    errorMsg = null
                    dupWarning = null
                    onSavedAndNew()
                } else {
                    onBack()
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = if (itemId == null) "إضافة صنف" else "تعديل صنف", onBack = onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; errorMsg = null },
                label = { Text("اسم الصنف (إجباري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("item_name_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = salePriceText,
                    onValueChange = { salePriceText = it; errorMsg = null },
                    label = { Text("سعر البيع ($cur)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("item_sale_price_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                if (vm.canViewCost()) {
                    OutlinedTextField(
                        value = costPriceText,
                        onValueChange = { costPriceText = it },
                        label = { Text("سعر الشراء") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("item_cost_price_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            if (saleMinor > 0L && costMinor > 0L && vm.canViewProfit()) {
                val color = if (marginMinor < 0L) c.debtRed else c.greenText
                val bg = if (marginMinor < 0L) c.debtRedSoft else c.greenSoft
                SullamCard(containerColor = bg, borderColor = null) {
                    Text(
                        text = if (marginMinor < 0L) "تحذير: سعر البيع أقل من سعر الشراء!"
                        else "المكسب في الوحدة: ${MoneyUtils.formatMinor(marginMinor, cur, ar)} (${MoneyUtils.formatPercent(marginMinor, saleMinor, ar)})",
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!isService) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("الكمية الحالية") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it; dupWarning = null },
                    label = { Text("الباركود (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                IconButton(onClick = onOpenScanner) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = "مسح باركود", tint = c.greenHero)
                }
                PillActionButton(
                    text = "ولّد",
                    onClick = { barcode = MoneyUtils.generateInternalBarcode(System.currentTimeMillis() % 1_000_000_000L) },
                    textColor = c.greenText
                )
            }

            dupWarning?.let {
                SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                    Text(it, color = c.goldText, fontWeight = FontWeight.Bold)
                }
            }
            errorMsg?.let {
                SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed) {
                    Text(it, color = c.debtRed, fontWeight = FontWeight.Bold)
                }
            }

            // Expandable "تفاصيل أكتر"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = c.segmentTrack,
                onClick = { showMore = !showMore }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفاصيل أكتر (تصنيف، وحدة، صلاحية، صورة)", style = MaterialTheme.typography.titleSmall, color = c.ink)
                    Icon(if (showMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = c.ink)
                }
            }

            AnimatedVisibility(visible = showMore) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (categories.isNotEmpty()) {
                        Text("التصنيف", style = MaterialTheme.typography.labelMedium, color = c.inkSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { FilterPillChip("بدون تصنيف", selectedCatId == null, { selectedCatId = null }) }
                            items(categories, key = { it.id }) { cat ->
                                FilterPillChip(cat.name, selectedCatId == cat.id, { selectedCatId = cat.id })
                            }
                        }
                    }
                    Text("الوحدة", style = MaterialTheme.typography.labelMedium, color = c.inkSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("قطعة", "علبة", "كيس", "زجاجة", "كيلو", "لتر", "متر", "شريط").forEach { u ->
                            item { FilterPillChip(u, unit == u, { unit = u }) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minQtyText,
                            onValueChange = { minQtyText = it },
                            label = { Text("حد أدنى للتنبيه") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        PillActionButton(
                            text = expiryDate?.let { MoneyUtils.formatDate(it, ar) } ?: "تاريخ الصلاحية",
                            onClick = {
                                val cal = Calendar.getInstance()
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        cal.set(y, m, d, 23, 59, 59)
                                        expiryDate = cal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("صنف سريع / مفضل في الكاشير", color = c.ink)
                        Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("صنف خدمي (بدون مخزون)", color = c.ink)
                        Switch(checked = isService, onCheckedChange = { isService = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("سعر مفتوح وقت البيع", color = c.ink)
                        Switch(checked = isOpenPrice, onCheckedChange = { isOpenPrice = it })
                    }
                    PillActionButton(
                        text = if (imageUri != null) "تم اختيار صورة (تغيير)" else "إضافة صورة من المعرض",
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظات") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryGreenButton(
                text = "حفظ",
                onClick = { doSave(false) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "item_save_btn"
            )
            if (itemId == null) {
                OutlineGreenButton(
                    text = "حفظ وإضافة صنف تاني",
                    onClick = { doSave(true) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** S17 — Item Detail Screen */
@Composable
fun ItemDetailScreen(
    vm: SullamViewModel,
    itemId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAdjustStock: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val item by vm.observeItem(itemId).collectAsState(initial = null)
    val movements by vm.observeItemMovements(itemId).collectAsState(initial = emptyList())
    val priceLogs by vm.observePriceLogs(itemId).collectAsState(initial = emptyList())
    val ar = cfg.useArabicIndicDigits
    val cur = cfg.currency
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(
            title = item?.name ?: "تفاصيل الصنف",
            onBack = onBack,
            actions = {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = c.ink) }
            }
        )
        item?.let { it ->
            val margin = it.salePriceMinor - it.avgCostMinor
            val barcodeBmp = remember(it.barcode) { it.barcode?.let { code -> PdfExporter.generateBarcodeBitmap(code, 380, 90) } }

            LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SullamCard(modifier = Modifier.weight(1f), containerColor = c.greenSoft, borderColor = null) {
                            Text("المتاح", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            Text(
                                if (it.itemType == "SERVICE") "خدمة" else "${MoneyUtils.formatQty(it.qtyMilli, ar)} ${it.unit}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (it.qtyMilli <= it.minQtyMilli && it.minQtyMilli > 0L) c.debtRed else c.greenText
                            )
                        }
                        SullamCard(modifier = Modifier.weight(1f)) {
                            Text("سعر البيع", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            Text(MoneyUtils.formatMinor(it.salePriceMinor, cur, ar), style = MaterialTheme.typography.headlineMedium, color = c.ink)
                        }
                    }
                }
                if (vm.canViewCost()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SullamCard(modifier = Modifier.weight(1f)) {
                                Text("متوسط التكلفة", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                                Text(MoneyUtils.formatMinor(it.avgCostMinor, cur, ar), style = MaterialTheme.typography.titleLarge, color = c.ink)
                            }
                            SullamCard(modifier = Modifier.weight(1f)) {
                                Text("الربح / الوحدة", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                                Text(MoneyUtils.formatMinor(margin, cur, ar), style = MaterialTheme.typography.titleLarge, color = if (margin >= 0) c.greenText else c.debtRed)
                            }
                        }
                    }
                }
                if (barcodeBmp != null && it.barcode != null) {
                    item {
                        SullamCard {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(bitmap = barcodeBmp.asImageBitmap(), contentDescription = "باركود الصنف", modifier = Modifier.fillMaxWidth().height(72.dp))
                                Text(MoneyUtils.formatDigits(it.barcode, ar), style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryGreenButton(text = "جرد / تعديل كمية", icon = Icons.Rounded.Tune, onClick = onAdjustStock, modifier = Modifier.weight(1f))
                        OutlineGreenButton(text = "نسخ الصنف", icon = Icons.Rounded.ContentCopy, onClick = { vm.duplicateItem(it.id) }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillActionButton(text = if (it.archived) "إلغاء الأرشفة" else "أرشفة", icon = Icons.Rounded.Archive, onClick = { vm.archiveItem(it.id, !it.archived) }, modifier = Modifier.weight(1f))
                        PillActionButton(text = "حذف", icon = Icons.Rounded.DeleteOutline, textColor = c.debtRed, onClick = { showDeleteConfirm = true }, modifier = Modifier.weight(1f))
                    }
                }

                item { Text("سجل الحركات", style = MaterialTheme.typography.titleLarge, color = c.ink) }
                if (movements.isEmpty()) {
                    item { SullamCard { Text("مفيش حركات مسجلة على الصنف ده لسه.", color = c.inkSecondary) } }
                } else {
                    items(movements.take(20), key = { m -> m.id }) { m ->
                        val isPlus = m.qtyChangeMilli >= 0L
                        SullamCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.reason.ifBlank { m.type }, style = MaterialTheme.typography.titleSmall, color = c.ink)
                                    Text(MoneyUtils.formatDateTime(m.dateMillis, ar), style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        (if (isPlus) "+" else "") + MoneyUtils.formatQty(m.qtyChangeMilli, ar),
                                        color = if (isPlus) c.greenText else c.debtRed,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text("الرصيد: ${MoneyUtils.formatQty(m.balanceAfterMilli, ar)}", style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                                }
                            }
                        }
                    }
                }

                if (priceLogs.isNotEmpty()) {
                    item { Text("سجل تغيّر الأسعار", style = MaterialTheme.typography.titleLarge, color = c.ink) }
                    items(priceLogs, key = { p -> p.id }) { p ->
                        SullamCard {
                            Text(
                                "بيع: ${MoneyUtils.formatMinor(p.oldSalePriceMinor, cur, ar)} ← ${MoneyUtils.formatMinor(p.newSalePriceMinor, cur, ar)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.ink
                            )
                            Text(
                                "تكلفة: ${MoneyUtils.formatMinor(p.oldCostMinor, cur, ar)} ← ${MoneyUtils.formatMinor(p.newCostMinor, cur, ar)} · ${MoneyUtils.formatShortDate(p.changedAt, ar)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && item != null) {
        ConfirmDangerDialog(
            title = "حذف الصنف",
            message = "متأكد إنك عايز تمسح (${item!!.name})؟ ممكن ترجعه من سلة المحذوفات خلال ٣٠ يوم.",
            confirmText = "امسح",
            onConfirm = {
                vm.trashItem(item!!.id)
                showDeleteConfirm = false
                onBack()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

/** S18 — Categories Management */
@Composable
fun CategoriesScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val categories by vm.categories.collectAsState()
    val items by vm.activeItems.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCatId by remember { mutableStateOf<String?>(null) }
    var catNameInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "التصنيفات", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (categories.isEmpty()) {
                item {
                    EmptyStateView(icon = Icons.Rounded.Category, title = "مفيش تصنيفات لسه", subtitle = "نظّم أصنافك في مجموعات زي مواد غذائية أو منظفات.")
                }
            }
            items(categories, key = { it.id }) { cat ->
                val count = items.count { it.categoryId == cat.id }
                SullamCard(onClick = { editingCatId = cat.id; catNameInput = cat.name; showAddDialog = true }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(cat.name, style = MaterialTheme.typography.titleMedium, color = c.ink)
                            Text("${MoneyUtils.formatDigits(count.toString(), true)} صنف", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                        }
                        IconButton(onClick = { vm.deleteCategory(cat.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = c.debtRed)
                        }
                    }
                }
            }
        }
        Box(modifier = Modifier.padding(16.dp)) {
            AccentGoldButton(
                text = "+ تصنيف جديد",
                onClick = { editingCatId = null; catNameInput = ""; showAddDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = c.card,
            title = { Text(if (editingCatId == null) "تصنيف جديد" else "تعديل التصنيف", color = c.ink) },
            text = {
                OutlinedTextField(value = catNameInput, onValueChange = { catNameInput = it }, label = { Text("اسم التصنيف") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (catNameInput.trim().isNotEmpty()) {
                        vm.saveCategory(catNameInput.trim(), existingId = editingCatId)
                        showAddDialog = false
                    }
                }) { Text("حفظ", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}

/** S19 — Stock Adjustment / Count */
@Composable
fun StockAdjustScreen(
    vm: SullamViewModel,
    itemId: String,
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val cfg by vm.shopConfig.collectAsState()
    val item by vm.observeItem(itemId).collectAsState(initial = null)
    val ar = cfg.useArabicIndicDigits

    var actualText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf(StockAdjustReason.COUNT) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(item) {
        if (item != null && actualText.isEmpty()) {
            actualText = MoneyUtils.formatQty(item!!.qtyMilli, false)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "تسوية المخزون (جرد)", subtitle = item?.name, onBack = onBack)
        item?.let { it ->
            val newQty = MoneyUtils.parseQtyToMilli(actualText) ?: it.qtyMilli
            val diff = newQty - it.qtyMilli
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SullamCard(containerColor = c.segmentTrack, borderColor = null) {
                    Text("الكمية في النظام: ${MoneyUtils.formatQty(it.qtyMilli, ar)} ${it.unit}", style = MaterialTheme.typography.titleMedium, color = c.ink)
                }
                OutlinedTextField(
                    value = actualText,
                    onValueChange = { actualText = it },
                    label = { Text("الكمية الفعلية الجديدة") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                SullamCard(containerColor = if (diff >= 0) c.greenSoft else c.debtRedSoft, borderColor = null) {
                    Text(
                        "الفرق: ${if (diff > 0) "+" else ""}${MoneyUtils.formatQty(diff, ar)} ${it.unit}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (diff >= 0) c.greenText else c.debtRed
                    )
                }
                Text("السبب", style = MaterialTheme.typography.titleMedium, color = c.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StockAdjustReason.entries) { r ->
                        FilterPillChip(r.label, reason == r, { reason = r })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("ملاحظة (اختياري)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            }
            Box(modifier = Modifier.padding(16.dp)) {
                PrimaryGreenButton(
                    text = "تطبيق التعديل",
                    onClick = { vm.adjustStock(it.id, newQty, reason, note) { onBack() } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** S20 — Import / Export CSV & Barcode Labels PDF */
@Composable
fun ImportExportItemsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val cfg by vm.shopConfig.collectAsState()
    val items by vm.activeItems.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var previewRows by remember { mutableStateOf<List<CsvImportPreviewRow>>(emptyList()) }
    var barcodeWebView by remember { mutableStateOf<WebView?>(null) }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { text ->
                if (text != null) previewRows = CsvUtils.parseItemsCsv(text)
            }.onFailure {
                vm.showMessage("تعذّر قراءة الملف")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.bg)) {
        SullamTopBar(title = "استيراد وتصدير الأصناف", onBack = onBack)
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            SegmentedToggle(listOf("استيراد", "تصدير", "ملصقات باركود"), tab, { tab = it })
        }
        Spacer(Modifier.height(12.dp))
        when (tab) {
            0 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineGreenButton(
                    text = "تحميل قالب CSV جاهز",
                    icon = Icons.Rounded.FileDownload,
                    onClick = {
                        val file = File(context.filesDir, "exports/sullam_items_template.csv").apply {
                            parentFile?.mkdirs()
                            writeText(CsvUtils.buildItemsTemplateCsv(), Charsets.UTF_8)
                        }
                        ShareUtils.shareFile(context, file, "text/csv", "قالب أصناف سُلّم")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryGreenButton(
                    text = "اختيار ملف CSV من الجهاز",
                    icon = Icons.Rounded.FileUpload,
                    onClick = { csvPicker.launch(arrayOf("text/*", "application/csv", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (previewRows.isNotEmpty()) {
                    val validRows = previewRows.filter { it.error == null }
                    Text("معاينة (${validRows.size} سليم / ${previewRows.size - validRows.size} أخطاء)", color = c.ink, fontWeight = FontWeight.Bold)
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(previewRows.take(15), key = { it.rowIndex }) { r ->
                            SullamCard(containerColor = if (r.error != null) c.debtRedSoft else c.card) {
                                Text("${r.rowIndex}. ${r.name}", fontWeight = FontWeight.Bold, color = c.ink)
                                if (r.error != null) Text(r.error, color = c.debtRed)
                                else Text("بيع: ${MoneyUtils.formatMinor(r.salePriceMinor ?: 0L, cfg.currency, cfg.useArabicIndicDigits)} · كمية: ${MoneyUtils.formatQty(r.qtyMilli, cfg.useArabicIndicDigits)}", color = c.inkSecondary)
                            }
                        }
                    }
                    AccentGoldButton(
                        text = "استيراد الصفوف السليمة (${validRows.size})",
                        enabled = validRows.isNotEmpty(),
                        onClick = {
                            validRows.forEach { r ->
                                vm.saveItem(
                                    ItemEntity(
                                        name = r.name,
                                        salePriceMinor = r.salePriceMinor ?: 0L,
                                        avgCostMinor = r.costMinor,
                                        qtyMilli = r.qtyMilli,
                                        barcode = r.barcode,
                                        unit = r.unit
                                    )
                                ) {}
                            }
                            previewRows = emptyList()
                            vm.showMessage("تم استيراد ${validRows.size} صنف ✓")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            1 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SullamCard {
                    Text("إجمالي الأصناف القابلة للتصدير: ${MoneyUtils.formatDigits(items.size.toString(), cfg.useArabicIndicDigits)}", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Text("ملف CSV بترميز UTF-8 يفتح مباشرة في Excel باللغة العربية.", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                }
                PrimaryGreenButton(
                    text = "تصدير ومشاركة CSV",
                    icon = Icons.Rounded.FileDownload,
                    enabled = items.isNotEmpty(),
                    onClick = {
                        val file = File(context.filesDir, "exports/sullam_items_export.csv").apply {
                            parentFile?.mkdirs()
                            writeText(CsvUtils.exportItemsToCsv(items), Charsets.UTF_8)
                        }
                        ShareUtils.shareFile(context, file, "text/csv", "تصدير أصناف سُلّم")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            2 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val html = remember(items, cfg) { PdfExporter.buildBarcodeLabelsHtml(cfg, items) }
                AndroidView(
                    modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                            barcodeWebView = this
                        }
                    },
                    update = { it.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null) }
                )
                PrimaryGreenButton(
                    text = "طباعة / حفظ PDF للملصقات",
                    icon = Icons.Rounded.QrCode,
                    onClick = { barcodeWebView?.let { PdfExporter.printWebView(context, it, "ملصقات_الباركود_سلم") } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
