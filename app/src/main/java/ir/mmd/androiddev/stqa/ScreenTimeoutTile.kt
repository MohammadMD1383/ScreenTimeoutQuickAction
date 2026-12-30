package ir.mmd.androiddev.stqa

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/** A tile that stays up to date for as long as Quick Settings is open. */
abstract class LiveTile : TileService() {
	private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
	private var listening: Job? = null
	private var lastRendered: TileContent? = null

	/** Everything that decides how a tile looks, so unchanged updates skip redundant IPCs. */
	protected data class TileContent(
		val iconKey: Any,
		val active: Boolean,
		val label: String,
		val subtitle: String
	)

	/** Emits when the tile may need to be redrawn while Quick Settings is open. */
	protected abstract val updates: Flow<*>

	protected abstract fun currentContent(): TileContent

	protected abstract fun drawIcon(content: TileContent): Icon

	protected fun render(force: Boolean = true) {
		val tile = qsTile ?: return
		val content = currentContent()
		if (!force && content == lastRendered) return
		lastRendered = content
		tile.update(
			icon = drawIcon(content),
			active = content.active,
			label = content.label,
			subtitle = content.subtitle
		)
	}

	override fun onTileAdded() {
		super.onTileAdded()
		render()
	}

	override fun onStartListening() {
		super.onStartListening()
		render()
		listening?.cancel()
		listening = scope.launch { updates.collect { render(force = false) } }
	}

	override fun onStopListening() {
		listening?.cancel()
		listening = null
		super.onStopListening()
	}

	override fun onDestroy() {
		scope.cancel()
		super.onDestroy()
	}
}

/**
 * Steps through the chosen timeouts, or opens the picker.
 *
 * Renaming this class would remove the tile from the Quick Settings of everyone who added it.
 */
class ScreenTimeoutTile : LiveTile() {
	override val updates get() = app.screenTimeout.changes

	override fun onClick() {
		super.onClick()
		val settings = app.settings.settings.value
		when {
			!app.screenTimeout.canWrite -> openActivity(app.screenTimeout.permissionIntent())
			settings.tileAction == TileAction.Choose -> openActivity(Intent(this, PickerActivity::class.java))
			else -> {
				// During a keep-awake session the timeout is "never", so step from what it was before.
				val current = app.keepAwake.session.value?.restore ?: app.screenTimeout.current
				val next = settings.cycle.nextAfter(current)
				if (next == null) {
					openActivity(Intent(this, MainActivity::class.java))
				} else {
					app.setTimeout(next)
					render()
				}
			}
		}
	}

	override fun currentContent(): TileContent {
		val timeout = app.screenTimeout.current
		val allowed = app.screenTimeout.canWrite
		return TileContent(
			iconKey = if (timeout.isNever) R.drawable.ic_never else timeout.iconLabel(this),
			// Lit up only when the screen never turns off, since that's worth noticing.
			active = allowed && timeout.isNever,
			label = getString(R.string.screen_timeout),
			subtitle = if (allowed) timeout.longLabel(this) else getString(R.string.tap_to_allow)
		)
	}

	override fun drawIcon(content: TileContent): Icon = when (val key = content.iconKey) {
		is Int -> Icon.createWithResource(this, key)
		else -> Icon.createWithBitmap(drawTileIcon(key as String))
	}
}

/** Starts and stops a keep-awake session. */
class KeepAwakeTile : LiveTile() {
	@OptIn(ExperimentalCoroutinesApi::class)
	override val updates
		get() = app.keepAwake.session.transformLatest { session ->
			emit(session)
			// Keep the time left up to date.
			while (session?.endsAt != null) {
				delay(10_000)
				emit(session)
			}
		}

	override fun onStartListening() {
		// Catches a session that couldn't be ended on time.
		app.keepAwake.resume()
		super.onStartListening()
	}

	override fun onClick() {
		super.onClick()
		when {
			!app.screenTimeout.canWrite -> openActivity(app.screenTimeout.permissionIntent())
			app.keepAwake.session.value != null -> {
				app.keepAwake.stop()
				render()
			}
			else -> {
				app.keepAwake.start(app.settings.settings.value.keepAwakeMinutes)
				render()
			}
		}
	}

	override fun currentContent(): TileContent {
		val session = app.keepAwake.session.value
		val minutes = app.settings.settings.value.keepAwakeMinutes
		return TileContent(
			iconKey = R.drawable.ic_keep_awake,
			active = session != null,
			label = getString(R.string.keep_awake),
			subtitle = when {
				!app.screenTimeout.canWrite -> getString(R.string.tap_to_allow)
				session == null -> minutes?.let { Timeout(it * 60_000).longLabel(this) } ?: getString(R.string.until_stopped)
				else -> session.remainingMillis()
					?.let { getString(R.string.time_left, remainingLabel(this, it)) }
					?: getString(R.string.until_stopped)
			}
		)
	}

	override fun drawIcon(content: TileContent): Icon =
		Icon.createWithResource(this, R.drawable.ic_keep_awake)
}

private fun Tile.update(icon: Icon, active: Boolean, label: String, subtitle: String) {
	this.icon = icon
	this.label = label
	state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
	contentDescription = "$label, $subtitle"
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
		this.subtitle = subtitle
	}
	updateTile()
}

@SuppressLint("StartActivityAndCollapseDeprecated")
private fun TileService.openActivity(intent: Intent) {
	intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
		startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
	} else {
		@Suppress("DEPRECATION")
		startActivityAndCollapse(intent)
	}
}

/** Draws [label] as large as fits. The system tints the result. */
private fun drawTileIcon(label: String): Bitmap {
	val size = 96
	val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
		color = Color.WHITE
		textAlign = Paint.Align.CENTER
		typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
		textSize = 60f
		textSize = (textSize * size / measureText(label)).coerceAtMost(textSize)
	}
	return createBitmap(size, size).also { bitmap ->
		val baseline = (size - paint.ascent() - paint.descent()) / 2f
		Canvas(bitmap).drawText(label, size / 2f, baseline, paint)
	}
}
