package ir.mmd.androiddev.stqa.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import ir.mmd.androiddev.stqa.AppSettings
import ir.mmd.androiddev.stqa.ThemeMode

@Composable
fun AppTheme(settings: AppSettings, content: @Composable () -> Unit) {
	val dark = when (settings.themeMode) {
		ThemeMode.System -> isSystemInDarkTheme()
		ThemeMode.Light -> false
		ThemeMode.Dark -> true
	}
	val context = LocalContext.current
	val colorScheme = when {
		settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
			if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

		dark -> NightScheme
		else -> DayScheme
	}

	val activity = LocalActivity.current as? ComponentActivity
	LaunchedEffect(activity, dark) {
		val transparent = Color.Transparent.toArgb()
		val style = SystemBarStyle.auto(transparent, transparent) { dark }
		activity?.enableEdgeToEdge(style, style)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
			// Nothing scrolls behind the navigation buttons, so they don't need a backdrop.
			activity?.window?.isNavigationBarContrastEnforced = false
		}
	}

	MaterialExpressiveTheme(
		colorScheme = colorScheme,
		motionScheme = MotionScheme.expressive(),
		typography = AppTypography,
		content = content
	)
}
