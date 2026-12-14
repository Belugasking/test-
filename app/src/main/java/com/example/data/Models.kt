package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupermarketProduct(
    val id: String,
    val nameEl: String,
    val nameEn: String,
    val categoryEl: String,
    val categoryEn: String,
    val packageSize: String,
    val priceEur: Double,
    val dietTags: List<String> = emptyList(),
    val isCustom: Boolean = false,
    val defaultPriceEur: Double? = null
)

enum class LanguageMode(val label: String) {
    BILINGUAL("EL+EN"),
    GREEK("Ελληνικά"),
    ENGLISH("English")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class StoreProfile(val label: String, val multiplier: Double) {
    DEFAULT("Standard Prices", 1.0),
    LIDL("Lidl (-8%)", 0.92),
    SKLAVENITIS("Sklavenitis", 1.0),
    MY_MARKET("My Market (+2%)", 1.02),
    AB("AB Vassilopoulos (+5%)", 1.05)
}

enum class CatalogSortOption(val label: String) {
    CATEGORY("Category"),
    PRICE_LOW("Price ↑"),
    PRICE_HIGH("Price ↓"),
    NAME_AZ("A–Z")
}

enum class DietaryGoal(
    val id: String,
    val labelEl: String,
    val labelEn: String,
    val promptInstruction: String
) {
    MEDITERRANEAN(
        id = "mediterranean",
        labelEl = "Μεσόγειος",
        labelEn = "Mediterranean",
        promptInstruction = "Classic balanced Greek Mediterranean diet with olive oil, legumes, vegetables, and moderate dairy/fish/poultry."
    ),
    HIGH_PROTEIN(
        id = "high_protein",
        labelEl = "Πρωτεΐνη+",
        labelEn = "High Protein",
        promptInstruction = "Prioritize protein-rich Greek staples like chicken breast, eggs, Greek yogurt, tuna, feta, and lentils."
    ),
    VEGETARIAN(
        id = "vegetarian",
        labelEl = "Χορτοφαγικό",
        labelEn = "Vegetarian",
        promptInstruction = "Strictly NO meat, poultry, or fish. Use eggs, dairy (feta, yogurt, graviera), legumes, vegetables, and grains."
    ),
    VEGAN(
        id = "vegan",
        labelEl = "Νηστίσιμο",
        labelEn = "Vegan / Fasting",
        promptInstruction = "Strictly plant-based (Νηστίσιμο): NO meat, fish, dairy, eggs, or honey. Use legumes, tahini, almond milk, olives, vegetables, fruits, and grains."
    ),
    ULTRA_BUDGET(
        id = "budget",
        labelEl = "Οικονομικό",
        labelEn = "Max Savings",
        promptInstruction = "Maximize value per euro using staples like lentils, beans, pasta, potatoes, rice, oats, and seasonal produce."
    ),
    GLUTEN_FREE(
        id = "gluten_free",
        labelEl = "Χωρίς Γλουτένη",
        labelEn = "Gluten-Free",
        promptInstruction = "Strictly NO wheat pasta, bread, wraps, pita, rusks, or bulgur. Use rice, potatoes, legumes, vegetables, meat, fish, eggs, and dairy."
    ),
    QUICK_MEALS(
        id = "quick",
        labelEl = "Γρήγορα 20'",
        labelEn = "Quick Prep",
        promptInstruction = "Prefer fast-cooking or ready-to-assemble meals under 20 minutes and batch-cooked leftovers."
    )
}

@JsonClass(generateAdapter = true)
data class PlannerRequest(
    val budgetEur: Double,
    val peopleCount: Int,
    val dietaryGoals: List<DietaryGoal>,
    val customNotes: String = "",
    val daysCount: Int = 7,
    val batchCookMode: Boolean = false,
    val pantryOwnedIds: Set<String> = emptySet(),
    val storeName: String = StoreProfile.DEFAULT.label
)

@JsonClass(generateAdapter = true)
data class RawAiMealPlan(
    val strategySummary: String,
    val days: List<RawAiDayPlan>,
    val shoppingList: List<RawAiShoppingItem>
)

@JsonClass(generateAdapter = true)
data class RawAiDayPlan(
    val dayNameEl: String,
    val dayNameEn: String,
    val meals: List<RawAiMeal>
)

@JsonClass(generateAdapter = true)
data class RawAiMeal(
    val mealType: String,
    val titleEl: String,
    val titleEn: String,
    val description: String,
    val usesLeftoversFrom: String = "",
    val prepMinutes: Int = 20,
    val caloriesPerServing: Int = 450,
    val proteinGrams: Int = 22,
    val cookingSteps: List<String> = emptyList(),
    val leftoverStorageTip: String = "",
    val productIds: List<String>
)

@JsonClass(generateAdapter = true)
data class RawAiShoppingItem(
    val productId: String,
    val packagesToBuy: Int,
    val usageNote: String = ""
)

@JsonClass(generateAdapter = true)
data class PlannedMeal(
    val mealType: String,
    val titleEl: String,
    val titleEn: String,
    val description: String,
    val usesLeftoversFrom: String,
    val prepMinutes: Int = 20,
    val caloriesPerServing: Int = 450,
    val proteinGrams: Int = 22,
    val cookingSteps: List<String> = emptyList(),
    val leftoverStorageTip: String = "",
    val ingredients: List<SupermarketProduct>
)

@JsonClass(generateAdapter = true)
data class DayMealPlan(
    val dayNameEl: String,
    val dayNameEn: String,
    val meals: List<PlannedMeal>
)

@JsonClass(generateAdapter = true)
data class GroceryListItem(
    val product: SupermarketProduct,
    val packagesToBuy: Int,
    val lineTotalEur: Double,
    val usedInMealsCount: Int,
    val usageNote: String
)

@JsonClass(generateAdapter = true)
data class GroceryCategoryGroup(
    val categoryEl: String,
    val categoryEn: String,
    val items: List<GroceryListItem>,
    val categoryTotalEur: Double
)

@JsonClass(generateAdapter = true)
data class WeeklyMealPlanResult(
    val id: String = "",
    val createdAtMillis: Long = 0L,
    val budgetEur: Double,
    val peopleCount: Int,
    val daysCount: Int = 7,
    val storeName: String = StoreProfile.DEFAULT.label,
    val dietarySummary: String,
    val strategySummary: String,
    val days: List<DayMealPlan>,
    val groceryGroups: List<GroceryCategoryGroup>,
    val totalCostEur: Double,
    val totalPackages: Int,
    val leftoverMealsCount: Int,
    val budgetAdjustedNote: String? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteMeal(
    val id: String,
    val meal: PlannedMeal,
    val savedAtMillis: Long
)
