package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ShopPreferences
import com.example.ui.UiState
import com.example.ui.components.BrandAvatarBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.formatPriceWithCurrency
import com.example.ui.components.formatTodayDate

@Composable
fun SummaryAccountScreen(
    productsState: UiState<List<Product>>,
    preferences: ShopPreferences,
    userEmail: String?,
    userDisplayName: String?,
    isBusy: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSavePreferences: (shopName: String, currency: String, phone: String?) -> Unit,
    onSignOut: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
    val availableProducts = remember(allProducts) { allProducts.filter { it.available } }
    val grouped = remember(availableProducts) {
        ProductCategory.entries
            .mapNotNull { cat ->
                val items = availableProducts.filter { it.resolvedCategory() == cat }.sortedBy { it.name }
                if (items.isEmpty()) null else cat to items
            }
    }

    var showPrefsDialog by remember { mutableStateOf(false) }

    val formattedListText = remember(grouped, preferences) {
        buildPriceListText(
            shopName = preferences.shopName,
            currency = preferences.currency,
            phone = preferences.phone,
            grouped = grouped,
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            SectionHeaderRow(
                title = "قائمة الأسعار والإعدادات",
                subtitle = "معاينة جاهزة للمشاركة مع العملاء وإدارة بيانات المحل",
            )
        }

        // Action Buttons (Share & Copy)
        item(key = "share_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "قائمة أسعار ${preferences.shopName}")
                            putExtra(Intent.EXTRA_TEXT, formattedListText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة قائمة الأسعار"))
                    },
                    enabled = availableProducts.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("share_price_list_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.share_price_list))
                }
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("قائمة الأسعار", formattedListText))
                        onMessage("تم نسخ قائمة الأسعار بنجاح")
                    },
                    enabled = availableProducts.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("copy_price_list_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_price_list))
                }
            }
        }

        // Formatted Price List Preview Card
        item(key = "price_list_card") {
            if (availableProducts.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Storefront,
                    title = "لا توجد أصناف متوفرة للعرض",
                    subtitle = "أضف أصنافاً أو فعّل توفرها لتظهر في قائمة الأسعار اليومية.",
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BrandAvatarBadge(
                                logoRes = R.drawable.ic_abu_ghaly_logo_1798509365823,
                                size = 48.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preferences.shopName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "تحديث الأسعار: ${formatTodayDate()}${if (!preferences.phone.isNullOrBlank()) " • ${preferences.phone}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        grouped.forEach { (category, items) ->
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            ) {
                                Text(
                                    text = category.arabicLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            items.forEachIndexed { idx, prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${prod.name} (${prod.unit})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = formatPriceWithCurrency(prod.price, preferences.currency),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (idx < items.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settings & Shop Details Card
        item(key = "settings_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "بيانات المحل والعملة",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "${preferences.shopName} • ${preferences.currency}${if (!preferences.phone.isNullOrBlank()) " • ${preferences.phone}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { showPrefsDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("تعديل")
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Column {
                                Text(
                                    text = "المظهر الداكن",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "مريح للعين في الإضاءة المنخفضة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = preferences.darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                        )
                    }
                }
            }
        }

        // Account Card
        item(key = "account_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        Text(
                            text = userDisplayName?.takeIf { it.isNotBlank() } ?: "حساب Google",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_out),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    if (showPrefsDialog) {
        PreferencesDialog(
            current = preferences,
            isBusy = isBusy,
            onDismiss = { showPrefsDialog = false },
            onSave = { name, curr, phone ->
                onSavePreferences(name, curr, phone)
                showPrefsDialog = false
            },
        )
    }
}

@Composable
private fun PreferencesDialog(
    current: ShopPreferences,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit,
) {
    var shopName by remember(current) { mutableStateOf(current.shopName) }
    var currency by remember(current) { mutableStateOf(current.currency) }
    var phone by remember(current) { mutableStateOf(current.phone ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل بيانات المحل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { if (it.length <= 80) shopName = it },
                    label = { Text("اسم المحل") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { if (it.length <= 15) currency = it },
                    label = { Text("العملة") },
                    placeholder = { Text("ج.م / ر.س / د.ك") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 30) phone = it },
                    label = { Text("رقم الهاتف (للقائمة)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(shopName, currency, phone.trim().takeIf { it.isNotEmpty() }) },
                enabled = !isBusy,
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

private fun buildPriceListText(
    shopName: String,
    currency: String,
    phone: String?,
    grouped: List<Pair<ProductCategory, List<Product>>>,
): String = buildString {
    appendLine("🥩 $shopName")
    appendLine("📅 قائمة الأسعار بتاريخ ${formatTodayDate()}")
    if (!phone.isNullOrBlank()) {
        appendLine("📞 للطلب والاستفسار: $phone")
    }
    appendLine("━━━━━━━━━━━━━━━━")
    grouped.forEach { (category, items) ->
        appendLine()
        appendLine("▪️ ${category.arabicLabel}")
        items.forEach { item ->
            appendLine("• ${item.name} (${item.unit}): ${formatPriceWithCurrency(item.price, currency)}")
        }
    }
    appendLine()
    appendLine("مع تحيات $shopName ❤️")
}
