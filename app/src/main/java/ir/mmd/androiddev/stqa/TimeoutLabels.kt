package ir.mmd.androiddev.stqa

import android.content.Context
import java.util.Locale

/** For example "1 minute 30 seconds". */
fun Timeout.longLabel(context: Context): String {
	if (isNever) return context.getString(R.string.never)
	return parts().joinToString(" ") { (count, unit) ->
		context.resources.getQuantityString(unit.plural, count, count)
	}
}

/** For example "1m 30s". */
fun Timeout.shortLabel(context: Context): String {
	if (isNever) return "∞"
	return parts().joinToString(" ") { (count, unit) -> context.getString(unit.short, count) }
}

/** At most a few characters, to fit in a tile icon. For example "30s" or "1:30". */
fun Timeout.iconLabel(context: Context): String {
	val parts = parts()
	return when {
		isNever -> "∞"
		parts.size == 1 -> shortLabel(context)
		totalSeconds < 3600 -> String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
		else -> String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 3600, totalSeconds / 60 % 60)
	}
}

/** For example "1h 5m" or, for the last minute, "<1m". */
fun remainingLabel(context: Context, millis: Long): String {
	val minutes = (millis / 60_000).toInt()
	return if (minutes == 0) {
		context.getString(R.string.less_than_a_minute)
	} else {
		Timeout(minutes * 60_000).shortLabel(context)
	}
}

private enum class TimeUnit(val seconds: Int, val plural: Int, val short: Int) {
	Hour(3600, R.plurals.hours, R.string.hours_short),
	Minute(60, R.plurals.minutes, R.string.minutes_short),
	Second(1, R.plurals.seconds, R.string.seconds_short)
}

private fun Timeout.parts(): List<Pair<Int, TimeUnit>> {
	var rest = totalSeconds
	return TimeUnit.entries.mapNotNull { unit ->
		val count = rest / unit.seconds
		rest %= unit.seconds
		if (count > 0) count to unit else null
	}
}
