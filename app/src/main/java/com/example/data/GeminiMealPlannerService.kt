package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiMealPlanner"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 38_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiMealPlannerService {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val rawPlanAdapter = moshi.adapter(RawAiMealPlan::class.java)
    private val rawMealAdapter = moshi.adapter(RawAiMeal::class.java)

    private val mealItemSchema = Schema.obj(
        properties = mapOf(
            "mealType" to Schema.enumeration(
                values = listOf("Breakfast", "Lunch", "Dinner"),
                description = "Meal slot"
            ),
            "titleEl" to Schema.string(description = "Authentic Greek dish name"),
            "titleEn" to Schema.string(description = "English dish name"),
            "description" to Schema.string(description = "Concise 1-sentence dish summary under 14 words"),
            "usesLeftoversFrom" to Schema.string(
                description = "Empty string if freshly cooked, or short reference like 'Monday Lunch'"
            ),
            "prepMinutes" to Schema.integer(description = "Estimated prep + cook time in minutes (5..90)"),
            "caloriesPerServing" to Schema.integer(description = "Estimated kcal per adult serving (180..950)"),
            "proteinGrams" to Schema.integer(description = "Estimated protein grams per serving (5..70)"),
            "cookingSteps" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 crisp, actionable cooking or assembly steps (each under 12 words)"
            ),
            "leftoverStorageTip" to Schema.string(
                description = "Fridge/freezer tip if batch-cooked, or empty string if single-use"
            ),
            "productIds" to Schema.array(
                items = Schema.string(),
                description = "Exact prod_XX or custom IDs from the provided catalog used in this meal"
            )
        )
    )

    private val mealPlanSchema = Schema.obj(
        properties = mapOf(
            "strategySummary" to Schema.string(
                description = "1-2 concise sentences summarizing how full packages, pantry staples, and leftovers keep costs under budget."
            ),
            "days" to Schema.array(
                description = "Requested number of days (5 for Mon-Fri or 7 for Mon-Sun)",
                items = Schema.obj(
                    properties = mapOf(
                        "dayNameEl" to Schema.string(description = "Greek day name, e.g. Δευτέρα"),
                        "dayNameEn" to Schema.string(description = "English day name, e.g. Monday"),
                        "meals" to Schema.array(
                            description = "3 meals: Breakfast, Lunch, Dinner",
                            items = mealItemSchema
                        )
                    )
                )
            ),
            "shoppingList" to Schema.array(
                description = "Full packages to buy covering all planned days",
                items = Schema.obj(
                    properties = mapOf(
                        "productId" to Schema.string(description = "Exact product ID from the catalog"),
                        "packagesToBuy" to Schema.integer(description = "Whole number of full packages >= 1"),
                        "usageNote" to Schema.string(description = "Short note on how this package is shared across meals")
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are an expert Greek home economist and Mediterranean meal planner.
            Rules:
            1. Use ONLY products from the user-provided supermarket catalog, referencing them strictly by their exact `id`.
            2. Basic salt, black pepper, oregano, and tap water are free at home; any other food ingredient MUST be in the catalog.
            3. Account for FULL supermarket package sizes (e.g. 1L olive oil lasts all week; 500g lentils or pasta yields multiple portions).
            4. Deliberately reuse cooked batches and leftover ingredients across subsequent meals. Set `usesLeftoversFrom` strictly to "" if freshly cooked, or a short reference like "Monday Lunch" when reusing batch leftovers.
            5. Keep checkout cost `sum(packagesToBuy * priceEur)` EXCLUDING items marked already at home strictly LESS THAN OR EQUAL TO the user's weekly Euro budget (target 85%-92% of budget).
            6. Respect all dietary goals strictly (especially Vegetarian, Vegan/Νηστίσιμο, or Gluten-Free).
            7. Keep dish descriptions, 2-3 cookingSteps, and leftoverStorageTip crisp and concise so the JSON completes cleanly.
            """.trimIndent()
        )
    }

    private fun buildPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildSwapConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mealItemSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel: GenerativeModel by lazy {
        // gemini-4-hydrogen requires LOW/MEDIUM/HIGH (MINIMAL returns HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildPlanConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackPlanModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildPlanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primarySwapModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildSwapConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackSwapModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildSwapConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun generateMealPlan(
        request: PlannerRequest,
        catalog: List<SupermarketProduct>,
        onStreamingProgress: (charsReceived: Int, usingFallback: Boolean) -> Unit
    ): WeeklyMealPlanResult {
        val prompt = buildPlanPrompt(request, catalog)
        val rawJson = runWithFallback(
            primary = primaryPlanModel,
            fallback = fallbackPlanModel,
            onFallbackStart = { onStreamingProgress(0, true) }
        ) { model, isFallback ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingProgress(buffer.length, isFallback)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty meal plan response.")
        }

        val parsed = rawPlanAdapter.fromJson(rawJson)
            ?: throw IllegalStateException("Could not parse structured meal plan JSON.")

        return MealPlanValidator.validateAndBuild(parsed, request, catalog)
    }

    suspend fun swapSingleMeal(
        request: PlannerRequest,
        currentPlan: WeeklyMealPlanResult,
        dayIndex: Int,
        mealIndex: Int,
        catalog: List<SupermarketProduct>
    ): PlannedMeal {
        val day = currentPlan.days.getOrNull(dayIndex)
            ?: throw IllegalArgumentException("Invalid day index $dayIndex")
        val targetMeal = day.meals.getOrNull(mealIndex)
            ?: throw IllegalArgumentException("Invalid meal index $mealIndex")

        val eligibleCatalog = MealPlanValidator.filterCatalogForGoals(catalog, request.dietaryGoals)
        val basketIds = currentPlan.groceryGroups.flatMap { it.items }.map { it.product.id }.toSet()
        val allowedProducts = eligibleCatalog.filter {
            it.id in basketIds || it.id in request.pantryOwnedIds
        }.ifEmpty { eligibleCatalog }

        val allowedById = allowedProducts.associateBy { it.id }
        val allowedLines = allowedProducts.joinToString("\n") { p ->
            val tag = if (p.id in request.pantryOwnedIds) "pantry" else "in basket"
            "${p.id}|${p.nameEl} (${p.nameEn})|${p.packageSize}|$tag"
        }

        val goalsText = if (request.dietaryGoals.isEmpty()) {
            DietaryGoal.MEDITERRANEAN.labelEn
        } else {
            request.dietaryGoals.joinToString(", ") { it.labelEn }
        }

        val prompt = """
            Generate ONE alternative Greek dish to replace:
            - Slot: ${targetMeal.mealType} on ${day.dayNameEl} (${day.dayNameEn})
            - Previous dish to replace: ${targetMeal.titleEl} (${targetMeal.titleEn})
            - Household size: ${request.peopleCount} people
            - Dietary goals: $goalsText

            ZERO-COST CONSTRAINT:
            You MUST use ONLY product IDs from the already-purchased basket & pantry list below so the user pays €0 extra.
            Keep `mealType` strictly "${targetMeal.mealType}". Create a distinctly different dish from "${targetMeal.titleEn}".

            Available Zero-Cost Ingredients (id|name|packageSize|status):
            $allowedLines
        """.trimIndent()

        val rawJson = runWithFallback(
            primary = primarySwapModel,
            fallback = fallbackSwapModel,
            onFallbackStart = {}
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty meal swap response.")
        }

        val parsed = rawMealAdapter.fromJson(rawJson)
            ?: throw IllegalStateException("Could not parse swapped meal JSON.")

        return MealPlanValidator.toPlannedMeal(
            rawMeal = parsed.copy(mealType = targetMeal.mealType),
            catalogById = allowedById
        )
    }

    private fun buildPlanPrompt(request: PlannerRequest, catalog: List<SupermarketProduct>): String {
        val eligibleCatalog = MealPlanValidator.filterCatalogForGoals(catalog, request.dietaryGoals)
        val catalogLines = eligibleCatalog.joinToString("\n") { p ->
            val ownedMarker = if (p.id in request.pantryOwnedIds) "|ALREADY_AT_HOME_FREE" else ""
            "${p.id}|${p.nameEl} (${p.nameEn})|${p.categoryEn}|${p.packageSize}|€${MealPlanValidator.formatEur(p.priceEur)}$ownedMarker"
        }
        val goalsText = if (request.dietaryGoals.isEmpty()) {
            DietaryGoal.MEDITERRANEAN.promptInstruction
        } else {
            request.dietaryGoals.joinToString(" ") { "${it.labelEn}: ${it.promptInstruction}" }
        }
        val notesText = request.customNotes.trim().ifBlank { "None" }
        val dayScope = if (request.daysCount <= 5) {
            "5-day Greek workweek meal plan (Monday-Friday, 3 meals/day = 15 meals)"
        } else {
            "7-day Greek weekly meal plan (Monday-Sunday, 3 meals/day = 21 meals)"
        }
        val batchInstruction = if (request.batchCookMode) {
            "BATCH-COOK SUNDAY MODE ENABLED: Cook larger double-batch pots on Sunday/Monday and Wednesday (e.g. fakes, fasolada, chicken, rice, roasted veggies) and explicitly schedule them as Leftovers on busy weekdays."
        } else {
            "Reuse cooked leftovers intelligently across at least 3-5 meals."
        }
        val pantryLine = if (request.pantryOwnedIds.isEmpty()) {
            "None marked at home."
        } else {
            "${request.pantryOwnedIds.size} items marked ALREADY_AT_HOME_FREE (cost €0.00 against budget — prioritize cooking with these first!)."
        }

        return """
            Create a $dayScope.
            Parameters:
            - Weekly Checkout Budget: €${MealPlanValidator.formatEur(request.budgetEur)} (STRICT MAXIMUM for non-pantry items)
            - Number of People: ${request.peopleCount}
            - Store Profile: ${request.storeName}
            - Dietary Goals: $goalsText
            - Batch Cooking: $batchInstruction
            - Pantry Staples at Home: $pantryLine
            - Extra Preferences: $notesText

            ${eligibleCatalog.size}-Product Eligible Greek Supermarket Catalog (id|name|category|packageSize|priceEur):
            $catalogLines
        """.trimIndent()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        onFallbackStart: () -> Unit,
        block: suspend (model: GenerativeModel, isFallback: Boolean) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, false) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        onFallbackStart()
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, true) }
    }
}
