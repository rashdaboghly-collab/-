package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PriceChangeType
import com.example.data.PriceHistoryEntry
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.formatPrice
import com.example.ui.components.formatPriceWithCurrency
import com.example.ui.components.formatTimestamp
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("الكل"),
    INCREASE("زيادات"),
    DECREASE("تخفيضات"),
    BULK("تعديل جماعي"),
    INITIAL("إضافات جديدة"),
}

@Composable
fun HistoryScreen(
    historyState: UiState<List<PriceHistoryEntry>>,
    currency: String,
    onDeleteEntry: (PriceHistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    val allEntries = (historyState as? UiState.Success)?.data ?: emptyList()

    val filtered = remember(allEntries, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> allEntries
            HistoryFilter.INCREASE -> allEntries.filter {
                it.resolvedType() != PriceChangeType.INITIAL && it.delta > 0.0
            }
            HistoryFilter.DECREASE -> allEntries.filter {
                it.resolvedType() != PriceChangeType.INITIAL && it.delta < 0.0
            }
            HistoryFilter.BULK -> allEntries.filter {
                it.resolvedType() == PriceChangeType.BULK_PERCENT ||
                    it.resolvedType() == PriceChangeType.BULK_FIXED
            }
            HistoryFilter.INITIAL -> allEntries.filter {
                it.resolvedType() == PriceChangeType.INITIAL
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            SectionHeaderRow(
                title = "سجل تغييرات الأسعار",
                subtitle = "توثيق كامل لكل زيادة أو تخفيض أو صنف جديد مع التاريخ والوقت",
            )
        }

        if (allEntries.isNotEmpty()) {
            item(key = "filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HistoryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }
        }

        when (historyState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.History,
                        title = "تعذّر تحميل السجل",
                        subtitle = historyState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.History,
                            title = "لا توجد سجلات بعد",
                            subtitle = if (allEntries.isEmpty()) {
                                "عند إضافة أي صنف أو تعديل سعره سيظهر هنا تلقائياً."
                            } else {
                                "لا توجد تغييرات مطابقة للفلتر الحالي."
                            },
                        )
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.id },
                    ) { entry ->
                        HistoryEntryCard(
                            entry = entry,
                            currency = currency,
                            onDelete = { onDeleteEntry(entry) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: PriceHistoryEntry,
    currency: String,
    onDelete: () -> Unit,
) {
    val type = entry.resolvedType()
    val isInitial = type == PriceChangeType.INITIAL
    val isIncrease = !isInitial && entry.delta > 0.0

    val iconTint = when {
        isInitial -> MaterialTheme.colorScheme.secondary
        isIncrease -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val iconBg = when {
        isInitial -> MaterialTheme.colorScheme.secondaryContainer
        isIncrease -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val icon = when {
        isInitial -> Icons.Rounded.AddCircleOutline
        isIncrease -> Icons.Rounded.TrendingUp
        else -> Icons.Rounded.TrendingDown
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = type.arabicLabel,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = entry.productName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = iconBg,
                    ) {
                        val badgeText = when {
                            isInitial -> "جديد"
                            else -> {
                                val pct = entry.percentChange
                                val sign = if (isIncrease) "+" else ""
                                if (pct != null) {
                                    "$sign${formatPrice(entry.delta)} (${sign}${String.format(Locale.US, "%.1f", pct)}%)"
                                } else {
                                    "$sign${formatPrice(entry.delta)}"
                                }
                            }
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = iconTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isInitial) {
                        Text(
                            text = formatPrice(entry.oldPrice),
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = formatPriceWithCurrency(entry.newPrice, currency),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${type.arabicLabel}${if (!entry.note.isNullOrBlank()) " • ${entry.note}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatTimestamp(entry.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف السجل",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
