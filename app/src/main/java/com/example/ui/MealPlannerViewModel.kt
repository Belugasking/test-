package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogSortOption
import com.example.data.DietaryGoal
import com.example.data.FavoriteMeal
import com.example.data.GeminiMealPlannerService
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.PlanTextExporter
import com.example.data.PlannedMeal
import com.example.data.PlannerPreferencesRepository
import com.example.data.PlannerRequest
import com.example.data.ProductCatalogRepository
import com.example.data.StoreProfile
import com.example.data.SupermarketProduct
import com.example.data.ThemeMode
import com.example.data.WeeklyMealPlanResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MealPlannerViewModel"

class MealPlannerViewModel(application: Application) : AndroidViewModel(application) {

    private val catalogRepository = ProductCatalogRepository(application)
    private val prefsRepository = PlannerPreferencesRepository(application)
    private val geminiService = GeminiMealPlannerService()

    private val _uiState = MutableStateFlow(PlannerScreenUiState())
    val uiState: StateFlow<PlannerScreenUiState> = _uiState.asStateFlow()

    private var hasUserEditedInputs = false
    private var generationJob: Job? = null

    init {
        val baseProducts = catalogRepository.getProducts()
        _uiState.update {
            it.copy(
                baseCatalog = baseProducts,
                catalog = ProductCatalogRepository.buildEffectiveCatalog(baseProducts, emptyList(), emptyMap(), StoreProfile.DEFAULT)
            )
        }
        viewModelScope.launch {
            val saved = prefsRepository.savedStateFlow.first()
            val goals = saved.selectedGoalIds
                .mapNotNull { id -> DietaryGoal.entries.find { it.id == id } }
                .toSet()
                .ifEmpty { setOf(DietaryGoal.MEDITERRANEAN) }
            _uiState.update { state ->
                val effective = ProductCatalogRepository.buildEffectiveCatalog(state.baseCatalog, saved.customProducts, saved.customPrices, saved.storeProfile)
                val common = state.copy(
                    checkedProductIds = saved.checkedProductIds, pantryOwnedProductIds = saved.pantryOwnedProductIds,
                    cookedMealKeys = saved.cookedMealKeys, favoriteMeals = saved.favoriteMeals, planHistory = saved.planHistory,
                    customPrices = saved.customPrices, customProducts = saved.customProducts,
                    languageMode = saved.languageMode, themeMode = saved.themeMode, storeProfile = saved.storeProfile,
                    catalog = effective
                )
                if (hasUserEditedInputs) common.copy(activePlan = state.activePlan ?: saved.lastPlan)
                else common.copy(
                    budgetInput = if (saved.budgetEur % 1.0 == 0.0) saved.budgetEur.toInt().toString() else MealPlanValidator.formatEur(saved.budgetEur),
                    peopleCount = saved.peopleCount.coerceIn(1, 8), daysCount = if (saved.daysCount == 5) 5 else 7,
                    batchCookMode = saved.batchCookMode, selectedGoals = goals, customNotes = saved.customNotes,
                    isSetupExpanded = saved.lastPlan == null, activePlan = saved.lastPlan
                )
            }
        }
    }

    private fun updateCatalogPricesAndSyncPlan(
        newCustomPrices: Map<String, Double>,
        newCustomProducts: List<SupermarketProduct>,
        newStoreProfile: StoreProfile
    ) {
        var repricedPlanToPersist: WeeklyMealPlanResult? = null
        var updatedHistoryToPersist: List<WeeklyMealPlanResult>? = null
        _uiState.update { state ->
            val updatedCatalog = ProductCatalogRepository.buildEffectiveCatalog(state.baseCatalog, newCustomProducts, newCustomPrices, newStoreProfile)
            val catalogById = updatedCatalog.associateBy { it.id }
            val syncedPlan = state.activePlan?.let { MealPlanValidator.repricePlan(it, catalogById, newStoreProfile.label) }
            val syncedHistory = if (syncedPlan != null) {
                (listOf(syncedPlan) + state.planHistory.filterNot { it.id == syncedPlan.id }).take(10)
            } else state.planHistory
            repricedPlanToPersist = syncedPlan
            updatedHistoryToPersist = if (syncedPlan != null) syncedHistory else null
            state.copy(
                customPrices = newCustomPrices, customProducts = newCustomProducts, storeProfile = newStoreProfile,
                catalog = updatedCatalog, activePlan = syncedPlan, planHistory = syncedHistory,
                selectedProductDetail = state.selectedProductDetail?.let { catalogById[it.id] }
            )
        }
        repricedPlanToPersist?.let { plan ->
            viewModelScope.launch { prefsRepository.updateSavedPlan(plan, updatedHistoryToPersist) }
        }
    }

