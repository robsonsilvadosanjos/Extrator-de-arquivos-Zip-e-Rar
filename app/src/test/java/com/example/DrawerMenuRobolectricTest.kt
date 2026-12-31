package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
    fun settingsButton_displaysAllMovedOptions_andActionsWork() {
        // Hamburger ("três tracinhos") menu was removed from top bar
        composeRule.onNodeWithTag("home_menu_button").assertDoesNotExist()

        // Verify Estúdio de Compactação card is displayed on HomeScreen above Configurações
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_create_studio_card"))
        composeRule.onNodeWithTag("home_create_studio_card").assertIsDisplayed()

        // Scroll to the Settings button above Atividade recente and open it
        composeRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_settings_button"))
        composeRule.onNodeWithTag("home_settings_button").performClick()
        composeRule.waitForIdle()

        // Compactar, Operações, Formatos and top identity card were removed from SettingsScreen
        composeRule.onNodeWithTag("settings_nav_create").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_nav_home").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_nav_formats").assertDoesNotExist()
        composeRule.onAllNodesWithText("Atalhos, aparência, notificações e informações do aplicativo.")
            .let { nodes -> assert(nodes.fetchSemanticsNodes().isEmpty()) }

        // Verify remaining options are displayed inside SettingsScreen
        listOf(
            "settings_theme_toggle",
            "settings_notifications_row",
            "settings_share_app"
        ).forEach { tag ->
            composeRule.onNodeWithTag("settings_lazy_column")
                .performScrollToNode(hasTestTag(tag))
            composeRule.onNodeWithTag(tag).assertIsDisplayed()
        }

        // Verify theme toggle card updates its badge label
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_theme_toggle"))
        composeRule.onNodeWithTag("settings_theme_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Sistema").onFirst().assertIsDisplayed()

        // Verify returning to HomeScreen via back button works
        composeRule.onNodeWithTag("settings_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_lazy_column").assertIsDisplayed()
    }
}
