package com.sullam.sullumpos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentReturn
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.data.InvoiceEntity
import com.sullam.sullumpos.data.InvoiceLineEntity
import com.sullam.sullumpos.data.LedgerEntryEntity
import com.sullam.sullumpos.domain.InvoiceStatus
import com.sullam.sullumpos.domain.InvoiceType
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import kotlin.math.abs

sealed class PersonTimelineEntry(val timestamp: Long, val key: String) {
    class InvoiceEntry(
        val invoice: InvoiceEntity,
        val lines: List<InvoiceLineEntity>
    ) : PersonTimelineEntry(invoice.dateMillis, "inv_${invoice.id}")

    class LedgerOnlyEntry(
        val entry: LedgerEntryEntity
    ) : PersonTimelineEntry(entry.dateMillis, "led_${entry.id}")
}

data class PersonDayGroup(
    val dayStartMillis: Long,
    val entries: List<PersonTimelineEntry>,
    val dayInvoicesTotal: Long,
    val dayPaidTotal: Long
)

/**
 * Merges every invoice (including fully-paid cash sales/purchases) with non-invoice ledger entries
 * so the user sees the complete chronological purchase, payment, and balance history grouped by day.
 */
fun buildPersonDayGroups(
    invoices: List<InvoiceEntity>,
    allLines: List<InvoiceLineEntity>,
    ledger: List<LedgerEntryEntity>
): List<PersonDayGroup> {
    val linesByInv = allLines.groupBy { it.invoiceId }
    val invList = invoices.filter { it.status != InvoiceStatus.HELD.name }
    val invIds = invList.map { it.id }.toSet()

    val merged = mutableListOf<PersonTimelineEntry>()
    invList.forEach { inv ->
        merged.add(PersonTimelineEntry.InvoiceEntry(inv, linesByInv[inv.id].orEmpty()))
    }
    ledger.forEach { entry ->
        val isLinkedInvoice = entry.refId != null &&
            invIds.contains(entry.refId) &&
            (entry.entryType == "INVOICE" || entry.entryType == "RETURN" || entry.entryType == "CANCEL")
        if (!isLinkedInvoice) {
            merged.add(PersonTimelineEntry.LedgerOnlyEntry(entry))
        }
    }

    return merged
        .groupBy { MoneyUtils.startOfDay(it.timestamp) }
        .entries
        .sortedByDescending { it.key }
        .map { (dayStart, dayEntries) ->
            val sortedEntries = dayEntries.sortedByDescending { it.timestamp }
            var invTotal = 0L
            var paidTotal = 0L
            sortedEntries.forEach { item ->
                when (item) {
                    is PersonTimelineEntry.InvoiceEntry -> {
                        if (item.invoice.status == InvoiceStatus.ACTIVE.name) {
                            when (item.invoice.type) {
                                InvoiceType.SALE.name, InvoiceType.PURCHASE.name -> {
                                    invTotal += item.invoice.totalMinor
                                    paidTotal += item.invoice.paidMinor
                                }
                                else -> {}
                            }
                        }
                    }
                    is PersonTimelineEntry.LedgerOnlyEntry -> {
                        if (item.entry.entryType == "PAYMENT" && item.entry.deltaMinor < 0L) {
                            paidTotal += abs(item.entry.deltaMinor)
                        }
                    }
                }
            }
            PersonDayGroup(
                dayStartMillis = dayStart,
                entries = sortedEntries,
                dayInvoicesTotal = invTotal,
                dayPaidTotal = paidTotal
            )
        }
}

fun paymentMethodLabelAr(method: String): String = when (method) {
    "CASH" -> "نقدي"
    "CREDIT" -> "آجل"
    "PARTIAL" -> "دفع جزئي"
    "WALLET" -> "محفظة"
    "TRANSFER" -> "تحويل"
    else -> method
}

