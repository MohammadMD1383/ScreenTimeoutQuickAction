package ir.mmd.androiddev.stqa

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.mmd.androiddev.stqa.ui.AppActions
import ir.mmd.androiddev.stqa.ui.AppNavigation
import ir.mmd.androiddev.stqa.ui.AppState
import ir.mmd.androiddev.stqa.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
	private var canWrite by mutableStateOf(false)

	private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)
		val actions = AppActions(
			activity = this,
			addTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ::requestTiles else null,
			beforeKeepAwake = ::askToShowNotifications
		)
		setContent {
			val settings by app.settings.settings.collectAsStateWithLifecycle()
			val session by app.keepAwake.session.collectAsStateWithLifecycle()
			val current by app.screenTimeout.changes.collectAsStateWithLifecycle(app.screenTimeout.current)
			AppTheme(settings) {
				AppNavigation(AppState(settings, current, session, canWrite), actions)
			}
		}
	}

	override fun onResume() {
		super.onResume()
		canWrite = app.screenTimeout.canWrite
		app.keepAwake.resume()
	}

	/** The countdown works without this permission, but then Android hides its notification. */
	private fun askToShowNotifications() {
		if (
			Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
			checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
		) {
			notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
		}
	}

	@RequiresApi(Build.VERSION_CODES.TIRAMISU)
	private fun requestTiles() {
		// Android shows one of these dialogs at a time.
		requestTile(ScreenTimeoutTile::class.java, R.string.screen_timeout, R.drawable.ic_timeout) {
			requestTile(KeepAwakeTile::class.java, R.string.keep_awake, R.drawable.ic_keep_awake) {}
		}
	}

	@RequiresApi(Build.VERSION_CODES.TIRAMISU)
	private fun requestTile(
		tile: Class<out TileService>,
		@StringRes label: Int,
		@DrawableRes icon: Int,
		onResult: () -> Unit
	) {
		getSystemService(StatusBarManager::class.java).requestAddTileService(
			ComponentName(this, tile),
			getString(label),
			Icon.createWithResource(this, icon),
			mainExecutor
		) { onResult() }
	}
}
