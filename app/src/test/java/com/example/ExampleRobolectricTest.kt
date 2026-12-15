package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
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
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Margo Bot Builder`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ربات ساز مارگو", appName)
    }

    @Test
    fun `navigate across dashboard studio my bots and settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hero_cf_action_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_create_bot_btn"))
        composeRule.onNodeWithTag("dashboard_create_bot_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_studio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("template_card_ai_assistant").performClick()

        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("deploy_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("deploy_list")
            .performScrollToNode(hasTestTag("platform_chip_RUBIKA"))
        composeRule.onNodeWithTag("platform_chip_RUBIKA").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("deploy_list")
            .performScrollToNode(hasTestTag("rubika_token_input"))
        composeRule.onNodeWithTag("rubika_token_input").assertIsDisplayed()
        composeRule.onNodeWithTag("deploy_list")
            .performScrollToNode(hasTestTag("deploy_bot_button"))
        composeRule.onNodeWithTag("deploy_bot_button").assertIsDisplayed()

        composeRule.onNodeWithTag("deploy_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cf_token_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("verify_cf_button"))
        composeRule.onNodeWithTag("verify_cf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("github_username_input"))
        composeRule.onNodeWithTag("github_username_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("github_apk_url_box"))
        composeRule.onNodeWithTag("github_apk_url_box").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_admin").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodesWithTag("admin_auth_username").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_auth_submit_btn").performScrollTo().assertIsDisplayed()
    }
}
