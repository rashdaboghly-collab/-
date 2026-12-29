package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BulkPriceUpdateItem
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.ui.BulkAdjustMode
import com.example.ui.RoundingMode
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.formatPrice
import com.example.ui.components.formatPriceWithCurrency
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkPriceScreen(
    productsState: UiState<List<Product>>,
    currency: String,
    isBusy: Boolean,
    computeAdjustedPrice: (Double, BulkAdjustMode, Double, Boolean, RoundingMode) -> Double,
    onApplyBulkUpdate: (List<BulkPriceUpdateItem>, BulkAdjustMode, String) -> Unit,
    onQuickSavePrice: (Product, Double, String?) -> Unit,
    onSeedStarter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()

    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var adjustMode by remember { mutableStateOf(BulkAdjustMode.PERCENT) }
    var isIncrease by remember { mutableStateOf(true) }
    var amountText by remember { mutableStateOf("5") }
    var rounding by remember { mutableStateOf(RoundingMode.NEAREST_5) }
    var batchNote by remember { mutableStateOf("") }

    // Draft inline overrides keyed by product id
    val inlineDrafts = remember { mutableStateMapOf<String, String>() }

    val targetProducts = remember(allProducts, selectedCategory) {
        if (selectedCategory == null) allProducts else allProducts.filter { it.resolvedCategory() == selectedCategory }
    }
    val parsedAmount = amountText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 0.0
    val previewUpdates = remember(targetProducts, adjustMode, parsedAmount, isIncrease, rounding) {
        if (parsedAmount <= 0.0) {
            emptyList()
        } else {
            targetProducts.mapNotNull { product ->
                val next = computeAdjustedPrice(product.price, adjustMode, parsedAmount, isIncrease, rounding)
                if (abs(next - product.price) >= 0.01) BulkPriceUpdateItem(product, next) else null
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            SectionHeaderRow(
                title = "تعديل الأسعار السريع والجماعي",
                subtitle = "عدّل أسعار قسم كامل أو القائمة بالكامل بنسبة أو مبلغ ثابت مع معاينة فورية",
            )
        }

        if (allProducts.isEmpty()) {
            item(key = "empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.PriceChange,
                    title = "لا توجد أصناف لتعديل أسعارها",
                    subtitle = "أضف أصنافاً أولاً أو قم بتحميل قائمة أبو غالي الافتراضية.",
                    primaryActionLabel = "إضافة أصناف أبو غالي الافتراضية",
                    onPrimaryAction = onSeedStarter,
                )
            }
            return@LazyColumn
        }

        // Bulk Adjustment Card
        item(key = "bulk_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "1. اختر القسم المستهدف",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("كل الأصناف (${allProducts.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                        ProductCategory.entries.forEach { cat ->
                            val c = allProducts.count { it.resolvedCategory() == cat }
                            if (c > 0) {
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text("${cat.arabicLabel} ($c)") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                        }
                    }

                    Text(
                        text = "2. نوع ومقدار التعديل",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = isIncrease,
                            onClick = { isIncrease = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text("زيادة الأسعار") },
                        )
                        SegmentedButton(
                            selected = !isIncrease,
                            onClick = { isIncrease = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            label = { Text("تخفيض الأسعار") },
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        BulkAdjustMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = adjustMode == mode,
                                onClick = { adjustMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = BulkAdjustMode.entries.size),
                                label = {
                                    Text(if (mode == BulkAdjustMode.FIXED) "مبلغ ثابت ($currency)" else mode.label)
                                },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = {
                            Text(if (adjustMode == BulkAdjustMode.PERCENT) "النسبة المئوية (%)" else "المبلغ ($currency)")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulk_amount_input"),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val presets = if (adjustMode == BulkAdjustMode.PERCENT) {
                            listOf("3", "5", "10", "15", "20")
                        } else {
                            listOf("5", "10", "15", "20", "25", "50")
                        }
                        presets.forEach { p ->
                            FilterChip(
                                selected = amountText == p,
                                onClick = { amountText = p },
                                label = {
                                    Text(if (adjustMode == BulkAdjustMode.PERCENT) "$p%" else "$p $currency")
                                },
                            )
                        }
                    }

                    Text(
                        text = "3. التقريب",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RoundingMode.entries.forEach { r ->
                            FilterChip(
                                selected = rounding == r,
                                onClick = { rounding = r },
                                label = { Text(r.label) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = batchNote,
                        onValueChange = { if (it.length <= 200) batchNote = it },
                        label = { Text("ملاحظة التعديل (اختياري)") },
                        placeholder = { Text("مثال: تعديل قائمة أسعار اليوم") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Live Preview Box
                    if (previewUpdates.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isIncrease) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "معاينة التعديل (${previewUpdates.size} صنف متأثر)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                previewUpdates.take(4).forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = item.product.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatPrice(item.product.price),
                                                style = MaterialTheme.typography.bodySmall,
                                                textDecoration = TextDecoration.LineThrough,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = formatPriceWithCurrency(item.newPrice, currency),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isIncrease) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                    }
                                }
                                if (previewUpdates.size > 4) {
                                    Text(
                                        text = "و ${previewUpdates.size - 4} أصناف أخرى…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val dirLabel = if (isIncrease) "زيادة" else "تخفيض"
                            val amtLabel = if (adjustMode == BulkAdjustMode.PERCENT) {
                                "$amountText%"
                            } else {
                                "$amountText $currency"
                            }
                            val catLabel = selectedCategory?.arabicLabel ?: "جميع الأقسام"
                            val finalNote = batchNote.trim().ifEmpty { "$dirLabel $amtLabel ($catLabel)" }
                            onApplyBulkUpdate(previewUpdates, adjustMode, finalNote)
                            batchNote = ""
                        },
                        enabled = previewUpdates.isNotEmpty() && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isIncrease) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("apply_bulk_price_button"),
                    ) {
                        Text(
                            text = if (isBusy) "جارٍ التطبيق…" else "تطبيق التعديل على ${previewUpdates.size} صنف",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Fast Inline Price Table
        item(key = "inline_header") {
            Spacer(Modifier.height(4.dp))
            SectionHeaderRow(
                title = "تعديل فردي سريع",
                subtitle = "عدّل السعر مباشرة واضغط حفظ بجانب الصنف",
            )
        }

        items(
            items = targetProducts,
            key = { "inline_${it.id}" },
        ) { product ->
            val currentFormatted = formatPrice(product.price).replace(",", "")
            val draft = inlineDrafts[product.id] ?: currentFormatted
            val draftNum = draft.toDoubleOrNull()
            val isChanged = draftNum != null && draftNum > 0.0 && draftNum <= 100000.0 && abs(draftNum - product.price) >= 0.01

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isChanged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${product.resolvedCategory().arabicLabel} • ${product.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { inlineDrafts[product.id] = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        suffix = { Text(currency, style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.width(118.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isChanged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        IconButton(
                            onClick = {
                                if (draftNum != null && isChanged) {
                                    onQuickSavePrice(product, draftNum, "تعديل سريع من جدول الأسعار")
                                    inlineDrafts.remove(product.id)
                                }
                            },
                            enabled = isChanged && !isBusy,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "حفظ السعر",
                                tint = if (isChanged) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
