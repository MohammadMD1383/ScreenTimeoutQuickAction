package ir.mmd.androiddev.stqa.ui

import android.app.Activity
import android.widget.Toast
import ir.mmd.androiddev.stqa.AppSettings
import ir.mmd.androiddev.stqa.KeepAwakeSession
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.Timeout
import ir.mmd.androiddev.stqa.app
import ir.mmd.androiddev.stqa.nextAfter

data class AppState(
	val settings: AppSettings,
	val current: Timeout,
	val session: KeepAwakeSession?,
	val canWrite: Boolean
)

/** Everything the screens can do. */
class AppActions(
	private val activity: Activity,
	/** Null if this version of Android has no dialog for adding tiles. */
	val addTile: (() -> Unit)? = null,
	private val beforeKeepAwake: () -> Unit = {}
) {
	private val app = activity.app

	fun requestPermission() = activity.startActivity(app.screenTimeout.permissionIntent())

	fun setTimeout(timeout: Timeout) = ifAllowed { app.setTimeout(timeout) }

	fun nextTimeout() {
		val timeouts = app.settings.settings.value.run { cycle.ifEmpty { allTimeouts } }
		timeouts.nextAfter(app.screenTimeout.current)?.let(::setTimeout)
	}

	fun startKeepAwake() = ifAllowed {
		beforeKeepAwake()
		if (!app.keepAwake.start(app.settings.settings.value.keepAwakeMinutes)) {
			Toast.makeText(app, R.string.keep_awake_failed, Toast.LENGTH_LONG).show()
		}
	}

	fun stopKeepAwake() = app.keepAwake.stop()

	fun setKeepAwakeMinutes(minutes: Int?) = updateSettings { it.copy(keepAwakeMinutes = minutes) }

	fun addCustomTimeout(timeout: Timeout) = updateSettings {
		it.copy(customTimeouts = it.customTimeouts + timeout, cycle = it.cycle + timeout)
	}

	fun deleteCustomTimeout(timeout: Timeout) = updateSettings {
		it.copy(customTimeouts = it.customTimeouts - timeout, cycle = it.cycle - timeout)
	}

	fun updateSettings(transform: (AppSettings) -> AppSettings) = app.settings.update(transform)

	private inline fun ifAllowed(action: () -> Unit) {
		if (app.screenTimeout.canWrite) action() else requestPermission()
	}
}
