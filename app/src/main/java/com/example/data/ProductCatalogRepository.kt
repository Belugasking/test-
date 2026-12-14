package com.example.data

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.InputStream
import java.text.Normalizer

class ProductCatalogRepository(private val context: Context? = null) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, SupermarketProduct::class.java)
    private val adapter = moshi.adapter<List<SupermarketProduct>>(listType)

    @Volatile
    private var cachedProducts: List<SupermarketProduct>? = null

    fun getProducts(): List<SupermarketProduct> {
        cachedProducts?.let { return it }
        val ctx = context ?: error("Context required to load asset catalog")
        val json = ctx.assets.open("greek_supermarket_products.json")
            .bufferedReader()
            .use { it.readText() }
        return parseProducts(json).also { cachedProducts = it }
    }

    fun parseProducts(json: String): List<SupermarketProduct> {
        return adapter.fromJson(json).orEmpty()
    }

    fun loadFromStream(inputStream: InputStream): List<SupermarketProduct> {
        val json = inputStream.bufferedReader().use { it.readText() }
        return parseProducts(json)
    }

    companion object {
        val CATEGORY_ORDER = listOf(
            "Κρέας & Ψάρι",
            "Γαλακτοκομικά & Αυγά",
            "Λαχανικά",
            "Φρούτα",
            "Ζυμαρικά & Όσπρια",
            "Παντοπωλείο & Έλαια",
            "Αρτοποιία & Πρωινό"
        )

        private val COMBINING_DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")

        fun normalizeForSearch(input: String): String {
            val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
            return COMBINING_DIACRITICS.replace(decomposed, "")
                .lowercase()
                .replace('ς', 'σ')
        }

        fun buildEffectiveCatalog(
            base: List<SupermarketProduct>,
            customProducts: List<SupermarketProduct>,
            customPrices: Map<String, Double>,
            storeProfile: StoreProfile
        ): List<SupermarketProduct> =
            base.map { p ->
                val storeAdjusted = MealPlanValidator.roundCents((p.priceEur * storeProfile.multiplier).coerceAtLeast(0.25))
                p.copy(priceEur = customPrices[p.id] ?: storeAdjusted, defaultPriceEur = p.priceEur, isCustom = false)
            } + customProducts.map { p ->
                p.copy(priceEur = customPrices[p.id] ?: p.priceEur, defaultPriceEur = p.defaultPriceEur ?: p.priceEur, isCustom = true)
            }

        fun createCustomProduct(
            id: String,
            nameEl: String,
            nameEn: String,
            categoryEl: String,
            categoryEn: String,
            packageSize: String,
            priceEur: Double,
            dietTags: List<String>
        ): SupermarketProduct {
            val cleanPrice = MealPlanValidator.roundCents(priceEur.coerceIn(0.10, 500.0))
            return SupermarketProduct(
                id = id,
                nameEl = nameEl.trim(),
                nameEn = nameEn.trim().ifBlank { nameEl.trim() },
                categoryEl = categoryEl,
                categoryEn = categoryEn,
                packageSize = packageSize.trim().ifBlank { "1 τεμ" },
                priceEur = cleanPrice,
                dietTags = dietTags,
                isCustom = true,
                defaultPriceEur = cleanPrice
            )
        }
    }
}
