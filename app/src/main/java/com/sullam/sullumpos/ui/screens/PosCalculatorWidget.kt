package com.sullam.sullumpos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.data.ItemEntity
import com.sullam.sullumpos.domain.CartItem
import com.sullam.sullumpos.ui.components.FilterPillChip
import com.sullam.sullumpos.ui.theme.AlexandriaFontFamily
import com.sullam.sullumpos.ui.theme.SullamThemeTokens

/**
 * Calculator-style Equation Display Strip shown at the top of POS screen so the cashier
 * sees the live running formula of items (e.g. "٢×سكر (٦٠) + ١×زيت (٦٥) = ١٢٥ ج").
 */
@Composable
fun PosEquationDisplay(
    cart: List<CartItem>,
    discountMinor: Long,
    finalTotalMinor: Long,
    currency: String,
    useArabicIndic: Boolean,
    onClearCart: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val equation = remember(cart, discountMinor, useArabicIndic) {
        if (cart.isEmpty()) "اضغط على الأصناف أو استخدم الحاسبة لإضافة سريع..."
        else buildString {
            cart.forEachIndexed { idx, line ->
                if (idx > 0) append("  +  ")
                append(MoneyUtils.formatQty(line.qtyMilli, useArabicIndic))
                append("×")
                append(line.name.take(10))
                append(" (")
                append(MoneyUtils.formatMinor(line.lineTotalMinor, "", useArabicIndic))
                append(")")
            }
            if (discountMinor > 0L) {
                append("  − خصم ")
                append(MoneyUtils.formatMinor(discountMinor, "", useArabicIndic))
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF103823),
        border = BorderStroke(1.dp, c.gold.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = equation,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = if (cart.isEmpty()) 0.55f else 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                )
                if (cart.isNotEmpty()) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        onClick = onClearCart
                    ) {
                        Text(
                            text = "C",
                            color = c.gold,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = MoneyUtils.formatMinor(finalTotalMinor, currency, useArabicIndic),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = AlexandriaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 28.sp
                    ),
                    color = c.gold,
                    maxLines = 1
                )
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${MoneyUtils.formatDigits(cart.size.toString(), useArabicIndic)} أصناف",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Interactive Calculator Keypad Mode for ultra-fast item stacking:
 * - Pick any quick item chip -> type quantity (e.g. "2.5") -> tap "+ إضافة للفاتورة"
 * - OR leave no item selected -> type price or expression (e.g. "25×3") -> tap "+ إضافة للفاتورة"
 */
@Composable
fun PosCalculatorPanel(
    items: List<ItemEntity>,
    currency: String,
    useArabicIndic: Boolean,
    onAddItemWithQty: (ItemEntity, Long) -> Unit,
    onAddQuickAmount: (String, Long) -> Unit
) {
    val c = SullamThemeTokens.colors
    var selectedItem by remember { mutableStateOf<ItemEntity?>(null) }
    var expr by remember { mutableStateOf("") }

    fun appendToken(tok: String) {
        if (tok == "×" && (expr.isEmpty() || expr.contains("×"))) return
        if (tok == "." && expr.substringAfter("×").contains(".")) return
        if (expr.length < 14) expr += tok
    }

    // Evaluate live preview
    val parts = expr.split("×")
    val previewMinor: Long? = remember(expr, selectedItem) {
        if (selectedItem != null) {
            val q = if (expr.isBlank()) 1000L else MoneyUtils.parseQtyToMilli(expr)
            if (q != null && q > 0L) MoneyUtils.calculateLineTotal(selectedItem!!.salePriceMinor, q) else null
        } else {
            val first = MoneyUtils.parseMoneyToMinor(parts.getOrNull(0).orEmpty())
            val mult = if (parts.size == 2) MoneyUtils.parseQtyToMilli(parts[1]) else 1000L
            if (first != null && first > 0L && mult != null && mult > 0L) {
                MoneyUtils.calculateLineTotal(first, mult)
            } else null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizontal quick-pick items strip
        if (items.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPillChip(
                    label = "مبلغ سريع",
                    selected = selectedItem == null,
                    onClick = { selectedItem = null; expr = "" }
                )
                items.filter { !it.isOpenPrice }.take(15).forEach { item ->
                    FilterPillChip(
                        label = "${item.name} (${MoneyUtils.formatMinor(item.salePriceMinor, "", useArabicIndic)})",
                        selected = selectedItem?.id == item.id,
                        onClick = {
                            selectedItem = item
                            expr = ""
                        }
                    )
                }
            }
        }

        // Calculator readout box
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = c.card,
            border = BorderStroke(1.5.dp, c.greenHero.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedItem != null) "الكمية لـ: ${selectedItem!!.name}" else "السعر × العدد (أو السعر مباشر)",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (expr.isEmpty()) {
                            if (selectedItem != null) MoneyUtils.formatDigits("1", useArabicIndic) else MoneyUtils.formatDigits("0", useArabicIndic)
                        } else {
                            MoneyUtils.formatDigits(expr, useArabicIndic)
                        },
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = AlexandriaFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = c.ink,
                        maxLines = 1
                    )
                }
                if (previewMinor != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("= الإجمالي", style = MaterialTheme.typography.labelSmall, color = c.inkSecondary)
                        Text(
                            text = MoneyUtils.formatMinor(previewMinor, currency, useArabicIndic),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = c.greenText
                        )
                    }
                }
            }
        }

        // Keypad grid (4 rows)
        val rows = listOf(
            listOf("7", "8", "9", "C"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "DEL"),
            listOf(".", "0", "00", "ADD")
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        val weight = if (key == "ADD") 1.4f else 1f
                        when (key) {
                            "C" -> CalcKey(
                                label = "مسح",
                                bg = c.debtRedSoft,
                                fg = c.debtRed,
                                modifier = Modifier.weight(weight),
                                onClick = { expr = "" }
                            )
                            "DEL" -> Surface(
                                modifier = Modifier
                                    .weight(weight)
                                    .heightIn(min = 56.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = c.segmentTrack,
                                onClick = { if (expr.isNotEmpty()) expr = expr.dropLast(1) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Backspace, contentDescription = "حذف رقم", tint = c.ink)
                                }
                            }
                            "ADD" -> Surface(
                                modifier = Modifier
                                    .weight(weight)
                                    .heightIn(min = 56.dp)
                                    .testTag("pos_calc_add_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (previewMinor != null) c.greenHero else c.segmentTrack,
                                onClick = {
                                    val total = previewMinor ?: return@Surface
                                    if (selectedItem != null) {
                                        val q = if (expr.isBlank()) 1000L else MoneyUtils.parseQtyToMilli(expr) ?: return@Surface
                                        if (q > 0L) {
                                            onAddItemWithQty(selectedItem!!, q)
                                            expr = ""
                                        }
                                    } else {
                                        val label = if (parts.size == 2) "متفرقات (${MoneyUtils.formatDigits(parts[1], useArabicIndic)}×${MoneyUtils.formatDigits(parts[0], useArabicIndic)})" else "أصناف متفرقة"
                                        onAddQuickAmount(label, total)
                                        expr = ""
                                    }
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "إضافة",
                                        tint = if (previewMinor != null) Color.White else c.inkSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "أضف",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (previewMinor != null) Color.White else c.inkSecondary
                                    )
                                }
                            }
                            "×" -> CalcKey(
                                label = "×",
                                bg = c.goldSoft,
                                fg = c.goldText,
                                modifier = Modifier.weight(weight),
                                enabled = selectedItem == null,
                                onClick = { appendToken("×") }
                            )
                            else -> CalcKey(
                                label = MoneyUtils.formatDigits(key, useArabicIndic),
                                bg = c.card,
                                fg = c.ink,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier.weight(weight),
                                onClick = { appendToken(key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) bg else bg.copy(alpha = 0.45f),
        border = border,
        enabled = enabled,
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = AlexandriaFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (enabled) fg else fg.copy(alpha = 0.45f)
            )
        }
    }
}
