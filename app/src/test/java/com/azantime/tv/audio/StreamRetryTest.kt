package com.azantime.tv.audio

import com.azantime.tv.audio.StreamRetry.Next
import org.junit.Assert.assertEquals
import org.junit.Test

class StreamRetryTest {
    private val retry = StreamRetry(reciters = 3, giveUpMs = 30 * 60_000L)
    private val second = 1000L

    @Test fun `with no internet it keeps trying the same reciter`() {
        repeat(20) { assertEquals(Next.SAME, retry.failed(it * 8 * second, online = false, started = false)) }
    }

    @Test fun `with internet but a dead address it moves to another reciter`() {
        assertEquals(Next.SAME, retry.failed(0, online = true, started = false))
        assertEquals(Next.OTHER_RECITER, retry.failed(8 * second, online = true, started = false))
        assertEquals(Next.SAME, retry.failed(16 * second, online = true, started = false))
        assertEquals(Next.OTHER_RECITER, retry.failed(24 * second, online = true, started = false))
    }

    @Test fun `once the recitation has been heard it never changes voice`() {
        repeat(10) { assertEquals(Next.SAME, retry.failed(it * 8 * second, online = true, started = true)) }
    }

    @Test fun `after thirty minutes of trouble it gives up`() {
        assertEquals(Next.SAME, retry.failed(0, online = false, started = false))
        assertEquals(Next.SAME, retry.failed(29 * 60 * second, online = false, started = false))
        assertEquals(Next.GIVE_UP, retry.failed(31 * 60 * second, online = false, started = false))
    }

    @Test fun `trouble is counted afresh once sound returns`() {
        retry.failed(0, online = false, started = false)
        retry.playing()
        assertEquals(Next.SAME, retry.failed(40 * 60 * second, online = false, started = true))
        assertEquals(Next.SAME, retry.failed(69 * 60 * second, online = false, started = true))
        assertEquals(Next.GIVE_UP, retry.failed(71 * 60 * second, online = false, started = true))
    }

    @Test fun `with only one reciter it never asks for another`() {
        val one = StreamRetry(reciters = 1)
        repeat(6) { assertEquals(Next.SAME, one.failed(it * second, online = true, started = false)) }
    }
}
