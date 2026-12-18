package com.sullam.sullumpos.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sullam.sullumpos.core.AiItemPreviewRow
import com.sullam.sullumpos.core.AiJsonImportUtils
import com.sullam.sullumpos.core.AiPersonPreviewRow
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.ShareUtils
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.components.SullamTopBar
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import com.sullam.sullumpos.ui.viewmodel.SullamViewModel

/**
 * Guided 3-step AI JSON Import Screen for bulk importing Items OR Customers/Suppliers:
 * 1) Copy ready-made prompt describing Sullam's exact JSON format
 * 2) Paste AI response (or pick a .json file)
 * 3) Live validation preview + one-tap transactional import into local Room DB
 */
@Composable
fun AiJsonImportScreen(
    vm: SullamViewModel,
    initialMode: String = "items", // "items" or "people"
    onBack: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val shop by vm.shopConfig.collectAsStateWithLifecycle()
    val ar = shop.useArabicIndicDigits
    val cur = shop.currency

    var tabIdx by remember(initialMode) { mutableIntStateOf(if (initialMode == "people") 1 else 0) }
    var jsonInput by remember { mutableStateOf("") }
    var parseError by remember { mutableStateOf<String?>(null) }
    var itemPreview by remember { mutableStateOf<List<AiItemPreviewRow>>(emptyList()) }
    var personPreview by remember { mutableStateOf<List<AiPersonPreviewRow>>(emptyList()) }

    val promptText = remember(tabIdx, shop.name, shop.currency) {
        if (tabIdx == 0) AiJsonImportUtils.buildItemsPrompt(shop.name, shop.currency)
        else AiJsonImportUtils.buildPeoplePrompt(shop.name, shop.currency)
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    jsonInput = text
                    parseError = null
                }
            }.onFailure {
                parseError = "تعذّر قراءة الملف"
            }
        }
    }

    fun runParse() {
        parseError = null
        if (tabIdx == 0) {
            personPreview = emptyList()
            AiJsonImportUtils.parseItemsJson(jsonInput)
                .onSuccess { itemPreview = it }
                .onFailure {
                    itemPreview = emptyList()
                    parseError = it.message ?: "تأكد إن الرد JSON صحيح"
                }
        } else {
            itemPreview = emptyList()
            AiJsonImportUtils.parsePeopleJson(jsonInput)
                .onSuccess { personPreview = it }
                .onFailure {
                    personPreview = emptyList()
                    parseError = it.message ?: "تأكد إن الرد JSON صحيح"
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        SullamTopBar(
            title = "استيراد بالذكاء الاصطناعي",
            subtitle = "برومبت جاهز ← لصق JSON ← إضافة الكل",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SegmentedToggle(
                    options = listOf("استيراد أصناف", "استيراد عملاء وموردين"),
                    selectedIndex = tabIdx,
                    onSelected = {
                        tabIdx = it
                        parseError = null
                        itemPreview = emptyList()
                        personPreview = emptyList()
                    }
                )
            }

            // Step 1: Ready-made AI Prompt
            item {
                SullamCard(containerColor = c.greenHero, borderColor = null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.gold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.gold, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "١. انسخ البرومبت لأي ذكاء اصطناعي",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "ابعت البرومبت مع صور الفاتورة أو قائمتك لـ ChatGPT أو Gemini",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = Color.Black.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = promptText.lines().take(12).joinToString("\n") + "\n...",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.padding(10.dp),
                            maxLines = 7,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentGoldButton(
                            text = "نسخ البرومبت",
                            onClick = {
                                clipboard.setText(AnnotatedString(promptText))
                                vm.showMessage("تم نسخ البرومبت ✓ الصقه في أي ذكاء اصطناعي")
                            },
                            icon = Icons.Rounded.ContentCopy,
                            modifier = Modifier.weight(1.2f),
                            testTag = "ai_copy_prompt_btn"
                        )
                        Surface(
                            modifier = Modifier.height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            onClick = { ShareUtils.shareText(context, promptText, "برومبت تطبيق سُلّم") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة", tint = Color.White, modifier = Modifier.size(20.dp))
                                Text("مشاركة", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Step 2: Paste JSON or pick file
            item {
                SullamCard {
                    Text(
                        text = "٢. الصق كود الـ JSON الناتج هنا",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlineGreenButton(
                            text = "لصق",
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) {
                                    jsonInput = pasted
                                    runParse()
                                } else {
                                    vm.showMessage("الحافظة فاضية")
                                }
                            },
                            icon = Icons.Rounded.ContentPaste,
                            modifier = Modifier.weight(1f)
                        )
                        OutlineGreenButton(
                            text = "ملف JSON",
                            onClick = { filePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            icon = Icons.Rounded.FileOpen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it; parseError = null },
                        placeholder = { Text("{\"items\": [...]}") },
                        minLines = 5,
                        maxLines = 10,
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = c.bg,
                            unfocusedContainerColor = c.bg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_json_input")
                    )
                    if (parseError != null) {
                        Spacer(Modifier.height(8.dp))
                        Surface(color = c.debtRedSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = parseError!!,
                                color = c.debtRed,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryGreenButton(
                        text = "معاينة وفحص الكود",
                        onClick = { runParse() },
                        enabled = jsonInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ai_parse_json_btn"
                    )
                }
            }

            // Step 3: Live Validation Preview
            if (tabIdx == 0 && itemPreview.isNotEmpty()) {
                val validCount = itemPreview.count { it.error == null }
                item {
                    Text(
                        text = "٣. المعاينة: ${MoneyUtils.formatDigits(validCount.toString(), ar)} جاهز من أصل ${MoneyUtils.formatDigits(itemPreview.size.toString(), ar)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.ink
                    )
                }
                items(itemPreview, key = { "ai_i_${it.rowIndex}_${it.name}" }) { row ->
                    val ok = row.error == null
                    SullamCard(
                        borderColor = if (ok) c.cardBorder else c.debtRed.copy(alpha = 0.5f),
                        containerColor = if (ok) c.card else c.debtRedSoft
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) c.greenText else c.debtRed
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.ink)
                                Text(
                                    text = if (ok) {
                                        buildString {
                                            append("البيع: ${MoneyUtils.formatMinor(row.salePriceMinor ?: 0L, cur, ar)}")
                                            append(" · الكمية: ${MoneyUtils.formatQty(row.qtyMilli, ar)} ${row.unit}")
                                            if (row.categoryName.isNotBlank()) append(" · ${row.categoryName}")
                                        }
                                    } else row.error!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) c.inkSecondary else c.debtRed
                                )
                            }
                        }
                    }
                }
            }

            if (tabIdx == 1 && personPreview.isNotEmpty()) {
                val validCount = personPreview.count { it.error == null }
                item {
                    Text(
                        text = "٣. المعاينة: ${MoneyUtils.formatDigits(validCount.toString(), ar)} جاهز من أصل ${MoneyUtils.formatDigits(personPreview.size.toString(), ar)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.ink
                    )
                }
                items(personPreview, key = { "ai_p_${it.rowIndex}_${it.name}" }) { row ->
                    val ok = row.error == null
                    SullamCard(
                        borderColor = if (ok) c.cardBorder else c.debtRed.copy(alpha = 0.5f),
                        containerColor = if (ok) c.card else c.debtRedSoft
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (ok) c.greenText else c.debtRed
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${row.name} (${if (row.type == "SUPPLIER") "مورد" else "عميل"})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.ink
                                )
                                Text(
                                    text = if (ok) {
                                        buildString {
                                            if (row.phone.isNotBlank()) append("${MoneyUtils.formatDigits(row.phone, ar)} · ")
                                            val balLabel = when {
                                                row.openingBalanceMinor > 0L -> "عليه ${MoneyUtils.formatMinor(row.openingBalanceMinor, cur, ar)}"
                                                row.openingBalanceMinor < 0L -> "له ${MoneyUtils.formatMinor(-row.openingBalanceMinor, cur, ar)}"
                                                else -> "خالص"
                                            }
                                            append("الرصيد: $balLabel")
                                        }
                                    } else row.error!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ok) c.inkSecondary else c.debtRed
                                )
                            }
                        }
                    }
                }
            }
        }

        val readyItems = itemPreview.count { it.error == null }
        val readyPeople = personPreview.count { it.error == null }
        if ((tabIdx == 0 && readyItems > 0) || (tabIdx == 1 && readyPeople > 0)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.card)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                AccentGoldButton(
                    text = if (tabIdx == 0) {
                        "استيراد ${MoneyUtils.formatDigits(readyItems.toString(), ar)} صنف الآن"
                    } else {
                        "استيراد ${MoneyUtils.formatDigits(readyPeople.toString(), ar)} عميل/مورد الآن"
                    },
                    onClick = {
                        if (tabIdx == 0) {
                            vm.importItemsFromAi(itemPreview) { onBack() }
                        } else {
                            vm.importPeopleFromAi(personPreview) { onBack() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_confirm_import_btn"
                )
            }
        }
    }
}
