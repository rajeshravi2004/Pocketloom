package app.pocketloom

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pocketloom.ui.Highlighted
import app.pocketloom.ui.Onboarding
import app.pocketloom.ui.PocketloomTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun onboardingExplainsAndAsksForAccess() {
        var asked = false
        compose.setContent { PocketloomTheme("light") { Onboarding(onAllow = { asked = true }) } }
        compose.onNodeWithText("Find anything you ever screenshotted.").assertIsDisplayed()
        compose.onNodeWithText("Fully offline").assertIsDisplayed()
        compose.onNodeWithTag("allow").performClick()
        assertTrue(asked)
    }

    @Test
    fun searchSnippetHidesMatchMarkers() {
        compose.setContent { PocketloomTheme("light") { Highlighted("Free ⟦WiFi⟧ for customers") } }
        compose.onNodeWithText("Free WiFi for customers").assertIsDisplayed()
    }
}
