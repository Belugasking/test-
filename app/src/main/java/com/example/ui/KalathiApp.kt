package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LanguageMode
import com.example.data.ThemeMode
import com.example.ui.components.AddCustomProductDialog
import com.example.ui.components.AddItemToBasketDialog
import com.example.ui.components.DayBreakdownDialog
import com.example.ui.components.FavoritesDialog
import com.example.ui.components.HistoryDialog
import com.example.ui.components.LeftoverChainDialog
import com.example.ui.components.ProductDetailDialog
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.GroceryListScreen
import com.example.ui.screens.MealPlanScreen
import com.example.ui.theme.KalathiTheme

enum class KalathiTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PLANNER(Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_planner"),
    GROCERY(Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket, "nav_grocery"),
    CATALOG(Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_catalog")
}

@Composable
fun KalathiApp(
    viewModel: MealPlannerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val useDarkTheme = when (uiState.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    KalathiTheme(darkTheme = useDarkTheme) {
        var currentTab by rememberSaveable { mutableStateOf(KalathiTab.PLANNER) }
        val snackbarHostState = remember { SnackbarHostState() }

        BackHandler(enabled = currentTab != KalathiTab.PLANNER) {
            currentTab = KalathiTab.PLANNER
        }

        LaunchedEffect(uiState.snackbarMessage, uiState.pendingUndoAction) {
            val message = uiState.snackbarMessage
            if (message != null) {
                val actionLabel = if (uiState.pendingUndoAction != null) "UNDO" else null
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.undoLastAction()
                } else {
                    viewModel.clearSnackbar()
                }
            }
        }

        val activePlan = uiState.activePlan
        val toBuyItems = activePlan?.groceryGroups?.flatMap { it.items }
            ?.filter { it.product.id !in uiState.pantryOwnedProductIds }
            ?: emptyList()
        val remainingCount = toBuyItems.count { it.product.id !in uiState.checkedProductIds }

        val detailProduct = uiState.selectedProductDetail
        if (detailProduct != null) {
            val basketItem = activePlan?.groceryGroups?.flatMap { it.items }?.find { it.product.id == detailProduct.id }
            ProductDetailDialog(
                product = detailProduct,
                languageMode = uiState.languageMode,
                packagesInBasket = basketItem?.packagesToBuy,
                usedInMealsCount = basketItem?.usedInMealsCount,
                hasActivePlan = activePlan != null,
                isPantryOwned = detailProduct.id in uiState.pantryOwnedProductIds,
                onTogglePantryOwned = { viewModel.togglePantryOwned(detailProduct.id) },
                onAdjustPackages = if (basketItem != null) {
                    { newQty -> viewModel.adjustPackageQuantity(detailProduct.id, newQty) }
                } else null,
                onAddToBasket = if (activePlan != null && basketItem == null) {
                    { viewModel.addProductToBasket(detailProduct); viewModel.dismissProductDetail() }
                } else null,
                onRemoveFromBasket = if (basketItem != null) {
                    { viewModel.removeProductFromBasket(detailProduct.id, detailProduct.nameEl) }
                } else null,
                onSaveCustomPrice = { newPrice -> viewModel.setCustomProductPrice(detailProduct.id, newPrice) },
                onResetPrice = if (detailProduct.id in uiState.customPrices) {
                    { viewModel.resetProductPrice(detailProduct.id) }
                } else null,
                onDeleteCustomProduct = if (detailProduct.isCustom) {
                    { viewModel.deleteCustomProduct(detailProduct.id) }
                } else null,
                onDismiss = viewModel::dismissProductDetail
            )
        }

        if (uiState.showAddCustomProductDialog) {
            AddCustomProductDialog(
                onSave = viewModel::addCustomProduct,
                onDismiss = { viewModel.setShowAddCustomProduct(false) }
            )
        }

        if (uiState.showAddBasketItemDialog) {
            AddItemToBasketDialog(
                catalog = uiState.catalog,
                languageMode = uiState.languageMode,
                onAddProduct = viewModel::addProductToBasket,
                onDismiss = { viewModel.setShowAddBasketItem(false) }
            )
        }

        if (uiState.showHistoryDialog) {
            HistoryDialog(
                history = uiState.planHistory,
                onRestorePlan = viewModel::restorePlanFromHistory,
                onDeletePlan = viewModel::deleteHistoryPlan,
                onDismiss = { viewModel.setShowHistoryDialog(false) }
            )
        }

        if (uiState.showFavoritesDialog) {
            FavoritesDialog(
                favorites = uiState.favoriteMeals,
                languageMode = uiState.languageMode,
                onRemoveFavorite = viewModel::removeFavoriteById,
                onDismiss = { viewModel.setShowFavoritesDialog(false) }
            )
        }

        val breakdownIdx = uiState.selectedDayBreakdownIndex
        if (breakdownIdx != null && activePlan != null) {
            DayBreakdownDialog(
                plan = activePlan,
                dayIndex = breakdownIdx,
                languageMode = uiState.languageMode,
                onDismiss = { viewModel.openDayBreakdown(null) }
            )
        }

        val leftoverPair = uiState.selectedLeftoverMeal
        if (leftoverPair != null && activePlan != null) {
            LeftoverChainDialog(
                plan = activePlan,
                sourceDayIndex = leftoverPair.first,
                sourceMeal = leftoverPair.second,
                languageMode = uiState.languageMode,
                onDismiss = viewModel::dismissLeftoverExplorer
            )
        }

        val tabLabel: (KalathiTab) -> String = { tab ->
            when (tab) {
                KalathiTab.PLANNER -> if (uiState.languageMode == LanguageMode.ENGLISH) "Plan" else "Πλάνο"
                KalathiTab.GROCERY -> if (uiState.languageMode == LanguageMode.ENGLISH) "List" else "Λίστα"
                KalathiTab.CATALOG -> if (uiState.languageMode == LanguageMode.ENGLISH) "Market (${uiState.catalog.size})" else "Αγορά (${uiState.catalog.size})"
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            KalathiTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tabLabel(tab)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = { TabIconWithBadge(tab, label, selected, remainingCount) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxHeight()) {
                            KalathiTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = tabLabel(tab)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = { TabIconWithBadge(tab, label, selected, remainingCount) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        val contentModifier = Modifier.fillMaxSize().widthIn(max = 640.dp)
                        when (currentTab) {
                            KalathiTab.PLANNER -> MealPlanScreen(
                                uiState = uiState,
                                onBudgetChange = viewModel::updateBudgetInput,
                                onBudgetPreset = viewModel::setBudgetPreset,
                                onIncrementPeople = viewModel::incrementPeople,
                                onDecrementPeople = viewModel::decrementPeople,
                                onSelectDaysCount = viewModel::setDaysCount,
                                onToggleBatchCookMode = viewModel::toggleBatchCookMode,
                                onSelectStoreProfile = viewModel::setStoreProfile,
                                onToggleGoal = viewModel::toggleGoal,
                                onNotesChange = viewModel::updateCustomNotes,
                                onToggleSetupExpanded = viewModel::toggleSetupExpanded,
                                onGenerateClick = viewModel::generateWeeklyPlan,
                                onCancelGeneration = viewModel::cancelGeneration,
                                onDismissError = viewModel::dismissError,
                                onClearPlan = viewModel::clearPlan,
                                onSelectDayIndex = viewModel::selectDayIndex,
                                onToggleCookedMeal = viewModel::toggleCookedMeal,
                                onToggleMealExpanded = viewModel::toggleMealExpanded,
                                onToggleFavoriteMeal = viewModel::toggleFavoriteMeal,
                                onSwapMeal = viewModel::swapMeal,
                                onOpenDayBreakdown = viewModel::openDayBreakdown,
                                onOpenLeftoverExplorer = viewModel::openLeftoverExplorer,
                                onProductClick = viewModel::openProductDetail,
                                onOpenGroceryTab = { currentTab = KalathiTab.GROCERY },
                                onOpenPantryInCatalog = { currentTab = KalathiTab.CATALOG },
                                onOpenHistory = { viewModel.setShowHistoryDialog(true) },
                                onOpenFavorites = { viewModel.setShowFavoritesDialog(true) },
                                onCycleLanguage = {
                                    val next = LanguageMode.entries[(uiState.languageMode.ordinal + 1) % LanguageMode.entries.size]
                                    viewModel.setLanguageMode(next)
                                },
                                onCycleTheme = {
                                    val next = ThemeMode.entries[(uiState.themeMode.ordinal + 1) % ThemeMode.entries.size]
                                    viewModel.setThemeMode(next)
                                },
                                onBuildShareMealPlanText = viewModel::buildShareableMealPlanText,
                                modifier = contentModifier
                            )

                            KalathiTab.GROCERY -> GroceryListScreen(
                                uiState = uiState,
                                onToggleChecked = viewModel::toggleGroceryChecked,
                                onTogglePantryOwned = viewModel::togglePantryOwned,
                                onProductClick = viewModel::openProductDetail,
                                onClearChecks = viewModel::clearCheckedItems,
                                onToggleStoreMode = viewModel::toggleStoreMode,
                                onToggleCategoryBreakdown = viewModel::toggleCategoryBreakdown,
                                onOpenAddBasketItem = { viewModel.setShowAddBasketItem(true) },
                                onBuildShareText = viewModel::buildShareableGroceryListText,
                                onShowMessage = viewModel::showMessage,
                                onGoToPlanner = { currentTab = KalathiTab.PLANNER },
                                modifier = contentModifier
                            )

                            KalathiTab.CATALOG -> CatalogScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateCatalogSearch,
                                onCategorySelect = viewModel::selectCatalogCategory,
                                onDietTagSelect = viewModel::selectCatalogDietTag,
                                onSortChange = viewModel::setCatalogSort,
                                onToggleShowOnlyInBasket = viewModel::toggleShowOnlyInBasket,
                                onToggleShowOnlyPantry = viewModel::toggleShowOnlyPantry,
                                onTogglePantryOwned = viewModel::togglePantryOwned,
                                onClearFilters = viewModel::clearCatalogFilters,
                                onOpenAddCustomProduct = { viewModel.setShowAddCustomProduct(true) },
                                onResetAllPrices = viewModel::resetAllCustomPrices,
                                onProductClick = viewModel::openProductDetail,
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: KalathiTab,
    label: String,
    selected: Boolean,
    remainingCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == KalathiTab.GROCERY && remainingCount > 0) {
        BadgedBox(badge = { Badge { Text(remainingCount.toString()) } }) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
