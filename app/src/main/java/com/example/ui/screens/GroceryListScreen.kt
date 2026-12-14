package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MealPlanValidator
import com.example.data.SupermarketProduct
import com.example.data.WeeklyMealPlanResult
import com.example.ui.PlannerScreenUiState

@Composable
fun GroceryListScreen(
    uiState: PlannerScreenUiState,
    onToggleChecked: (String) -> Unit,
    onTogglePantryOwned: (String) -> Unit,
    onProductClick: (SupermarketProduct) -> Unit,
    onClearChecks: () -> Unit,
    onToggleStoreMode: () -> Unit,
    onToggleCategoryBreakdown: () -> Unit,
    onOpenAddBasketItem: () -> Unit,
    onBuildShareText: (WeeklyMealPlanResult) -> String,
    onShowMessage: (String) -> Unit,
    onGoToPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val plan = uiState.activePlan
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val view = LocalView.current

    DisposableEffect(uiState.storeModeEnabled, view) {
        view.keepScreenOn = uiState.storeModeEnabled
        onDispose { view.keepScreenOn = false }
    }

    if (plan == null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_meal_plan),
                contentDescription = "No grocery list yet",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(190.dp).clip(MaterialTheme.shapes.large)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Your Greek grocery basket is empty", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Generate a meal plan first to see your categorized supermarket checklist with exact package prices, store mode, and Euro spend breakdown.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onGoToPlanner, modifier = Modifier.testTag("go_to_planner_button")) {
                Text("Plan My Week")
            }
        }
        return
    }

    val allItems = plan.groceryGroups.flatMap { it.items }
    val itemsToBuy = allItems.filter { it.product.id !in uiState.pantryOwnedProductIds }
    val toBuyTotalEur = MealPlanValidator.roundCents(itemsToBuy.sumOf { it.lineTotalEur })
    val checkedBuyItems = itemsToBuy.filter { it.product.id in uiState.checkedProductIds }
    val unboughtItems = itemsToBuy.filter { it.product.id !in uiState.checkedProductIds }
    val unboughtPackages = unboughtItems.sumOf { it.packagesToBuy }
    val unboughtEur = MealPlanValidator.roundCents(unboughtItems.sumOf { it.lineTotalEur })
    val inCartPackages = checkedBuyItems.sumOf { it.packagesToBuy }
    val inCartEur = MealPlanValidator.roundCents(checkedBuyItems.sumOf { it.lineTotalEur })
    val allDone = itemsToBuy.isNotEmpty() && unboughtItems.isEmpty()

    var showCompletedInStoreMode by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GroceryTotalsHeaderCard(
                plan = plan,
                toBuyTotalEur = toBuyTotalEur,
                pantryOwnedCount = allItems.size - itemsToBuy.size,
                unboughtPackages = unboughtPackages,
                unboughtEur = unboughtEur,
                inCartPackages = inCartPackages,
                inCartEur = inCartEur,
                checkedCount = checkedBuyItems.size,
                storeModeEnabled = uiState.storeModeEnabled,
                onToggleStoreMode = onToggleStoreMode,
                onAddItemClick = onOpenAddBasketItem,
                onCopyClick = {
                    clipboard.setText(AnnotatedString(onBuildShareText(plan)))
                    onShowMessage("Grocery list copied to clipboard")
                },
                onShareClick = {
                    val shareText = onBuildShareText(plan)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Kalathi Greek Grocery List")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Share Greek Grocery List"))
                    }.onFailure {
                        onShowMessage("No share app available")
                    }
                },
                onClearChecks = onClearChecks
            )
        }

        if (!uiState.storeModeEnabled && toBuyTotalEur > 0.0) {
            item {
                CategorySpendBreakdownCard(
                    groups = plan.groceryGroups,
                    pantryOwnedIds = uiState.pantryOwnedProductIds,
                    totalBuyEur = toBuyTotalEur,
                    languageMode = uiState.languageMode,
                    expanded = uiState.showCategoryBreakdown,
                    onToggleExpanded = onToggleCategoryBreakdown
                )
            }
        }

        if (allDone) {
            item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Shopping complete", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text(
                            text = "Όλα έτοιμα! All ${itemsToBuy.size} items in your cart (€${MealPlanValidator.formatEur(toBuyTotalEur)}).",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        items(plan.groceryGroups, key = { it.categoryEl }) { group ->
            val visibleItems = if (uiState.storeModeEnabled) {
                group.items.filter { it.product.id !in uiState.pantryOwnedProductIds && it.product.id !in uiState.checkedProductIds }
            } else {
                group.items
            }
            if (visibleItems.isNotEmpty()) {
                val itemsToPayInGroup = visibleItems.filter { it.product.id !in uiState.pantryOwnedProductIds }
                val groupToBuyTotal = MealPlanValidator.roundCents(itemsToPayInGroup.sumOf { it.lineTotalEur })
                CategorySectionHeader(
                    group = group,
                    adjustedTotalEur = groupToBuyTotal,
                    allAtHome = itemsToPayInGroup.isEmpty(),
                    languageMode = uiState.languageMode
                )
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleItems.forEach { item ->
                        GroceryItemRowCard(
                            item = item,
                            isChecked = item.product.id in uiState.checkedProductIds,
                            isPantryOwned = item.product.id in uiState.pantryOwnedProductIds,
                            languageMode = uiState.languageMode,
                            storeMode = uiState.storeModeEnabled,
                            onToggleChecked = { onToggleChecked(item.product.id) },
                            onTogglePantryOwned = { onTogglePantryOwned(item.product.id) },
                            onInspectProduct = { onProductClick(item.product) }
                        )
                    }
                }
            }
        }

        if (uiState.storeModeEnabled) {
            val doneItems = allItems.filter { it.product.id in uiState.checkedProductIds || it.product.id in uiState.pantryOwnedProductIds }
            if (doneItems.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showCompletedInStoreMode = !showCompletedInStoreMode },
                        modifier = Modifier.fillMaxWidth().testTag("toggle_in_cart_section")
                    ) {
                        Text(if (showCompletedInStoreMode) "Hide In Cart / At Home (${doneItems.size})" else "Show In Cart / At Home (${doneItems.size})")
                    }
                    AnimatedVisibility(visible = showCompletedInStoreMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            doneItems.forEach { item ->
                                GroceryItemRowCard(
                                    item = item,
                                    isChecked = item.product.id in uiState.checkedProductIds,
                                    isPantryOwned = item.product.id in uiState.pantryOwnedProductIds,
                                    languageMode = uiState.languageMode,
                                    storeMode = true,
                                    onToggleChecked = { onToggleChecked(item.product.id) },
                                    onTogglePantryOwned = { onTogglePantryOwned(item.product.id) },
                                    onInspectProduct = { onProductClick(item.product) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
