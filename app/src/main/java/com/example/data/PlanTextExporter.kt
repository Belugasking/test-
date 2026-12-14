package com.example.data

object PlanTextExporter {

    fun buildShareableGroceryListText(
        plan: WeeklyMealPlanResult,
        pantryOwnedIds: Set<String>,
        checkedProductIds: Set<String>
    ): String {
        val toBuyItems = plan.groceryGroups.flatMap { it.items }.filter { it.product.id !in pantryOwnedIds }
        val checkoutTotal = MealPlanValidator.roundCents(toBuyItems.sumOf { it.lineTotalEur })

        return buildString {
            appendLine("🛒 Kalathi — Greek Weekly Grocery List (${plan.storeName})")
            appendLine("${plan.peopleCount} people • ${plan.daysCount} days • Budget €${MealPlanValidator.formatEur(plan.budgetEur)} • To Buy €${MealPlanValidator.formatEur(checkoutTotal)}")
            appendLine()
            if (toBuyItems.isEmpty()) {
                appendLine("All basket items are marked as already at home.")
            } else {
                plan.groceryGroups.forEach { group ->
                    val groupBuyItems = group.items.filter { it.product.id !in pantryOwnedIds }
                    if (groupBuyItems.isNotEmpty()) {
                        val catTotal = MealPlanValidator.roundCents(groupBuyItems.sumOf { it.lineTotalEur })
                        appendLine("▪ ${group.categoryEl} (${group.categoryEn}) — €${MealPlanValidator.formatEur(catTotal)}")
                        groupBuyItems.forEach { item ->
                            val check = if (item.product.id in checkedProductIds) "[x]" else "[ ]"
                            appendLine("  $check ${item.packagesToBuy}× ${item.product.nameEl} (${item.product.packageSize}) — €${MealPlanValidator.formatEur(item.lineTotalEur)}")
                        }
                        appendLine()
                    }
                }
            }
        }
    }

    fun buildShareableMealPlanText(
        plan: WeeklyMealPlanResult,
        pantryOwnedIds: Set<String>
    ): String {
        val toBuyTotal = MealPlanValidator.roundCents(
            plan.groceryGroups.flatMap { it.items }
                .filter { it.product.id !in pantryOwnedIds }
                .sumOf { it.lineTotalEur }
        )
        return buildString {
            appendLine("🍽 Kalathi — ${plan.daysCount}-Day Greek Meal Plan (${plan.peopleCount} people • ${plan.storeName})")
            appendLine("Budget €${MealPlanValidator.formatEur(plan.budgetEur)} • Checkout Total €${MealPlanValidator.formatEur(toBuyTotal)}")
            if (plan.strategySummary.isNotBlank()) appendLine(plan.strategySummary)
            appendLine()
            plan.days.forEach { day ->
                appendLine("📅 ${day.dayNameEl} (${day.dayNameEn})")
                day.meals.forEach { meal ->
                    val leftover = if (meal.usesLeftoversFrom.isNotBlank()) " [Leftovers: ${meal.usesLeftoversFrom}]" else ""
                    appendLine("  • ${meal.mealType}: ${meal.titleEl} (${meal.titleEn}) — ${meal.caloriesPerServing} kcal, ${meal.proteinGrams}g P$leftover")
                }
                appendLine()
            }
        }
    }
}
