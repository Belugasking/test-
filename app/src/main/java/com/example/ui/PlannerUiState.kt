package com.example.ui

import com.example.data.CatalogSortOption
import com.example.data.DayMealPlan
import com.example.data.DietaryGoal
import com.example.data.FavoriteMeal
import com.example.data.LanguageMode
import com.example.data.PlannedMeal
import com.example.data.StoreProfile
import com.example.data.SupermarketProduct
import com.example.data.ThemeMode
import com.example.data.WeeklyMealPlanResult

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Loading(val charsReceived: Int = 0, val usingFallback: Boolean = false) : GenerationUiState
    data class Success(val plan: WeeklyMealPlanResult) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface PendingUndoAction {
    data class RestoreCheckedItems(val previousCheckedIds: Set<String>) : PendingUndoAction
    data class RestoreRemovedBasketProduct(
        val previousPlan: WeeklyMealPlanResult,
        val productId: String,
        val wasChecked: Boolean,
        val productName: String
    ) : PendingUndoAction
}

data class PlannerScreenUiState(
    val budgetInput: String = "65",
    val peopleCount: Int = 2,
    val daysCount: Int = 7,
    val batchCookMode: Boolean = false,
    val selectedGoals: Set<DietaryGoal> = setOf(DietaryGoal.MEDITERRANEAN),
    val customNotes: String = "",
    val isSetupExpanded: Boolean = true,
    val selectedDayIndex: Int = -1,
    val activePlan: WeeklyMealPlanResult? = null,
    val isGenerating: Boolean = false,
    val swappingMealKey: String? = null,
    val streamCharsReceived: Int = 0,
    val usingFallbackModel: Boolean = false,
    val errorMessage: String? = null,
    val checkedProductIds: Set<String> = emptySet(),
    val pantryOwnedProductIds: Set<String> = emptySet(),
    val cookedMealKeys: Set<String> = emptySet(),
    val expandedMealKeys: Set<String> = emptySet(),
    val favoriteMeals: List<FavoriteMeal> = emptyList(),
    val planHistory: List<WeeklyMealPlanResult> = emptyList(),
    val customPrices: Map<String, Double> = emptyMap(),
    val customProducts: List<SupermarketProduct> = emptyList(),
    val baseCatalog: List<SupermarketProduct> = emptyList(),
    val catalog: List<SupermarketProduct> = emptyList(),
    val catalogSearchQuery: String = "",
    val selectedCatalogCategory: String? = null,
    val selectedCatalogDietTag: String? = null,
    val catalogSort: CatalogSortOption = CatalogSortOption.CATEGORY,
    val showOnlyInBasket: Boolean = false,
    val showOnlyPantry: Boolean = false,
    val storeModeEnabled: Boolean = false,
    val showCategoryBreakdown: Boolean = true,
    val languageMode: LanguageMode = LanguageMode.BILINGUAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val storeProfile: StoreProfile = StoreProfile.DEFAULT,
    val selectedProductDetail: SupermarketProduct? = null,
    val showAddCustomProductDialog: Boolean = false,
    val showAddBasketItemDialog: Boolean = false,
    val showHistoryDialog: Boolean = false,
    val showFavoritesDialog: Boolean = false,
    val selectedDayBreakdownIndex: Int? = null,
    val selectedLeftoverMeal: Pair<Int, PlannedMeal>? = null,
    val snackbarMessage: String? = null,
    val pendingUndoAction: PendingUndoAction? = null
) {
    val generationState: GenerationUiState
        get() = when {
            isGenerating -> GenerationUiState.Loading(streamCharsReceived, usingFallbackModel)
            activePlan != null && errorMessage == null -> GenerationUiState.Success(activePlan)
            activePlan == null && errorMessage != null -> GenerationUiState.Error(errorMessage)
            activePlan != null -> GenerationUiState.Success(activePlan)
            else -> GenerationUiState.Idle
        }

    val budgetValidationError: String?
        get() {
            val parsed = budgetInput.toDoubleOrNull()
            return when {
                budgetInput.isBlank() -> "Enter a weekly budget in Euros"
                parsed == null -> "Enter a valid Euro amount"
                parsed < 15.0 -> "Minimum weekly budget is €15"
                parsed > 2000.0 -> "Maximum weekly budget is €2,000"
                else -> null
            }
        }
}

fun mealKey(dayIndex: Int, mealIndex: Int): String = "${dayIndex}_${mealIndex}"

fun displayPrimaryMealTitle(meal: PlannedMeal, mode: LanguageMode): String = when (mode) {
    LanguageMode.BILINGUAL, LanguageMode.GREEK -> meal.titleEl
    LanguageMode.ENGLISH -> meal.titleEn.ifBlank { meal.titleEl }
}

fun displaySecondaryMealTitle(meal: PlannedMeal, mode: LanguageMode): String? = when (mode) {
    LanguageMode.BILINGUAL -> meal.titleEn.takeIf { it.isNotBlank() && it != meal.titleEl }
    LanguageMode.GREEK, LanguageMode.ENGLISH -> null
}

fun displayPrimaryProductName(product: SupermarketProduct, mode: LanguageMode): String = when (mode) {
    LanguageMode.BILINGUAL, LanguageMode.GREEK -> product.nameEl
    LanguageMode.ENGLISH -> product.nameEn.ifBlank { product.nameEl }
}

fun displayDayTitle(day: DayMealPlan, mode: LanguageMode): String = when (mode) {
    LanguageMode.BILINGUAL -> "${day.dayNameEl} • ${day.dayNameEn}"
    LanguageMode.GREEK -> day.dayNameEl
    LanguageMode.ENGLISH -> day.dayNameEn.ifBlank { day.dayNameEl }
}

fun displayCategoryPrimary(categoryEl: String, categoryEn: String, mode: LanguageMode): String = when (mode) {
    LanguageMode.BILINGUAL, LanguageMode.GREEK -> categoryEl
    LanguageMode.ENGLISH -> categoryEn.ifBlank { categoryEl }
}
