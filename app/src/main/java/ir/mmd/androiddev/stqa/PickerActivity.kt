package ir.mmd.androiddev.stqa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.mmd.androiddev.stqa.ui.AppActions
import ir.mmd.androiddev.stqa.ui.home.KeepAwakeCard
import ir.mmd.androiddev.stqa.ui.home.TimeoutGrid
import ir.mmd.androiddev.stqa.ui.theme.AppTheme

/** The list of timeouts that the tile can open, on top of whatever is on the screen. */
class PickerActivity : ComponentActivity() {
	@OptIn(ExperimentalMaterial3Api::class)
	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)
		val actions = AppActions(activity = this)
		setContent {
			val settings by app.settings.settings.collectAsStateWithLifecycle()
			val session by app.keepAwake.session.collectAsStateWithLifecycle()
			val current by app.screenTimeout.changes.collectAsStateWithLifecycle(app.screenTimeout.current)
			AppTheme(settings) {
				ModalBottomSheet(onDismissRequest = ::finish) {
					Column(
						verticalArrangement = Arrangement.spacedBy(16.dp),
						modifier = Modifier
							.verticalScroll(rememberScrollState())
							.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
					) {
						Text(
							stringResource(R.string.screen_timeout),
							style = MaterialTheme.typography.headlineSmallEmphasized,
							modifier = Modifier.padding(horizontal = 8.dp)
						)
						TimeoutGrid(
							timeouts = settings.allTimeouts,
							selected = current.takeIf { session == null },
							onSelect = {
								actions.setTimeout(it)
								finish()
							}
						)
						KeepAwakeCard(
							session = session,
							minutes = settings.keepAwakeMinutes,
							onMinutesChange = actions::setKeepAwakeMinutes,
							onStart = {
								actions.startKeepAwake()
								finish()
							},
							onStop = actions::stopKeepAwake
						)
					}
				}
			}
		}
	}
}
