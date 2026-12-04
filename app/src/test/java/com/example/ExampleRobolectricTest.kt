package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.DataToggleMode
import com.example.data.MacroPreferences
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
    fun `app name matches Toque Rapido`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Toque Rápido", context.getString(R.string.app_name))
    }

    @Test
    fun `preferences store default 4s and 3s delays and bottom tap position`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = MacroPreferences.getInstance(context)
        prefs.resetDefaults()

        val config = prefs.config.value
        assertEquals(0.50f, config.tapXFraction, 0.001f)
        assertEquals(0.88f, config.tapYFraction, 0.001f)
        assertEquals(4, config.firstDelaySeconds)
        assertEquals(3, config.secondDelaySeconds)

        prefs.updateTapPosition(0.78f, 0.90f)
        prefs.updateDataToggleMode(DataToggleMode.QUICK_SETTINGS)
        assertEquals(0.78f, prefs.config.value.tapXFraction, 0.001f)
        assertEquals(0.90f, prefs.config.value.tapYFraction, 0.001f)
        assertEquals(DataToggleMode.QUICK_SETTINGS, prefs.config.value.dataToggleMode)
    }

    @Test
    fun `main screen renders key controls and updates preset position`() {
        composeRule.onNodeWithTag("enable_service_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tap_pad_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("preset_bottom_right").performScrollTo().performClick()
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = MacroPreferences.getInstance(context).config.value
        assertEquals(0.78f, config.tapXFraction, 0.01f)
        assertEquals(0.88f, config.tapYFraction, 0.01f)
    }
}
