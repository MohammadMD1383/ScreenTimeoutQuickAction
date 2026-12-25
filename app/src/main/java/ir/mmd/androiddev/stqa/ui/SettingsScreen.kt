package ir.mmd.androiddev.stqa.ui

import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.AppSettings
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.ThemeMode

@Composable
fun SettingsScreen(settings: AppSettings, actions: AppActions, onBack: () -> Unit) {
	val context = LocalContext.current
	val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }

	SubScreen(stringResource(R.string.settings), onBack) {
		SectionTitle(stringResource(R.string.theme))
		ConnectedChoice(
			options = listOf(
				ThemeMode.System to stringResource(R.string.theme_system),
				ThemeMode.Light to stringResource(R.string.theme_light),
				ThemeMode.Dark to stringResource(R.string.theme_dark)
			),
			selected = settings.themeMode,
			onSelect = { mode -> actions.updateSettings { it.copy(themeMode = mode) } }
		)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			SwitchItem(
				title = stringResource(R.string.dynamic_color),
				text = stringResource(R.string.dynamic_color_text),
				checked = settings.dynamicColor,
				onCheckedChange = { checked -> actions.updateSettings { it.copy(dynamicColor = checked) } }
			)
		}

		SectionTitle(stringResource(R.string.keep_awake))
		SwitchItem(
			title = stringResource(R.string.stop_on_screen_off),
			text = stringResource(R.string.stop_on_screen_off_text),
			checked = settings.stopWhenScreenTurnsOff,
			onCheckedChange = { checked -> actions.updateSettings { it.copy(stopWhenScreenTurnsOff = checked) } }
		)

		Text(
			stringResource(R.string.version, version),
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			modifier = Modifier
				.padding(top = 24.dp)
				.align(Alignment.CenterHorizontally)
		)
	}
}

@Composable
private fun SwitchItem(title: String, text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
	SegmentedListItem(
		checked = checked,
		onCheckedChange = onCheckedChange,
		shapes = ListItemDefaults.segmentedShapes(0, 1),
		supportingContent = { Text(text) },
		verticalAlignment = Alignment.CenterVertically,
		trailingContent = { Switch(checked = checked, onCheckedChange = null) }
	) {
		Text(title)
	}
}
