package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.IcastsApp
import com.example.ui.theme.IcastsTheme
import com.example.ui.viewmodel.IcastsViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun icastsApp_rendersHomeNavigatesAndOpensProfilePopover() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = IcastsViewModel(app)
        composeRule.setContent {
            IcastsTheme {
                IcastsApp(viewModel = vm)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_tab_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_profile_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("popover_settings_button").assertIsDisplayed()
    }
}
