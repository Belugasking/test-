package com.example.data

import java.util.UUID
import kotlin.math.roundToInt

object MealPlanValidator {

    private val EMPTY_LEFTOVER_TOKENS = setOf(
        "none", "n/a", "na", "null", "-", "—", "no", "fresh", "όχι", "οχι", "κανένα", "κανενα"
    )

    fun sanitizeLeftoverNote(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.lowercase() in EMPTY_LEFTOVER_TOKENS) "" else trimmed
    }

    fun filterCatalogForGoals(
        catalog: List<SupermarketProduct>,
        goals: List<DietaryGoal>
    ): List<SupermarketProduct> {
        return catalog.filter { product ->
            val tags = product.dietTags.toSet()
            val passesVegan = DietaryGoal.VEGAN !in goals || "vegan" in tags
            val passesVegetarian = DietaryGoal.VEGETARIAN !in goals || "vegetarian" in tags || "vegan" in tags
            val passesGlutenFree = DietaryGoal.GLUTEN_FREE !in goals || "gluten_free" in tags
            passesVegan && passesVegetarian && passesGlutenFree
        }
    }

    fun toPlannedMeal(
        rawMeal: RawAiMeal,
        catalogById: Map<String, SupermarketProduct>
    ): PlannedMeal {
        val validProducts = rawMeal.productIds
            .distinct()
            .mapNotNull { catalogById[it] }
        return PlannedMeal(
            mealType = rawMeal.mealType,
            titleEl = rawMeal.titleEl.trim(),
            titleEn = rawMeal.titleEn.trim(),
            description = rawMeal.description.trim(),
            usesLeftoversFrom = sanitizeLeftoverNote(rawMeal.usesLeftoversFrom),
            prepMinutes = rawMeal.prepMinutes.coerceIn(5, 180),
            caloriesPerServing = rawMeal.caloriesPerServing.coerceIn(100, 1800),
            proteinGrams = rawMeal.proteinGrams.coerceIn(2, 120),
            cookingSteps = rawMeal.cookingSteps.map { it.trim() }.filter { it.isNotBlank() },
            leftoverStorageTip = sanitizeLeftoverNote(rawMeal.leftoverStorageTip),
            ingredients = validProducts
        )
    }

    fun validateAndBuild(
        rawPlan: RawAiMealPlan,
        request: PlannerRequest,
        catalog: List<SupermarketProduct>
    ): WeeklyMealPlanResult {
        val allowedCatalog = filterCatalogForGoals(catalog, request.dietaryGoals)
        val catalogById = allowedCatalog.associateBy { it.id }

        val mealUsageCount = mutableMapOf<String, Int>()
        val targetDays = request.daysCount.coerceIn(5, 7)
        val validatedDays = rawPlan.days.take(targetDays).map { rawDay ->
            val validMeals = rawDay.meals.map { rawMeal ->
                val planned = toPlannedMeal(rawMeal, catalogById)
                planned.ingredients.forEach { prod ->
                    mealUsageCount[prod.id] = (mealUsageCount[prod.id] ?: 0) + 1
                }
                planned
            }
            DayMealPlan(
                dayNameEl = rawDay.dayNameEl.trim(),
                dayNameEn = rawDay.dayNameEn.trim(),
                meals = validMeals
            )
        }

        val quantityMap = linkedMapOf<String, Int>()
        val noteMap = mutableMapOf<String, String>()

        for (item in rawPlan.shoppingList) {
            if (catalogById.containsKey(item.productId) && item.packagesToBuy > 0) {
                quantityMap[item.productId] = (quantityMap[item.productId] ?: 0) + item.packagesToBuy
                if (item.usageNote.isNotBlank()) {
                    noteMap[item.productId] = item.usageNote.trim()
                }
            }
        }

        for ((productId, count) in mealUsageCount) {
            if (count > 0 && !quantityMap.containsKey(productId)) {
                quantityMap[productId] = 1
            }
        }

        // Pantry-owned items cost €0 against the supermarket checkout budget
        var adjustedNote: String? = null
        fun currentToBuyCents(): Int {
            return quantityMap.entries.sumOf { (id, qty) ->
                if (id in request.pantryOwnedIds) 0
                else ((catalogById[id]?.priceEur ?: 0.0) * 100.0).roundToInt() * qty
            }
        }

        val budgetCents = (request.budgetEur * 100.0).roundToInt()
        if (currentToBuyCents() > budgetCents) {
            val multiPkgCandidates = quantityMap.entries
                .filter { it.value > 1 && it.key !in request.pantryOwnedIds }
                .sortedByDescending { (id, _) -> catalogById[id]?.priceEur ?: 0.0 }
                .map { it.key }

            for (id in multiPkgCandidates) {
                while ((quantityMap[id] ?: 0) > 1 && currentToBuyCents() > budgetCents) {
                    quantityMap[id] = quantityMap.getValue(id) - 1
                    adjustedNote = "Package quantities adjusted to keep total within €${formatEur(request.budgetEur)}."
                }
            }

            if (currentToBuyCents() > budgetCents) {
                val singlePkgCandidates = quantityMap.keys
                    .filter { it !in request.pantryOwnedIds }
                    .sortedWith(
                        compareBy<String> { mealUsageCount[it] ?: 0 }
                            .thenByDescending { catalogById[it]?.priceEur ?: 0.0 }
                    )
                for (id in singlePkgCandidates) {
                    if (currentToBuyCents() <= budgetCents) break
                    if (quantityMap.size <= 3) break

                    val wouldLeaveEmptyMeal = validatedDays.any { day ->
                        day.meals.any { meal ->
                            val remainingAfterDrop = meal.ingredients.count { it.id != id && it.id in quantityMap }
                            meal.ingredients.any { it.id == id } && remainingAfterDrop == 0
                        }
                    }
                    if (!wouldLeaveEmptyMeal) {
                        quantityMap.remove(id)
                        adjustedNote = "Trimmed optional extras so your basket stays within €${formatEur(request.budgetEur)}."
                    }
                }
            }

            if (currentToBuyCents() > budgetCents) {
                val essentialTotal = currentToBuyCents() / 100.0
                adjustedNote = "Minimum full-package basket for ${request.peopleCount} people is €${formatEur(essentialTotal)}. Consider increasing budget or marking pantry staples as owned."
            }
        }

        val activeProductIds = quantityMap.keys
        val finalDays = validatedDays.map { day ->
            day.copy(
                meals = day.meals.map { meal ->
                    meal.copy(ingredients = meal.ingredients.filter { it.id in activeProductIds })
                }
            )
        }

        return rebuildPlanSummary(
            id = UUID.randomUUID().toString(),
            createdAtMillis = System.currentTimeMillis(),
            request = request,
            strategySummary = rawPlan.strategySummary.trim(),
            days = finalDays,
            quantityMap = quantityMap,
            noteMap = noteMap,
            catalogById = catalogById,
            adjustedNote = adjustedNote
        )
    }

    private fun rebuildPlanSummary(
        id: String,
        createdAtMillis: Long,
        request: PlannerRequest,
        strategySummary: String,
        days: List<DayMealPlan>,
        quantityMap: Map<String, Int>,
        noteMap: Map<String, String>,
        catalogById: Map<String, SupermarketProduct>,
        adjustedNote: String?
    ): WeeklyMealPlanResult {
        val mealUsageCount = mutableMapOf<String, Int>()
        days.forEach { day ->
            day.meals.forEach { meal ->
                meal.ingredients.forEach { prod ->
                    mealUsageCount[prod.id] = (mealUsageCount[prod.id] ?: 0) + 1
                }
            }
        }

        val groceryItems = quantityMap.entries.mapNotNull { (prodId, qty) ->
            val product = catalogById[prodId] ?: return@mapNotNull null
            val lineTotal = roundCents(product.priceEur * qty)
            val count = mealUsageCount[prodId] ?: 1
            val defaultNote = if (count > 1) "Used across $count meals" else "Single-meal feature"
            GroceryListItem(
                product = product,
                packagesToBuy = qty,
                lineTotalEur = lineTotal,
                usedInMealsCount = count,
                usageNote = noteMap[prodId]?.takeIf { it.isNotBlank() } ?: defaultNote
            )
        }

        val grouped = groupGroceryItems(groceryItems)
        val totalCost = roundCents(groceryItems.sumOf { it.lineTotalEur })
        val totalPackages = groceryItems.sumOf { it.packagesToBuy }
        val leftoverMeals = days.sumOf { day ->
            day.meals.count { it.usesLeftoversFrom.isNotBlank() }
        }
        val goalsSummary = if (request.dietaryGoals.isEmpty()) {
            "Mediterranean"
        } else {
            request.dietaryGoals.joinToString(" • ") { it.labelEn }
        }

        return WeeklyMealPlanResult(
            id = id,
            createdAtMillis = createdAtMillis,
            budgetEur = request.budgetEur,
            peopleCount = request.peopleCount,
            daysCount = days.size.coerceAtLeast(1),
            storeName = request.storeName,
            dietarySummary = goalsSummary,
            strategySummary = strategySummary,
            days = days,
            groceryGroups = grouped,
            totalCostEur = totalCost,
            totalPackages = totalPackages,
            leftoverMealsCount = leftoverMeals,
            budgetAdjustedNote = adjustedNote
        )
    }

    private fun groupGroceryItems(groceryItems: List<GroceryListItem>): List<GroceryCategoryGroup> {
        val categoryIndex = ProductCatalogRepository.CATEGORY_ORDER.withIndex().associate { it.value to it.index }
        return groceryItems
            .groupBy { it.product.categoryEl }
            .entries
            .sortedBy { categoryIndex[it.key] ?: Int.MAX_VALUE }
            .map { (catEl, items) ->
                val sortedItems = items.sortedBy { it.product.nameEl }
                GroceryCategoryGroup(
                    categoryEl = catEl,
                    categoryEn = sortedItems.firstOrNull()?.product?.categoryEn ?: catEl,
                    items = sortedItems,
                    categoryTotalEur = roundCents(sortedItems.sumOf { it.lineTotalEur })
                )
            }
    }

    fun recalculatePackages(
        plan: WeeklyMealPlanResult,
        productId: String,
        newPackages: Int
    ): WeeklyMealPlanResult {
        val clamped = newPackages.coerceIn(1, 9)
        val updatedGroups = plan.groceryGroups.map { group ->
            val updatedItems = group.items.map { item ->
                if (item.product.id == productId) {
                    item.copy(
                        packagesToBuy = clamped,
                        lineTotalEur = roundCents(item.product.priceEur * clamped)
                    )
                } else {
                    item
                }
            }
            group.copy(
                items = updatedItems,
                categoryTotalEur = roundCents(updatedItems.sumOf { it.lineTotalEur })
            )
        }
        val allItems = updatedGroups.flatMap { it.items }
        return plan.copy(
            groceryGroups = updatedGroups,
            totalCostEur = roundCents(allItems.sumOf { it.lineTotalEur }),
            totalPackages = allItems.sumOf { it.packagesToBuy }
        )
    }

    fun addProductToPlan(
        plan: WeeklyMealPlanResult,
        product: SupermarketProduct
    ): WeeklyMealPlanResult {
        val allItems = plan.groceryGroups.flatMap { it.items }.toMutableList()
        val existingIdx = allItems.indexOfFirst { it.product.id == product.id }
        if (existingIdx >= 0) {
            val existing = allItems[existingIdx]
            return recalculatePackages(plan, product.id, existing.packagesToBuy + 1)
        }
        val mealCount = plan.days.sumOf { d -> d.meals.count { m -> m.ingredients.any { it.id == product.id } } }
        allItems.add(
            GroceryListItem(
                product = product,
                packagesToBuy = 1,
                lineTotalEur = roundCents(product.priceEur),
                usedInMealsCount = mealCount,
                usageNote = if (mealCount > 0) "Used across $mealCount meal(s)" else "Added manually to basket"
            )
        )
        val grouped = groupGroceryItems(allItems)
        return plan.copy(
            groceryGroups = grouped,
            totalCostEur = roundCents(allItems.sumOf { it.lineTotalEur }),
            totalPackages = allItems.sumOf { it.packagesToBuy }
        )
    }

    fun removeProductFromPlan(
        plan: WeeklyMealPlanResult,
        productId: String
    ): WeeklyMealPlanResult {
        val remaining = plan.groceryGroups
            .flatMap { it.items }
            .filter { it.product.id != productId }
        val grouped = groupGroceryItems(remaining)
        return plan.copy(
            groceryGroups = grouped,
            totalCostEur = roundCents(remaining.sumOf { it.lineTotalEur }),
            totalPackages = remaining.sumOf { it.packagesToBuy }
        )
    }

    fun repricePlan(
        plan: WeeklyMealPlanResult,
        catalogById: Map<String, SupermarketProduct>,
        storeName: String
    ): WeeklyMealPlanResult {
        val updatedDays = plan.days.map { day ->
            day.copy(
                meals = day.meals.map { meal ->
                    meal.copy(
                        ingredients = meal.ingredients.map { prod -> catalogById[prod.id] ?: prod }
                    )
                }
            )
        }
        val updatedItems = plan.groceryGroups.flatMap { it.items }.map { item ->
            val freshProduct = catalogById[item.product.id] ?: item.product
            item.copy(
                product = freshProduct,
                lineTotalEur = roundCents(freshProduct.priceEur * item.packagesToBuy)
            )
        }
        val grouped = groupGroceryItems(updatedItems)
        return plan.copy(
            storeName = storeName,
            days = updatedDays,
            groceryGroups = grouped,
            totalCostEur = roundCents(updatedItems.sumOf { it.lineTotalEur }),
            totalPackages = updatedItems.sumOf { it.packagesToBuy }
        )
    }

    fun replaceMealInPlan(
        plan: WeeklyMealPlanResult,
        dayIndex: Int,
        mealIndex: Int,
        newMeal: PlannedMeal
    ): WeeklyMealPlanResult {
        val updatedDays = plan.days.mapIndexed { dIdx, day ->
            if (dIdx != dayIndex) day
            else day.copy(
                meals = day.meals.mapIndexed { mIdx, meal ->
                    if (mIdx == mealIndex) newMeal else meal
                }
            )
        }
        val usageCounts = mutableMapOf<String, Int>()
        updatedDays.forEach { d ->
            d.meals.forEach { m ->
                m.ingredients.forEach { p -> usageCounts[p.id] = (usageCounts[p.id] ?: 0) + 1 }
            }
        }
        val updatedGroups = plan.groceryGroups.map { group ->
            group.copy(
                items = group.items.map { item ->
                    item.copy(usedInMealsCount = usageCounts[item.product.id] ?: 0)
                }
            )
        }
        val leftoverCount = updatedDays.sumOf { d -> d.meals.count { it.usesLeftoversFrom.isNotBlank() } }
        return plan.copy(
            days = updatedDays,
            groceryGroups = updatedGroups,
            leftoverMealsCount = leftoverCount
        )
    }

    fun roundCents(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun formatEur(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)
}
