package ir.mmd.androiddev.stqa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TimeoutTest {
	private val cycle = setOf(Timeout(10.minutes), Timeout.Never, Timeout(15.seconds))

	@Test
	fun `steps from short to long and starts over`() {
		assertEquals(Timeout(10.minutes), cycle.nextAfter(Timeout(15.seconds)))
		assertEquals(Timeout.Never, cycle.nextAfter(Timeout(10.minutes)))
		assertEquals(Timeout(15.seconds), cycle.nextAfter(Timeout.Never))
	}

	@Test
	fun `steps from a value that isn't in the cycle`() {
		assertEquals(Timeout(10.minutes), cycle.nextAfter(Timeout(37.seconds)))
	}

	@Test
	fun `an empty cycle has no next step`() {
		assertNull(emptySet<Timeout>().nextAfter(Timeout(15.seconds)))
	}

	@Test
	fun `odd system values count as never`() {
		listOf(-1, 0, Int.MAX_VALUE, Int.MAX_VALUE - 1).forEach {
			assertEquals(Timeout.Never, Timeout.fromSystem(it))
		}
	}

	@Test
	fun `every custom timeout is finite`() {
		assertTrue(!Timeout(Timeout.CustomRange.start).isNever)
		assertTrue(!Timeout(Timeout.CustomRange.endInclusive).isNever)
	}
}
