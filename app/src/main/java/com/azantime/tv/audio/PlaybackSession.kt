package com.azantime.tv.audio

import com.azantime.tv.prayer.Prayer

/** What the player screen is doing. */
sealed interface Step {
    /** [prayer] is null for a test. */
    data class Azan(val prayer: Prayer?) : Step
    data object Dua : Step
    data class Kahf(val fromMs: Long = 0) : Step
}

/**
 * The order things play in: the azan, then its dua, then any recitation the azan interrupted, from where it paused.
 * Holds no player and no Android types, so every path through it can be tested.
 */
class PlaybackSession {
    var step: Step? = null
        private set
    private var duaNext = false
    private var kahfWaiting: Step.Kahf? = null

    /** An azan is due. [positionMs] is how far the current recording has played. */
    fun azan(prayer: Prayer?, withDua: Boolean, positionMs: Long): Step {
        if (step is Step.Kahf) kahfWaiting = Step.Kahf(positionMs)
        duaNext = withDua
        return Step.Azan(prayer).also { step = it }
    }

    /** Al-Kahf is due. Waits its turn if an azan is playing. */
    fun kahf(): Step {
        val now = step
        if (now is Step.Azan || now is Step.Dua) {
            if (kahfWaiting == null) kahfWaiting = Step.Kahf()
            return now
        }
        return (now ?: Step.Kahf()).also { step = it }
    }

    /** The current recording reached its end. Null means everything is done. */
    fun finished(): Step? {
        step = when {
            step is Step.Azan && duaNext -> Step.Dua
            step is Step.Kahf -> null
            else -> takeWaiting()
        }
        duaNext = false
        return step
    }

    /** The viewer stopped it. Stopping an azan also drops its dua, but not a recitation it had interrupted. */
    fun stopped(): Step? {
        step = if (step is Step.Kahf) null else takeWaiting()
        duaNext = false
        return step
    }

    private fun takeWaiting() = kahfWaiting.also { kahfWaiting = null }
}