    fun updateBudgetInput(value: String) {
        hasUserEditedInputs = true
        val cleaned = value.replace(",", ".").filter { it.isDigit() || it == '.' }
        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 7) {
            _uiState.update { it.copy(budgetInput = cleaned, errorMessage = null) }
        }
    }

    fun setBudgetPreset(amount: Int) {
        hasUserEditedInputs = true
        _uiState.update { it.copy(budgetInput = amount.toString(), errorMessage = null) }
    }

    fun incrementPeople() {
        hasUserEditedInputs = true
        _uiState.update { it.copy(peopleCount = (it.peopleCount + 1).coerceAtMost(8)) }
    }

    fun decrementPeople() {
        hasUserEditedInputs = true
        _uiState.update { it.copy(peopleCount = (it.peopleCount - 1).coerceAtLeast(1)) }
    }

    fun setDaysCount(days: Int) {
        hasUserEditedInputs = true
        _uiState.update { it.copy(daysCount = if (days == 5) 5 else 7) }
    }

    fun toggleBatchCookMode() {
        hasUserEditedInputs = true
        _uiState.update { it.copy(batchCookMode = !it.batchCookMode) }
    }

    fun toggleGoal(goal: DietaryGoal) {
        hasUserEditedInputs = true
        _uiState.update { state ->
            val updated = state.selectedGoals.toMutableSet()
            if (goal in updated) {
                if (updated.size > 1) updated.remove(goal)
            } else {
                if (goal == DietaryGoal.VEGAN) updated.remove(DietaryGoal.VEGETARIAN)
                else if (goal == DietaryGoal.VEGETARIAN) updated.remove(DietaryGoal.VEGAN)
                updated.add(goal)
            }
            state.copy(selectedGoals = updated)
        }
    }

    fun updateCustomNotes(notes: String) {
        hasUserEditedInputs = true
        _uiState.update { it.copy(customNotes = notes) }
    }

    fun clearCatalogFilters() = _uiState.update {
        it.copy(
            catalogSearchQuery = "",
            selectedCatalogCategory = null,
            selectedCatalogDietTag = null,
            showOnlyInBasket = false,
            showOnlyPantry = false
        )
    }

    fun toggleSetupExpanded() = _uiState.update { it.copy(isSetupExpanded = !it.isSetupExpanded) }
    fun selectDayIndex(index: Int) = _uiState.update { it.copy(selectedDayIndex = index) }
    fun updateCatalogSearch(query: String) = _uiState.update { it.copy(catalogSearchQuery = query) }
    fun selectCatalogCategory(cat: String?) = _uiState.update { it.copy(selectedCatalogCategory = cat) }
    fun selectCatalogDietTag(tag: String?) = _uiState.update { it.copy(selectedCatalogDietTag = tag) }
    fun setCatalogSort(sort: CatalogSortOption) = _uiState.update { it.copy(catalogSort = sort) }
    fun toggleShowOnlyInBasket() = _uiState.update { it.copy(showOnlyInBasket = !it.showOnlyInBasket) }
    fun toggleShowOnlyPantry() = _uiState.update { it.copy(showOnlyPantry = !it.showOnlyPantry) }
    fun toggleStoreMode() = _uiState.update { it.copy(storeModeEnabled = !it.storeModeEnabled) }
    fun toggleCategoryBreakdown() = _uiState.update { it.copy(showCategoryBreakdown = !it.showCategoryBreakdown) }
    fun openProductDetail(product: SupermarketProduct) = _uiState.update { it.copy(selectedProductDetail = product) }
    fun dismissProductDetail() = _uiState.update { it.copy(selectedProductDetail = null) }
    fun dismissError() = _uiState.update { it.copy(errorMessage = null) }
    fun setShowAddCustomProduct(show: Boolean) = _uiState.update { it.copy(showAddCustomProductDialog = show) }
    fun setShowAddBasketItem(show: Boolean) = _uiState.update { it.copy(showAddBasketItemDialog = show) }
    fun setShowHistoryDialog(show: Boolean) = _uiState.update { it.copy(showHistoryDialog = show) }
    fun setShowFavoritesDialog(show: Boolean) = _uiState.update { it.copy(showFavoritesDialog = show) }
    fun openDayBreakdown(dayIndex: Int?) = _uiState.update { it.copy(selectedDayBreakdownIndex = dayIndex) }
    fun openLeftoverExplorer(dayIndex: Int, meal: PlannedMeal) = _uiState.update { it.copy(selectedLeftoverMeal = dayIndex to meal) }
    fun dismissLeftoverExplorer() = _uiState.update { it.copy(selectedLeftoverMeal = null) }
    fun showMessage(msg: String) = _uiState.update { it.copy(snackbarMessage = msg, pendingUndoAction = null) }
    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null, pendingUndoAction = null) }

    fun toggleMealExpanded(key: String) {
        _uiState.update { state ->
            val updated = if (key in state.expandedMealKeys) state.expandedMealKeys - key else state.expandedMealKeys + key
            state.copy(expandedMealKeys = updated)
        }
    }

    fun toggleCookedMeal(key: String) {
        val updated = if (key in _uiState.value.cookedMealKeys) _uiState.value.cookedMealKeys - key else _uiState.value.cookedMealKeys + key
        _uiState.update { it.copy(cookedMealKeys = updated) }
        viewModelScope.launch { prefsRepository.setCookedMealKeys(updated) }
    }

    fun toggleFavoriteMeal(meal: PlannedMeal) {
        val current = _uiState.value.favoriteMeals
        val existing = current.find { it.meal.titleEl == meal.titleEl && it.meal.mealType == meal.mealType }
        val updated = if (existing != null) current.filterNot { it.id == existing.id }
        else listOf(FavoriteMeal(UUID.randomUUID().toString(), meal, System.currentTimeMillis())) + current
        val msg = if (existing != null) "Removed from Favorites" else "Saved '${meal.titleEl}' to Favorites"
        _uiState.update { it.copy(favoriteMeals = updated, snackbarMessage = msg, pendingUndoAction = null) }
        viewModelScope.launch { prefsRepository.saveFavoriteMeals(updated) }
    }

    fun removeFavoriteById(favId: String) {
        val updated = _uiState.value.favoriteMeals.filterNot { it.id == favId }
        _uiState.update { it.copy(favoriteMeals = updated) }
        viewModelScope.launch { prefsRepository.saveFavoriteMeals(updated) }
    }

    fun setLanguageMode(mode: LanguageMode) {
        _uiState.update { it.copy(languageMode = mode) }
        viewModelScope.launch { prefsRepository.setLanguageMode(mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setStoreProfile(profile: StoreProfile) {
        val s = _uiState.value
        updateCatalogPricesAndSyncPlan(s.customPrices, s.customProducts, profile)
        viewModelScope.launch { prefsRepository.setStoreProfile(profile) }
    }

    fun setCustomProductPrice(productId: String, newPriceEur: Double) {
        val s = _uiState.value
        val rounded = MealPlanValidator.roundCents(newPriceEur.coerceIn(0.10, 500.0))
        val updatedPrices = s.customPrices.toMutableMap().apply { put(productId, rounded) }
        updateCatalogPricesAndSyncPlan(updatedPrices, s.customProducts, s.storeProfile)
        _uiState.update { it.copy(snackbarMessage = "Updated price to €${MealPlanValidator.formatEur(rounded)}", pendingUndoAction = null) }
        viewModelScope.launch { prefsRepository.saveCustomPrices(updatedPrices) }
    }

    fun resetProductPrice(productId: String) {
        val s = _uiState.value
        val updatedPrices = s.customPrices - productId
        updateCatalogPricesAndSyncPlan(updatedPrices, s.customProducts, s.storeProfile)
        viewModelScope.launch { prefsRepository.saveCustomPrices(updatedPrices) }
    }

    fun resetAllCustomPrices() {
        val s = _uiState.value
        updateCatalogPricesAndSyncPlan(emptyMap(), s.customProducts, s.storeProfile)
        _uiState.update { it.copy(snackbarMessage = "Reset all custom prices to store defaults", pendingUndoAction = null) }
        viewModelScope.launch { prefsRepository.saveCustomPrices(emptyMap()) }
    }

    fun addCustomProduct(
        nameEl: String, nameEn: String, categoryEl: String, categoryEn: String,
        packageSize: String, priceEur: Double, dietTags: List<String>
    ) {
        val s = _uiState.value
        val newProduct = ProductCatalogRepository.createCustomProduct(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            nameEl = nameEl, nameEn = nameEn, categoryEl = categoryEl, categoryEn = categoryEn,
            packageSize = packageSize, priceEur = priceEur, dietTags = dietTags
        )
        val updatedCustom = listOf(newProduct) + s.customProducts
        updateCatalogPricesAndSyncPlan(s.customPrices, updatedCustom, s.storeProfile)
        _uiState.update { it.copy(showAddCustomProductDialog = false, snackbarMessage = "Added '${newProduct.nameEl}' to catalog", pendingUndoAction = null) }
        viewModelScope.launch { prefsRepository.saveCustomProducts(updatedCustom) }
    }

    fun deleteCustomProduct(productId: String) {
        val s = _uiState.value
        val updatedCustom = s.customProducts.filterNot { it.id == productId }
        val updatedPrices = s.customPrices - productId
        val updatedPantry = s.pantryOwnedProductIds - productId
        updateCatalogPricesAndSyncPlan(updatedPrices, updatedCustom, s.storeProfile)
        _uiState.update { it.copy(selectedProductDetail = null, pantryOwnedProductIds = updatedPantry) }
        viewModelScope.launch {
            prefsRepository.saveCustomProducts(updatedCustom)
            prefsRepository.saveCustomPrices(updatedPrices)
            prefsRepository.setPantryOwnedProducts(updatedPantry)
        }
    }

    fun toggleGroceryChecked(productId: String) {
        val current = _uiState.value.checkedProductIds
        val updated = if (productId in current) current - productId else current + productId
        _uiState.update { it.copy(checkedProductIds = updated) }
        viewModelScope.launch { prefsRepository.setCheckedProducts(updated) }
    }

    fun togglePantryOwned(productId: String) {
        val current = _uiState.value.pantryOwnedProductIds
        val updated = if (productId in current) current - productId else current + productId
        _uiState.update { it.copy(pantryOwnedProductIds = updated) }
        viewModelScope.launch { prefsRepository.setPantryOwnedProducts(updated) }
    }

    fun clearCheckedItems() {
        val prev = _uiState.value.checkedProductIds
        if (prev.isEmpty()) return
        _uiState.update {
            it.copy(checkedProductIds = emptySet(), snackbarMessage = "Cleared ${prev.size} checked items", pendingUndoAction = PendingUndoAction.RestoreCheckedItems(prev))
        }
        viewModelScope.launch { prefsRepository.setCheckedProducts(emptySet()) }
    }

    fun adjustPackageQuantity(productId: String, newPackages: Int) {
        val currentPlan = _uiState.value.activePlan ?: return
        saveUpdatedActivePlan(MealPlanValidator.recalculatePackages(currentPlan, productId, newPackages))
    }

    fun addProductToBasket(product: SupermarketProduct) {
        val currentPlan = _uiState.value.activePlan ?: return
        saveUpdatedActivePlan(MealPlanValidator.addProductToPlan(currentPlan, product))
        _uiState.update {
            it.copy(showAddBasketItemDialog = false, snackbarMessage = "Added ${product.nameEl} to grocery list", pendingUndoAction = null)
        }
    }

    fun removeProductFromBasket(productId: String, productName: String) {
        val current = _uiState.value
        val currentPlan = current.activePlan ?: return
        val wasChecked = productId in current.checkedProductIds
        val updatedPlan = MealPlanValidator.removeProductFromPlan(currentPlan, productId)
        val updatedChecked = current.checkedProductIds - productId
        _uiState.update {
            it.copy(
                activePlan = updatedPlan,
                checkedProductIds = updatedChecked,
                selectedProductDetail = null,
                snackbarMessage = "Removed $productName",
                pendingUndoAction = PendingUndoAction.RestoreRemovedBasketProduct(currentPlan, productId, wasChecked, productName)
            )
        }
        viewModelScope.launch {
            prefsRepository.setCheckedProducts(updatedChecked)
            prefsRepository.updateSavedPlan(updatedPlan, updateHistoryWith(updatedPlan))
        }
    }

    fun undoLastAction() {
        val action = _uiState.value.pendingUndoAction ?: return
        when (action) {
            is PendingUndoAction.RestoreCheckedItems -> {
                _uiState.update { it.copy(checkedProductIds = action.previousCheckedIds, snackbarMessage = null, pendingUndoAction = null) }
                viewModelScope.launch { prefsRepository.setCheckedProducts(action.previousCheckedIds) }
            }
            is PendingUndoAction.RestoreRemovedBasketProduct -> {
                val restoredChecks = if (action.wasChecked) _uiState.value.checkedProductIds + action.productId else _uiState.value.checkedProductIds
                _uiState.update { it.copy(activePlan = action.previousPlan, checkedProductIds = restoredChecks, snackbarMessage = null, pendingUndoAction = null) }
                viewModelScope.launch {
                    prefsRepository.setCheckedProducts(restoredChecks)
                    prefsRepository.updateSavedPlan(action.previousPlan, updateHistoryWith(action.previousPlan))
                }
            }
        }
    }

    private fun updateHistoryWith(plan: WeeklyMealPlanResult): List<WeeklyMealPlanResult> =
        (listOf(plan) + _uiState.value.planHistory.filterNot { it.id == plan.id }).take(10)

    private fun saveUpdatedActivePlan(updatedPlan: WeeklyMealPlanResult) {
        val updatedHistory = updateHistoryWith(updatedPlan)
        _uiState.update { it.copy(activePlan = updatedPlan, planHistory = updatedHistory) }
        viewModelScope.launch { prefsRepository.updateSavedPlan(updatedPlan, updatedHistory) }
    }

    fun restorePlanFromHistory(plan: WeeklyMealPlanResult) {
        _uiState.update {
            it.copy(
                activePlan = plan, checkedProductIds = emptySet(), cookedMealKeys = emptySet(), selectedDayIndex = -1,
                isSetupExpanded = false, showHistoryDialog = false,
                snackbarMessage = "Restored plan (€${MealPlanValidator.formatEur(plan.totalCostEur)})", pendingUndoAction = null
            )
        }
        viewModelScope.launch {
            prefsRepository.setCheckedProducts(emptySet())
            prefsRepository.setCookedMealKeys(emptySet())
            prefsRepository.updateSavedPlan(plan)
        }
    }

    fun deleteHistoryPlan(planId: String) {
        val updated = _uiState.value.planHistory.filterNot { it.id == planId }
        _uiState.update { it.copy(planHistory = updated) }
        viewModelScope.launch { prefsRepository.savePlanHistory(updated) }
    }

    private fun buildPlannerRequest(state: PlannerScreenUiState, budgetEur: Double): PlannerRequest = PlannerRequest(
        budgetEur = budgetEur, peopleCount = state.peopleCount, dietaryGoals = state.selectedGoals.toList(),
        customNotes = state.customNotes, daysCount = state.daysCount, batchCookMode = state.batchCookMode,
        pantryOwnedIds = state.pantryOwnedProductIds, storeName = state.storeProfile.label
    )

    fun swapMeal(dayIndex: Int, mealIndex: Int) {
        val current = _uiState.value
        val plan = current.activePlan ?: return
        val key = mealKey(dayIndex, mealIndex)
        if (current.swappingMealKey != null) return
        val request = buildPlannerRequest(current, current.budgetInput.toDoubleOrNull() ?: plan.budgetEur)
        viewModelScope.launch {
            _uiState.update { it.copy(swappingMealKey = key, errorMessage = null) }
            try {
                val swapped = geminiService.swapSingleMeal(request, plan, dayIndex, mealIndex, current.catalog)
                val updatedPlan = MealPlanValidator.replaceMealInPlan(plan, dayIndex, mealIndex, swapped)
                val updatedHistory = updateHistoryWith(updatedPlan)
                prefsRepository.updateSavedPlan(updatedPlan, updatedHistory)
                _uiState.update {
                    it.copy(
                        activePlan = updatedPlan, planHistory = updatedHistory, swappingMealKey = null,
                        snackbarMessage = "Swapped to ${swapped.titleEl} (€0 extra)", pendingUndoAction = null
                    )
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(swappingMealKey = null) }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meal swap failed", e)
                _uiState.update { it.copy(swappingMealKey = null, snackbarMessage = e.localizedMessage ?: "Could not swap meal right now") }
            }
        }
    }

    fun clearPlan() {
        generationJob?.cancel()
        _uiState.update {
            it.copy(
                activePlan = null, isGenerating = false, swappingMealKey = null, errorMessage = null,
                checkedProductIds = emptySet(), cookedMealKeys = emptySet(), showOnlyInBasket = false,
                isSetupExpanded = true, selectedDayIndex = -1
            )
        }
        viewModelScope.launch { prefsRepository.clearSavedPlan() }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        generationJob = null
        _uiState.update { it.copy(isGenerating = false, streamCharsReceived = 0, usingFallbackModel = false) }
    }

    fun generateWeeklyPlan() {
        val current = _uiState.value
        val validationError = current.budgetValidationError
        val budget = current.budgetInput.toDoubleOrNull()
        if (validationError != null || budget == null) {
            _uiState.update { it.copy(errorMessage = validationError ?: "Please enter a valid weekly budget.") }
            return
        }
        val request = buildPlannerRequest(current, budget)
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isGenerating = true, streamCharsReceived = 0, usingFallbackModel = false, errorMessage = null, selectedDayIndex = -1)
            }
            try {
                val result = geminiService.generateMealPlan(request, current.catalog) { chars, fallback ->
                    _uiState.update { state -> if (state.isGenerating) state.copy(streamCharsReceived = chars, usingFallbackModel = fallback) else state }
                }
                val updatedHistory = (listOf(result) + current.planHistory.filterNot { it.id == result.id }).take(10)
                prefsRepository.saveRequestAndPlan(request, result, updatedHistory)
                _uiState.update {
                    it.copy(
                        activePlan = result, planHistory = updatedHistory, isGenerating = false, errorMessage = null,
                        checkedProductIds = emptySet(), cookedMealKeys = emptySet(), showOnlyInBasket = false, isSetupExpanded = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meal plan generation timed out", e)
                _uiState.update { it.copy(isGenerating = false, errorMessage = "Meal plan generation timed out. Please check your connection and try again.") }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isGenerating = false) }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meal plan generation failed", e)
                _uiState.update { it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Failed to generate meal plan. Please try again.") }
            }
        }
    }

    fun buildShareableGroceryListText(plan: WeeklyMealPlanResult): String =
        PlanTextExporter.buildShareableGroceryListText(plan, _uiState.value.pantryOwnedProductIds, _uiState.value.checkedProductIds)

    fun buildShareableMealPlanText(plan: WeeklyMealPlanResult): String =
        PlanTextExporter.buildShareableMealPlanText(plan, _uiState.value.pantryOwnedProductIds)
}
