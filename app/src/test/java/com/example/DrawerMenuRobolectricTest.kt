package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DrawerMenuRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun hamburgerMenu_displaysAllItemsInCards_andActionsWork() {
        // Open the hamburger ("três tracinhos") menu
        composeRule.onNodeWithTag("home_menu_button").performClick()
        composeRule.waitForIdle()

        // Verify all 6 menu card entries are displayed
        listOf(
            "drawer_home",
            "drawer_create",
            "drawer_formats",
            "drawer_theme_toggle",
            "drawer_share_app",
            "drawer_feedback"
        ).forEach { tag ->
            composeRule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed()
        }

        // Verify theme toggle card updates its label
        composeRule.onNodeWithTag("drawer_theme_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tema: Sistema").assertIsDisplayed()

        // Verify navigating via a menu card works
        composeRule.onNodeWithTag("drawer_formats").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("formats_back_button").assertIsDisplayed()
    }
}
