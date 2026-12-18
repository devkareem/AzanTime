package com.azantime.tv.audio

/**
 * What to do each time the recitation's stream fails: wait for the TV's connection, which is often not ready just
 * after waking; move to another reciter when the connection is fine but this one's address is not; and give up in the
 * end rather than hold the screen all day.
 */
class StreamRetry(private val reciters: Int, private val giveUpMs: Long = 30 * 60_000L) {
    enum class Next { SAME, OTHER_RECITER, GIVE_UP }

    private var troubleSince: Long? = null
    private var failures = 0

    /** [started] is whether any of the recitation has been heard, since a listener is not moved to another voice midway. */
    fun failed(now: Long, online: Boolean, started: Boolean): Next {
        val since = troubleSince ?: now.also { troubleSince = it }
        if (now - since > giveUpMs) return Next.GIVE_UP
        failures++
        return if (online && !started && reciters > 1 && failures % FAILURES_PER_RECITER == 0) Next.OTHER_RECITER else Next.SAME
    }

    /** Sound is coming through again, so the next failure starts a fresh count. */
    fun playing() {
        troubleSince = null
        failures = 0
    }

    private companion object {
        const val FAILURES_PER_RECITER = 2
    }
}
