package ir.mmd.androiddev.stqa

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** A value of the system "screen timeout" setting. */
@JvmInline
value class Timeout(val millis: Int) : Comparable<Timeout> {
	constructor(duration: Duration) : this(duration.inWholeMilliseconds.toInt())

	/** Manufacturers use different numbers for "never", so anything out of the ordinary range counts. */
	val isNever get() = millis !in 1..MAX_FINITE_MILLIS

	val totalSeconds get() = millis / 1000

	override fun compareTo(other: Timeout) = sortKey.compareTo(other.sortKey)

	private val sortKey get() = if (isNever) Int.MAX_VALUE else millis

	companion object {
		private const val MAX_FINITE_MILLIS = 24 * 60 * 60 * 1000

		val Never = Timeout(Int.MAX_VALUE)

		/** The order matters: a preset's index is its bit in the stored preferences. */
		val Presets = listOf(
			Timeout(15.seconds),
			Timeout(30.seconds),
			Timeout(1.minutes),
			Timeout(2.minutes),
			Timeout(5.minutes),
			Timeout(10.minutes),
			Timeout(15.minutes),
			Timeout(30.minutes),
			Never
		)

		/** Android ignores screen timeouts shorter than 10 seconds. */
		val CustomRange = 10.seconds..24.hours

		fun fromSystem(millis: Int) = Timeout(millis).let { if (it.isNever) Never else it }
	}
}

/**
 * The timeout that follows [current] when stepping through this cycle, from short to long and back
 * to the start. [current] doesn't have to be part of the cycle. Returns null for an empty cycle.
 */
fun Collection<Timeout>.nextAfter(current: Timeout): Timeout? =
	filter { it > current }.minOrNull() ?: minOrNull()
