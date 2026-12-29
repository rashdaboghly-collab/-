package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductInput
import com.example.data.StarterCatalog
import com.example.ui.components.formatPrice
import com.example.ui.components.formatPriceWithCurrency
import kotlin.math.abs
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorSheet(
    editingProduct: Product?,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProductInput) -> Unit,
    onDelete: ((Product) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingProduct) { mutableStateOf(editingProduct?.name ?: "") }
    var category by remember(editingProduct) {
        mutableStateOf(editingProduct?.resolvedCategory() ?: ProductCategory.BURGER_KOFTA)
    }
    var unit by remember(editingProduct) { mutableStateOf(editingProduct?.unit ?: "كيلو") }
    var priceText by remember(editingProduct) {
        mutableStateOf(editingProduct?.let { formatPrice(it.price).replace(",", "") } ?: "")
    }
    var wholesaleText by remember(editingProduct) {
        mutableStateOf(editingProduct?.wholesalePrice?.let { formatPrice(it).replace(",", "") } ?: "")
    }
    var sku by remember(editingProduct) { mutableStateOf(editingProduct?.sku ?: "") }
    var notes by remember(editingProduct) { mutableStateOf(editingProduct?.notes ?: "") }
    var available by remember(editingProduct) { mutableStateOf(editingProduct?.available ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (editingProduct == null) {
                        stringResource(R.string.add_product)
                    } else {
                        stringResource(R.string.edit_product)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editingProduct != null && onDelete != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_product_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_product),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 80) name = it; validationError = null },
                label = { Text("اسم الصنف *") },
                placeholder = { Text("مثال: سجق بلدي مخصوص") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input"),
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "القسم",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProductCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.arabicLabel) },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        validationError = null
                    },
                    label = { Text("السعر ($currency) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input"),
                )
                OutlinedTextField(
                    value = wholesaleText,
                    onValueChange = {
                        wholesaleText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        validationError = null
                    },
                    label = { Text("سعر الجملة") },
                    placeholder = { Text("اختياري") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "وحدة البيع",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StarterCatalog.defaultUnits.forEach { preset ->
                    FilterChip(
                        selected = unit == preset,
                        onClick = { unit = preset },
                        label = { Text(preset) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { if (it.length <= 30) unit = it },
                    label = { Text("تخصيص الوحدة") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { if (it.length <= 30) sku = it },
                    label = { Text("كود الصنف") },
                    placeholder = { Text("AG-101") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("ملاحظات / تتبيلة الصنف") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "متوفر للبيع الآن",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (available) "يظهر ضمن قائمة الأسعار المشاركة" else "مخفي مؤقتاً عن قائمة البيع",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = available,
                        onCheckedChange = { available = it },
                    )
                }
            }

            if (validationError != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = validationError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedUnit = unit.trim()
                    val parsedPrice = priceText.toDoubleOrNull()
                    val parsedWholesale = wholesaleText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    when {
                        trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم الصنف."
                        trimmedUnit.isEmpty() -> validationError = "يرجى إدخال وحدة البيع."
                        parsedPrice == null || parsedPrice <= 0.0 || parsedPrice > 100000.0 ->
                            validationError = "يرجى إدخال سعر صحيح أكبر من صفر."
                        wholesaleText.isNotBlank() && (parsedWholesale == null || parsedWholesale <= 0.0 || parsedWholesale > 100000.0) ->
                            validationError = "سعر الجملة غير صالح."
                        else -> {
                            validationError = null
                            onSave(
                                ProductInput(
                                    name = trimmedName,
                                    category = category,
                                    unit = trimmedUnit,
                                    price = parsedPrice,
                                    wholesalePrice = parsedWholesale,
                                    sku = sku.trim().takeIf { it.isNotEmpty() },
                                    notes = notes.trim().takeIf { it.isNotEmpty() },
                                    available = available,
                                )
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button"),
            ) {
                Text(
                    text = if (isBusy) "جارٍ الحفظ…" else stringResource(R.string.save),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showDeleteConfirm && editingProduct != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف الصنف") },
            text = { Text("هل تريد حذف «${editingProduct.name}» من القائمة؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editingProduct)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.delete_product))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickPriceEditSheet(
    product: Product,
    currency: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newPrice: Double, note: String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var priceText by remember(product) {
        mutableStateOf(formatPrice(product.price).replace(",", ""))
    }
    var note by remember(product) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedPrice = priceText.toDoubleOrNull()
    val diff = if (parsedPrice != null && parsedPrice > 0.0) parsedPrice - product.price else 0.0

    fun adjustBy(newVal: Double) {
        val clamped = ((newVal * 100.0).roundToLong() / 100.0).coerceIn(1.0, 100000.0)
        priceText = formatPrice(clamped).replace(",", "")
        errorText = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "تعديل السعر السريع",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${product.name} • ${product.unit}",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "السعر الحالي: ${formatPriceWithCurrency(product.price, currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    IconButton(
                        onClick = { adjustBy((parsedPrice ?: product.price) - 5.0) },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "إنقاص 5",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorText = null
                    },
                    label = { Text("السعر الجديد ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_price_input"),
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    IconButton(
                        onClick = { adjustBy((parsedPrice ?: product.price) + 5.0) },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "زيادة 5",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }

            if (parsedPrice != null && parsedPrice > 0.0 && abs(diff) >= 0.01) {
                Spacer(Modifier.height(10.dp))
                val isUp = diff > 0
                val tint = if (isUp) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                val bg = if (isUp) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                val pct = if (product.price > 0) (diff / product.price) * 100.0 else 0.0
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = bg,
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${if (isUp) "+" else ""}${formatPrice(diff)} $currency (${if (isUp) "+" else ""}${String.format(java.util.Locale.US, "%.1f", pct)}%)",
                            style = MaterialTheme.typography.labelLarge,
                            color = tint,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val base = parsedPrice ?: product.price
                listOf(
                    "+10" to (base + 10.0),
                    "+20" to (base + 20.0),
                    "+5%" to (base * 1.05),
                    "+10%" to (base * 1.10),
                    "-10" to (base - 10.0),
                    "-5%" to (base * 0.95),
                ).forEach { (label, target) ->
                    OutlinedButton(
                        onClick = { adjustBy(target) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = { Text("سبب التعديل (اختياري)") },
                placeholder = { Text("مثال: تغيير سعر السوق أو عرض أسبوعي") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (errorText != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        val valPrice = priceText.toDoubleOrNull()
                        if (valPrice == null || valPrice <= 0.0 || valPrice > 100000.0) {
                            errorText = "أدخل سعراً صالحاً أكبر من صفر."
                        } else {
                            onConfirm(valPrice, note.trim().takeIf { it.isNotEmpty() })
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("confirm_quick_price_button"),
                ) {
                    Text(
                        text = if (isBusy) "جارٍ الحفظ…" else "تحديث السعر",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
