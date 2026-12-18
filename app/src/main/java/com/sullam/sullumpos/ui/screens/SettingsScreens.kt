package com.sullam.sullumpos.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.PairedPrinter
import com.sullam.sullumpos.core.SecurityUtils
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.core.ThermalPrinterHelper
import com.sullam.sullumpos.data.UserAccount
import com.sullam.sullumpos.domain.BusinessType
import com.sullam.sullumpos.domain.FontScaleOption
import com.sullam.sullumpos.domain.ReceiptSize
import com.sullam.sullumpos.domain.ThemeMode
import com.sullam.sullumpos.domain.UserRole
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.ConfirmDangerDialog
import com.sullam.sullumpos.ui.components.EmptyStateView
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel
import kotlinx.coroutines.launch

// ===========================
// S39 — Settings Hub
// ===========================
@Composable
fun SettingsHubScreen(
    vm: SullamViewModel,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val latestBackup = backups.firstOrNull()
    val daysSinceBackup = if (latestBackup == null) 999 else MoneyUtils.daysSince(latestBackup.createdAt)
    val backupOk = latestBackup != null && daysSinceBackup <= shop.alertBackupDays

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "الإعدادات", onBack = onBack)

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Backup status banner
            item {
                SullamCard(
                    containerColor = if (backupOk) c.greenSoft else c.debtRedSoft,
                    borderColor = if (backupOk) c.greenText.copy(alpha = 0.25f) else c.debtRed.copy(alpha = 0.3f),
                    onClick = { onNavigate("settings/backup") }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (backupOk) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (backupOk) c.greenText else c.debtRed,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (latestBackup == null) "لسه معملتش نسخة احتياطية" else "آخر نسخة: ${MoneyUtils.relativeArabicTime(latestBackup.createdAt, ar)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (backupOk) c.greenText else c.debtRed
                            )
                            Text(
                                text = if (backupOk) "حساباتك في أمان — اضغط لعمل نسخة جديدة" else "اضغط هنا واعمل نسخة مشفّرة وابعتها لواتساب",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkSecondary
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroupCard(title = "المحل والفواتير") {
                    SettingsRow(Icons.Rounded.Storefront, "بيانات المحل", shop.name.ifBlank { "أضف اسم المحل واللوجو" }) { onNavigate("settings/shop") }
                    SettingsRow(Icons.Rounded.ReceiptLong, "الفواتير والضريبة", "المقاس، الترقيم، الخصم، الضريبة") { onNavigate("settings/invoice") }
                    SettingsRow(Icons.Rounded.Print, "الطابعة الحرارية", shop.printerName ?: "بلوتوث ٥٨ أو ٨٠ مم") { onNavigate("settings/printer") }
                }
            }

            item {
                SettingsGroupCard(title = "الأمان والبيانات") {
                    SettingsRow(Icons.Rounded.Backup, "النسخ الاحتياطي والاسترجاع", "ملف مشفّر · فحص البيانات") { onNavigate("settings/backup") }
                    SettingsRow(Icons.Rounded.Security, "القفل والخصوصية", if (shop.pinEnabled) "PIN مفعّل" else "بدون قفل") { onNavigate("settings/security") }
                    SettingsRow(Icons.Rounded.Group, "المستخدمون والصلاحيات", "سجل التدقيق والتبديل بين الموظفين") { onNavigate("settings/users") }
                    SettingsRow(Icons.Rounded.DeleteSweep, "سلة المحذوفات والأرشيف", "استرجاع خلال ٣٠ يوم") { onNavigate("settings/trash") }
                }
            }

            item {
                SettingsGroupCard(title = "التفضيلات") {
                    SettingsRow(Icons.Rounded.NotificationsActive, "التنبيهات", "النواقص، الصلاحية، الديون المتأخرة") { onNavigate("settings/alerts") }
                    SettingsRow(Icons.Rounded.Palette, "المظهر والخط والأرقام", "الوضع الداكن، حجم الخط، ١٢٣/123") { onNavigate("settings/appearance") }
                }
            }

            item {
                SettingsGroupCard(title = "الدعم") {
                    SettingsRow(Icons.AutoMirrored.Rounded.HelpOutline, "مساعدة وأسئلة شائعة", "إزاي تستخدم سُلّم بسرعة") { onNavigate("settings/help") }
                    SettingsRow(Icons.Rounded.Info, "عن التطبيق والخصوصية", "إصدار ١.٠ · بدون سيرفر") { onNavigate("settings/about") }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(title: String, content: @Composable () -> Unit) {
    val c = SullamThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = c.inkSecondary, modifier = Modifier.padding(horizontal = 4.dp))
        SullamCard(contentPadding = PaddingValues(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = SullamThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.greenSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = c.greenText, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = c.inkSecondary)
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String? = null, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = SullamThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = c.greenHero)
        )
    }
}

