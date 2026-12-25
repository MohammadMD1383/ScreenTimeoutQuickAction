package ir.mmd.androiddev.stqa.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import ir.mmd.androiddev.stqa.shortLabel
import ir.mmd.androiddev.stqa.ui.AppActions
import ir.mmd.androiddev.stqa.ui.AppState
import ir.mmd.androiddev.stqa.ui.CustomTimeoutDialog
import ir.mmd.androiddev.stqa.ui.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: AppState, actions: AppActions, onOpenTiles: () -> Unit, onOpenSettings: () -> Unit) {
	Scaffold(
		containerColor = MaterialTheme.colorScheme.surfaceContainer,
		contentWindowInsets = WindowInsets.safeDrawing,
		topBar = {
			TopAppBar(
				title = {
					Text(stringResource(R.string.screen_timeout), style = MaterialTheme.typography.titleLargeEmphasized)
				},
				actions = {
					FilledTonalIconButton(onClick = onOpenSettings, shapes = IconButtonDefaults.shapes()) {
						Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings))
					}
				},
				colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
			)
		}
	) { padding ->
		BoxWithConstraints(
			Modifier
				.fillMaxSize()
				.padding(padding)
		) {
			if (maxWidth >= 600.dp) {
				Row {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.weight(1f)
							.fillMaxHeight()
					) {
						Hero(state, actions::nextTimeout)
					}
					Column(
						Modifier
							.weight(1f)
							.verticalScroll(rememberScrollState())
					) {
						Controls(state, actions, onOpenTiles)
					}
				}
			} else {
				Column(
					horizontalAlignment = Alignment.CenterHorizontally,
					modifier = Modifier.verticalScroll(rememberScrollState())
				) {
					Hero(state, actions::nextTimeout, Modifier.padding(vertical = 8.dp))
					Controls(state, actions, onOpenTiles)
				}
			}
		}
	}
}

@Composable
private fun Controls(state: AppState, actions: AppActions, onOpenTiles: () -> Unit) {
	var addingCustom by rememberSaveable { mutableStateOf(false) }

	Column(
		verticalArrangement = Arrangement.spacedBy(12.dp),
		modifier = Modifier
			.widthIn(max = 640.dp)
			.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
	) {
		AnimatedVisibility(visible = !state.canWrite) {
			PermissionCard(actions::requestPermission)
		}

		SectionTitle(stringResource(R.string.set_timeout))
		TimeoutGrid(
			timeouts = state.settings.allTimeouts,
			selected = state.current.takeIf { state.session == null },
			onSelect = actions::setTimeout,
			onAddCustom = { addingCustom = true }
		)

		KeepAwakeCard(
			session = state.session,
			minutes = state.settings.keepAwakeMinutes,
			onMinutesChange = actions::setKeepAwakeMinutes,
			onStart = actions::startKeepAwake,
			onStop = actions::stopKeepAwake
		)

		TilesItem(state.settings, onOpenTiles)
	}

	if (addingCustom) {
		CustomTimeoutDialog(
			onDismiss = { addingCustom = false },
			onAdd = {
				actions.addCustomTimeout(it)
				actions.setTimeout(it)
				addingCustom = false
			}
		)
	}
}

@Composable
private fun PermissionCard(onAllow: () -> Unit) {
	Card(
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(
			containerColor = MaterialTheme.colorScheme.secondaryContainer,
			contentColor = MaterialTheme.colorScheme.onSecondaryContainer
		)
	) {
		Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
				Icon(painterResource(R.drawable.ic_lock_open), null)
				Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleLargeEmphasized)
			}
			Text(stringResource(R.string.permission_text), style = MaterialTheme.typography.bodyMedium)
			Button(onClick = onAllow, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
				Text(stringResource(R.string.allow))
			}
		}
	}
}

@Composable
private fun TilesItem(settings: AppSettings, onClick: () -> Unit) {
	val context = LocalContext.current
	SegmentedListItem(
		onClick = onClick,
		shapes = ListItemDefaults.segmentedShapes(0, 1),
		leadingContent = { Icon(painterResource(R.drawable.ic_tune), null) },
		supportingContent = {
			Text(
				when {
					settings.tileAction == TileAction.Choose -> stringResource(R.string.tile_chooses)
					settings.cycle.isEmpty() -> stringResource(R.string.tile_empty)
					else -> stringResource(
						R.string.tile_cycles,
						settings.cycle.sorted().joinToString { it.shortLabel(context) }
					)
				}
			)
		},
		trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), null) }
	) {
		Text(stringResource(R.string.tiles))
	}
}
