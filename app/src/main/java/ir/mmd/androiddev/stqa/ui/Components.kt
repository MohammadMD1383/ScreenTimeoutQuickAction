package ir.mmd.androiddev.stqa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.mmd.androiddev.stqa.R

/** A screen with a large title that shrinks when scrolling, and a back button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
	val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
	Scaffold(
		containerColor = MaterialTheme.colorScheme.surfaceContainer,
		contentWindowInsets = WindowInsets.safeDrawing,
		modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
		topBar = {
			LargeFlexibleTopAppBar(
				title = { Text(title) },
				navigationIcon = {
					FilledTonalIconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
						Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
					}
				},
				colors = TopAppBarDefaults.topAppBarColors(
					containerColor = MaterialTheme.colorScheme.surfaceContainer,
					scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
				),
				scrollBehavior = scrollBehavior
			)
		}
	) { padding ->
		Column(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(padding)
				.padding(PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp))
				.wrapContentWidth()
				.widthIn(max = 640.dp),
			content = content
		)
	}
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
	Text(
		text,
		style = MaterialTheme.typography.titleMediumEmphasized,
		color = MaterialTheme.colorScheme.primary,
		modifier = modifier
			.padding(start = 8.dp, end = 8.dp, top = 16.dp)
			.semantics { heading() }
	)
}

/** One choice out of a few, as connected buttons that change shape. */
@Composable
fun <T> ConnectedChoice(
	options: List<Pair<T, String>>,
	selected: T,
	onSelect: (T) -> Unit,
	modifier: Modifier = Modifier
) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
		modifier = modifier.fillMaxWidth()
	) {
		options.forEachIndexed { index, (option, label) ->
			ToggleButton(
				checked = option == selected,
				onCheckedChange = { onSelect(option) },
				shapes = when (index) {
					0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
					options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
					else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
				},
				colors = ToggleButtonDefaults.colors(
					containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
				),
				contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
				modifier = Modifier
					.weight(1f)
					.semantics { role = Role.RadioButton }
			) {
				Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
			}
		}
	}
}
