package com.azantime.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockGuardTest {
    private val now = 1_800_000_000_000L

    @Test fun `asks when the clock is stopped and the access is there`() {
        assertTrue(ClockGuard.shouldAsk(running = false, allowed = true, askedAt = 0L, now = now))
    }

    @Test fun `leaves a running clock alone`() {
        assertFalse(ClockGuard.shouldAsk(running = true, allowed = true, askedAt = 0L, now = now))
    }

    @Test fun `does not ask without the access, which only the owner can give`() {
        assertFalse(ClockGuard.shouldAsk(running = false, allowed = false, askedAt = 0L, now = now))
    }

    @Test fun `does not ask again within a minute`() {
        assertFalse(ClockGuard.shouldAsk(running = false, allowed = true, askedAt = now - 59_000L, now = now))
        assertTrue(ClockGuard.shouldAsk(running = false, allowed = true, askedAt = now - 61_000L, now = now))
    }

    @Test fun `a clock set backwards does not silence it for good`() {
        assertTrue(ClockGuard.shouldAsk(running = false, allowed = true, askedAt = now + 86_400_000L, now = now))
    }
}
