package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Euro
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DietaryGoal
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.StoreProfile
import com.example.data.ThemeMode

@Composable
fun GreekMarketHeroBanner(
    productCount: Int,
    historyCount: Int,
    favoritesCount: Int,
    languageMode: LanguageMode,
    themeMode: ThemeMode,
    onOpenHistory: () -> Unit,
    onOpenFavorites: () -> Unit,
    onCycleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    onClick = onCycleLanguage,
                    modifier = Modifier.testTag("cycle_language_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Translate, contentDescription = "Switch language", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(languageMode.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("cycle_theme_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val themeIcon = when (themeMode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.Brightness4
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        Icon(themeIcon, contentDescription = "Switch theme", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(themeMode.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenFavorites,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_favorites_button")
                ) {
                    BadgedBox(badge = { if (favoritesCount > 0) Badge { Text(favoritesCount.toString()) } }) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "Saved favorite meals", tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_history_button")
                ) {
                    BadgedBox(badge = { if (historyCount > 0) Badge { Text(historyCount.toString()) } }) {
                        Icon(Icons.Rounded.History, contentDescription = "Plan history archive", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth().height(132.dp).clip(MaterialTheme.shapes.large)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_greek_market_hero),
                contentDescription = "Sunlit Greek kitchen market ingredients",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(colors = listOf(Color(0x220D2336), Color(0xCC0D2336)))
                )
            )
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Surface(color = MaterialTheme.colorScheme.tertiary, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = "ΚΑΛΑΘΙ • $productCount GREEK MARKET ITEMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Greek Grocery & Meal Planner", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("Full-package budgets, pantry tracking & smart leftovers", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE6EEF4))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerConfigCard(
    budgetInput: String,
    budgetValidationError: String?,
    peopleCount: Int,
    daysCount: Int,
    batchCookMode: Boolean,
    pantryCount: Int,
    storeProfile: StoreProfile,
    selectedGoals: Set<DietaryGoal>,
    customNotes: String,
    isExpanded: Boolean,
    isGenerating: Boolean,
    hasPlan: Boolean,
    onBudgetChange: (String) -> Unit,
    onBudgetPreset: (Int) -> Unit,
    onIncrementPeople: () -> Unit,
    onDecrementPeople: () -> Unit,
    onSelectDaysCount: (Int) -> Unit,
    onToggleBatchCookMode: () -> Unit,
    onSelectStoreProfile: (StoreProfile) -> Unit,
    onOpenPantryInCatalog: () -> Unit,
    onToggleGoal: (DietaryGoal) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleExpanded: () -> Unit,
    onGenerateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsedBudget = budgetInput.toDoubleOrNull()
    val perPersonPerDay = if (parsedBudget != null && parsedBudget >= 15.0) parsedBudget / (peopleCount * daysCount.toDouble()) else null

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Weekly Plan Setup", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    if (!isExpanded && hasPlan) {
                        val goalText = selectedGoals.joinToString(", ") { it.labelEn }
                        Text(
                            text = "€$budgetInput • ${daysCount}d • $peopleCount ppl • $goalText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (hasPlan) {
                    IconButton(
                        onClick = onToggleExpanded,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_setup_button")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Edit,
                            contentDescription = if (isExpanded) "Collapse setup" else "Edit budget and goals",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutlinedTextField(
                            value = budgetInput,
                            onValueChange = onBudgetChange,
                            label = { Text("Budget (€)") },
                            leadingIcon = { Icon(Icons.Rounded.Euro, contentDescription = "Euro currency") },
                            isError = budgetValidationError != null,
                            supportingText = {
                                if (budgetValidationError != null) Text(budgetValidationError)
                                else if (perPersonPerDay != null) {
                                    val tightNote = if (perPersonPerDay < 2.5) " (staples focus)" else ""
                                    Text("€${MealPlanValidator.formatEur(perPersonPerDay)}/person/day$tightNote")
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.15f).testTag("budget_input")
                        )

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text("People", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilledTonalIconButton(
                                        onClick = onDecrementPeople,
                                        enabled = peopleCount > 1,
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("decrement_people_button")
                                    ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease people") }
                                    Text(peopleCount.toString(), style = MaterialTheme.typography.titleLarge)
                                    FilledTonalIconButton(
                                        onClick = onIncrementPeople,
                                        enabled = peopleCount < 8,
                                        modifier = Modifier.minimumInteractiveComponentSize().testTag("increment_people_button")
                                    ) { Icon(Icons.Rounded.Add, contentDescription = "Increase people") }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(45, 65, 90, 120).forEach { preset ->
                            FilterChip(
                                selected = budgetInput == preset.toString(),
                                onClick = { onBudgetPreset(preset) },
                                label = { Text("€$preset") },
                                modifier = Modifier.testTag("budget_preset_$preset")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = daysCount == 5,
                            onClick = { onSelectDaysCount(5) },
                            label = { Text("5 Days (Mon–Fri)") },
                            modifier = Modifier.testTag("days_5_chip")
                        )
                        FilterChip(
                            selected = daysCount == 7,
                            onClick = { onSelectDaysCount(7) },
                            label = { Text("7 Days (Full Week)") },
                            modifier = Modifier.testTag("days_7_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Supermarket Store Profile", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StoreProfile.entries) { profile ->
                            FilterChip(
                                selected = storeProfile == profile,
                                onClick = { onSelectStoreProfile(profile) },
                                label = { Text(profile.label) },
                                modifier = Modifier.testTag("store_profile_${profile.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Batch-Cook Sunday Mode", style = MaterialTheme.typography.labelLarge)
                                Text("Cook big pots Sunday/Wed & pack weekday leftovers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = batchCookMode, onCheckedChange = { onToggleBatchCookMode() }, modifier = Modifier.testTag("batch_cook_switch"))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        onClick = onOpenPantryInCatalog,
                        modifier = Modifier.fillMaxWidth().testTag("preplan_pantry_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text(
                                        text = if (pantryCount > 0) "Pantry Mode: $pantryCount staple(s) at home (€0)" else "Pre-Plan Pantry Mode",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text("Tap to mark staples as already owned before generating", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("Edit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Dietary Goals", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DietaryGoal.entries.forEach { goal ->
                            val selected = goal in selectedGoals
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleGoal(goal) },
                                leadingIcon = if (selected) ({ Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }) else null,
                                label = { Text("${goal.labelEl} • ${goal.labelEn}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("goal_chip_${goal.id}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customNotes,
                        onValueChange = onNotesChange,
                        label = { Text("Notes (optional)") },
                        placeholder = { Text("e.g. No pork, kids school snacks") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_notes_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onGenerateClick,
                        enabled = !isGenerating && budgetValidationError == null,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_plan_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Planning Greek Menu…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (hasPlan) "Regenerate ${daysCount}-Day Meal Plan" else "Generate ${daysCount}-Day Meal Plan")
                        }
                    }
                }
            }
        }
    }
}
