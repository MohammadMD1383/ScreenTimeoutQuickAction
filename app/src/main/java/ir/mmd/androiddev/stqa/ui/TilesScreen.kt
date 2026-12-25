package ir.mmd.androiddev.stqa.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.AppSettings
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.TileAction
import ir.mmd.androiddev.stqa.longLabel

@Composable
fun TilesScreen(settings: AppSettings, actions: AppActions, onBack: () -> Unit) {
	val context = LocalContext.current
	var addingCustom by rememberSaveable { mutableStateOf(false) }

	SubScreen(stringResource(R.string.tiles), onBack) {
		val addTile = actions.addTile
		if (addTile != null) {
			Button(
				onClick = addTile,
				shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
				contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
				modifier = Modifier.fillMaxWidth()
			) {
				Icon(painterResource(R.drawable.ic_add), null, Modifier.size(24.dp))
				Spacer(Modifier.size(8.dp))
				Text(stringResource(R.string.add_to_quick_settings), style = MaterialTheme.typography.titleMedium)
			}
		} else {
			Text(stringResource(R.string.add_tile_manually), Modifier.padding(horizontal = 8.dp))
		}

		SectionTitle(stringResource(R.string.tile_tap))
		ConnectedChoice(
			options = listOf(
				TileAction.Cycle to stringResource(R.string.tile_tap_cycle),
				TileAction.Choose to stringResource(R.string.tile_tap_choose)
			),
			selected = settings.tileAction,
			onSelect = { action -> actions.updateSettings { it.copy(tileAction = action) } }
		)

		SectionTitle(stringResource(R.string.tile_cycle))
		val timeouts = settings.allTimeouts
		Column(
			verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
			modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
		) {
			timeouts.forEachIndexed { index, timeout ->
				key(timeout.millis) {
					val label = timeout.longLabel(context)
					SegmentedListItem(
						checked = timeout in settings.cycle,
						onCheckedChange = { checked ->
							actions.updateSettings {
								it.copy(cycle = if (checked) it.cycle + timeout else it.cycle - timeout)
							}
						},
						shapes = ListItemDefaults.segmentedShapes(index, timeouts.size),
						trailingContent = {
							Row(verticalAlignment = Alignment.CenterVertically) {
								if (timeout in settings.customTimeouts) {
									IconButton(onClick = { actions.deleteCustomTimeout(timeout) }) {
										Icon(
											painterResource(R.drawable.ic_delete),
											stringResource(R.string.delete_timeout, label)
										)
									}
								}
								Switch(checked = timeout in settings.cycle, onCheckedChange = null)
							}
						}
					) {
						Text(label)
					}
				}
			}
		}
		FilledTonalButton(
			onClick = { addingCustom = true },
			shapes = ButtonDefaults.shapes(),
			modifier = Modifier.align(Alignment.CenterHorizontally)
		) {
			Icon(painterResource(R.drawable.ic_add), null, Modifier.size(ButtonDefaults.IconSize))
			Spacer(Modifier.size(ButtonDefaults.IconSpacing))
			Text(stringResource(R.string.custom_title))
		}
	}

	if (addingCustom) {
		CustomTimeoutDialog(
			onDismiss = { addingCustom = false },
			onAdd = {
				actions.addCustomTimeout(it)
				addingCustom = false
			}
		)
	}
}
