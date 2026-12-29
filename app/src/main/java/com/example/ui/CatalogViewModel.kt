package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AbuGhalyRepository
import com.example.data.BulkPriceUpdateItem
import com.example.data.PriceChangeType
import com.example.data.PriceHistoryEntry
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductInput
import com.example.data.ShopPreferences
import com.example.data.friendlyArabicError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToLong

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProductSortOption(val label: String) {
    UPDATED("الأحدث تعديلاً"),
    NAME("الاسم"),
    PRICE_ASC("الأقل سعراً"),
    PRICE_DESC("الأعلى سعراً"),
}

enum class AvailabilityFilter(val label: String) {
    ALL("الكل"),
    AVAILABLE("متوفر فقط"),
    UNAVAILABLE("غير متوفر"),
}

enum class BulkAdjustMode(val label: String) {
    PERCENT("نسبة مئوية %"),
    FIXED("مبلغ ثابت"),
}

enum class RoundingMode(val label: String) {
    NONE("بدون تقريب"),
    NEAREST_1("أقرب 1"),
    NEAREST_5("أقرب 5"),
    CEIL_5("رفع لـ 5"),
}

data class CatalogFilterState(
    val query: String = "",
    val selectedCategory: ProductCategory? = null,
    val availability: AvailabilityFilter = AvailabilityFilter.ALL,
    val sort: ProductSortOption = ProductSortOption.UPDATED,
)

class CatalogViewModel(
    private val repository: AbuGhalyRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId)
            .map<List<Product>, UiState<List<Product>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, "Error observing products", rootError)
                emit(UiState.Error(friendlyArabicError(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val historyState: StateFlow<UiState<List<PriceHistoryEntry>>> =
        repository.observePriceHistory(currentUserId)
            .map<List<PriceHistoryEntry>, UiState<List<PriceHistoryEntry>>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, "Error observing history", rootError)
                emit(UiState.Error(friendlyArabicError(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val preferencesState: StateFlow<ShopPreferences> =
        repository.observePreferences(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing preferences", fsError ?: error)
                emit(ShopPreferences(userId = currentUserId))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ShopPreferences(userId = currentUserId),
            )

    val filteredProducts: StateFlow<List<Product>> =
        combine(productsState, _filterState) { state, filter ->
            val list = (state as? UiState.Success)?.data ?: emptyList()
            val q = filter.query.trim()
            val filtered = list.filter { item ->
                val matchesCat = filter.selectedCategory == null || item.resolvedCategory() == filter.selectedCategory
                val matchesAvail = when (filter.availability) {
                    AvailabilityFilter.ALL -> true
                    AvailabilityFilter.AVAILABLE -> item.available
                    AvailabilityFilter.UNAVAILABLE -> !item.available
                }
                val matchesQuery = q.isEmpty() ||
                    item.name.contains(q, ignoreCase = true) ||
                    (item.sku?.contains(q, ignoreCase = true) == true) ||
                    (item.notes?.contains(q, ignoreCase = true) == true) ||
                    item.resolvedCategory().arabicLabel.contains(q, ignoreCase = true)
                matchesCat && matchesAvail && matchesQuery
            }
            when (filter.sort) {
                ProductSortOption.UPDATED -> filtered.sortedByDescending {
                    it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                }
                ProductSortOption.NAME -> filtered.sortedBy { it.name }
                ProductSortOption.PRICE_ASC -> filtered.sortedBy { it.price }
                ProductSortOption.PRICE_DESC -> filtered.sortedByDescending { it.price }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList(),
        )

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun selectCategory(category: ProductCategory?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun selectAvailability(filter: AvailabilityFilter) {
        _filterState.value = _filterState.value.copy(availability = filter)
    }

    fun selectSort(sort: ProductSortOption) {
        _filterState.value = _filterState.value.copy(sort = sort)
    }

    fun clearFilters() {
        _filterState.value = CatalogFilterState()
    }

    fun addProduct(input: ProductInput, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addProduct(input)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit("تمت إضافة الصنف «${input.name.trim()}» بنجاح")
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun updateProduct(existing: Product, input: ProductInput, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProduct(existing, input)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit("تم حفظ تعديلات «${input.name.trim()}»")
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun updatePriceQuick(product: Product, newPrice: Double, note: String? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updatePriceQuick(product, newPrice, note)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit("تم تحديث سعر «${product.name}»")
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun toggleAvailability(product: Product, available: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleAvailability(product, available)
            result.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun deleteProduct(product: Product, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteProduct(product.id)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit("تم حذف «${product.name}»")
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun applyBulkPriceUpdate(
        updates: List<BulkPriceUpdateItem>,
        mode: BulkAdjustMode,
        note: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val changeType = when (mode) {
                BulkAdjustMode.PERCENT -> PriceChangeType.BULK_PERCENT
                BulkAdjustMode.FIXED -> PriceChangeType.BULK_FIXED
            }
            val result = repository.applyBulkPriceUpdate(updates, changeType, note)
            _isBusy.value = false
            result.onSuccess { count ->
                if (count > 0) {
                    _messages.emit("تم تحديث أسعار $count صنف بنجاح")
                } else {
                    _messages.emit("لا توجد تغييرات سعرية لتطبيقها")
                }
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun seedStarterCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.seedStarterCatalog()
            _isBusy.value = false
            result.onSuccess { count ->
                _messages.emit("تمت إضافة $count صنف من قائمة أبو غالي")
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun deleteHistoryEntry(entry: PriceHistoryEntry) {
        viewModelScope.launch {
            val result = repository.deleteHistoryEntry(entry.id)
            result.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun savePreferences(shopName: String, currency: String, phone: String?, darkTheme: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePreferences(shopName, currency, phone, darkTheme)
            _isBusy.value = false
            result.onSuccess {
                _messages.emit("تم حفظ إعدادات المحل")
                onDone()
            }.onFailure {
                _messages.emit(friendlyArabicError(it))
            }
        }
    }

    fun toggleDarkTheme(darkTheme: Boolean) {
        val prefs = preferencesState.value
        savePreferences(prefs.shopName, prefs.currency, prefs.phone, darkTheme)
    }

    fun computeAdjustedPrice(
        currentPrice: Double,
        mode: BulkAdjustMode,
        amount: Double,
        isIncrease: Boolean,
        rounding: RoundingMode,
    ): Double {
        val signed = if (isIncrease) amount else -amount
        val raw = when (mode) {
            BulkAdjustMode.PERCENT -> currentPrice * (1.0 + signed / 100.0)
            BulkAdjustMode.FIXED -> currentPrice + signed
        }.coerceIn(0.5, 100000.0)
        return when (rounding) {
            RoundingMode.NONE -> (raw * 100.0).roundToLong() / 100.0
            RoundingMode.NEAREST_1 -> raw.roundToLong().toDouble().coerceAtLeast(1.0)
            RoundingMode.NEAREST_5 -> ((raw / 5.0).roundToLong() * 5.0).coerceAtLeast(5.0)
            RoundingMode.CEIL_5 -> (ceil(raw / 5.0) * 5.0).coerceAtLeast(5.0)
        }
    }

    private companion object {
        const val TAG = "CatalogVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
