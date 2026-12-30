package ir.mmd.androiddev.stqa

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.net.toUri
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.merge

/** Reads and writes the timeout in the system settings. */
class SystemScreenTimeout(private val context: Context) {
	private val localChanges = MutableSharedFlow<Timeout>(
		extraBufferCapacity = 1,
		onBufferOverflow = BufferOverflow.DROP_OLDEST
	)

	val canWrite get() = Settings.System.canWrite(context)

	var current: Timeout
		get() = Timeout.fromSystem(
			Settings.System.getInt(
				context.contentResolver,
				Settings.System.SCREEN_OFF_TIMEOUT,
				FALLBACK_MILLIS
			)
		)
		set(value) {
			Settings.System.putInt(
				context.contentResolver,
				Settings.System.SCREEN_OFF_TIMEOUT,
				value.millis
			)
			localChanges.tryEmit(current)
		}

	private val systemChanges: Flow<Timeout> = callbackFlow {
		val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
			override fun onChange(selfChange: Boolean) {
				trySend(current)
			}
		}
		context.contentResolver.registerContentObserver(
			Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT),
			false,
			observer
		)
		trySend(current)
		awaitClose { context.contentResolver.unregisterContentObserver(observer) }
	}

	/** The current value, followed by every change to it, including those made by other apps. */
	val changes: Flow<Timeout> = merge(systemChanges, localChanges)
		.conflate()
		.distinctUntilChanged()

	fun permissionIntent() = Intent(
		Settings.ACTION_MANAGE_WRITE_SETTINGS,
		"package:${context.packageName}".toUri()
	)

	private companion object {
		/** Android's own default. */
		const val FALLBACK_MILLIS = 60_000
	}
}
