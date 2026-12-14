package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LanguageMode
import com.example.data.MealPlanValidator
import com.example.data.ProductCatalogRepository
import com.example.data.SupermarketProduct
import com.example.ui.displayCategoryPrimary
import com.example.ui.displayPrimaryProductName

@Composable
fun ProductDetailDialog(
    product: SupermarketProduct,
    languageMode: LanguageMode,
    packagesInBasket: Int?,
    usedInMealsCount: Int?,
    hasActivePlan: Boolean,
    isPantryOwned: Boolean,
    onTogglePantryOwned: () -> Unit,
    onAdjustPackages: ((Int) -> Unit)?,
    onAddToBasket: (() -> Unit)?,
    onRemoveFromBasket: (() -> Unit)?,
    onSaveCustomPrice: (Double) -> Unit,
    onResetPrice: (() -> Unit)?,
    onDeleteCustomProduct: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var priceInput by remember(product.id, product.priceEur) {
        mutableStateOf(MealPlanValidator.formatEur(product.priceEur))
    }
    val parsedPrice = priceInput.replace(",", ".").toDoubleOrNull()
    val priceError = when {
        priceInput.isBlank() || parsedPrice == null -> "Enter a valid Euro price"
        parsedPrice < 0.10 -> "Minimum price is €0.10"
        parsedPrice > 500.0 -> "Maximum price is €500.00"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = displayPrimaryProductName(product, languageMode), style = MaterialTheme.typography.headlineSmall)
                if (languageMode == LanguageMode.BILINGUAL) {
                    Text(
                        text = product.nameEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Category: ${displayCategoryPrimary(product.categoryEl, product.categoryEn, languageMode)}", style = MaterialTheme.typography.bodyMedium)
                Text("Package: ${product.packageSize}", style = MaterialTheme.typography.bodyMedium)
                if (product.defaultPriceEur != null && product.defaultPriceEur != product.priceEur) {
                    Text(
                        text = "Base catalog price: €${MealPlanValidator.formatEur(product.defaultPriceEur)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(",", ".").filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 6) priceInput = cleaned
                    },
                    label = { Text("Unit Price (€)") },
                    isError = priceError != null,
                    supportingText = if (priceError != null) ({ Text(priceError) }) else null,
                    trailingIcon = {
                        TextButton(
                            onClick = { if (priceError == null && parsedPrice != null) onSaveCustomPrice(parsedPrice) },
                            enabled = priceError == null,
                            modifier = Modifier.testTag("dialog_save_price_button")
                        ) { Text("Save") }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_price_input")
                )

                if (onResetPrice != null) {
                    TextButton(onClick = onResetPrice) { Text("Reset to default price") }
                }

                if (packagesInBasket != null && usedInMealsCount != null) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = "$packagesInBasket pkg(s) in basket • Used in $usedInMealsCount meal(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    if (onAdjustPackages != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Packages to buy", style = MaterialTheme.typography.labelLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = { onAdjustPackages(packagesInBasket - 1) },
                                    enabled = packagesInBasket > 1,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("dialog_decrement_pkg")
                                ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease packages") }
                                Text("$packagesInBasket", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 10.dp))
                                FilledTonalIconButton(
                                    onClick = { onAdjustPackages(packagesInBasket + 1) },
                                    enabled = packagesInBasket < 9,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("dialog_increment_pkg")
                                ) { Icon(Icons.Rounded.Add, contentDescription = "Increase packages") }
                            }
                        }
                    }
                    if (onRemoveFromBasket != null) {
                        OutlinedButton(
                            onClick = onRemoveFromBasket,
                            modifier = Modifier.fillMaxWidth().testTag("dialog_remove_basket_btn")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Remove from Grocery List")
                        }
                    }
                } else if (hasActivePlan && onAddToBasket != null) {
                    OutlinedButton(
                        onClick = onAddToBasket,
                        modifier = Modifier.fillMaxWidth().testTag("dialog_add_basket_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Add to Active Grocery List")
                    }
                }

                if (onDeleteCustomProduct != null) {
                    TextButton(onClick = onDeleteCustomProduct, modifier = Modifier.testTag("dialog_delete_custom_product")) {
                        Text("Delete Custom Product", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            TextButton(onClick = onTogglePantryOwned, modifier = Modifier.testTag("dialog_pantry_toggle")) {
                Text(if (isPantryOwned) "Need to Buy" else "Mark At Home (€0)")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomProductDialog(
    onSave: (nameEl: String, nameEn: String, categoryEl: String, categoryEn: String, packageSize: String, priceEur: Double, dietTags: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var nameEl by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var packageSize by remember { mutableStateOf("500g") }
    var priceInput by remember { mutableStateOf("2.50") }
    var selectedCategory by remember { mutableStateOf("Παντοπωλείο & Έλαια" to "Pantry & Oils") }
    var selectedTags by remember { mutableStateOf(setOf("vegetarian", "gluten_free")) }

    val categoryOptions = listOf(
        "Κρέας & Ψάρι" to "Meat & Fish",
        "Γαλακτοκομικά & Αυγά" to "Dairy & Eggs",
        "Λαχανικά" to "Vegetables",
        "Φρούτα" to "Fruits",
        "Ζυμαρικά & Όσπρια" to "Pasta & Legumes",
        "Παντοπωλείο & Έλαια" to "Pantry & Oils",
        "Αρτοποιία & Πρωινό" to "Bakery & Breakfast"
    )
    val parsedPrice = priceInput.replace(",", ".").toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Product", style = MaterialTheme.typography.headlineSmall) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = nameEl,
                        onValueChange = { nameEl = it },
                        label = { Text("Greek Name *") },
                        placeholder = { Text("e.g. Χαλβάς ταχινένιος") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_prod_name_el")
                    )
                }
                item {
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text("English Name") },
                        placeholder = { Text("e.g. Sesame Halva") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_prod_name_en")
                    )
                }
                item {
                    OutlinedTextField(
                        value = packageSize,
                        onValueChange = { packageSize = it },
                        label = { Text("Package Size") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { raw ->
                            val c = raw.replace(",", ".").filter { it.isDigit() || it == '.' }
                            if (c.count { it == '.' } <= 1) priceInput = c
                        },
                        label = { Text("Price (€)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("custom_prod_price")
                    )
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoryOptions.forEach { pair ->
                            FilterChip(
                                selected = selectedCategory.first == pair.first,
                                onClick = { selectedCategory = pair },
                                label = { Text(pair.first) }
                            )
                        }
                    }
                }
                item {
                    Text("Diet Tags", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("vegan", "vegetarian", "gluten_free", "high_protein", "budget").forEach { tag ->
                            FilterChip(
                                selected = tag in selectedTags,
                                onClick = { selectedTags = if (tag in selectedTags) selectedTags - tag else selectedTags + tag },
                                label = { Text(tag.replace("_", " ")) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameEl.isNotBlank() && parsedPrice != null && parsedPrice >= 0.1) {
                        onSave(nameEl, nameEn, selectedCategory.first, selectedCategory.second, packageSize, parsedPrice, selectedTags.toList())
                    }
                },
                enabled = nameEl.isNotBlank() && parsedPrice != null && parsedPrice >= 0.1,
                modifier = Modifier.testTag("save_custom_product_btn")
            ) { Text("Add Product") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddItemToBasketDialog(
    catalog: List<SupermarketProduct>,
    languageMode: LanguageMode,
    onAddProduct: (SupermarketProduct) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(catalog, query) {
        val q = ProductCatalogRepository.normalizeForSearch(query)
        catalog.filter {
            q.isBlank() ||
                ProductCatalogRepository.normalizeForSearch(it.nameEl).contains(q) ||
                ProductCatalogRepository.normalizeForSearch(it.nameEn).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Item to Grocery List", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Greek or English item") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_basket_search")
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { prod ->
                        Surface(
                            onClick = { onAddProduct(prod) },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayPrimaryProductName(prod, languageMode), style = MaterialTheme.typography.titleSmall)
                                    val sub = if (languageMode == LanguageMode.BILINGUAL) "${prod.nameEn} • ${prod.packageSize}" else prod.packageSize
                                    Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("€${MealPlanValidator.formatEur(prod.priceEur)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
