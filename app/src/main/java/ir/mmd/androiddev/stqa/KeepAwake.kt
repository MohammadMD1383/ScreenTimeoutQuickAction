package ir.mmd.androiddev.stqa

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Times are in [SystemClock.elapsedRealtime] milliseconds. */
data class KeepAwakeSession(
	/** What to go back to when the session ends. */
	val restore: Timeout,
	val startedAt: Long,
	/** Null when the session goes on until it's stopped. */
	val endsAt: Long?
) {
	fun remainingMillis(now: Long = SystemClock.elapsedRealtime()) = endsAt?.let { (it - now).coerceAtLeast(0) }

	/** The clock starts over when the device restarts, so a start in the future is from before that. */
	fun isOver(now: Long = SystemClock.elapsedRealtime()) = startedAt > now || remainingMillis(now) == 0L
}

/**
 * Turns the screen timeout off for a while, then puts the old value back.
 *
 * The session is saved, because the changed timeout outlives this process. [KeepAwakeService] ends
 * the session on time, and [resume] cleans up after a session that was cut short.
 */
class KeepAwake(private val context: Context, private val screenTimeout: SystemScreenTimeout) {
	private val prefs = context.getSharedPreferences("keep_awake", Context.MODE_PRIVATE)
	private val state = MutableStateFlow(load())

	/** [KeepAwakeService] follows this, and stops by itself once it's null. */
	val session: StateFlow<KeepAwakeSession?> = state.asStateFlow()

	/** Set by [KeepAwakeService]. */
	var serviceRunning = false

	/** Starts a session, or changes the length of the running one. Returns false if Android refuses. */
	fun start(minutes: Int?): Boolean {
		val now = SystemClock.elapsedRealtime()
		val restore = state.value?.restore ?: screenTimeout.current
		save(KeepAwakeSession(restore, now, minutes?.let { now + it * MILLIS_PER_MINUTE }))
		screenTimeout.current = Timeout.Never
		return startService()
	}

	fun extend(minutes: Int) {
		val session = state.value ?: return
		save(session.copy(endsAt = session.endsAt?.plus(minutes * MILLIS_PER_MINUTE)))
	}

	fun stop() {
		val session = state.value ?: return
		// Leave the timeout alone if it was changed elsewhere in the meantime.
		if (screenTimeout.canWrite && screenTimeout.current.isNever) {
			screenTimeout.current = session.restore
		}
		forget()
	}

	/** Ends the session without touching the timeout, for when a new one is about to be set. */
	fun forget() = save(null)

	/** Picks up a saved session again, or ends it if its time has passed. */
	fun resume() {
		val session = state.value ?: return
		when {
			session.isOver() -> stop()
			!serviceRunning -> startService()
		}
	}

	private fun startService() = try {
		ContextCompat.startForegroundService(context, Intent(context, KeepAwakeService::class.java))
		true
	} catch (e: IllegalStateException) {
		Log.w("KeepAwake", "Not allowed to start the service now", e)
		stop()
		false
	}

	private fun load(): KeepAwakeSession? {
		if (!prefs.contains(RESTORE)) return null
		return KeepAwakeSession(
			restore = Timeout(prefs.getInt(RESTORE, 0)),
			startedAt = prefs.getLong(STARTED_AT, 0),
			endsAt = prefs.getLong(ENDS_AT, 0).takeIf { it > 0 }
		)
	}

	private fun save(session: KeepAwakeSession?) {
		// Written right away: losing this would leave the screen on for good.
		prefs.edit(commit = true) {
			if (session == null) {
				clear()
			} else {
				putInt(RESTORE, session.restore.millis)
				putLong(STARTED_AT, session.startedAt)
				putLong(ENDS_AT, session.endsAt ?: 0)
			}
		}
		state.value = session
	}

	private companion object {
		const val MILLIS_PER_MINUTE = 60_000L
		const val RESTORE = "restore"
		const val STARTED_AT = "started_at"
		const val ENDS_AT = "ends_at"
	}
}
