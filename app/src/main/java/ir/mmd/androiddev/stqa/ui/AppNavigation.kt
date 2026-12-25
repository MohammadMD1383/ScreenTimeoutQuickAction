package ir.mmd.androiddev.stqa.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import ir.mmd.androiddev.stqa.ui.home.HomeScreen
import kotlinx.serialization.Serializable

// Not private: saving the back stack reads these through reflection.
@Serializable
internal data object Home : NavKey

@Serializable
internal data object Tiles : NavKey

@Serializable
internal data object Settings : NavKey

@Composable
fun AppNavigation(state: AppState, actions: AppActions) {
	val backStack = rememberNavBackStack(Home)
	val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
	val motion = MaterialTheme.motionScheme

	fun slide(direction: Int): ContentTransform {
		val enter = slideInHorizontally(motion.defaultSpatialSpec()) { direction * it / 4 } + fadeIn(motion.defaultEffectsSpec())
		val exit = slideOutHorizontally(motion.defaultSpatialSpec()) { -direction * it / 4 } + fadeOut(motion.fastEffectsSpec())
		return enter togetherWith exit
	}

	NavDisplay(
		backStack = backStack,
		onBack = goBack,
		modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer),
		transitionSpec = { slide(1) },
		popTransitionSpec = { slide(-1) },
		predictivePopTransitionSpec = { slide(-1) },
		entryProvider = entryProvider {
			entry<Home> {
				HomeScreen(
					state = state,
					actions = actions,
					onOpenTiles = { backStack.add(Tiles) },
					onOpenSettings = { backStack.add(Settings) }
				)
			}
			entry<Tiles> { TilesScreen(state.settings, actions, goBack) }
			entry<Settings> { SettingsScreen(state.settings, actions, goBack) }
		}
	)
}
