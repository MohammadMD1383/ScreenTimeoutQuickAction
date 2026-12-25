@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ir.mmd.androiddev.stqa.ui.home

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import ir.mmd.androiddev.stqa.KeepAwakeSession
import ir.mmd.androiddev.stqa.R
import ir.mmd.androiddev.stqa.Timeout
import ir.mmd.androiddev.stqa.longLabel
import ir.mmd.androiddev.stqa.shortLabel
import ir.mmd.androiddev.stqa.ui.AppState
import kotlinx.coroutines.delay

/**
 * The current timeout inside a slowly turning shape. Every timeout has its own shape, and a tap
 * moves on to the next one, like the tile does.
 */
@Composable
fun Hero(state: AppState, onClick: () -> Unit, modifier: Modifier = Modifier) {
	val context = LocalContext.current
	val haptics = LocalHapticFeedback.current
	val motion = MaterialTheme.motionScheme
	val colors = MaterialTheme.colorScheme
	val session = state.session

	val container by animateColorAsState(
		if (session != null) colors.tertiaryContainer else colors.primaryContainer,
		motion.slowEffectsSpec()
	)
	val content by animateColorAsState(
		if (session != null) colors.onTertiaryContainer else colors.onPrimaryContainer,
		motion.slowEffectsSpec()
	)
	val interactions = remember { MutableInteractionSource() }
	val pressed by interactions.collectIsPressedAsState()
	val scale by animateFloatAsState(if (pressed) 0.92f else 1f, motion.fastSpatialSpec())
	val description = if (session != null) {
		stringResource(R.string.keep_awake_notification_title)
	} else {
		state.current.longLabel(context)
	}

	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.size(300.dp)
			.graphicsLayer {
				scaleX = scale
				scaleY = scale
			}
			.clickable(
				interactionSource = interactions,
				indication = null,
				enabled = session == null,
				onClickLabel = stringResource(R.string.tap_to_change),
				role = Role.Button
			) {
				haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
				onClick()
			}
			.semantics {
				contentDescription = description
				liveRegion = LiveRegionMode.Polite
			}
	) {
		if (session?.endsAt != null) {
			SessionRing(session)
		}
		MorphingShape(
			polygon = if (session != null) MaterialShapes.Sunny else state.current.shape(),
			color = container,
			modifier = Modifier
				.fillMaxSize()
				.padding(if (session?.endsAt != null) 36.dp else 12.dp)
		)
		Box(Modifier.clearAndSetSemantics {}) {
			if (session != null) SessionText(session, content) else TimeoutText(state.current, content)
		}
	}
}

@Composable
private fun TimeoutText(timeout: Timeout, color: Color) {
	val context = LocalContext.current
	val motion = MaterialTheme.motionScheme
	AnimatedContent(
		targetState = timeout,
		contentAlignment = Alignment.Center,
		transitionSpec = {
			// Longer timeouts come in from below, shorter ones from above.
			val direction = if (targetState > initialState) 1 else -1
			val enter = slideInVertically(motion.defaultSpatialSpec()) { direction * it / 2 } +
				fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.defaultSpatialSpec(), 0.6f)
			val exit = slideOutVertically(motion.defaultSpatialSpec()) { -direction * it / 2 } +
				fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.defaultSpatialSpec(), 0.6f)
			enter togetherWith exit
		}
	) { target ->
		HeroText(
			large = if (target.isNever) target.longLabel(context) else target.shortLabel(context),
			small = stringResource(if (target.isNever) R.string.stays_on else R.string.turns_off_after),
			color = color
		)
	}
}

@Composable
private fun SessionText(session: KeepAwakeSession, color: Color) {
	val remaining by session.remainingMillisState()
	HeroText(
		large = remaining?.let { DateUtils.formatElapsedTime((it + 999) / 1000) } ?: stringResource(R.string.on),
		small = stringResource(if (remaining != null) R.string.keep_awake_left else R.string.stays_on),
		color = color
	)
}

@Composable
private fun HeroText(large: String, small: String, color: Color) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		modifier = Modifier.size(width = 172.dp, height = 140.dp),
		verticalArrangement = Arrangement.Center
	) {
		Text(
			large,
			style = MaterialTheme.typography.displayLargeEmphasized,
			color = color,
			maxLines = 1,
			autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 72.sp)
		)
		Text(
			small,
			style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
			color = color,
			textAlign = TextAlign.Center
		)
	}
}

/** Draws [polygon], morphing into it from the previous one. */
@Composable
private fun MorphingShape(polygon: RoundedPolygon, color: Color, modifier: Modifier = Modifier) {
	var morph by remember { mutableStateOf(Morph(polygon, polygon)) }
	var target by remember { mutableStateOf(polygon) }
	val progress = remember { Animatable(1f) }
	val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
	LaunchedEffect(polygon) {
		if (polygon != target) {
			morph = Morph(target, polygon)
			target = polygon
			progress.snapTo(0f)
			progress.animateTo(1f, spec)
		}
	}
	val rotation by rememberInfiniteTransition().animateFloat(
		initialValue = 0f,
		targetValue = 360f,
		animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing))
	)
	val path = remember { Path() }
	val matrix = remember { Matrix() }

	Box(
		modifier.drawBehind {
			morph.toPath(progress.value, path)
			// The shapes are made for a square of size 1.
			matrix.reset()
			matrix.scale(size.width, size.height)
			path.transform(matrix)
			rotate(rotation) { drawPath(path, color) }
		}
	)
}

@Composable
private fun SessionRing(session: KeepAwakeSession) {
	val remaining by session.remainingMillisState()
	val total = (session.endsAt ?: return) - session.startedAt
	val progress by animateFloatAsState(
		(remaining ?: 0).toFloat() / total,
		MaterialTheme.motionScheme.defaultSpatialSpec()
	)
	val stroke = with(LocalDensity.current) { Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round) }
	CircularWavyProgressIndicator(
		progress = { progress.coerceIn(0f, 1f) },
		color = MaterialTheme.colorScheme.tertiary,
		trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
		stroke = stroke,
		trackStroke = stroke,
		wavelength = 32.dp,
		modifier = Modifier.fillMaxSize()
	)
}

/** The time left, updated every second. */
@Composable
private fun KeepAwakeSession.remainingMillisState() = produceState(remainingMillis(), this) {
	while (endsAt != null) {
		value = remainingMillis()
		delay(1000 - SystemClock.elapsedRealtime() % 1000)
	}
}

private fun Timeout.shape(): RoundedPolygon {
	val preset = Timeout.Presets.indexOf(this)
	return if (preset >= 0) PresetShapes[preset] else CustomShapes[totalSeconds % CustomShapes.size]
}

/** Rounder and richer the longer the screen stays on. All are roughly as wide as they are tall. */
private val PresetShapes = listOf(
	MaterialShapes.Square,
	MaterialShapes.Cookie4Sided,
	MaterialShapes.Clover4Leaf,
	MaterialShapes.Gem,
	MaterialShapes.Cookie6Sided,
	MaterialShapes.Cookie7Sided,
	MaterialShapes.Cookie9Sided,
	MaterialShapes.Cookie12Sided,
	MaterialShapes.SoftBurst
)

private val CustomShapes = listOf(MaterialShapes.Pentagon, MaterialShapes.Clover8Leaf, MaterialShapes.Flower)
