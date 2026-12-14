package com.example

import com.example.data.DietaryGoal
import com.example.data.MealPlanValidator
import com.example.data.PlannedMeal
import com.example.data.PlannerRequest
import com.example.data.ProductCatalogRepository
import com.example.data.RawAiDayPlan
import com.example.data.RawAiMeal
import com.example.data.RawAiMealPlan
import com.example.data.RawAiShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MealPlanValidatorTest {

    private fun loadCatalogFromAssets() = File("src/main/assets/greek_supermarket_products.json")
        .inputStream()
        .use { ProductCatalogRepository().loadFromStream(it) }

    @Test
    fun catalogContains60ValidGreekSupermarketProducts() {
        val catalog = loadCatalogFromAssets()
        assertEquals(60, catalog.size)
        assertEquals(60, catalog.map { it.id }.toSet().size)
        assertTrue(catalog.all { it.priceEur > 0.0 && it.packageSize.isNotBlank() && it.nameEl.isNotBlank() })

        val namesEl = catalog.joinToString(" ") { it.nameEl.lowercase() }
        assertTrue(namesEl.contains("κοτόπουλο φιλέτο"))
        assertTrue(namesEl.contains("φέτα"))
        assertTrue(namesEl.contains("μακαρόνια"))
        assertTrue(namesEl.contains("ελαιόλαδο"))
        assertTrue(namesEl.contains("φακές"))
        assertTrue(namesEl.contains("ντομάτες"))
    }

    @Test
    fun greekSearchNormalizationHandlesMissingAccentsAndFinalSigma() {
        val catalog = loadCatalogFromAssets()
        val olives = catalog.first { it.id == "prod_48" }
        val lentils = catalog.first { it.id == "prod_38" }

        assertTrue(
            ProductCatalogRepository.normalizeForSearch(olives.nameEl)
                .contains(ProductCatalogRepository.normalizeForSearch("ελιες"))
        )
        assertTrue(
            ProductCatalogRepository.normalizeForSearch(lentils.nameEl)
                .contains(ProductCatalogRepository.normalizeForSearch("φακες"))
        )
    }

    @Test
    fun validatorRejectsUnknownIdsSanitizesNoneLeftoversAndEnforcesBudget() {
        val catalog = loadCatalogFromAssets()
        val rawPlan = RawAiMealPlan(
            strategySummary = "Full packages with leftover lentil soup.",
            days = listOf(
                RawAiDayPlan(
                    dayNameEl = "Δευτέρα",
                    dayNameEn = "Monday",
                    meals = listOf(
                        RawAiMeal(
                            mealType = "Lunch",
                            titleEl = "Φακές σούπα",
                            titleEn = "Lentil soup",
                            description = "Simmer lentils with olive oil.",
                            usesLeftoversFrom = "None",
                            prepMinutes = 35,
                            caloriesPerServing = 480,
                            proteinGrams = 24,
                            cookingSteps = listOf("Rinse lentils", "Simmer with olive oil"),
                            leftoverStorageTip = "Refrigerate up to 3 days",
                            productIds = listOf("prod_38", "prod_45", "prod_999_fake")
                        ),
                        RawAiMeal(
                            mealType = "Dinner",
                            titleEl = "Φακές με φέτα",
                            titleEn = "Lentils with feta",
                            description = "Reheat leftover lentils with feta.",
                            usesLeftoversFrom = "Monday Lunch",
                            productIds = listOf("prod_38", "prod_09")
                        )
                    )
                )
            ),
            shoppingList = listOf(
                RawAiShoppingItem("prod_38", 1, "2 meals"),
                RawAiShoppingItem("prod_09", 1, "Salads & lentils"),
                RawAiShoppingItem("prod_45", 2, "Cooking oil"),
                RawAiShoppingItem("prod_999_fake", 3, "Invalid")
            )
        )

        val result = MealPlanValidator.validateAndBuild(
            rawPlan = rawPlan,
            request = PlannerRequest(budgetEur = 20.0, peopleCount = 2, dietaryGoals = listOf(DietaryGoal.MEDITERRANEAN)),
            catalog = catalog
        )

        assertTrue("Expected total ${result.totalCostEur} <= 20.0", result.totalCostEur <= 20.0)
        assertEquals(1, result.leftoverMealsCount)
        assertEquals("", result.days.first().meals.first().usesLeftoversFrom)
        assertEquals(35, result.days.first().meals.first().prepMinutes)
        assertEquals(2, result.days.first().meals.first().cookingSteps.size)
        val allIds = result.groceryGroups.flatMap { it.items }.map { it.product.id }
        assertFalse(allIds.contains("prod_999_fake"))
        assertTrue(result.groceryGroups.isNotEmpty())
    }

    @Test
    fun prePlanPantryItemsDoNotConsumeBudgetAndDaysCountCapsOutput() {
        val catalog = loadCatalogFromAssets()
        val rawDays = (1..7).map { d ->
            RawAiDayPlan(
                dayNameEl = "Day$d",
                dayNameEn = "Day$d",
                meals = listOf(
                    RawAiMeal(
                        mealType = "Lunch",
                        titleEl = "Φακές",
                        titleEn = "Lentils",
                        description = "Cook lentils in olive oil.",
                        productIds = listOf("prod_38", "prod_45")
                    )
                )
            )
        }
        val rawPlan = RawAiMealPlan(
            strategySummary = "Pantry olive oil makes 5-day plan fit €15.",
            days = rawDays,
            shoppingList = listOf(
                RawAiShoppingItem("prod_38", 1, "Staple"),
                RawAiShoppingItem("prod_45", 1, "Olive oil already at home")
            )
        )

        val result = MealPlanValidator.validateAndBuild(
            rawPlan = rawPlan,
            request = PlannerRequest(
                budgetEur = 15.0,
                peopleCount = 2,
                dietaryGoals = listOf(DietaryGoal.MEDITERRANEAN),
                daysCount = 5,
                pantryOwnedIds = setOf("prod_45") // Expensive 1L olive oil owned at home!
            ),
            catalog = catalog
        )

        assertEquals(5, result.days.size)
        assertEquals(5, result.daysCount)
        val basketIds = result.groceryGroups.flatMap { it.items }.map { it.product.id }
        assertTrue("Pantry item still kept in basket summary at €0 checkout", "prod_45" in basketIds)
        assertTrue("Lentils still in basket", "prod_38" in basketIds)
    }

    @Test
    fun addRemoveBasketAndSwapMealMutationsWorkCleanly() {
        val catalog = loadCatalogFromAssets()
        val lentils = catalog.first { it.id == "prod_38" }
        val feta = catalog.first { it.id == "prod_09" }
        val rawPlan = RawAiMealPlan(
            strategySummary = "Simple plan.",
            days = listOf(
                RawAiDayPlan(
                    dayNameEl = "Δευτέρα",
                    dayNameEn = "Monday",
                    meals = listOf(
                        RawAiMeal(
                            mealType = "Lunch",
                            titleEl = "Φακές",
                            titleEn = "Lentils",
                            description = "Simmer lentils.",
                            productIds = listOf("prod_38")
                        )
                    )
                )
            ),
            shoppingList = listOf(RawAiShoppingItem("prod_38", 1, "Lunch"))
        )

        val initial = MealPlanValidator.validateAndBuild(
            rawPlan = rawPlan,
            request = PlannerRequest(budgetEur = 30.0, peopleCount = 2, dietaryGoals = listOf(DietaryGoal.MEDITERRANEAN)),
            catalog = catalog
        )
        assertEquals(1.85, initial.totalCostEur, 0.001)

        // Add feta manually
        val added = MealPlanValidator.addProductToPlan(initial, feta)
        assertEquals(2, added.totalPackages)
        assertEquals(MealPlanValidator.roundCents(lentils.priceEur + feta.priceEur), added.totalCostEur, 0.001)

        // Remove feta
        val removed = MealPlanValidator.removeProductFromPlan(added, feta.id)
        assertEquals(1, removed.totalPackages)
        assertEquals(lentils.priceEur, removed.totalCostEur, 0.001)

        // Swap meal
        val swappedMeal = PlannedMeal(
            mealType = "Lunch",
            titleEl = "Σαλάτα φακές",
            titleEn = "Lentil salad",
            description = "Cold lentil salad.",
            usesLeftoversFrom = "Sunday prep",
            prepMinutes = 10,
            caloriesPerServing = 390,
            proteinGrams = 19,
            cookingSteps = listOf("Toss lentils", "Serve cold"),
            leftoverStorageTip = "Keep chilled",
            ingredients = listOf(lentils)
        )
        val swappedPlan = MealPlanValidator.replaceMealInPlan(removed, 0, 0, swappedMeal)
        assertEquals("Σαλάτα φακές", swappedPlan.days[0].meals[0].titleEl)
        assertEquals(1, swappedPlan.leftoverMealsCount)
    }

    @Test
    fun repricePlanUpdatesItemTotalsCategoryTotalsAndStoreName() {
        val catalog = loadCatalogFromAssets()
        val lentils = catalog.first { it.id == "prod_38" }
        val feta = catalog.first { it.id == "prod_09" }
        val rawPlan = RawAiMealPlan(
            strategySummary = "Lentils with feta.",
            days = listOf(
                RawAiDayPlan(
                    dayNameEl = "Δευτέρα",
                    dayNameEn = "Monday",
                    meals = listOf(
                        RawAiMeal(
                            mealType = "Lunch",
                            titleEl = "Φακές με φέτα",
                            titleEn = "Lentils with feta",
                            description = "Serve lentils with feta.",
                            productIds = listOf("prod_38", "prod_09")
                        )
                    )
                )
            ),
            shoppingList = listOf(RawAiShoppingItem("prod_38", 2, "Double batch"))
        )

        val initial = MealPlanValidator.validateAndBuild(
            rawPlan = rawPlan,
            request = PlannerRequest(budgetEur = 30.0, peopleCount = 2, dietaryGoals = listOf(DietaryGoal.MEDITERRANEAN)),
            catalog = catalog
        )
        // Remove feta from basket, then manually re-add it; it still appears in Monday Lunch
        val withoutFeta = MealPlanValidator.removeProductFromPlan(initial, feta.id)
        val withFeta = MealPlanValidator.addProductToPlan(withoutFeta, feta)
        val fetaItem = withFeta.groceryGroups.flatMap { it.items }.first { it.product.id == "prod_09" }
        assertEquals(1, fetaItem.usedInMealsCount)

        // Now reprice catalog with custom prices + discount store name
        val repricedCatalog = catalog.associate { prod ->
            when (prod.id) {
                "prod_38" -> prod.id to prod.copy(priceEur = 1.50)
                "prod_09" -> prod.id to prod.copy(priceEur = 4.00)
                else -> prod.id to prod
            }
        }
        val repriced = MealPlanValidator.repricePlan(withFeta, repricedCatalog, storeName = "Discount Market")
        assertEquals("Discount Market", repriced.storeName)
        assertEquals(7.00, repriced.totalCostEur, 0.001) // 2*1.50 + 1*4.00
        assertEquals(lentils.categoryEl, repriced.groceryGroups.first { g -> g.items.any { it.product.id == "prod_38" } }.categoryEl)
        assertEquals(3.00, repriced.groceryGroups.first { g -> g.items.any { it.product.id == "prod_38" } }.categoryTotalEur, 0.001)
    }
}
