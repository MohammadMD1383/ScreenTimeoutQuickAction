package ir.mmd.androiddev.stqa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.Timeout
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun CustomTimeoutDialog(onDismiss: () -> Unit, onAdd: (Timeout) -> Unit) {
	var text by rememberSaveable { mutableStateOf("") }
	var unit by rememberSaveable { mutableStateOf(DurationUnit.MINUTES) }
	val duration = text.toIntOrNull()?.toDuration(unit)
	val valid = duration != null && duration in Timeout.CustomRange
	val add = { if (duration != null && valid) onAdd(Timeout(duration)) }
	val focus = remember { FocusRequester() }
	LaunchedEffect(Unit) { focus.requestFocus() }

	AlertDialog(
		onDismissRequest = onDismiss,
		icon = { Icon(painterResource(R.drawable.ic_timeout), null) },
		title = { Text(stringResource(R.string.custom_title)) },
		text = {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				OutlinedTextField(
					value = text,
					onValueChange = { input -> text = input.filter(Char::isDigit).take(5) },
					label = { Text(stringResource(R.string.custom_length)) },
					supportingText = { Text(stringResource(R.string.custom_range)) },
					isError = text.isNotEmpty() && !valid,
					singleLine = true,
					keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
					keyboardActions = KeyboardActions { add() },
					modifier = Modifier
						.fillMaxWidth()
						.focusRequester(focus)
				)
				ConnectedChoice(
					options = listOf(
						DurationUnit.SECONDS to stringResource(R.string.unit_seconds),
						DurationUnit.MINUTES to stringResource(R.string.unit_minutes),
						DurationUnit.HOURS to stringResource(R.string.unit_hours)
					),
					selected = unit,
					onSelect = { unit = it }
				)
			}
		},
		confirmButton = {
			Button(onClick = add, enabled = valid, shapes = ButtonDefaults.shapes()) {
				Text(stringResource(R.string.add))
			}
		},
		dismissButton = {
			TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
				Text(stringResource(R.string.cancel))
			}
		}
	)
}
