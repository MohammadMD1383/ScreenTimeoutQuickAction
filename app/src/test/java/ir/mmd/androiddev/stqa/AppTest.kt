package ir.mmd.androiddev.stqa

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.service.quicksettings.Tile
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
class AppTest {
	private val app = ApplicationProvider.getApplicationContext<App>()
	private val twoMinutes = Timeout(2.minutes)

	@Before
	fun setUp() {
		Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, twoMinutes.millis)
	}

	@Test
	fun `settings of version 2 are kept`() {
		app.getSharedPreferences("ir.mmd.androidDev.stqa.sharedPrefs", Context.MODE_PRIVATE)
			.edit().putLong("timeouts", 0b1_0000_0110).commit()

		assertEquals(
			setOf(Timeout(30.seconds), Timeout(1.minutes), Timeout.Never),
			SettingsRepository(app).settings.value.cycle
		)
	}

	@Test
	fun `settings survive a restart`() {
		val custom = Timeout(45.seconds)
		val changed = AppSettings(
			cycle = setOf(custom, twoMinutes),
			customTimeouts = setOf(custom),
			tileAction = TileAction.Choose,
			keepAwakeMinutes = null,
			stopWhenScreenTurnsOff = false,
			themeMode = ThemeMode.Dark,
			dynamicColor = false
		)
		SettingsRepository(app).update { changed }

		assertEquals(changed, SettingsRepository(app).settings.value)
	}

	@Test
	fun `keep awake turns the timeout off and puts it back`() {
		app.keepAwake.start(15)
		assertEquals(Timeout.Never, app.screenTimeout.current)

		app.keepAwake.stop()
		assertEquals(twoMinutes, app.screenTimeout.current)
		assertNull(app.keepAwake.session.value)
	}

	@Test
	fun `starting twice still restores the original timeout`() {
		app.keepAwake.start(15)
		app.keepAwake.start(60)
		app.keepAwake.stop()

		assertEquals(twoMinutes, app.screenTimeout.current)
	}

	@Test
	fun `choosing a timeout ends keep awake`() {
		app.keepAwake.start(15)
		app.setTimeout(Timeout(30.seconds))

		assertEquals(Timeout(30.seconds), app.screenTimeout.current)
		assertNull(app.keepAwake.session.value)
	}

	@Test
	fun `a timeout changed elsewhere isn't overwritten`() {
		app.keepAwake.start(15)
		app.screenTimeout.current = Timeout(1.minutes)
		app.keepAwake.stop()

		assertEquals(Timeout(1.minutes), app.screenTimeout.current)
	}

	@Test
	fun `a session outlives the process and ends when it's overdue`() {
		app.keepAwake.start(15)
		val afterRestart = KeepAwake(app, app.screenTimeout)
		assertNotNull(afterRestart.session.value)

		ShadowSystemClock.advanceBy(Duration.ofMinutes(16))
		afterRestart.resume()

		assertEquals(twoMinutes, app.screenTimeout.current)
		assertNull(afterRestart.session.value)
	}

	@Test
	fun `a session from before a reboot is over`() {
		val now = SystemClock.elapsedRealtime()
		assertTrue(KeepAwakeSession(twoMinutes, startedAt = now + 1, endsAt = null).isOver(now))
	}

	@Test
	fun `restarting the device restores the timeout`() {
		app.keepAwake.start(null)
		RestoreReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

		assertEquals(twoMinutes, app.screenTimeout.current)
	}

	@Test
	fun `the service ends the session on time`() {
		app.keepAwake.start(1)
		val service = Robolectric.buildService(KeepAwakeService::class.java).create().startCommand(0, 1).get()
		assertNotNull(shadowOf(service).lastForegroundNotification)

		shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(59))
		assertEquals(Timeout.Never, app.screenTimeout.current)

		shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(2))
		assertEquals(twoMinutes, app.screenTimeout.current)
		assertTrue(shadowOf(service).isStoppedBySelf)
	}

	@Test
	fun `turning the screen off ends the session unless told otherwise`() {
		app.settings.update { it.copy(stopWhenScreenTurnsOff = false) }
		app.keepAwake.start(15)
		Robolectric.buildService(KeepAwakeService::class.java).create().startCommand(0, 1)

		app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
		shadowOf(app.mainLooper).idle()
		assertNotNull(app.keepAwake.session.value)

		app.settings.update { it.copy(stopWhenScreenTurnsOff = true) }
		app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
		shadowOf(app.mainLooper).idle()
		assertNull(app.keepAwake.session.value)
		assertEquals(twoMinutes, app.screenTimeout.current)
	}

	@Test
	fun `the tile steps through the cycle and updates itself immediately`() {
		app.settings.update { it.copy(cycle = setOf(Timeout(30.seconds), Timeout(5.minutes), Timeout.Never)) }
		app.screenTimeout.current = Timeout(77.seconds)
		val tile = Robolectric.setupService(ScreenTimeoutTile::class.java)

		// Click without onStartListening: tile UI must still reflect the new timeout immediately.
		tile.onClick()
		assertEquals(Timeout(5.minutes), app.screenTimeout.current)
		assertEquals("5 minutes", tile.qsTile.subtitle)
		assertEquals(Tile.STATE_INACTIVE, tile.qsTile.state)

		tile.onClick()
		assertEquals(Timeout.Never, app.screenTimeout.current)
		assertEquals("Never", tile.qsTile.subtitle)
		assertEquals(Tile.STATE_ACTIVE, tile.qsTile.state)

		tile.onClick()
		assertEquals(Timeout(30.seconds), app.screenTimeout.current)
		assertEquals("30 seconds", tile.qsTile.subtitle)
		assertEquals(Tile.STATE_INACTIVE, tile.qsTile.state)
	}

	@Test
	fun `the tile renders synchronously when added and when listening starts`() {
		app.screenTimeout.current = Timeout(10.minutes)
		val tile = Robolectric.setupService(ScreenTimeoutTile::class.java)

		tile.onTileAdded()
		assertEquals("10 minutes", tile.qsTile.subtitle)

		app.screenTimeout.current = Timeout(1.minutes)
		tile.onStartListening()
		assertEquals("1 minute", tile.qsTile.subtitle)
	}

	@Test
	fun `an open timeout tile follows changes made elsewhere in the app`() {
		val tile = Robolectric.setupService(ScreenTimeoutTile::class.java)
		tile.onStartListening()
		assertEquals("2 minutes", tile.qsTile.subtitle)

		app.keepAwake.start(15)
		shadowOf(app.mainLooper).idle()
		assertEquals("Never", tile.qsTile.subtitle)
		assertEquals(Tile.STATE_ACTIVE, tile.qsTile.state)

		app.keepAwake.stop()
		shadowOf(app.mainLooper).idle()
		assertEquals("2 minutes", tile.qsTile.subtitle)
		assertEquals(Tile.STATE_INACTIVE, tile.qsTile.state)
	}

	@Test
	fun `the keep awake tile toggles and updates itself immediately`() {
		val tile = Robolectric.setupService(KeepAwakeTile::class.java)

		tile.onClick()
		assertEquals(Timeout.Never, app.screenTimeout.current)
		assertEquals(Tile.STATE_ACTIVE, tile.qsTile.state)

		tile.onClick()
		assertEquals(twoMinutes, app.screenTimeout.current)
		assertEquals(Tile.STATE_INACTIVE, tile.qsTile.state)
	}

	@Test
	fun `an open keep awake tile follows changes made elsewhere`() {
		val tile = Robolectric.setupService(KeepAwakeTile::class.java)
		app.keepAwake.start(15)
		tile.onStartListening()
		assertEquals(Tile.STATE_ACTIVE, tile.qsTile.state)

		app.setTimeout(Timeout(30.seconds))
		shadowOf(app.mainLooper).idle()
		assertEquals(Tile.STATE_INACTIVE, tile.qsTile.state)
	}

	@Test
	fun `labels are readable`() {
		val ninety = Timeout(90.seconds)
		assertEquals("1 minute 30 seconds", ninety.longLabel(app))
		assertEquals("1m 30s", ninety.shortLabel(app))
		assertEquals("1:30", ninety.iconLabel(app))
		assertEquals("Never", Timeout.Never.longLabel(app))
	}
}
