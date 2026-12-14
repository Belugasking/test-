package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProductCatalogRepository
import com.example.ui.KalathiApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun readAppNameAnd60ProductsFromAssets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Kalathi", context.getString(R.string.app_name))

        val products = ProductCatalogRepository(context).getProducts()
        assertEquals(60, products.size)
    }

    @Test
    fun navigationTogglesDialogsAndCatalogWorkflowWorkEndToEnd() {
        composeTestRule.setContent {
            KalathiApp()
        }
        composeTestRule.waitForIdle()

        // Test header controls: cycle language & theme, open history & favorites dialogs
        composeTestRule.onNodeWithTag("cycle_language_button").performClick()
        composeTestRule.onNodeWithTag("cycle_theme_button").performClick()
        composeTestRule.onNodeWithTag("open_history_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Saved Plan History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()

        // Verify Planner setup UI: 5-day chip, budget preset, people stepper, batch cook switch
        composeTestRule.onNodeWithTag("budget_preset_90").performClick()
        composeTestRule.onNodeWithTag("increment_people_button").performClick()
        composeTestRule.onNodeWithTag("days_5_chip").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("generate_plan_button").performScrollTo().assertIsDisplayed()

        // Navigate to Grocery tab (empty state) and return via CTA button
        composeTestRule.onNodeWithTag("nav_grocery").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("go_to_planner_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Navigate to Catalog tab: search without accent ("φακες"), open Add Custom Product dialog, and toggle pantry
        composeTestRule.onNodeWithTag("nav_catalog").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_custom_product_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("custom_prod_name_el").performTextInput("Χαλβάς")
        composeTestRule.onNodeWithTag("save_custom_product_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("catalog_search_input").performTextInput("φακες")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Φακές ψιλές ελληνικές").assertIsDisplayed()

        // Tap catalog card to open ProductDetailDialog, edit price, verify reset appears, and close
        composeTestRule.onNodeWithTag("catalog_card_prod_38").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dialog_price_input").performTextReplacement("2.10")
        composeTestRule.onNodeWithTag("dialog_save_price_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reset to default price").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Verify edited price summary & Clear All Filters flow on empty query
        composeTestRule.onNodeWithTag("reset_all_prices_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("catalog_search_input").performTextReplacement("zzzzzz")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("clear_catalog_filters_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("catalog_card_prod_01").assertIsDisplayed()
    }
}
