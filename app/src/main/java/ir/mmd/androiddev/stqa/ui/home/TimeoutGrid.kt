package ir.mmd.androiddev.stqa.ui.home

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.Timeout
import ir.mmd.androiddev.stqa.longLabel
import ir.mmd.androiddev.stqa.shortLabel

private const val COLUMNS = 3
private val ButtonHeight = 64.dp

/** Buttons that squeeze their neighbours when pressed and change shape when selected. */
@Composable
fun TimeoutGrid(
	timeouts: List<Timeout>,
	selected: Timeout?,
	onSelect: (Timeout) -> Unit,
	modifier: Modifier = Modifier,
	onAddCustom: (() -> Unit)? = null
) {
	val context = LocalContext.current
	val haptics = LocalHapticFeedback.current

	Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
		// Null stands for the button that adds a timeout.
		val cells = if (onAddCustom != null) timeouts + null else timeouts
		cells.chunked(COLUMNS).forEach { row ->
			ButtonGroup(
				overflowIndicator = {},
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				row.forEach { timeout ->
					customItem(
						buttonGroupContent = {
							val interactions = remember { MutableInteractionSource() }
							val description = timeout?.longLabel(context) ?: stringResource(R.string.custom_title)
							ToggleButton(
								checked = timeout != null && timeout == selected,
								onCheckedChange = {
									if (timeout != null) {
										haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
										onSelect(timeout)
									} else {
										onAddCustom?.invoke()
									}
								},
								shapes = ToggleButtonDefaults.shapesFor(ButtonHeight),
								colors = if (timeout != null) timeoutColors() else addColors(),
								contentPadding = PaddingValues(horizontal = 8.dp),
								interactionSource = interactions,
								modifier = Modifier
									.weight(1f)
									.animateWidth(interactions)
									.height(ButtonHeight)
									.semantics { contentDescription = description }
							) {
								when {
									timeout == null -> {
										Icon(painterResource(R.drawable.ic_add), null, Modifier.size(20.dp))
										Spacer(Modifier.width(4.dp))
										Text(
											stringResource(R.string.custom),
											style = MaterialTheme.typography.titleMediumEmphasized,
											maxLines = 1
										)
									}

									timeout.isNever -> Icon(painterResource(R.drawable.ic_never), null)
									else -> Text(
										timeout.shortLabel(context),
										style = MaterialTheme.typography.titleMediumEmphasized,
										maxLines = 1
									)
								}
							}
						},
						menuContent = {}
					)
				}
			}
		}
	}
}

@Composable
private fun timeoutColors(): ToggleButtonColors = ToggleButtonDefaults.colors(
	containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
	contentColor = MaterialTheme.colorScheme.onSurface
)

@Composable
private fun addColors(): ToggleButtonColors = ToggleButtonDefaults.colors(
	containerColor = MaterialTheme.colorScheme.secondaryContainer,
	contentColor = MaterialTheme.colorScheme.onSecondaryContainer
)