@Composable
fun PersonDayHeaderRow(
    group: PersonDayGroup,
    currency: String,
    useArabicIndic: Boolean,
    hideNumbers: Boolean
) {
    val c = SullamThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = MoneyUtils.formatDayHeader(group.dayStartMillis, useArabicIndic),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = c.ink
        )
        Surface(
            color = c.greenSoft,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = when {
                    group.dayInvoicesTotal > 0L -> "فواتير: ${MoneyUtils.formatMinor(group.dayInvoicesTotal, currency, useArabicIndic, hideValue = hideNumbers)}"
                    group.dayPaidTotal > 0L -> "دفع: ${MoneyUtils.formatMinor(group.dayPaidTotal, currency, useArabicIndic, hideValue = hideNumbers)}"
                    else -> "${MoneyUtils.formatDigits(group.entries.size.toString(), useArabicIndic)} حركة"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = c.greenText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun PersonInvoiceTimelineCard(
    invoice: InvoiceEntity,
    lines: List<InvoiceLineEntity>,
    isCustomer: Boolean,
    currency: String,
    useArabicIndic: Boolean,
    hideNumbers: Boolean,
    onClick: () -> Unit
) {
    val c = SullamThemeTokens.colors
    val isCancelled = invoice.status == InvoiceStatus.CANCELLED.name
    val isReturn = invoice.type == InvoiceType.SALE_RETURN.name || invoice.type == InvoiceType.PURCHASE_RETURN.name
    val isPurchase = invoice.type == InvoiceType.PURCHASE.name

    val titleLabel = when {
        isCancelled -> "فاتورة ملغاة"
        isReturn -> if (isPurchase || invoice.type == InvoiceType.PURCHASE_RETURN.name) "مرتجع شراء" else "مرتجع بيع"
        isPurchase -> "عملية شراء"
        else -> "عملية بيع"
    }
    val badgeBg = when {
        isCancelled -> c.segmentTrack
        isReturn -> c.goldSoft
        isPurchase -> c.greenSoft
        else -> c.greenSoft
    }
    val badgeFg = when {
        isCancelled -> c.inkSecondary
        isReturn -> c.goldText
        else -> c.greenText
    }
    val iconVec = when {
        isReturn -> Icons.Rounded.AssignmentReturn
        isPurchase -> Icons.Rounded.ShoppingBag
        else -> Icons.Rounded.ShoppingCart
    }

    SullamCard(
        onClick = onClick,
        containerColor = if (isCancelled) c.segmentTrack.copy(alpha = 0.55f) else c.card,
        borderColor = if (invoice.dueMinor > 0L && !isCancelled && !isReturn) c.debtRed.copy(alpha = 0.35f) else c.borderStrong,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Top row: icon + type + invoice number + exact time + total
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(iconVec, contentDescription = null, tint = badgeFg, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = titleLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = c.ink
                        )
                        Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = paymentMethodLabelAr(invoice.paymentMethod),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${MoneyUtils.formatTimeOnly(invoice.dateMillis, useArabicIndic)} · #${MoneyUtils.formatDigits(invoice.number, useArabicIndic)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkSecondary
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = MoneyUtils.formatMinor(invoice.totalMinor, currency, useArabicIndic, hideValue = hideNumbers),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isCancelled) c.inkSecondary else c.ink
                    )
                    Text(
                        text = "${MoneyUtils.formatDigits(lines.size.toString(), useArabicIndic)} أصناف",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.inkSecondary
                    )
                }
            }

            // Itemized breakdown ("اشترى إيه بالظبط")
            if (lines.isNotEmpty()) {
                Surface(
                    color = c.bg.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.5.dp, c.borderStrong)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        lines.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${line.nameSnapshot} (${MoneyUtils.formatQty(line.qtyMilli, useArabicIndic)} ${line.unit})",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = MoneyUtils.formatMinor(line.lineTotalMinor, currency, useArabicIndic, hideValue = hideNumbers),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.inkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Payment breakdown row ("دفع كام والباقي كام")
            if (!isCancelled) {
                HorizontalDivider(color = c.borderStrong.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val paidLabel = if (isPurchase) "اتدفع للمورد" else "المدفوع"
                    val dueLabel = if (isCustomer) "آجل عليه" else "متبقي له"
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$paidLabel: ${MoneyUtils.formatMinor(invoice.paidMinor, currency, useArabicIndic, hideValue = hideNumbers)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = c.greenText
                        )
                        if (invoice.dueMinor > 0L) {
                            Text(
                                text = "$dueLabel: ${MoneyUtils.formatMinor(invoice.dueMinor, currency, useArabicIndic, hideValue = hideNumbers)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = c.debtRed
                            )
                        } else if (invoice.changeMinor > 0L) {
                            Text(
                                text = "الباقي: ${MoneyUtils.formatMinor(invoice.changeMinor, currency, useArabicIndic, hideValue = hideNumbers)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = c.goldText
                            )
                        } else if (!isReturn) {
                            Text(
                                text = "خالص ✓",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = c.greenText
                            )
                        }
                    }
                }
            }

            if (invoice.note.isNotBlank()) {
                Text(
                    text = "ملاحظة: ${invoice.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkSecondary
                )
            }
            if (isCancelled && invoice.cancelReason.isNotBlank()) {
                Text(
                    text = "سبب الإلغاء: ${invoice.cancelReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.debtRed
                )
            }
        }
    }
}

@Composable
fun PersonLedgerTimelineCard(
    entry: LedgerEntryEntity,
    currency: String,
    useArabicIndic: Boolean,
    hideNumbers: Boolean
) {
    val c = SullamThemeTokens.colors
    val isPlus = entry.deltaMinor >= 0L
    val iconVec = when (entry.entryType) {
        "PAYMENT" -> Icons.Rounded.Payments
        "RETURN" -> Icons.Rounded.AssignmentReturn
        "OPENING", "ADJUST" -> Icons.Rounded.EditNote
        else -> Icons.Rounded.ReceiptLong
    }
    val tintBg = if (isPlus) c.debtRedSoft else c.greenSoft
    val tintFg = if (isPlus) c.debtRed else c.greenText
    val typeTag = when (entry.entryType) {
        "PAYMENT" -> "دفعة"
        "OPENING" -> "رصيد افتتاحي"
        "ADJUST" -> "تعديل رصيد"
        "RETURN" -> "مرتجع"
        else -> "حركة"
    }

    SullamCard(contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(iconVec, contentDescription = null, tint = tintFg, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(color = tintBg, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = typeTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = tintFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = c.inkSecondary, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${MoneyUtils.formatTimeOnly(entry.dateMillis, useArabicIndic)} · الرصيد بعد الحركة: ${MoneyUtils.formatMinor(entry.balanceAfterMinor, currency, useArabicIndic, hideValue = hideNumbers)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkSecondary
                    )
                }
                if (entry.note.isNotBlank()) {
                    Text("ملاحظة: ${entry.note}", style = MaterialTheme.typography.bodySmall, color = c.inkSecondary)
                }
            }
            Text(
                text = "${if (isPlus) "+" else "−"} ${MoneyUtils.formatMinor(abs(entry.deltaMinor), "", useArabicIndic, false, hideValue = hideNumbers)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = tintFg
            )
        }
    }
}