// ===========================
// S40 — Shop Profile Settings
// ===========================
@Composable
fun ShopProfileSettingsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()

    var name by remember(shop.name) { mutableStateOf(shop.name) }
    var phone by remember(shop.phone) { mutableStateOf(shop.phone) }
    var address by remember(shop.address) { mutableStateOf(shop.address) }
    var taxNo by remember(shop.taxNo) { mutableStateOf(shop.taxNo) }
    var currency by remember(shop.currency) { mutableStateOf(shop.currency) }
    var currencyFull by remember(shop.currencyFullName) { mutableStateOf(shop.currencyFullName) }
    var businessType by remember(shop.businessType) { mutableStateOf(shop.businessType) }
    var logoUri by remember(shop.logoUri) { mutableStateOf(shop.logoUri) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = uri.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "بيانات المحل", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SullamCard {
                    OutlinedTextField(name, { name = it }, label = { Text("اسم المحل") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(phone, { phone = it }, label = { Text("رقم التليفون") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(address, { address = it }, label = { Text("العنوان") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(taxNo, { taxNo = it }, label = { Text("الرقم الضريبي (اختياري)") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    OutlineGreenButton(
                        text = if (logoUri == null) "اختيار لوجو المحل" else "تغيير اللوجو ✓",
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                SullamCard {
                    Text("نوع النشاط", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BusinessType.entries.forEach { bt ->
                            FilterPillChip(bt.label, businessType == bt.name, { businessType = bt.name })
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("العملة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    val currencies = listOf("ج" to "جنيه مصري", "ر.س" to "ريال سعودي", "د.إ" to "درهم إماراتي", "د.ك" to "دينار كويتي", "$" to "دولار")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        currencies.forEach { (sym, full) ->
                            FilterPillChip("$sym ($full)", currency == sym, { currency = sym; currencyFull = full })
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "حفظ بيانات المحل",
                onClick = {
                    vm.updateShopConfig {
                        it.copy(
                            name = name.trim(),
                            phone = MoneyUtils.toWesternDigits(phone).trim(),
                            address = address.trim(),
                            taxNo = MoneyUtils.toWesternDigits(taxNo).trim(),
                            currency = currency,
                            currencyFullName = currencyFull,
                            businessType = businessType,
                            logoUri = logoUri
                        )
                    }
                    vm.showMessage("اتحفظت بيانات المحل ✓")
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ===========================
// S41 — Invoice & Tax Settings
// ===========================
@Composable
fun InvoiceSettingsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits

    var headerNote by remember(shop.invoiceHeaderNote) { mutableStateOf(shop.invoiceHeaderNote) }
    var footerNote by remember(shop.invoiceFooterNote) { mutableStateOf(shop.invoiceFooterNote) }
    var salePrefix by remember(shop.salePrefix) { mutableStateOf(shop.salePrefix) }
    var taxRateText by remember(shop.taxRateBps) { mutableStateOf((shop.taxRateBps / 100.0).toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "الفواتير والضريبة", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live mini preview
            item {
                SullamCard(containerColor = c.card, borderColor = c.greenHero) {
                    Text(shop.name.ifBlank { "اسم محلك" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.greenText)
                    if (headerNote.isNotBlank()) Text(headerNote, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = c.cardBorder)
                    SummaryRow("مثال: سكر ١ كيلو", MoneyUtils.formatMinor(4500L, shop.currency, ar))
                    if (shop.taxEnabled) {
                        val tax = MoneyUtils.calculateTaxMinor(4500L, shop.taxRateBps, shop.taxInclusive)
                        SummaryRow("الضريبة", MoneyUtils.formatMinor(tax, shop.currency, ar))
                    }
                    Text(footerNote, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                }
            }

            item {
                SullamCard {
                    Text("مقاس الفاتورة الافتراضي", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReceiptSize.entries.forEach { sz ->
                            FilterPillChip(sz.label, shop.receiptSize == sz.name, { vm.updateShopConfig { it.copy(receiptSize = sz.name) } })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(headerNote, { headerNote = it }, label = { Text("جملة أعلى الفاتورة") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(footerNote, { footerNote = it }, label = { Text("جملة أسفل الفاتورة") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(salePrefix, { salePrefix = it }, label = { Text("بادئة رقم فاتورة البيع") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true)
                }
            }

            item {
                SullamCard {
                    Text("إظهار في الفاتورة", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    SettingSwitchRow("رقم الهاتف", checked = shop.invoiceShowPhone) { v -> vm.updateShopConfig { it.copy(invoiceShowPhone = v) } }
                    SettingSwitchRow("الباركود / QR", checked = shop.invoiceShowQr) { v -> vm.updateShopConfig { it.copy(invoiceShowQr = v) } }
                    SettingSwitchRow("الخصم", checked = shop.invoiceShowDiscount) { v -> vm.updateShopConfig { it.copy(invoiceShowDiscount = v) } }
                    SettingSwitchRow("الضريبة", checked = shop.invoiceShowTax) { v -> vm.updateShopConfig { it.copy(invoiceShowTax = v) } }
                }
            }

            item {
                SullamCard {
                    Text("الضريبة وقواعد البيع", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    SettingSwitchRow("تفعيل الضريبة (VAT)", checked = shop.taxEnabled) { v -> vm.updateShopConfig { it.copy(taxEnabled = v) } }
                    if (shop.taxEnabled) {
                        OutlinedTextField(
                            taxRateText,
                            { taxRateText = it },
                            label = { Text("نسبة الضريبة %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        SettingSwitchRow("الأسعار شاملة الضريبة", checked = shop.taxInclusive) { v -> vm.updateShopConfig { it.copy(taxInclusive = v) } }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = c.cardBorder)
                    Text("تقريب الفاتورة", style = MaterialTheme.typography.labelLarge, color = c.inkSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1L to "بدون", 50L to "أقرب ٠.٥", 100L to "أقرب ١").forEach { (r, label) ->
                            FilterPillChip(label, shop.roundingMinor == r, { vm.updateShopConfig { it.copy(roundingMinor = r) } })
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = c.cardBorder)
                    SettingSwitchRow("السماح بالبيع بالسالب (بدون رصيد)", checked = shop.allowNegativeStock) { v -> vm.updateShopConfig { it.copy(allowNegativeStock = v) } }
                    SettingSwitchRow("السماح بالبيع أقل من سعر الشراء", checked = shop.allowBelowCostSale) { v -> vm.updateShopConfig { it.copy(allowBelowCostSale = v) } }
                    SettingSwitchRow("تخطّي شاشة نجاح البيع", checked = shop.skipSuccessScreen) { v -> vm.updateShopConfig { it.copy(skipSuccessScreen = v) } }
                }
            }
        }
        Box(Modifier.padding(16.dp)) {
            PrimaryGreenButton(
                text = "حفظ الإعدادات",
                onClick = {
                    val rateBps = ((MoneyUtils.toWesternDigits(taxRateText).toDoubleOrNull() ?: 14.0) * 100.0).toInt().coerceIn(0, 10000)
                    vm.updateShopConfig {
                        it.copy(
                            invoiceHeaderNote = headerNote.trim(),
                            invoiceFooterNote = footerNote.trim().ifBlank { "شكرًا لتعاملكم معنا" },
                            salePrefix = salePrefix.trim().ifBlank { "S" },
                            taxRateBps = rateBps
                        )
                    }
                    vm.showMessage("اتحفظت إعدادات الفواتير ✓")
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ===========================
// S42 — Thermal Printer Settings
// ===========================
@Composable
fun PrinterSettingsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shop by vm.shopConfig.collectAsStateWithLifecycle()

    var printers by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            printers = ThermalPrinterHelper.getPairedDevices(context)
            statusText = if (printers.isEmpty()) "مفيش طابعات بلوتوث مقترنة بالهاتف" else null
        } else {
            statusText = "لازم إذن البلوتوث لعرض الطابعات"
        }
    }

    fun scanPaired() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) {
                printers = ThermalPrinterHelper.getPairedDevices(context)
                statusText = if (printers.isEmpty()) "اقترن بالطابعة من إعدادات البلوتوث الأول" else null
            } else {
                btLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            printers = ThermalPrinterHelper.getPairedDevices(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "الطابعة الحرارية", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SullamCard {
                    Text("الطابعة المختارة", style = MaterialTheme.typography.labelLarge, color = c.inkSecondary)
                    Text(shop.printerName ?: "غير محددة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.greenText)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(58, 80).forEach { mm ->
                            FilterPillChip("${MoneyUtils.formatDigits(mm.toString(), shop.useArabicIndicDigits)} مم", shop.printerPaperMm == mm, { vm.updateShopConfig { it.copy(printerPaperMm = mm) } })
                        }
                    }
                    SettingSwitchRow("طباعة تلقائية بعد كل بيع", checked = shop.printerAutoPrint) { v -> vm.updateShopConfig { it.copy(printerAutoPrint = v) } }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryGreenButton(text = "بحث عن الطابعات", onClick = { scanPaired() }, icon = Icons.Rounded.Bluetooth, modifier = Modifier.weight(1f))
                    OutlineGreenButton(
                        text = "طباعة تجربة",
                        enabled = !shop.printerMac.isNullOrBlank(),
                        onClick = {
                            val mac = shop.printerMac ?: return@OutlineGreenButton
                            scope.launch {
                                val res = ThermalPrinterHelper.printTextEscPos(context, mac, "=== Sullam Test ===\n${shop.name}\nOK!\n")
                                statusText = res.fold(
                                    onSuccess = { "اتطبعت ورقة التجربة بنجاح ✓" },
                                    onFailure = { "تعذّرت الطباعة: ${it.message}" }
                                )
                            }
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
            if (statusText != null) {
                item {
                    SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                        Text(statusText!!, style = MaterialTheme.typography.bodyMedium, color = c.goldText)
                    }
                }
            }
            items(printers) { p ->
                SullamCard(onClick = {
                    vm.updateShopConfig { it.copy(printerMac = p.address, printerName = p.name) }
                    vm.showMessage("اتختارت: ${p.name}")
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Print, contentDescription = null, tint = c.greenText)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            Text(p.address, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                        }
                        if (shop.printerMac == p.address) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.greenText)
                    }
                }
            }
        }
    }
}

// ===========================
// S43 — Backup, Restore & Integrity
// ===========================
@Composable
fun BackupRestoreScreen(vm: SullamViewModel, onBack: () -> Unit, onResetDone: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val integrity by vm.integrityReport.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits

    var password by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }
    var pendingRestoreContent by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var resetStep by remember { mutableIntStateOf(0) }

    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    pendingRestoreContent = text
                    errorMsg = null
                }
            }.onFailure {
                errorMsg = "تعذّر قراءة الملف"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "النسخ الاحتياطي والبيانات", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val latest = backups.firstOrNull()
                SullamCard(containerColor = if (latest != null) c.greenSoft else c.debtRedSoft, borderColor = null) {
                    Text("آخر نسخة احتياطية", style = MaterialTheme.typography.labelLarge, color = c.inkSecondary)
                    Text(
                        text = if (latest == null) "مفيش نسخ محفوظة لسه" else MoneyUtils.formatDateTime(latest.createdAt, ar),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (latest != null) c.greenText else c.debtRed
                    )
                    if (latest != null && latest.summary.isNotBlank()) {
                        Text(latest.summary, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    }
                }
            }

            item {
                SullamCard {
                    Text("إنشاء نسخة مشفّرة (.sbk)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة سر للنسخة (اختياري)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    PrimaryGreenButton(
                        text = "إنشاء ومشاركة النسخة",
                        onClick = {
                            vm.createBackupFile(
                                context = context,
                                password = password.ifBlank { null },
                                onDone = { file, summary ->
                                    ShareUtils.shareFileToWhatsApp(context, file, "application/octet-stream", "نسخة احتياطية سُلّم\n$summary")
                                },
                                onError = { errorMsg = it }
                            )
                        },
                        icon = Icons.Rounded.Share,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "create_backup_button"
                    )
                }
            }

            item {
                SullamCard {
                    Text("استرجاع نسخة سابقة", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text("اختار ملف .sbk من الهاتف أو واتساب علشان ترجع كل حساباتك.", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    Spacer(Modifier.height(10.dp))
                    OutlineGreenButton(
                        text = "اختيار ملف نسخة (.sbk)",
                        onClick = { openDoc.launch(arrayOf("*/*")) },
                        icon = Icons.Rounded.Restore,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (errorMsg != null) {
                item {
                    SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed) {
                        Text(errorMsg!!, color = c.debtRed, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Data integrity check
            item {
                SullamCard {
                    Text("فحص سلامة البيانات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text("بيراجع إن أرصدة الأشخاص والمخزون مطابقة ١٠٠٪ لسجل الحركات.", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    Spacer(Modifier.height(10.dp))
                    OutlineGreenButton(
                        text = "افحص البيانات دلوقتي",
                        onClick = { vm.runIntegrityCheck() },
                        icon = Icons.Rounded.VerifiedUser,
                        modifier = Modifier.fillMaxWidth()
                    )
                    integrity?.let { rep ->
                        Spacer(Modifier.height(10.dp))
                        if (rep.isHealthy) {
                            Text("كل الأرصدة والمخزون سليمة ١٠٠٪ ✓", color = c.greenText, fontWeight = FontWeight.Bold)
                        } else {
                            Text("عدم تطابق أشخاص: ${rep.mismatchedPeopleCount} · أصناف: ${rep.mismatchedItemsCount}", color = c.debtRed, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            AccentGoldButton(text = "إصلاح وتحديث الأرصدة تلقائيًا", onClick = { vm.repairIntegrity() }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Factory reset
            item {
                SullamCard(containerColor = c.debtRedSoft, borderColor = c.debtRed.copy(alpha = 0.25f)) {
                    Text("منطقة خطر", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.debtRed)
                    Spacer(Modifier.height(6.dp))
                    Text("مسح كل البيانات نهائيًا والرجوع لبداية الإعداد.", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { resetStep = 1 }) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = c.debtRed)
                        Text("مسح كل البيانات", color = c.debtRed, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (pendingRestoreContent != null) {
        AlertDialog(
            onDismissRequest = { pendingRestoreContent = null },
            containerColor = c.card,
            title = { Text("تأكيد استرجاع النسخة", style = MaterialTheme.typography.titleLarge, color = c.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("البيانات الحالية هتتبدّل بالكامل بمحتوى النسخة الاحتياطية.", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                    OutlinedTextField(
                        restorePassword,
                        { restorePassword = it },
                        label = { Text("كلمة السر (لو محمية)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = "استرجاع",
                    onClick = {
                        val content = pendingRestoreContent ?: return@PrimaryGreenButton
                        pendingRestoreContent = null
                        vm.restoreBackupContent(
                            content = content,
                            password = restorePassword.ifBlank { null },
                            onDone = { restorePassword = ""; onBack() },
                            onError = { errorMsg = it }
                        )
                    }
                )
            },
            dismissButton = { TextButton(onClick = { pendingRestoreContent = null }) { Text("إلغاء") } }
        )
    }

    if (resetStep == 1) {
        ConfirmDangerDialog(
            title = "تحذير: مسح كل البيانات",
            message = "كل الأصناف والفواتير والعملاء والمصروفات هتتمسح. هل عملت نسخة احتياطية الأول؟",
            confirmText = "نعم، متابعة",
            onConfirm = { resetStep = 2 },
            onDismiss = { resetStep = 0 }
        )
    }
    if (resetStep == 2) {
        ConfirmDangerDialog(
            title = "تأكيد نهائي",
            message = "ده آخر تأكيد — البيانات مش هترجع تاني لو معندكش نسخة.",
            confirmText = "امسح الكل",
            onConfirm = {
                resetStep = 0
                vm.factoryReset(onResetDone)
            },
            onDismiss = { resetStep = 0 }
        )
    }
}

// ===========================
// S44 — Security Settings
// ===========================
@Composable
fun SecuritySettingsScreen(vm: SullamViewModel, onBack: () -> Unit, onLockNow: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    var showPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "القفل والخصوصية", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SullamCard {
                    SettingSwitchRow(
                        title = "تفعيل رقم سري (PIN)",
                        subtitle = if (shop.pinEnabled) "التطبيق مقفول برقم من ٤ أرقام" else "مفتوح بدون رقم سري",
                        checked = shop.pinEnabled
                    ) { enabled ->
                        if (enabled) showPinDialog = true
                        else vm.updateShopConfig { it.copy(pinEnabled = false, pinHash = "", pinSalt = "") }
                    }
                    if (shop.pinEnabled) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineGreenButton("تغيير الرقم السري", { showPinDialog = true }, modifier = Modifier.weight(1f))
                            PrimaryGreenButton("اقفل الآن", onLockNow, icon = Icons.Rounded.Lock, modifier = Modifier.weight(0.9f))
                        }
                        if (shop.recoveryCode.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = c.goldSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "كود الاسترداد للطوارئ: ${MoneyUtils.formatDigits(shop.recoveryCode, shop.useArabicIndicDigits)}",
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = c.goldText
                                )
                            }
                        }
                    }
                }
            }
            item {
                SullamCard {
                    SettingSwitchRow("إخفاء الأرقام عند فتح التطبيق", "اضغط علامة العين في الرئيسية لإظهارها", shop.hideNumbersOnOpen) { v ->
                        vm.updateShopConfig { it.copy(hideNumbersOnOpen = v) }
                    }
                    SettingSwitchRow("منع لقطات الشاشة (Screenshots)", "يحمي شاشات الحسابات من التصوير", shop.preventScreenshots) { v ->
                        vm.updateShopConfig { it.copy(preventScreenshots = v) }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = c.card,
            title = { Text("ضبط الرقم السري (٤ أرقام)", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4) newPin = it.filter { ch -> ch.isDigit() } },
                    label = { Text("PIN جديد") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                PrimaryGreenButton(
                    text = "حفظ",
                    enabled = newPin.length == 4,
                    onClick = {
                        val salt = SecurityUtils.generateSalt()
                        val hash = SecurityUtils.hashPin(newPin, salt)
                        val rec = SecurityUtils.generateRecoveryCode()
                        vm.updateShopConfig { it.copy(pinEnabled = true, pinSalt = salt, pinHash = hash, recoveryCode = rec) }
                        newPin = ""
                        showPinDialog = false
                        vm.showMessage("اتفعّل الرقم السري ✓")
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") } }
        )
    }
}

// ===========================
// S45 — Users & Audit Log
// ===========================
@Composable
fun UsersPermissionsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val logs by vm.auditLogs.collectAsStateWithLifecycle()
    val activeUser by vm.activeUser.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits

    var tabIdx by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "المستخدمون والسجل", onBack = onBack)
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            SegmentedToggle(listOf("المستخدمون", "سجل التدقيق"), tabIdx, { tabIdx = it })
        }

        if (tabIdx == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(users, key = { it.id }) { u ->
                    val isCurrent = activeUser?.id == u.id
                    SullamCard(
                        borderColor = if (isCurrent) c.greenHero else c.cardBorder,
                        onClick = { vm.switchUser(u) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(c.greenSoft), contentAlignment = Alignment.Center) {
                                Text(u.name.firstOrNull()?.toString() ?: "م", fontWeight = FontWeight.ExtraBold, color = c.greenText)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                val roleLabel = runCatching { UserRole.valueOf(u.role).label }.getOrDefault(u.role)
                                Text(if (isCurrent) "$roleLabel · نشط الآن" else roleLabel, style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                            }
                            if (u.role != "OWNER" && users.size > 1) {
                                TextButton(onClick = { vm.deleteUser(u.id) }) { Text("حذف", color = c.debtRed) }
                            }
                        }
                    }
                }
            }
            Box(Modifier.padding(16.dp)) {
                AccentGoldButton("+ إضافة مستخدم", { showAddDialog = true }, icon = Icons.Rounded.Add, modifier = Modifier.fillMaxWidth())
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (logs.isEmpty()) {
                    item { EmptyStateView(Icons.Rounded.VerifiedUser, "مفيش حركات مسجلة لسه", "كل تعديل أو إلغاء فاتورة هيتسجل هنا تلقائيًا") }
                } else {
                    items(logs.take(100), key = { it.id }) { l ->
                        SullamCard(contentPadding = PaddingValues(12.dp)) {
                            Text(l.summary, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            Text("${l.userName} · ${MoneyUtils.formatDateTime(l.timestamp, ar)}", style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(UserRole.CASHIER.name) }
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = c.card,
            title = { Text("مستخدم جديد", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.CASHIER, UserRole.MANAGER).forEach { r ->
                            FilterPillChip(r.label, role == r.name, { role = r.name })
                        }
                    }
                    OutlinedTextField(pin, { if (it.length <= 4) pin = it.filter { ch -> ch.isDigit() } }, label = { Text("PIN اختياري (٤ أرقام)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                PrimaryGreenButton("إضافة", enabled = name.isNotBlank(), onClick = {
                    vm.saveUser(name, role, pin.ifBlank { null }, null)
                    showAddDialog = false
                })
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}

// ===========================
// S46 — Notifications & Alerts Settings
// ===========================
@Composable
fun NotificationsSettingsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "التنبيهات", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SullamCard {
                    SettingSwitchRow("تنبيه نقص المخزون", "لما كمية الصنف تقل عن حد الطلب", shop.alertLowStockEnabled) { v -> vm.updateShopConfig { it.copy(alertLowStockEnabled = v) } }
                    HorizontalDivider(color = c.cardBorder)
                    SettingSwitchRow("تنبيه قرب انتهاء الصلاحية", "قبل ${MoneyUtils.formatDigits(shop.alertExpiryDays.toString(), ar)} يوم من الانتهاء", shop.alertExpiryEnabled) { v -> vm.updateShopConfig { it.copy(alertExpiryEnabled = v) } }
                    HorizontalDivider(color = c.cardBorder)
                    SettingSwitchRow("تنبيه الديون المتأخرة", "بعد ${MoneyUtils.formatDigits(shop.alertOverdueDays.toString(), ar)} يوم بدون سداد", shop.alertOverdueDebtEnabled) { v -> vm.updateShopConfig { it.copy(alertOverdueDebtEnabled = v) } }
                    HorizontalDivider(color = c.cardBorder)
                    SettingSwitchRow("تذكير النسخ الاحتياطي", "كل ${MoneyUtils.formatDigits(shop.alertBackupDays.toString(), ar)} أيام", shop.alertBackupEnabled) { v -> vm.updateShopConfig { it.copy(alertBackupEnabled = v) } }
                    HorizontalDivider(color = c.cardBorder)
                    SettingSwitchRow("ملخص نهاية اليوم", "الساعة ${MoneyUtils.formatDigits(shop.dailySummaryHour.toString(), ar)}:٠٠", shop.dailySummaryEnabled) { v -> vm.updateShopConfig { it.copy(dailySummaryEnabled = v) } }
                }
            }
            item {
                OutlineGreenButton("إعادة إظهار التنبيهات المخفية", { vm.clearDismissedAlerts(); vm.showMessage("رجعت كل التنبيهات") }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ===========================
// S47 — Appearance & Accessibility
// ===========================
@Composable
fun AppearanceSettingsScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "المظهر والخط والأرقام", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SullamCard {
                    Text("معاينة مباشرة", style = MaterialTheme.typography.labelLarge, color = c.inkSecondary)
                    Text(
                        MoneyUtils.formatMinor(4825000L, shop.currency, shop.useArabicIndicDigits),
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = c.greenText
                    )
                    Text("أهلاً بيك في تطبيق سُلّم", style = MaterialTheme.typography.bodyLarge, color = c.ink)
                }
            }
            item {
                SullamCard {
                    Text("حجم الخط", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FontScaleOption.entries.forEach { fs ->
                            FilterPillChip(fs.label, shop.fontScale == fs.name, { vm.updateShopConfig { it.copy(fontScale = fs.name) } })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("وضع الألوان", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { tm ->
                            FilterPillChip(tm.label, shop.themeMode == tm.name, { vm.updateShopConfig { it.copy(themeMode = tm.name) } })
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("شكل الأرقام", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    SegmentedToggle(
                        options = listOf("عربية هندية (١٢٣)", "إنجليزية (123)"),
                        selectedIndex = if (shop.useArabicIndicDigits) 0 else 1,
                        onSelected = { idx -> vm.updateShopConfig { it.copy(useArabicIndicDigits = idx == 0) } }
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingSwitchRow("صوت واهتزاز عند مسح الباركود", checked = shop.scanSoundEnabled) { v ->
                        vm.updateShopConfig { it.copy(scanSoundEnabled = v) }
                    }
                }
            }
        }
    }
}

// ===========================
// S48 — Trash & Archive
// ===========================
@Composable
fun TrashArchiveScreen(vm: SullamViewModel, onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val trashedItems by vm.trashedItems.collectAsStateWithLifecycle()
    val archivedItems by vm.archivedItems.collectAsStateWithLifecycle()
    val trashedPeople by vm.trashedPeople.collectAsStateWithLifecycle()
    val archivedPeople by vm.archivedPeople.collectAsStateWithLifecycle()
    val trashedExpenses by vm.trashedExpenses.collectAsStateWithLifecycle()
    var tabIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "المحذوفات والأرشيف", onBack = onBack)
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            SegmentedToggle(listOf("المحذوفات", "الأرشيف"), tabIdx, { tabIdx = it })
        }

        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (tabIdx == 0) {
                if (trashedItems.isEmpty() && trashedPeople.isEmpty() && trashedExpenses.isEmpty()) {
                    item { EmptyStateView(Icons.Rounded.DeleteSweep, "السلة فاضية", "أي عنصر يتحذف بيفضل هنا ٣٠ يوم قبل الحذف النهائي") }
                }
                items(trashedItems, key = { "ti_${it.id}" }) { item ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text("صنف: ${item.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                Text(MoneyUtils.formatMinor(item.salePriceMinor, shop.currency, shop.useArabicIndicDigits), style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                            }
                            TextButton(onClick = { vm.restoreItem(item.id) }) { Icon(Icons.Rounded.RestoreFromTrash, null); Text("استرجاع") }
                            TextButton(onClick = { vm.purgeItem(item.id) }) { Text("حذف نهائي", color = c.debtRed) }
                        }
                    }
                }
                items(trashedPeople, key = { "tp_${it.id}" }) { p ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("شخص: ${p.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            TextButton(onClick = { vm.restorePerson(p.id) }) { Text("استرجاع") }
                        }
                    }
                }
                items(trashedExpenses, key = { "te_${it.id}" }) { e ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("مصروف: ${e.categoryNameSnapshot}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            TextButton(onClick = { vm.restoreExpense(e.id) }) { Text("استرجاع") }
                        }
                    }
                }
            } else {
                if (archivedItems.isEmpty() && archivedPeople.isEmpty()) {
                    item { EmptyStateView(Icons.Rounded.RestoreFromTrash, "مفيش عناصر مؤرشفة", "الأرشيف بيخفي الأصناف والعملاء القدام من غير ما يمسح تاريخهم") }
                }
                items(archivedItems, key = { "ai_${it.id}" }) { item ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("صنف: ${item.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            TextButton(onClick = { vm.archiveItem(item.id, false) }) { Text("إرجاع للقائمة") }
                        }
                    }
                }
                items(archivedPeople, key = { "ap_${it.id}" }) { p ->
                    SullamCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("شخص: ${p.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                            TextButton(onClick = { vm.archivePerson(p.id, false) }) { Text("إرجاع للقائمة") }
                        }
                    }
                }
            }
        }
    }
}

// ===========================
// S49 — Help & FAQ
// ===========================
@Composable
fun HelpSupportScreen(onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val faqs = listOf(
        "هل التطبيق بيحتاج نت؟" to "لأ خالص! كل بياناتك وفواتيرك وتقاريرك محفوظة محليًا على تليفونك وتشتغل أوفلاين ١٠٠٪.",
        "إزاي أحافظ على حساباتي لو الموبايل ضاع؟" to "من الإعدادات ← النسخ الاحتياطي، اعمل نسخة مشفّرة وابعتها لنفسك على واتساب كل يوم أو أسبوع.",
        "يعني إيه «له» و«عليه»؟" to "«عليه» يعني العميل لسه مدفعش وليه دين عليك تحصّله. «له» يعني دفع زيادة. وفي الموردين «علينا له» يعني مبلغ للمورد علينا نسدّده.",
        "إزاي أرجع فاتورة اتعملت بالغلط؟" to "افتح الفاتورة من التقارير ← الفواتير، واعمل إلغاء أو مرتجع؛ المخزون ورصيد العميل بيتحدثوا فورًا تلقائي."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "مساعدة وأسئلة شائعة", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(faqs) { (q, a) ->
                var expanded by remember { mutableStateOf(false) }
                SullamCard(onClick = { expanded = !expanded }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(q, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink, modifier = Modifier.weight(1f))
                        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = c.inkSecondary)
                    }
                    AnimatedVisibility(expanded) {
                        Text(a, modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                    }
                }
            }
            item {
                PrimaryGreenButton(
                    text = "تواصل مع الدعم عبر واتساب",
                    onClick = { ShareUtils.openWhatsAppMessage(context, "", "مرحبًا، عندي سؤال بخصوص تطبيق سُلّم") },
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ===========================
// S50 — About & Legal Disclaimer
// ===========================
@Composable
fun AboutLegalScreen(onBack: () -> Unit) {
    val c = SullamThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(title = "عن سُلّم والخصوصية", onBack = onBack)
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                SullamCard(containerColor = c.greenHero, borderColor = null) {
                    Text("سُلّم", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.gold)
                    Text("رفيقك البسيط لحسابات محلك — الإصدار ١.٠", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                }
            }
            item {
                SullamCard {
                    Text("الخصوصية أولًا", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = c.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "التطبيق لا يرسل أي بيانات لأي سيرفر أو طرف ثالث، ولا يحتوي على إعلانات أو تتبّع. كل حساباتك وفواتيرك وأصنافك محفوظة داخل جهازك فقط.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkSecondary
                    )
                }
            }
            item {
                SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                    Text("إخلاء مسؤولية قانونية", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = c.goldText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "تطبيق سُلّم هو أداة تنظيم حسابات وإدارة داخلية فقط، ولا يمثل نظام فاتورة إلكترونية رسمية معتمدة لدى مصلحة الضرائب أو هيئة الزكاة أو أي جهة حكومية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.goldText
                    )
                }
            }
        }
    }
}
