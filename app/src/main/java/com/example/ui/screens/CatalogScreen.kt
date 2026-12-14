package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CatalogSortOption
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.ProductCatalogRepository
import com.example.data.SupermarketProduct
import com.example.ui.PlannerScreenUiState
import com.example.ui.displayCategoryPrimary
import com.example.ui.displayPrimaryProductName

private val DIET_TAG_CHIPS = listOf(
    "high_protein" to "High Protein",
    "vegan" to "Vegan",
    "vegetarian" to "Vegetarian",
    "gluten_free" to "Gluten-Free",
    "budget" to "Budget",
    "quick" to "Quick 20'"
)

@Composable
fun CatalogScreen(
    uiState: PlannerScreenUiState,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onDietTagSelect: (String?) -> Unit,
    onSortChange: (CatalogSortOption) -> Unit,
    onToggleShowOnlyInBasket: () -> Unit,
    onToggleShowOnlyPantry: () -> Unit,
    onTogglePantryOwned: (String) -> Unit,
    onClearFilters: () -> Unit,
    onOpenAddCustomProduct: () -> Unit,
    onResetAllPrices: () -> Unit,
    onProductClick: (SupermarketProduct) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBasketIds = remember(uiState.activePlan) {
        uiState.activePlan?.groceryGroups
            ?.flatMap { it.items }
            ?.map { it.product.id }
            ?.toSet()
            ?: emptySet()
    }

    val effectiveInBasketOnly = uiState.showOnlyInBasket && activeBasketIds.isNotEmpty()

    val filtered = remember(
        uiState.catalog,
        uiState.catalogSearchQuery,
        uiState.selectedCatalogCategory,
        uiState.selectedCatalogDietTag,
        uiState.catalogSort,
        effectiveInBasketOnly,
        uiState.showOnlyPantry,
        uiState.pantryOwnedProductIds,
        activeBasketIds
    ) {
        val q = ProductCatalogRepository.normalizeForSearch(uiState.catalogSearchQuery)
        val matched = uiState.catalog.filter { product ->
            val matchesCategory = uiState.selectedCatalogCategory == null || product.categoryEl == uiState.selectedCatalogCategory
            val matchesDiet = uiState.selectedCatalogDietTag == null || uiState.selectedCatalogDietTag in product.dietTags
            val matchesBasket = !effectiveInBasketOnly || product.id in activeBasketIds
            val matchesPantry = !uiState.showOnlyPantry || product.id in uiState.pantryOwnedProductIds
            val matchesQuery = q.isBlank() ||
                ProductCatalogRepository.normalizeForSearch(product.nameEl).contains(q) ||
                ProductCatalogRepository.normalizeForSearch(product.nameEn).contains(q) ||
                ProductCatalogRepository.normalizeForSearch(product.categoryEl).contains(q)
            matchesCategory && matchesDiet && matchesBasket && matchesPantry && matchesQuery
        }

        when (uiState.catalogSort) {
            CatalogSortOption.CATEGORY -> matched
            CatalogSortOption.PRICE_LOW -> matched.sortedBy { it.priceEur }
            CatalogSortOption.PRICE_HIGH -> matched.sortedByDescending { it.priceEur }
            CatalogSortOption.NAME_AZ -> matched.sortedBy { ProductCatalogRepository.normalizeForSearch(it.nameEl) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Αγορά • Greek Market", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${uiState.catalog.size} items • ${uiState.storeProfile.label} • ${filtered.size} shown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onOpenAddCustomProduct,
                        modifier = Modifier.testTag("add_custom_product_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom")
                    }
                }

                if (uiState.customPrices.isNotEmpty()) {
                    TextButton(onClick = onResetAllPrices, modifier = Modifier.testTag("reset_all_prices_button")) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset ${uiState.customPrices.size} edited price(s)")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = uiState.catalogSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search προϊόντα (e.g. φακες, φετα, chicken)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search catalog") },
                    trailingIcon = {
                        if (uiState.catalogSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.showOnlyPantry,
                            onClick = onToggleShowOnlyPantry,
                            leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("At Home (${uiState.pantryOwnedProductIds.size})") },
                            modifier = Modifier.testTag("catalog_filter_pantry")
                        )
                    }
                    if (activeBasketIds.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = uiState.showOnlyInBasket,
                                onClick = onToggleShowOnlyInBasket,
                                leadingIcon = { Icon(Icons.Rounded.ShoppingBasket, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("In Basket (${activeBasketIds.size})") },
                                modifier = Modifier.testTag("catalog_filter_in_basket")
                            )
                        }
                    }
                    items(CatalogSortOption.entries) { sortOption ->
                        FilterChip(
                            selected = uiState.catalogSort == sortOption,
                            onClick = { onSortChange(sortOption) },
                            label = { Text(sortOption.label) },
                            modifier = Modifier.testTag("catalog_sort_${sortOption.name}")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DIET_TAG_CHIPS) { (tag, label) ->
                        FilterChip(
                            selected = uiState.selectedCatalogDietTag == tag,
                            onClick = { onDietTagSelect(if (uiState.selectedCatalogDietTag == tag) null else tag) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("catalog_diet_$tag")
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = uiState.selectedCatalogCategory == null,
                            onClick = { onCategorySelect(null) },
                            label = { Text("All Categories") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                    items(ProductCatalogRepository.CATEGORY_ORDER) { categoryEl ->
                        FilterChip(
                            selected = uiState.selectedCatalogCategory == categoryEl,
                            onClick = { onCategorySelect(if (uiState.selectedCatalogCategory == categoryEl) null else categoryEl) },
                            label = { Text(categoryEl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No Greek supermarket products match your active filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onClearFilters,
                            modifier = Modifier.testTag("clear_catalog_filters_button")
                        ) {
                            Text("Clear All Filters")
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { product ->
                CatalogProductCard(
                    product = product,
                    inBasket = product.id in activeBasketIds,
                    isPantryOwned = product.id in uiState.pantryOwnedProductIds,
                    isPriceEdited = product.id in uiState.customPrices,
                    languageMode = uiState.languageMode,
                    onTogglePantry = { onTogglePantryOwned(product.id) },
                    onClick = { onProductClick(product) }
                )
            }
        }
    }
}

@Composable
private fun CatalogProductCard(
    product: SupermarketProduct,
    inBasket: Boolean,
    isPantryOwned: Boolean,
    isPriceEdited: Boolean,
    languageMode: LanguageMode,
    onTogglePantry: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("catalog_card_${product.id}"),
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                    Icon(
                        imageVector = categoryIcon(product.categoryEl),
                        contentDescription = product.categoryEn,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(9.dp).size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(displayPrimaryProductName(product, languageMode), style = MaterialTheme.typography.titleMedium)
                    val sub = if (languageMode == LanguageMode.BILINGUAL) "${product.nameEn} • ${product.packageSize}" else product.packageSize
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayCategoryPrimary(product.categoryEl, product.categoryEn, languageMode),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        if (inBasket) {
                            BadgePill("In Plan", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        if (product.isCustom) {
                            BadgePill("Custom", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                        } else if (isPriceEdited) {
                            BadgePill("Edited €", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = if (isPantryOwned) "€0.00" else "€${MealPlanValidator.formatEur(product.priceEur)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePantry,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("catalog_pantry_btn_${product.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = if (isPantryOwned) "Owned at home" else "Mark as at home",
                        tint = if (isPantryOwned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(color = bg, shape = RoundedCornerShape(4.dp)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
    }
}
