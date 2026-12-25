package ir.mmd.androiddev.stqa

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class App : Application() {
	val settings by lazy { SettingsRepository(this) }
	val screenTimeout by lazy { SystemScreenTimeout(this) }
	val keepAwake by lazy { KeepAwake(this, screenTimeout) }

	/** Sets the timeout for good, which also ends a running keep-awake session. */
	fun setTimeout(timeout: Timeout) {
		keepAwake.forget()
		screenTimeout.current = timeout
	}
}

val Context.app get() = applicationContext as App

/** Puts the timeout back if the device was restarted, or the app updated, during a session. */
class RestoreReceiver : BroadcastReceiver() {
	override fun onReceive(context: Context, intent: Intent) {
		when (intent.action) {
			Intent.ACTION_BOOT_COMPLETED -> context.app.keepAwake.stop()
			Intent.ACTION_MY_PACKAGE_REPLACED -> context.app.keepAwake.resume()
		}
	}
}
