package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUiFlowRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `home screen displays primary actions and navigates to libyana recharge keeping leading zeros`() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("select_carrier_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("scan_barcode_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_toggle_card").assertIsDisplayed()

        // Navigate to carrier selection
        composeTestRule.onNodeWithTag("select_carrier_card").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("libyana_carrier_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("almadar_carrier_card").assertIsDisplayed()

        // Select Libyana
        composeTestRule.onNodeWithTag("libyana_carrier_card").performClick()
        composeTestRule.waitForIdle()

        // Enter card code with leading zeros
        composeTestRule.onNodeWithTag("card_code_input").performTextInput("00987654")
        composeTestRule.waitForIdle()

        // Verify live USSD preview keeps prefix 120, leading zeros, and '#'
        composeTestRule.onNodeWithTag("ussd_preview_text").assertTextEquals("*120*00987654#")
    }
}
