package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.plannerDataStore: DataStore<Preferences> by preferencesDataStore(name = "kalathi_planner")

data class SavedPlannerState(
    val budgetEur: Double = 65.0,
    val peopleCount: Int = 2,
    val daysCount: Int = 7,
    val batchCookMode: Boolean = false,
    val selectedGoalIds: Set<String> = setOf(DietaryGoal.MEDITERRANEAN.id),
    val customNotes: String = "",
    val checkedProductIds: Set<String> = emptySet(),
    val pantryOwnedProductIds: Set<String> = emptySet(),
    val cookedMealKeys: Set<String> = emptySet(),
    val languageMode: LanguageMode = LanguageMode.BILINGUAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val storeProfile: StoreProfile = StoreProfile.DEFAULT,
    val favoriteMeals: List<FavoriteMeal> = emptyList(),
    val planHistory: List<WeeklyMealPlanResult> = emptyList(),
    val customPrices: Map<String, Double> = emptyMap(),
    val customProducts: List<SupermarketProduct> = emptyList(),
    val lastPlan: WeeklyMealPlanResult? = null
)

class PlannerPreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val planAdapter = moshi.adapter(WeeklyMealPlanResult::class.java)
    private val historyAdapter = moshi.adapter<List<WeeklyMealPlanResult>>(
        Types.newParameterizedType(List::class.java, WeeklyMealPlanResult::class.java)
    )
    private val favoritesAdapter = moshi.adapter<List<FavoriteMeal>>(
        Types.newParameterizedType(List::class.java, FavoriteMeal::class.java)
    )
    private val customProductsAdapter = moshi.adapter<List<SupermarketProduct>>(
        Types.newParameterizedType(List::class.java, SupermarketProduct::class.java)
    )
    private val customPricesAdapter = moshi.adapter<Map<String, Double>>(
        Types.newParameterizedType(Map::class.java, String::class.java, java.lang.Double::class.java)
    )

    private object Keys {
        val BUDGET_EUR = doublePreferencesKey("budget_eur")
        val PEOPLE_COUNT = intPreferencesKey("people_count")
        val DAYS_COUNT = intPreferencesKey("days_count")
        val BATCH_COOK_MODE = booleanPreferencesKey("batch_cook_mode")
        val GOAL_IDS = stringSetPreferencesKey("goal_ids")
        val CUSTOM_NOTES = stringPreferencesKey("custom_notes")
        val CHECKED_PRODUCT_IDS = stringSetPreferencesKey("checked_product_ids")
        val PANTRY_OWNED_IDS = stringSetPreferencesKey("pantry_owned_ids")
        val COOKED_MEAL_KEYS = stringSetPreferencesKey("cooked_meal_keys")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STORE_PROFILE = stringPreferencesKey("store_profile")
        val FAVORITE_MEALS_JSON = stringPreferencesKey("favorite_meals_json")
        val PLAN_HISTORY_JSON = stringPreferencesKey("plan_history_json")
        val CUSTOM_PRICES_JSON = stringPreferencesKey("custom_prices_json")
        val CUSTOM_PRODUCTS_JSON = stringPreferencesKey("custom_products_json")
        val LAST_PLAN_JSON = stringPreferencesKey("last_plan_json")
    }

    val savedStateFlow: Flow<SavedPlannerState> = context.plannerDataStore.data.map { prefs ->
        val parsedPlan = prefs[Keys.LAST_PLAN_JSON]?.takeIf { it.isNotBlank() }?.let {
            runCatching { planAdapter.fromJson(it) }.getOrNull()
        }
        val parsedHistory = prefs[Keys.PLAN_HISTORY_JSON]?.takeIf { it.isNotBlank() }?.let {
            runCatching { historyAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()
        val parsedFavorites = prefs[Keys.FAVORITE_MEALS_JSON]?.takeIf { it.isNotBlank() }?.let {
            runCatching { favoritesAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()
        val parsedCustomProducts = prefs[Keys.CUSTOM_PRODUCTS_JSON]?.takeIf { it.isNotBlank() }?.let {
            runCatching { customProductsAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()
        val parsedCustomPrices = prefs[Keys.CUSTOM_PRICES_JSON]?.takeIf { it.isNotBlank() }?.let {
            runCatching { customPricesAdapter.fromJson(it) }.getOrNull()
        }.orEmpty()

        val languageMode = prefs[Keys.LANGUAGE_MODE]?.let { name ->
            LanguageMode.entries.find { it.name == name }
        } ?: LanguageMode.BILINGUAL

        val themeMode = prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.find { it.name == name }
        } ?: ThemeMode.SYSTEM

        val storeProfile = prefs[Keys.STORE_PROFILE]?.let { name ->
            StoreProfile.entries.find { it.name == name }
        } ?: StoreProfile.DEFAULT

        SavedPlannerState(
            budgetEur = prefs[Keys.BUDGET_EUR] ?: 65.0,
            peopleCount = prefs[Keys.PEOPLE_COUNT] ?: 2,
            daysCount = prefs[Keys.DAYS_COUNT] ?: 7,
            batchCookMode = prefs[Keys.BATCH_COOK_MODE] ?: false,
            selectedGoalIds = prefs[Keys.GOAL_IDS] ?: setOf(DietaryGoal.MEDITERRANEAN.id),
            customNotes = prefs[Keys.CUSTOM_NOTES] ?: "",
            checkedProductIds = prefs[Keys.CHECKED_PRODUCT_IDS] ?: emptySet(),
            pantryOwnedProductIds = prefs[Keys.PANTRY_OWNED_IDS] ?: emptySet(),
            cookedMealKeys = prefs[Keys.COOKED_MEAL_KEYS] ?: emptySet(),
            languageMode = languageMode,
            themeMode = themeMode,
            storeProfile = storeProfile,
            favoriteMeals = parsedFavorites,
            planHistory = parsedHistory,
            customPrices = parsedCustomPrices,
            customProducts = parsedCustomProducts,
            lastPlan = parsedPlan
        )
    }

    suspend fun saveRequestAndPlan(request: PlannerRequest, plan: WeeklyMealPlanResult, history: List<WeeklyMealPlanResult>) {
        val json = planAdapter.toJson(plan)
        val historyJson = historyAdapter.toJson(history.take(10))
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.BUDGET_EUR] = request.budgetEur
            prefs[Keys.PEOPLE_COUNT] = request.peopleCount
            prefs[Keys.DAYS_COUNT] = request.daysCount
            prefs[Keys.BATCH_COOK_MODE] = request.batchCookMode
            prefs[Keys.GOAL_IDS] = request.dietaryGoals.map { it.id }.toSet()
            prefs[Keys.CUSTOM_NOTES] = request.customNotes
            prefs[Keys.CHECKED_PRODUCT_IDS] = emptySet()
            prefs[Keys.COOKED_MEAL_KEYS] = emptySet()
            prefs[Keys.LAST_PLAN_JSON] = json
            prefs[Keys.PLAN_HISTORY_JSON] = historyJson
        }
    }

    suspend fun setCheckedProducts(ids: Set<String>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.CHECKED_PRODUCT_IDS] = ids
        }
    }

    suspend fun setPantryOwnedProducts(ids: Set<String>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.PANTRY_OWNED_IDS] = ids
        }
    }

    suspend fun setCookedMealKeys(keys: Set<String>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.COOKED_MEAL_KEYS] = keys
        }
    }

    suspend fun saveFavoriteMeals(favorites: List<FavoriteMeal>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.FAVORITE_MEALS_JSON] = favoritesAdapter.toJson(favorites)
        }
    }

    suspend fun savePlanHistory(history: List<WeeklyMealPlanResult>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.PLAN_HISTORY_JSON] = historyAdapter.toJson(history.take(10))
        }
    }

    suspend fun saveCustomPrices(prices: Map<String, Double>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRICES_JSON] = customPricesAdapter.toJson(prices)
        }
    }

    suspend fun saveCustomProducts(products: List<SupermarketProduct>) {
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_PRODUCTS_JSON] = customProductsAdapter.toJson(products)
        }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.plannerDataStore.edit { prefs -> prefs[Keys.LANGUAGE_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.plannerDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStoreProfile(profile: StoreProfile) {
        context.plannerDataStore.edit { prefs -> prefs[Keys.STORE_PROFILE] = profile.name }
    }

    suspend fun updateSavedPlan(plan: WeeklyMealPlanResult, history: List<WeeklyMealPlanResult>? = null) {
        val json = planAdapter.toJson(plan)
        context.plannerDataStore.edit { prefs ->
            prefs[Keys.LAST_PLAN_JSON] = json
            if (history != null) {
                prefs[Keys.PLAN_HISTORY_JSON] = historyAdapter.toJson(history.take(10))
            }
        }
    }

    suspend fun clearSavedPlan() {
        context.plannerDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_PLAN_JSON)
            prefs[Keys.CHECKED_PRODUCT_IDS] = emptySet()
            prefs[Keys.COOKED_MEAL_KEYS] = emptySet()
        }
    }
}
