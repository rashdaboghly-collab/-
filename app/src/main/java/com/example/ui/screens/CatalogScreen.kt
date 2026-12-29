package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PriceChange
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.ui.AvailabilityFilter
import com.example.ui.CatalogFilterState
import com.example.ui.ProductSortOption
import com.example.ui.UiState
import com.example.ui.components.BrandAvatarBadge
import com.example.ui.components.BundledImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatTile
import com.example.ui.components.formatPrice
import com.example.ui.components.formatPriceWithCurrency

@Composable
fun CatalogScreen(
    productsState: UiState<List<Product>>,
    filteredProducts: List<Product>,
    filterState: CatalogFilterState,
    shopName: String,
    currency: String,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ProductCategory?) -> Unit,
    onAvailabilitySelect: (AvailabilityFilter) -> Unit,
    onSortSelect: (ProductSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onSeedStarter: () -> Unit,
    onAddProductClick: () -> Unit,
    onEditProductClick: (Product) -> Unit,
    onQuickPriceClick: (Product) -> Unit,
    onStepPrice: (Product, Double) -> Unit,
    onToggleAvailability: (Product, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allProducts = (productsState as? UiState.Success)?.data ?: emptyList()
    val availableCount = remember(allProducts) { allProducts.count { it.available } }
    val avgPrice = remember(allProducts) {
        if (allProducts.isEmpty()) 0.0 else allProducts.map { it.price }.average()
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Hero Banner
        item(key = "hero_banner") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    BundledImage(
                        resId = R.drawable.img_hero_butchery_1798509368058,
                        contentDescription = "أبو غالي للحوم المصنعة",
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xD93B090B),
                                        Color(0x99221815),
                                        Color(0x55221815),
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        BrandAvatarBadge(
                            logoRes = R.drawable.ic_abu_ghaly_logo_1798509365823,
                            size = 60.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f),
                            ) {
                                Text(
                                    text = "إدارة الأسعار والأصناف",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = shopName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "اضغط على أي سعر لتعديله فوراً مع حفظ السجل",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        // Summary Stats Row
        if (allProducts.isNotEmpty()) {
            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "إجمالي الأصناف",
                        value = "${allProducts.size}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "المتوفر الآن",
                        value = "$availableCount",
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "متوسط السعر",
                        value = formatPrice(avgPrice),
                        accentColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Search & Sort Row
        item(key = "search_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = onSearchChange,
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (filterState.query.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "مسح البحث",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_products_input"),
                )
                Box {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("sort_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sort,
                                contentDescription = "ترتيب الأصناف",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                    ) {
                        ProductSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (filterState.sort == option) FontWeight.Bold else FontWeight.Normal,
                                        color = if (filterState.sort == option) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                },
                                onClick = {
                                    onSortSelect(option)
                                    sortMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Chips
        item(key = "category_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filterState.selectedCategory == null,
                    onClick = { onCategorySelect(null) },
                    label = { Text("الكل (${allProducts.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
                ProductCategory.entries.forEach { cat ->
                    val count = allProducts.count { it.resolvedCategory() == cat }
                    FilterChip(
                        selected = filterState.selectedCategory == cat,
                        onClick = {
                            onCategorySelect(if (filterState.selectedCategory == cat) null else cat)
                        },
                        label = { Text(if (count > 0) "${cat.arabicLabel} ($count)" else cat.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
        }

        // Availability Segmented Filter Chips
        if (allProducts.isNotEmpty()) {
            item(key = "availability_chips") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvailabilityFilter.entries.forEach { mode ->
                        FilterChip(
                            selected = filterState.availability == mode,
                            onClick = { onAvailabilitySelect(mode) },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            }
        }

        // Content States
        when (productsState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "جارٍ تحميل أصناف أبو غالي…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Inventory2,
                        title = "تعذّر تحميل الأصناف",
                        subtitle = productsState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (allProducts.isEmpty()) {
                    item(key = "empty_catalog") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Storefront,
                            title = "ابدأ قائمة أبو غالي الآن",
                            subtitle = "يمكنك تحميل قائمة لحوم أبو غالي المصنعة الجاهزة بـ 14 صنفاً وتعديل أسعارها فوراً، أو إضافة أصنافك يدوياً.",
                            primaryActionLabel = if (isBusy) "جارٍ التحميل…" else stringResource(R.string.load_starter_catalog),
                            onPrimaryAction = { if (!isBusy) onSeedStarter() },
                            secondaryActionLabel = stringResource(R.string.add_product),
                            onSecondaryAction = onAddProductClick,
                        )
                    }
                } else if (filteredProducts.isEmpty()) {
                    item(key = "empty_filtered") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Search,
                            title = "لا توجد أصناف مطابقة",
                            subtitle = "جرّب تغيير كلمة البحث أو إزالة الفلاتر لعرض جميع الأصناف.",
                            primaryActionLabel = "إعادة عرض الكل",
                            onPrimaryAction = onClearFilters,
                        )
                    }
                } else {
                    items(
                        items = filteredProducts,
                        key = { it.id },
                    ) { product ->
                        ProductCard(
                            product = product,
                            currency = currency,
                            onEditClick = { onEditProductClick(product) },
                            onQuickPriceClick = { onQuickPriceClick(product) },
                            onDecrementPrice = {
                                val next = (product.price - 5.0).coerceAtLeast(1.0)
                                onStepPrice(product, next)
                            },
                            onIncrementPrice = {
                                val next = (product.price + 5.0).coerceAtMost(100000.0)
                                onStepPrice(product, next)
                            },
                            onToggleAvailability = { onToggleAvailability(product, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    currency: String,
    onEditClick: () -> Unit,
    onQuickPriceClick: () -> Unit,
    onDecrementPrice: () -> Unit,
    onIncrementPrice: () -> Unit,
    onToggleAvailability: (Boolean) -> Unit,
) {
    val category = product.resolvedCategory()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (product.available) 1.dp else 0.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (product.available) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("product_card_${product.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                BundledImage(
                    resId = category.thumbnailRes,
                    contentDescription = category.arabicLabel,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onEditClick),
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = category.arabicLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (!product.sku.isNullOrBlank()) {
                            Text(
                                text = product.sku,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (product.available) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "لكل ${product.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (product.wholesalePrice != null) {
                            Text(
                                text = "• جملة ${formatPriceWithCurrency(product.wholesalePrice, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    if (!product.notes.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = product.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Price Control Bar + Edit + Availability Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Quick Price Pill + Stepper
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDecrementPrice,
                            modifier = Modifier.testTag("step_down_${product.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "إنقاص السعر 5",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onQuickPriceClick)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("quick_price_tap_${product.id}"),
                        ) {
                            Text(
                                text = formatPriceWithCurrency(product.price, currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PriceChange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "تعديل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = onIncrementPrice,
                            modifier = Modifier.testTag("step_up_${product.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "زيادة السعر 5",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("edit_item_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit_product),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Switch(
                        checked = product.available,
                        onCheckedChange = onToggleAvailability,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.colorScheme.tertiary,
                        ),
                    )
                }
            }
        }
    }
}
