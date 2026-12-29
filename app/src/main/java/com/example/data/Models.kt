package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(
    val arabicLabel: String,
    @param:DrawableRes val thumbnailRes: Int,
) {
    BURGER_KOFTA("برجر وكفتة", R.drawable.img_cat_burgers_1798509368299),
    SAUSAGE("سجق وممبار", R.drawable.img_cat_sausages_1798509367671),
    COLD_CUTS("لانشون وبسطرمة", R.drawable.img_cat_coldcuts_1798509367024),
    SMOKED("مدخنات", R.drawable.img_cat_coldcuts_1798509367024),
    READY_TO_COOK("جاهز للطهي", R.drawable.img_cat_burgers_1798509368299),
    OTHER("أصناف أخرى", R.drawable.img_cat_sausages_1798509367671);

    companion object {
        fun fromNameSafe(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class PriceChangeType(val arabicLabel: String) {
    MANUAL("تعديل يدوي"),
    BULK_PERCENT("تعديل نسبة جماعي"),
    BULK_FIXED("تعديل مبلغ جماعي"),
    INITIAL("إضافة أولية");

    companion object {
        fun fromNameSafe(raw: String?): PriceChangeType =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ProductCategory.OTHER.name,
    val unit: String = "كيلو",
    val price: Double = 0.0,
    val wholesalePrice: Double? = null,
    val sku: String? = null,
    val notes: String? = null,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedCategory(): ProductCategory = ProductCategory.fromNameSafe(category)
}

@Keep
@IgnoreExtraProperties
data class PriceHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val oldPrice: Double = 0.0,
    val newPrice: Double = 0.0,
    val changeType: String = PriceChangeType.MANUAL.name,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun resolvedType(): PriceChangeType = PriceChangeType.fromNameSafe(changeType)
    val delta: Double get() = newPrice - oldPrice
    val percentChange: Double? get() = if (oldPrice > 0.0) ((newPrice - oldPrice) / oldPrice) * 100.0 else null
}

@Keep
@IgnoreExtraProperties
data class ShopPreferences(
    val userId: String = "",
    val shopName: String = "أبو غالي للحوم المصنعة",
    val currency: String = "ج.م",
    val phone: String? = null,
    val darkTheme: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class StarterProductSpec(
    val name: String,
    val category: ProductCategory,
    val unit: String,
    val price: Double,
    val wholesalePrice: Double?,
    val sku: String,
    val notes: String,
)

object StarterCatalog {
    val defaultUnits = listOf("كيلو", "نصف كيلو", "ربع كيلو", "عبوة", "قطعة", "طبق")

    val items = listOf(
        StarterProductSpec("سجق بلدي مخصوص", ProductCategory.SAUSAGE, "كيلو", 380.0, 355.0, "AG-101", "تتبيلة أبو غالي الأصلية بالثوم والبهارات"),
        StarterProductSpec("هوت دوج بقري", ProductCategory.SAUSAGE, "كيلو", 310.0, 285.0, "AG-102", "طازج ومدخن خفيف للأطفال والعائلة"),
        StarterProductSpec("ممبار محشي جاهز", ProductCategory.SAUSAGE, "كيلو", 290.0, 265.0, "AG-103", "خلطة أرز وخضرة طازجة جاهز للسلق والتحمير"),
        StarterProductSpec("برجر بقري فاخر", ProductCategory.BURGER_KOFTA, "كيلو", 360.0, 335.0, "AG-201", "قطع سميكة صافي لحم بقري 100%"),
        StarterProductSpec("كفتة سيخ متبلة", ProductCategory.BURGER_KOFTA, "كيلو", 390.0, 360.0, "AG-202", "جاهزة للشوي على الفحم أو الفرن"),
        StarterProductSpec("كفتة رز بيتي", ProductCategory.BURGER_KOFTA, "كيلو", 260.0, 240.0, "AG-203", "مفرومة ناعمة بالأعشاب الطازجة"),
        StarterProductSpec("بسطرمة بقري بلدي", ProductCategory.COLD_CUTS, "كيلو", 690.0, 645.0, "AG-301", "شرائح رفيعة بتتبيلة الحلبة الطبيعية"),
        StarterProductSpec("لانشون بقري سادة", ProductCategory.COLD_CUTS, "كيلو", 270.0, 245.0, "AG-302", "خالي من الألوان الصناعية"),
        StarterProductSpec("لانشون بقري بالزيتون", ProductCategory.COLD_CUTS, "كيلو", 295.0, 270.0, "AG-303", "مع قطع زيتون أخضر فاخر"),
        StarterProductSpec("رومي مدخن", ProductCategory.SMOKED, "كيلو", 460.0, 425.0, "AG-401", "مدخن طبيعياً على خشب الزان"),
        StarterProductSpec("سلامي بقري مدخن", ProductCategory.SMOKED, "كيلو", 520.0, 480.0, "AG-402", "نكهة غنية مثالي للسندوتشات والبيتزا"),
        StarterProductSpec("روست بيف بارد", ProductCategory.SMOKED, "كيلو", 610.0, 565.0, "AG-403", "شرائح طرية متبلة بالفلفل الأسود"),
        StarterProductSpec("حواوشي بلدي جاهز", ProductCategory.READY_TO_COOK, "كيلو", 280.0, 255.0, "AG-501", "لحم متبل جاهز للحشو أو التسوية"),
        StarterProductSpec("كبيبة شامي", ProductCategory.READY_TO_COOK, "طبق", 185.0, 165.0, "AG-502", "طبق 12 قطعة محشوة لحم معصج"),
    )
}
