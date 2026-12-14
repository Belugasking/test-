package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DayMealPlan
import com.example.data.FavoriteMeal
import com.example.data.LanguageMode
import com.example.data.PlannedMeal
import com.example.data.SupermarketProduct
import com.example.ui.displayDayTitle
import com.example.ui.displayPrimaryMealTitle
import com.example.ui.displayPrimaryProductName
import com.example.ui.displaySecondaryMealTitle
import com.example.ui.mealKey

@Composable
fun WeeklyProgressCard(
    totalMeals: Int,
    cookedCount: Int,
    avgDailyCalories: Int,
    avgDailyProtein: Int,
    modifier: Modifier = Modifier
) {
    val progress = if (totalMeals > 0) (cookedCount.toFloat() / totalMeals).coerceIn(0f, 1f) else 0f
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Prep Progress: $cookedCount / $totalMeals meals cooked",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "~$avgDailyCalories kcal • ${avgDailyProtein}g P / day",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun DayFilterStrip(
    days: List<DayMealPlan>,
    selectedDayIndex: Int,
    languageMode: LanguageMode = LanguageMode.BILINGUAL,
    onSelectDay: (Int) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedDayIndex == -1,
                onClick = { onSelectDay(-1) },
                label = { Text("All ${days.size} Days") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("day_filter_all")
            )
        }
        itemsIndexed(days) { index, day ->
            val shortDay = if (languageMode == LanguageMode.ENGLISH) {
                day.dayNameEn.ifBlank { day.dayNameEl }.take(3)
            } else {
                day.dayNameEl.take(3)
            }
            FilterChip(
                selected = selectedDayIndex == index,
                onClick = { onSelectDay(index) },
                label = { Text(shortDay) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("day_filter_$index")
            )
        }
    }
}

@Composable
fun DayMealSection(
    day: DayMealPlan,
    dayIndex: Int,
    cookedMealKeys: Set<String>,
    expandedMealKeys: Set<String>,
    swappingMealKey: String?,
    favoriteMeals: List<FavoriteMeal>,
    languageMode: LanguageMode,
    onDayBreakdownClick: () -> Unit,
    onToggleCooked: (String) -> Unit,
    onToggleExpanded: (String) -> Unit,
    onToggleFavorite: (PlannedMeal) -> Unit,
    onSwapMeal: (Int) -> Unit,
    onLeftoverClick: (PlannedMeal) -> Unit,
    onProductClick: (SupermarketProduct) -> Unit
) {
    val dayCalories = day.meals.sumOf { it.caloriesPerServing }
    val dayProtein = day.meals.sumOf { it.proteinGrams }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "DAY ${dayIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = displayDayTitle(day, languageMode),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50.dp),
                onClick = onDayBreakdownClick,
                modifier = Modifier.testTag("day_breakdown_btn_$dayIndex")
            ) {
                Text(
                    text = "$dayCalories kcal • ${dayProtein}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
        }

        day.meals.forEachIndexed { mealIdx, meal ->
            val key = mealKey(dayIndex, mealIdx)
            val isFavorite = favoriteMeals.any { it.meal.titleEl == meal.titleEl && it.meal.mealType == meal.mealType }
            MealCard(
                meal = meal,
                mealKey = key,
                isCooked = key in cookedMealKeys,
                isExpanded = key in expandedMealKeys,
                isSwapping = swappingMealKey == key,
                isAnySwapping = swappingMealKey != null,
                isFavorite = isFavorite,
                languageMode = languageMode,
                onToggleCooked = { onToggleCooked(key) },
                onToggleExpanded = { onToggleExpanded(key) },
                onToggleFavorite = { onToggleFavorite(meal) },
                onSwapMeal = { onSwapMeal(mealIdx) },
                onLeftoverClick = { onLeftoverClick(meal) },
                onProductClick = onProductClick
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealCard(
    meal: PlannedMeal,
    mealKey: String,
    isCooked: Boolean,
    isExpanded: Boolean,
    isSwapping: Boolean,
    isAnySwapping: Boolean,
    isFavorite: Boolean,
    languageMode: LanguageMode,
    onToggleCooked: () -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSwapMeal: () -> Unit,
    onLeftoverClick: () -> Unit,
    onProductClick: (SupermarketProduct) -> Unit
) {
    val mealIcon = when (meal.mealType) {
        "Breakfast" -> Icons.Rounded.FreeBreakfast
        "Lunch" -> Icons.Rounded.LunchDining
        else -> Icons.Rounded.NightsStay
    }
    val mealSlotEl = when (meal.mealType) {
        "Breakfast" -> "Πρωινό"
        "Lunch" -> "Μεσημεριανό"
        else -> "Βραδινό"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isCooked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(mealIcon, contentDescription = meal.mealType, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text(
                        text = "$mealSlotEl (${meal.mealType})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                    if (meal.usesLeftoversFrom.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50.dp),
                            onClick = onLeftoverClick,
                            modifier = Modifier.testTag("leftover_badge_$mealKey")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Recycling, contentDescription = "Explore leftovers", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text("Leftovers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("favorite_meal_btn_$mealKey")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleCooked,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cooked_meal_btn_$mealKey")
                    ) {
                        Icon(
                            imageVector = if (isCooked) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                            contentDescription = if (isCooked) "Mark uncooked" else "Mark meal as cooked",
                            tint = if (isCooked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = displayPrimaryMealTitle(meal, languageMode),
                style = MaterialTheme.typography.titleMedium,
                color = if (isCooked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (isCooked) TextDecoration.LineThrough else TextDecoration.None
            )
            val secondary = displaySecondaryMealTitle(meal, languageMode)
            if (secondary != null) {
                Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                MetaChip(Icons.Rounded.Schedule, "${meal.prepMinutes}m")
                MetaChip(Icons.Rounded.LocalFireDepartment, "${meal.caloriesPerServing} kcal")
                MetaChip(Icons.Rounded.AutoAwesome, "${meal.proteinGrams}g protein")
            }

            if (meal.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(meal.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }

            if (meal.usesLeftoversFrom.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Reuses: ${meal.usesLeftoversFrom}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (meal.ingredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    meal.ingredients.forEach { product ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onProductClick(product) }
                        ) {
                            Text(
                                text = displayPrimaryProductName(product, languageMode),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleExpanded,
                    modifier = Modifier.testTag("expand_steps_btn_$mealKey")
                ) {
                    Text(if (isExpanded) "Hide Prep Guide" else "Prep & Storage Guide")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedButton(
                    onClick = onSwapMeal,
                    enabled = !isAnySwapping,
                    modifier = Modifier.testTag("swap_meal_btn_$mealKey")
                ) {
                    if (isSwapping) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Swapping…")
                    } else {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Swap (€0)")
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Cooking Steps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        val steps = meal.cookingSteps.ifEmpty {
                            listOf(meal.description.ifBlank { "Combine fresh ingredients and serve." })
                        }
                        steps.forEachIndexed { i, step ->
                            Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        if (meal.leftoverStorageTip.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Kitchen, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Storage: ${meal.leftoverStorageTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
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
private fun MetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
