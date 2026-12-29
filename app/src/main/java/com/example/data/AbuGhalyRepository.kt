package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

data class ProductInput(
    val name: String,
    val category: ProductCategory,
    val unit: String,
    val price: Double,
    val wholesalePrice: Double? = null,
    val sku: String? = null,
    val notes: String? = null,
    val available: Boolean = true,
)

data class BulkPriceUpdateItem(
    val product: Product,
    val newPrice: Double,
)

class AbuGhalyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun productsRef(uid: String) =
        db.collection("users").document(uid).collection("products")

    private fun historyRef(uid: String) =
        db.collection("users").document(uid).collection("priceHistory")

    private fun preferencesRef(uid: String) =
        db.collection("users").document(uid).collection("settings").document("preferences")

    fun observeProducts(userId: String): Flow<List<Product>> = flow {
        val path = "users/$userId/products"
        emitAll(
            productsRef(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Product::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePriceHistory(userId: String): Flow<List<PriceHistoryEntry>> = flow {
        val path = "users/$userId/priceHistory"
        emitAll(
            historyRef(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(150)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PriceHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePreferences(userId: String): Flow<ShopPreferences> = flow {
        val path = "users/$userId/settings/preferences"
        emitAll(
            preferencesRef(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ShopPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: ShopPreferences(userId = userId)
                    } else {
                        ShopPreferences(userId = userId)
                    }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addProduct(input: ProductInput): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products"
        return try {
            val uid = requireUserId()
            val cleanName = input.name.trim()
            val cleanUnit = input.unit.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "اسم الصنف مطلوب (بحد أقصى 80 حرفاً)" }
            require(cleanUnit.isNotEmpty() && cleanUnit.length <= 30) { "وحدة القياس مطلوبة (بحد أقصى 30 حرفاً)" }
            val cleanPrice = roundCurrency(input.price)
            require(cleanPrice > 0.0 && cleanPrice <= 100000.0) { "السعر يجب أن يكون أكبر من 0" }
            val cleanWholesale = input.wholesalePrice?.let { roundCurrency(it) }
            if (cleanWholesale != null) {
                require(cleanWholesale > 0.0 && cleanWholesale <= 100000.0) { "سعر الجملة غير صالح" }
            }
            val cleanSku = input.sku?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
            val cleanNotes = input.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)

            val prodDoc = productsRef(uid).document()
            val histDoc = historyRef(uid).document()
            docPath = prodDoc.path

            val prodPayload = buildMap<String, Any> {
                put("userId", uid)
                put("name", cleanName)
                put("category", input.category.name)
                put("unit", cleanUnit)
                put("price", cleanPrice)
                put("available", input.available)
                cleanWholesale?.let { put("wholesalePrice", it) }
                cleanSku?.let { put("sku", it) }
                cleanNotes?.let { put("notes", it) }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val histPayload = mapOf(
                "userId" to uid,
                "productId" to prodDoc.id,
                "productName" to cleanName,
                "oldPrice" to 0.0,
                "newPrice" to cleanPrice,
                "changeType" to PriceChangeType.INITIAL.name,
                "note" to "إضافة صنف جديد",
                "createdAt" to FieldValue.serverTimestamp(),
            )

            db.batch()
                .set(prodDoc, prodPayload)
                .set(histDoc, histPayload)
                .commit()
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProduct(existing: Product, input: ProductInput): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/${existing.id}"
        return try {
            val uid = requireUserId()
            require(existing.id.isNotBlank()) { "معرّف الصنف مفقود" }
            val cleanName = input.name.trim()
            val cleanUnit = input.unit.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "اسم الصنف مطلوب (بحد أقصى 80 حرفاً)" }
            require(cleanUnit.isNotEmpty() && cleanUnit.length <= 30) { "وحدة القياس مطلوبة (بحد أقصى 30 حرفاً)" }
            val cleanPrice = roundCurrency(input.price)
            require(cleanPrice > 0.0 && cleanPrice <= 100000.0) { "السعر يجب أن يكون أكبر من 0" }
            val cleanWholesale = input.wholesalePrice?.let { roundCurrency(it) }
            if (cleanWholesale != null) {
                require(cleanWholesale > 0.0 && cleanWholesale <= 100000.0) { "سعر الجملة غير صالح" }
            }
            val cleanSku = input.sku?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
            val cleanNotes = input.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)

            val prodDoc = productsRef(uid).document(existing.id)
            docPath = prodDoc.path

            val updatePayload = mutableMapOf<String, Any>(
                "name" to cleanName,
                "category" to input.category.name,
                "unit" to cleanUnit,
                "price" to cleanPrice,
                "available" to input.available,
                "wholesalePrice" to (cleanWholesale ?: FieldValue.delete()),
                "sku" to (cleanSku ?: FieldValue.delete()),
                "notes" to (cleanNotes ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.update(prodDoc, updatePayload)

            if (kotlin.math.abs(cleanPrice - existing.price) >= 0.01) {
                val histDoc = historyRef(uid).document()
                batch.set(
                    histDoc,
                    mapOf(
                        "userId" to uid,
                        "productId" to existing.id,
                        "productName" to cleanName,
                        "oldPrice" to existing.price,
                        "newPrice" to cleanPrice,
                        "changeType" to PriceChangeType.MANUAL.name,
                        "note" to "تعديل من صفحة الصنف",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePriceQuick(
        product: Product,
        newPrice: Double,
        note: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "معرّف الصنف مفقود" }
            val cleanPrice = roundCurrency(newPrice)
            require(cleanPrice > 0.0 && cleanPrice <= 100000.0) { "السعر يجب أن يكون أكبر من 0" }
            if (kotlin.math.abs(cleanPrice - product.price) < 0.01) {
                return Result.success(Unit)
            }

            val prodDoc = productsRef(uid).document(product.id)
            val histDoc = historyRef(uid).document()
            docPath = prodDoc.path

            val histPayload = buildMap<String, Any> {
                put("userId", uid)
                put("productId", product.id)
                put("productName", product.name)
                put("oldPrice", product.price)
                put("newPrice", cleanPrice)
                put("changeType", PriceChangeType.MANUAL.name)
                note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("note", it) }
                put("createdAt", FieldValue.serverTimestamp())
            }

            db.batch()
                .update(
                    prodDoc,
                    mapOf(
                        "price" to cleanPrice,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .set(histDoc, histPayload)
                .commit()
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(product: Product, available: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "معرّف الصنف مفقود" }
            val prodDoc = productsRef(uid).document(product.id)
            docPath = prodDoc.path
            prodDoc.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products/$productId"
        return try {
            val uid = requireUserId()
            require(productId.isNotBlank()) { "معرّف الصنف مفقود" }
            val prodDoc = productsRef(uid).document(productId)
            docPath = prodDoc.path
            prodDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyBulkPriceUpdate(
        updates: List<BulkPriceUpdateItem>,
        changeType: PriceChangeType,
        note: String,
    ): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products"
        return try {
            val uid = requireUserId()
            val validUpdates = updates.mapNotNull { item ->
                val cleanNew = roundCurrency(item.newPrice)
                if (item.product.id.isNotBlank() &&
                    cleanNew > 0.0 &&
                    cleanNew <= 100000.0 &&
                    kotlin.math.abs(cleanNew - item.product.price) >= 0.01
                ) {
                    item.copy(newPrice = cleanNew)
                } else {
                    null
                }
            }
            if (validUpdates.isEmpty()) return Result.success(0)

            val cleanNote = note.trim().take(200)
            // Chunk at 200 items (400 writes) to stay safely under Firestore's 500-op batch limit
            validUpdates.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val prodDoc = productsRef(uid).document(item.product.id)
                    val histDoc = historyRef(uid).document()
                    docPath = prodDoc.path
                    batch.update(
                        prodDoc,
                        mapOf(
                            "price" to item.newPrice,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    val histPayload = buildMap<String, Any> {
                        put("userId", uid)
                        put("productId", item.product.id)
                        put("productName", item.product.name)
                        put("oldPrice", item.product.price)
                        put("newPrice", item.newPrice)
                        put("changeType", changeType.name)
                        if (cleanNote.isNotEmpty()) put("note", cleanNote)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    batch.set(histDoc, histPayload)
                }
                batch.commit().await()
            }

            Result.success(validUpdates.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Int> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/products"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/products"
            val batch = db.batch()
            StarterCatalog.items.forEach { spec ->
                val prodDoc = productsRef(uid).document()
                val histDoc = historyRef(uid).document()
                val prodPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", spec.name)
                    put("category", spec.category.name)
                    put("unit", spec.unit)
                    put("price", spec.price)
                    spec.wholesalePrice?.let { put("wholesalePrice", it) }
                    put("sku", spec.sku)
                    put("notes", spec.notes)
                    put("available", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                val histPayload = mapOf(
                    "userId" to uid,
                    "productId" to prodDoc.id,
                    "productName" to spec.name,
                    "oldPrice" to 0.0,
                    "newPrice" to spec.price,
                    "changeType" to PriceChangeType.INITIAL.name,
                    "note" to "تحميل القائمة الأساسية",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
                batch.set(prodDoc, prodPayload)
                batch.set(histDoc, histPayload)
            }
            batch.commit().await()
            Result.success(StarterCatalog.items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHistoryEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/priceHistory/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank())
            val docRef = historyRef(uid).document(entryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(
        shopName: String,
        currency: String,
        phone: String?,
        darkTheme: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/preferences"
        return try {
            val uid = requireUserId()
            val cleanShop = shopName.trim().ifEmpty { "أبو غالي للحوم المصنعة" }.take(80)
            val cleanCurrency = currency.trim().ifEmpty { "ج.م" }.take(15)
            val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(30)
            val docRef = preferencesRef(uid)
            docPath = docRef.path

            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "shopName" to cleanShop,
                    "currency" to cleanCurrency,
                    "phone" to (cleanPhone ?: FieldValue.delete()),
                    "darkTheme" to darkTheme,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("shopName", cleanShop)
                    put("currency", cleanCurrency)
                    cleanPhone?.let { put("phone", it) }
                    put("darkTheme", darkTheme)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun roundCurrency(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0
}
