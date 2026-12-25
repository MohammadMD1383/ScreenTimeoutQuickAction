package ir.mmd.androiddev.stqa.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.KeepAwakeSession
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.Timeout
import ir.mmd.androiddev.stqa.longLabel
import ir.mmd.androiddev.stqa.shortLabel
import ir.mmd.androiddev.stqa.ui.ConnectedChoice

/** Null means until stopped. */
private val Lengths = listOf(15, 30, 60, 120, null)

@Composable
fun KeepAwakeCard(
	session: KeepAwakeSession?,
	minutes: Int?,
	onMinutesChange: (Int?) -> Unit,
	onStart: () -> Unit,
	onStop: () -> Unit,
	modifier: Modifier = Modifier
) {
	val context = LocalContext.current
	val colors = MaterialTheme.colorScheme
	val container by animateColorAsState(
		if (session != null) colors.tertiaryContainer else colors.surfaceBright,
		MaterialTheme.motionScheme.defaultEffectsSpec()
	)
	val content by animateColorAsState(
		if (session != null) colors.onTertiaryContainer else colors.onSurface,
		MaterialTheme.motionScheme.defaultEffectsSpec()
	)

	Card(
		shape = MaterialTheme.shapes.extraLarge,
		colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
		modifier = modifier.fillMaxWidth()
	) {
		Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
				Icon(painterResource(R.drawable.ic_keep_awake), null)
				Text(stringResource(R.string.keep_awake), style = MaterialTheme.typography.titleLargeEmphasized)
			}
			Text(
				session?.let { stringResource(R.string.keep_awake_restores, it.restore.longLabel(context)) }
					?: stringResource(R.string.keep_awake_text),
				style = MaterialTheme.typography.bodyMedium
			)
			AnimatedContent(targetState = session != null) { running ->
				Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
					if (!running) {
						ConnectedChoice(
							options = Lengths.map { length ->
								val timeout = length?.let { Timeout(it * 60_000) } ?: Timeout.Never
								length to timeout.shortLabel(context)
							},
							selected = minutes,
							onSelect = onMinutesChange
						)
					}
					Button(
						onClick = if (running) onStop else onStart,
						shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
						contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
						colors = ButtonDefaults.buttonColors(
							containerColor = if (running) colors.onTertiaryContainer else colors.tertiary,
							contentColor = if (running) colors.tertiaryContainer else colors.onTertiary
						),
						modifier = Modifier.fillMaxWidth()
					) {
						Text(
							stringResource(if (running) R.string.stop else R.string.start),
							style = MaterialTheme.typography.titleMediumEmphasized
						)
					}
				}
			}
		}
	}
}
