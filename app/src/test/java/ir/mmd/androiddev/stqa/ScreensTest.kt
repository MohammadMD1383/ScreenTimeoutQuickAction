package ir.mmd.androiddev.stqa

import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The window is tall enough to show every screen without scrolling. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w400dp-h1400dp-mdpi")
class ScreensTest {
	@get:Rule
	val rule = createAndroidComposeRule<MainActivity>()

	private val app get() = rule.activity.app

	/** The shape on the home screen turns forever, so the clock has to be moved by hand. */
	private fun settle() = rule.mainClock.advanceTimeBy(2000)

	@Before
	fun setUp() {
		Settings.System.putInt(rule.activity.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60_000)
		rule.mainClock.autoAdvance = false
		settle()
	}

	@Test
	fun `choosing a timeout applies it`() {
		rule.onNodeWithText("5m").performClick()
		settle()

		assertEquals(Timeout(5.minutes), app.screenTimeout.current)
	}

	@Test
	fun `keep awake starts and stops`() {
		rule.onNodeWithText("Start").performClick()
		settle()
		assertNotNull(app.keepAwake.session.value)

		rule.onNodeWithText("Stop").performClick()
		settle()
		assertEquals(Timeout(1.minutes), app.screenTimeout.current)
	}

	@Test
	fun `the tile's timeouts can be chosen and deleted`() {
		val custom = Timeout(45.seconds)
		app.settings.update { it.copy(customTimeouts = setOf(custom)) }
		rule.onNodeWithText("Quick Settings tiles").performClick()
		settle()

		rule.onNodeWithText("45 seconds").performClick()
		settle()
		rule.onNodeWithText("45 seconds").assertIsOn()
		assertTrue(custom in app.settings.settings.value.cycle)

		rule.onNodeWithContentDescription("Delete 45 seconds").performClick()
		settle()
		rule.onNodeWithText("45 seconds").assertDoesNotExist()
		assertFalse(custom in app.settings.settings.value.cycle)
	}

	@Test
	fun `the open screen survives recreation`() {
		rule.onNodeWithContentDescription("Settings").performClick()
		settle()
		rule.activityRule.scenario.recreate()
		settle()

		rule.onNodeWithText("Wallpaper colors").assertIsDisplayed()
	}
}
