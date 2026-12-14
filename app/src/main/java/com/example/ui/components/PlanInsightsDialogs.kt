package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FavoriteMeal
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.PlannedMeal
import com.example.data.WeeklyMealPlanResult
import com.example.ui.displayDayTitle
import com.example.ui.displayPrimaryMealTitle
import com.example.ui.displayPrimaryProductName
import com.example.ui.displaySecondaryMealTitle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryDialog(
    history: List<WeeklyMealPlanResult>,
    onRestorePlan: (WeeklyMealPlanResult) -> Unit,
    onDeletePlan: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Plan History", style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (history.isEmpty()) {
                Text("No saved weekly plans yet. Generate a plan to archive it here.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(history, key = { it.id.ifBlank { it.createdAtMillis.toString() } }) { plan ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${plan.daysCount}d • ${plan.peopleCount} ppl • €${MealPlanValidator.formatEur(plan.totalCostEur)} / €${MealPlanValidator.formatEur(plan.budgetEur)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${plan.storeName} • ${plan.dietarySummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    if (plan.createdAtMillis > 0L) {
                                        Text(formatter.format(Date(plan.createdAtMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onRestorePlan(plan) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.Restore, contentDescription = "Restore plan", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeletePlan(plan.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete plan", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun FavoritesDialog(
    favorites: List<FavoriteMeal>,
    languageMode: LanguageMode,
    onRemoveFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var expandedFavId by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Favorite Greek Meals", style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (favorites.isEmpty()) {
                Text("Tap the heart icon on any generated meal card to save your favorite Greek recipes here.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(favorites, key = { it.id }) { fav ->
                        val isExpanded = expandedFavId == fav.id
                        Surface(
                            onClick = { expandedFavId = if (isExpanded) null else fav.id },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fav.meal.mealType} • ${displayPrimaryMealTitle(fav.meal, languageMode)}", style = MaterialTheme.typography.titleSmall)
                                        val sec = displaySecondaryMealTitle(fav.meal, languageMode)
                                        if (sec != null) Text(sec, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${fav.meal.caloriesPerServing} kcal • ${fav.meal.proteinGrams}g P • ${fav.meal.prepMinutes}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Expand recipe",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(onClick = { onRemoveFavorite(fav.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove favorite")
                                    }
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (fav.meal.ingredients.isNotEmpty()) {
                                            Text(
                                                text = "Ingredients: " + fav.meal.ingredients.joinToString(", ") { displayPrimaryProductName(it, languageMode) },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        val steps = fav.meal.cookingSteps.ifEmpty { listOf(fav.meal.description) }.filter { it.isNotBlank() }
                                        steps.forEachIndexed { idx, step ->
                                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun DayBreakdownDialog(
    plan: WeeklyMealPlanResult,
    dayIndex: Int,
    languageMode: LanguageMode,
    onDismiss: () -> Unit
) {
    val day = plan.days.getOrNull(dayIndex) ?: return
    val totalKcal = day.meals.sumOf { it.caloriesPerServing }
    val totalProtein = day.meals.sumOf { it.proteinGrams }
    val basketById = plan.groceryGroups.flatMap { it.items }.associateBy { it.product.id }
    val uniqueIngredients = day.meals.flatMap { it.ingredients }.distinctBy { it.id }
    val estimatedDayShare = MealPlanValidator.roundCents(
        day.meals.flatMap { it.ingredients }.sumOf { prod ->
            val item = basketById[prod.id]
            if (item != null && item.usedInMealsCount > 0) item.lineTotalEur / item.usedInMealsCount else prod.priceEur * 0.25
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(displayDayTitle(day, languageMode), style = MaterialTheme.typography.headlineSmall)
                Text("Daily Macro & Spend Estimate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f), shape = MaterialTheme.shapes.small) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Calories", style = MaterialTheme.typography.labelSmall)
                            Text("$totalKcal kcal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Protein", style = MaterialTheme.typography.labelSmall)
                            Text("${totalProtein}g", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Est. Share", style = MaterialTheme.typography.labelSmall)
                            Text("€${MealPlanValidator.formatEur(estimatedDayShare)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                day.meals.forEach { meal ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${meal.mealType}: ${displayPrimaryMealTitle(meal, languageMode)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${meal.caloriesPerServing} kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text("Uses ${uniqueIngredients.size} catalog ingredient(s) across ${day.meals.size} meals.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun LeftoverChainDialog(
    plan: WeeklyMealPlanResult,
    sourceDayIndex: Int,
    sourceMeal: PlannedMeal,
    languageMode: LanguageMode,
    onDismiss: () -> Unit
) {
    val sourceDay = plan.days.getOrNull(sourceDayIndex)
    val ingredientIds = sourceMeal.ingredients.map { it.id }.toSet()
    val relatedMeals = plan.days.flatMapIndexed { dIdx, day ->
        day.meals.mapNotNull { meal ->
            val isSameSlot = dIdx == sourceDayIndex && meal.mealType == sourceMeal.mealType && meal.titleEl == sourceMeal.titleEl
            if (isSameSlot) return@mapNotNull null
            val sharesIngredients = meal.ingredients.count { it.id in ingredientIds } >= 2
            val referencesSourceDay = sourceDay != null && meal.usesLeftoversFrom.isNotBlank() && (
                meal.usesLeftoversFrom.contains(sourceDay.dayNameEn, ignoreCase = true) ||
                    meal.usesLeftoversFrom.contains(sourceDay.dayNameEl, ignoreCase = true)
                )
            val referencedBySource = sourceMeal.usesLeftoversFrom.isNotBlank() && (
                sourceMeal.usesLeftoversFrom.contains(day.dayNameEn, ignoreCase = true) ||
                    sourceMeal.usesLeftoversFrom.contains(day.dayNameEl, ignoreCase = true)
                ) && sourceMeal.usesLeftoversFrom.contains(meal.mealType, ignoreCase = true)
            if (sharesIngredients || referencesSourceDay || referencedBySource) {
                "${displayDayTitle(day, languageMode)} ${meal.mealType}: ${displayPrimaryMealTitle(meal, languageMode)}"
            } else null
        }
    }.distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Leftover & Batch Chain", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(displayPrimaryMealTitle(sourceMeal, languageMode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (sourceMeal.usesLeftoversFrom.isNotBlank()) {
                    Text("Source: ${sourceMeal.usesLeftoversFrom}", style = MaterialTheme.typography.bodyMedium)
                }
                if (sourceMeal.leftoverStorageTip.isNotBlank()) {
                    Text("Storage tip: ${sourceMeal.leftoverStorageTip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
                if (relatedMeals.isNotEmpty()) {
                    Text("Connected meals sharing packages:", style = MaterialTheme.typography.labelLarge)
                    relatedMeals.take(6).forEach { line -> Text("• $line", style = MaterialTheme.typography.bodySmall) }
                } else {
                    Text("No other meals in this week share 2+ packages with this dish.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("close_leftover_dialog")) { Text("Close") }
        }
    )
}
