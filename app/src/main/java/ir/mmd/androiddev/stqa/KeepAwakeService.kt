package ir.mmd.androiddev.stqa

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Shows the countdown of a [KeepAwakeSession] and ends it on time. */
class KeepAwakeService : Service() {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
	private var follower: Job? = null

	private val screenOffReceiver = object : BroadcastReceiver() {
		override fun onReceive(context: Context, intent: Intent) {
			if (app.settings.settings.value.stopWhenScreenTurnsOff) {
				app.keepAwake.stop()
			}
		}
	}

	override fun onCreate() {
		super.onCreate()
		app.keepAwake.serviceRunning = true
		registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
	}

	override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
		when (intent?.action) {
			ACTION_STOP -> app.keepAwake.stop()
			ACTION_EXTEND -> app.keepAwake.extend(EXTEND_MINUTES)
		}

		// Restarts with every start, because Android wants startForeground() to be called each time.
		follower?.cancel()
		follower = scope.launch {
			app.keepAwake.session.collectLatest { session ->
				showNotification(session)
				if (session == null) {
					stopSelf(startId)
				} else {
					waitForEnd(session)
					app.keepAwake.stop()
				}
			}
		}
		return START_STICKY
	}

	private suspend fun waitForEnd(session: KeepAwakeSession) {
		while (!session.isOver()) {
			// delay() stands still while the device sleeps, so look at the clock now and then.
			delay((session.remainingMillis() ?: MAX_DELAY_MILLIS).coerceAtMost(MAX_DELAY_MILLIS))
		}
	}

	private fun showNotification(session: KeepAwakeSession?) {
		ServiceCompat.startForeground(
			this,
			NOTIFICATION_ID,
			buildNotification(session),
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
				ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
			} else {
				0
			}
		)
	}

	override fun onDestroy() {
		app.keepAwake.serviceRunning = false
		unregisterReceiver(screenOffReceiver)
		scope.cancel()
		super.onDestroy()
	}

	override fun onBind(intent: Intent?): IBinder? = null

	private fun buildNotification(session: KeepAwakeSession?): Notification {
		NotificationManagerCompat.from(this).createNotificationChannel(
			NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
				.setName(getString(R.string.keep_awake))
				.setShowBadge(false)
				.build()
		)

		val builder = NotificationCompat.Builder(this, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_keep_awake)
			.setContentTitle(getString(R.string.keep_awake_notification_title))
			.setContentText(session?.let { getString(R.string.keep_awake_restores, it.restore.longLabel(this)) })
			.setContentIntent(
				PendingIntent.getActivity(
					this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
				)
			)
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setSilent(true)
			.setCategory(NotificationCompat.CATEGORY_STATUS)
			.setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
			.setRequestPromotedOngoing(true)
			.addAction(0, getString(R.string.stop), serviceAction(ACTION_STOP))

		val remaining = session?.remainingMillis()
		if (remaining != null) {
			builder
				.setShowWhen(true)
				.setWhen(System.currentTimeMillis() + remaining)
				.setUsesChronometer(true)
				.setChronometerCountDown(true)
				.addAction(0, getString(R.string.extend_minutes, EXTEND_MINUTES), serviceAction(ACTION_EXTEND))
		} else {
			builder.setShowWhen(false)
		}
		return builder.build()
	}

	private fun serviceAction(action: String) = PendingIntent.getService(
		this,
		0,
		Intent(this, KeepAwakeService::class.java).setAction(action),
		PendingIntent.FLAG_IMMUTABLE
	)

	private companion object {
		const val CHANNEL_ID = "keep_awake"
		const val NOTIFICATION_ID = 1
		const val ACTION_STOP = "ir.mmd.androiddev.stqa.STOP"
		const val ACTION_EXTEND = "ir.mmd.androiddev.stqa.EXTEND"
		const val EXTEND_MINUTES = 15
		const val MAX_DELAY_MILLIS = 30_000L
	}
}
