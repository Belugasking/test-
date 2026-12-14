package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.DietaryGoal
import com.example.data.PlannedMeal
import com.example.data.StoreProfile
import com.example.data.SupermarketProduct
import com.example.data.WeeklyMealPlanResult
import com.example.ui.PlannerScreenUiState
import com.example.ui.components.BudgetSummaryBanner
import com.example.ui.components.DayFilterStrip
import com.example.ui.components.DayMealSection
import com.example.ui.components.EmptyMealPlanStateCard
import com.example.ui.components.ErrorPlanCard
import com.example.ui.components.GeneratingPlanCard
import com.example.ui.components.GreekMarketHeroBanner
import com.example.ui.components.PlannerConfigCard
import com.example.ui.components.WeeklyProgressCard
import com.example.ui.mealKey

@Composable
fun MealPlanScreen(
    uiState: PlannerScreenUiState,
    onBudgetChange: (String) -> Unit,
    onBudgetPreset: (Int) -> Unit,
    onIncrementPeople: () -> Unit,
    onDecrementPeople: () -> Unit,
    onSelectDaysCount: (Int) -> Unit,
    onToggleBatchCookMode: () -> Unit,
    onSelectStoreProfile: (StoreProfile) -> Unit,
    onToggleGoal: (DietaryGoal) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleSetupExpanded: () -> Unit,
    onGenerateClick: () -> Unit,
    onCancelGeneration: () -> Unit,
    onDismissError: () -> Unit,
    onClearPlan: () -> Unit,
    onSelectDayIndex: (Int) -> Unit,
    onToggleCookedMeal: (String) -> Unit,
    onToggleMealExpanded: (String) -> Unit,
    onToggleFavoriteMeal: (PlannedMeal) -> Unit,
    onSwapMeal: (Int, Int) -> Unit,
    onOpenDayBreakdown: (Int) -> Unit,
    onOpenLeftoverExplorer: (Int, PlannedMeal) -> Unit,
    onProductClick: (SupermarketProduct) -> Unit,
    onOpenGroceryTab: () -> Unit,
    onOpenPantryInCatalog: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onCycleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onBuildShareMealPlanText: (WeeklyMealPlanResult) -> String,
    modifier: Modifier = Modifier
) {
    val activePlan = uiState.activePlan
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GreekMarketHeroBanner(
                productCount = uiState.catalog.size,
                historyCount = uiState.planHistory.size,
                favoritesCount = uiState.favoriteMeals.size,
                languageMode = uiState.languageMode,
                themeMode = uiState.themeMode,
                onOpenHistory = onOpenHistory,
                onOpenFavorites = onOpenFavorites,
                onCycleLanguage = onCycleLanguage,
                onCycleTheme = onCycleTheme
            )
        }

        item {
            PlannerConfigCard(
                budgetInput = uiState.budgetInput,
                budgetValidationError = uiState.budgetValidationError,
                peopleCount = uiState.peopleCount,
                daysCount = uiState.daysCount,
                batchCookMode = uiState.batchCookMode,
                pantryCount = uiState.pantryOwnedProductIds.size,
                storeProfile = uiState.storeProfile,
                selectedGoals = uiState.selectedGoals,
                customNotes = uiState.customNotes,
                isExpanded = uiState.isSetupExpanded,
                isGenerating = uiState.isGenerating,
                hasPlan = activePlan != null,
                onBudgetChange = onBudgetChange,
                onBudgetPreset = onBudgetPreset,
                onIncrementPeople = onIncrementPeople,
                onDecrementPeople = onDecrementPeople,
                onSelectDaysCount = onSelectDaysCount,
                onToggleBatchCookMode = onToggleBatchCookMode,
                onSelectStoreProfile = onSelectStoreProfile,
                onOpenPantryInCatalog = onOpenPantryInCatalog,
                onToggleGoal = onToggleGoal,
                onNotesChange = onNotesChange,
                onToggleExpanded = onToggleSetupExpanded,
                onGenerateClick = onGenerateClick
            )
        }

        if (uiState.isGenerating) {
            item {
                GeneratingPlanCard(
                    charsReceived = uiState.streamCharsReceived,
                    usingFallback = uiState.usingFallbackModel,
                    daysCount = uiState.daysCount,
                    onCancelClick = onCancelGeneration
                )
            }
        }

        if (uiState.errorMessage != null) {
            item {
                ErrorPlanCard(
                    message = uiState.errorMessage,
                    onRetry = onGenerateClick,
                    onDismiss = onDismissError
                )
            }
        }

        if (activePlan == null && !uiState.isGenerating && uiState.errorMessage == null) {
            item {
                EmptyMealPlanStateCard(
                    daysCount = uiState.daysCount,
                    productCount = uiState.catalog.size
                )
            }
        } else if (activePlan != null) {
            item {
                BudgetSummaryBanner(
                    plan = activePlan,
                    pantryOwnedIds = uiState.pantryOwnedProductIds,
                    onOpenGroceryTab = onOpenGroceryTab,
                    onShareMealPlan = {
                        val text = onBuildShareMealPlanText(activePlan)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Kalathi Weekly Greek Meal Plan")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share Meal Plan"))
                        }
                    },
                    onClearPlan = onClearPlan
                )
            }

            item {
                val totalMeals = activePlan.days.sumOf { it.meals.size }
                val cookedCount = activePlan.days.indices.sumOf { dIdx ->
                    activePlan.days[dIdx].meals.indices.count { mIdx ->
                        mealKey(dIdx, mIdx) in uiState.cookedMealKeys
                    }
                }
                val dayCount = activePlan.days.size.coerceAtLeast(1)
                val avgKcal = activePlan.days.sumOf { d -> d.meals.sumOf { it.caloriesPerServing } } / dayCount
                val avgProtein = activePlan.days.sumOf { d -> d.meals.sumOf { it.proteinGrams } } / dayCount

                WeeklyProgressCard(
                    totalMeals = totalMeals,
                    cookedCount = cookedCount,
                    avgDailyCalories = avgKcal,
                    avgDailyProtein = avgProtein
                )
            }

            item {
                DayFilterStrip(
                    days = activePlan.days,
                    selectedDayIndex = uiState.selectedDayIndex,
                    languageMode = uiState.languageMode,
                    onSelectDay = onSelectDayIndex
                )
            }

            val indexedDays = if (uiState.selectedDayIndex in activePlan.days.indices) {
                listOf(uiState.selectedDayIndex to activePlan.days[uiState.selectedDayIndex])
            } else {
                activePlan.days.mapIndexed { idx, day -> idx to day }
            }

            itemsIndexed(indexedDays) { _, (actualDayIndex, day) ->
                DayMealSection(
                    day = day,
                    dayIndex = actualDayIndex,
                    cookedMealKeys = uiState.cookedMealKeys,
                    expandedMealKeys = uiState.expandedMealKeys,
                    swappingMealKey = uiState.swappingMealKey,
                    favoriteMeals = uiState.favoriteMeals,
                    languageMode = uiState.languageMode,
                    onDayBreakdownClick = { onOpenDayBreakdown(actualDayIndex) },
                    onToggleCooked = onToggleCookedMeal,
                    onToggleExpanded = onToggleMealExpanded,
                    onToggleFavorite = onToggleFavoriteMeal,
                    onSwapMeal = { mealIdx -> onSwapMeal(actualDayIndex, mealIdx) },
                    onLeftoverClick = { meal -> onOpenLeftoverExplorer(actualDayIndex, meal) },
                    onProductClick = onProductClick
                )
            }
        }
    }
}
