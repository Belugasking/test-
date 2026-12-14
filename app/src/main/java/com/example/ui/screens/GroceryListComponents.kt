package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.GroceryCategoryGroup
import com.example.data.GroceryListItem
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.WeeklyMealPlanResult
import com.example.ui.displayCategoryPrimary
import com.example.ui.displayPrimaryProductName

@Composable
fun GroceryTotalsHeaderCard(
    plan: WeeklyMealPlanResult,
    toBuyTotalEur: Double,
    pantryOwnedCount: Int,
    unboughtPackages: Int,
    unboughtEur: Double,
    inCartPackages: Int,
    inCartEur: Double,
    checkedCount: Int,
    storeModeEnabled: Boolean,
    onToggleStoreMode: () -> Unit,
    onAddItemClick: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit,
    onClearChecks: () -> Unit
) {
    val safeBudget = plan.budgetEur.coerceAtLeast(1.0)
    val budgetRatio = (toBuyTotalEur / safeBudget).toFloat().coerceIn(0f, 1f)
    val diff = plan.budgetEur - toBuyTotalEur
    val isOverBudget = diff < -0.009

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (pantryOwnedCount > 0) "Λίστα Αγορών • $pantryOwnedCount at home (€0)" else "Λίστα Αγορών • ${plan.storeName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("€${MealPlanValidator.formatEur(toBuyTotalEur)}", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("of €${MealPlanValidator.formatEur(plan.budgetEur)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
                Surface(
                    color = if (isOverBudget) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = if (isOverBudget) "Over €${MealPlanValidator.formatEur(-diff)}" else "Saves €${MealPlanValidator.formatEur(diff.coerceAtLeast(0.0))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOverBudget) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { budgetRatio },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = if (isOverBudget) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Still needed: $unboughtPackages pkgs • €${MealPlanValidator.formatEur(unboughtEur)}", style = MaterialTheme.typography.labelMedium)
                Text("In Cart: $inCartPackages pkgs • €${MealPlanValidator.formatEur(inCartEur)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = storeModeEnabled,
                    onClick = onToggleStoreMode,
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (storeModeEnabled) "Store Mode ON" else "Store Mode") },
                    modifier = Modifier.testTag("store_mode_toggle")
                )
                FilterChip(
                    selected = false,
                    onClick = onAddItemClick,
                    leadingIcon = { Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("+ Item") },
                    modifier = Modifier.testTag("add_basket_item_button")
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onCopyClick, modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_grocery_list_button")) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy grocery list")
                }
                IconButton(onClick = onShareClick, modifier = Modifier.minimumInteractiveComponentSize().testTag("share_grocery_list_button")) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share grocery list")
                }
                if (checkedCount > 0) {
                    IconButton(onClick = onClearChecks, modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_checks_button")) {
                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = "Reset checked items")
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySpendBreakdownCard(
    groups: List<GroceryCategoryGroup>,
    pantryOwnedIds: Set<String>,
    totalBuyEur: Double,
    languageMode: LanguageMode,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Category Spend Breakdown", style = MaterialTheme.typography.titleSmall)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Toggle breakdown")
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    groups.forEach { group ->
                        val catBuyEur = MealPlanValidator.roundCents(
                            group.items.filter { it.product.id !in pantryOwnedIds }.sumOf { it.lineTotalEur }
                        )
                        if (catBuyEur > 0.0 && totalBuyEur > 0.0) {
                            val pct = (catBuyEur / totalBuyEur).toFloat().coerceIn(0f, 1f)
                            val catTitle = displayCategoryPrimary(group.categoryEl, group.categoryEn, languageMode)
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("$catTitle (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                                    Text("€${MealPlanValidator.formatEur(catBuyEur)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySectionHeader(
    group: GroceryCategoryGroup,
    adjustedTotalEur: Double,
    allAtHome: Boolean,
    languageMode: LanguageMode
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(10.dp)) {
                Icon(categoryIcon(group.categoryEl), contentDescription = group.categoryEn, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.padding(6.dp).size(18.dp))
            }
            Column {
                Text(
                    text = displayCategoryPrimary(group.categoryEl, group.categoryEn, languageMode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (languageMode == LanguageMode.BILINGUAL) {
                    Text(group.categoryEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(50.dp)) {
            Text(
                text = if (allAtHome) "€0.00 (At home)" else "€${MealPlanValidator.formatEur(adjustedTotalEur)}",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun GroceryItemRowCard(
    item: GroceryListItem,
    isChecked: Boolean,
    isPantryOwned: Boolean,
    languageMode: LanguageMode,
    storeMode: Boolean,
    onToggleChecked: () -> Unit,
    onTogglePantryOwned: () -> Unit,
    onInspectProduct: () -> Unit
) {
    val muted = isChecked || isPantryOwned
    val containerColor = if (muted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
    val perMealEur = if (item.usedInMealsCount > 0) MealPlanValidator.roundCents(item.lineTotalEur / item.usedInMealsCount) else null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { if (isPantryOwned) onTogglePantryOwned() else onToggleChecked() }
            .testTag("grocery_item_${item.product.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (storeMode && !muted) 1.5.dp else 1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = if (storeMode) 12.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = isChecked, enabled = !isPantryOwned, onCheckedChange = { onToggleChecked() }, modifier = Modifier.minimumInteractiveComponentSize())
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayPrimaryProductName(item.product, languageMode),
                    style = if (storeMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (muted) TextDecoration.LineThrough else TextDecoration.None
                )
                val subName = if (languageMode == LanguageMode.BILINGUAL) "${item.product.nameEn} • " else ""
                Text("$subName${item.packagesToBuy} × ${item.product.packageSize}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val valueStr = if (perMealEur != null && !isPantryOwned) " • €${MealPlanValidator.formatEur(perMealEur)}/meal" else ""
                Text(
                    text = if (isPantryOwned) "Already at home (tap to buy)" else "${item.usageNote}$valueStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPantryOwned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onInspectProduct).padding(horizontal = 2.dp)
            ) {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text(
                        text = if (isPantryOwned) "€0.00" else "€${MealPlanValidator.formatEur(item.lineTotalEur)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.packagesToBuy > 1 && !isPantryOwned) {
                        Text("€${MealPlanValidator.formatEur(item.product.priceEur)} ea", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onTogglePantryOwned, modifier = Modifier.minimumInteractiveComponentSize().testTag("pantry_toggle_${item.product.id}")) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = if (isPantryOwned) "Mark as need to buy" else "Already have at home",
                    tint = if (isPantryOwned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

fun categoryIcon(categoryEl: String): ImageVector = when (categoryEl) {
    "Κρέας & Ψάρι" -> Icons.Rounded.SetMeal
    "Γαλακτοκομικά & Αυγά" -> Icons.Rounded.Egg
    "Λαχανικά" -> Icons.Rounded.Eco
    "Φρούτα" -> Icons.Rounded.LocalFlorist
    "Ζυμαρικά & Όσπρια" -> Icons.Rounded.Restaurant
    "Παντοπωλείο & Έλαια" -> Icons.Rounded.Inventory2
    else -> Icons.Rounded.BakeryDining
}
