package ir.mmd.androiddev.stqa

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TileAction { Cycle, Choose }

enum class ThemeMode { System, Light, Dark }

data class AppSettings(
	val cycle: Set<Timeout> = DefaultCycle,
	val customTimeouts: Set<Timeout> = emptySet(),
	val tileAction: TileAction = TileAction.Cycle,
	/** How long a keep-awake session lasts, or null to keep going until it's stopped. */
	val keepAwakeMinutes: Int? = 30,
	val stopWhenScreenTurnsOff: Boolean = true,
	val themeMode: ThemeMode = ThemeMode.System,
	val dynamicColor: Boolean = true
) {
	val allTimeouts get() = (Timeout.Presets + customTimeouts).distinct().sorted()

	companion object {
		val DefaultCycle = setOf(Timeout.Presets[0], Timeout.Presets[5])
	}
}

class SettingsRepository(context: Context) {
	private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
	private val state = MutableStateFlow(prefs.readSettings())

	val settings: StateFlow<AppSettings> = state.asStateFlow()

	fun update(transform: (AppSettings) -> AppSettings) {
		state.update(transform)
		prefs.edit { writeSettings(state.value) }
	}

	private companion object {
		// These two were already used by version 2, which only knew the presets.
		const val PREFS_NAME = "ir.mmd.androidDev.stqa.sharedPrefs"
		const val PRESET_CYCLE = "timeouts"

		const val CUSTOM_CYCLE = "custom_cycle"
		const val CUSTOM_TIMEOUTS = "custom_timeouts"
		const val TILE_ACTION = "tile_action"
		const val KEEP_AWAKE_MINUTES = "keep_awake_minutes"
		const val STOP_WHEN_SCREEN_TURNS_OFF = "stop_when_screen_turns_off"
		const val THEME_MODE = "theme_mode"
		const val DYNAMIC_COLOR = "dynamic_color"

		fun SharedPreferences.readSettings(): AppSettings {
			val defaults = AppSettings()
			val presetCycle = if (contains(PRESET_CYCLE)) {
				val bits = getLong(PRESET_CYCLE, 0)
				Timeout.Presets.filterIndexed { index, _ -> bits shr index and 1L == 1L }.toSet()
			} else {
				defaults.cycle
			}

			return AppSettings(
				cycle = presetCycle + getTimeouts(CUSTOM_CYCLE),
				customTimeouts = getTimeouts(CUSTOM_TIMEOUTS),
				tileAction = getEnum(TILE_ACTION, defaults.tileAction),
				keepAwakeMinutes = getInt(KEEP_AWAKE_MINUTES, 30).takeIf { it > 0 },
				stopWhenScreenTurnsOff = getBoolean(STOP_WHEN_SCREEN_TURNS_OFF, defaults.stopWhenScreenTurnsOff),
				themeMode = getEnum(THEME_MODE, defaults.themeMode),
				dynamicColor = getBoolean(DYNAMIC_COLOR, defaults.dynamicColor)
			)
		}

		fun SharedPreferences.Editor.writeSettings(settings: AppSettings) {
			val bits = Timeout.Presets.foldIndexed(0L) { index, bits, preset ->
				if (preset in settings.cycle) bits or (1L shl index) else bits
			}
			putLong(PRESET_CYCLE, bits)
			putTimeouts(CUSTOM_CYCLE, settings.cycle - Timeout.Presets.toSet())
			putTimeouts(CUSTOM_TIMEOUTS, settings.customTimeouts)
			putString(TILE_ACTION, settings.tileAction.name)
			putInt(KEEP_AWAKE_MINUTES, settings.keepAwakeMinutes ?: 0)
			putBoolean(STOP_WHEN_SCREEN_TURNS_OFF, settings.stopWhenScreenTurnsOff)
			putString(THEME_MODE, settings.themeMode.name)
			putBoolean(DYNAMIC_COLOR, settings.dynamicColor)
		}

		fun SharedPreferences.getTimeouts(key: String) =
			getStringSet(key, null).orEmpty().mapNotNull { it.toIntOrNull()?.let(::Timeout) }.toSet()

		fun SharedPreferences.Editor.putTimeouts(key: String, timeouts: Set<Timeout>) {
			putStringSet(key, timeouts.map { it.millis.toString() }.toSet())
		}

		inline fun <reified T : Enum<T>> SharedPreferences.getEnum(key: String, default: T) =
			enumValues<T>().find { it.name == getString(key, null) } ?: default
	}
}
