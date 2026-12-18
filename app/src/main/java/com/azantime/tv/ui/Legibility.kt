package com.azantime.tv.ui

/**
 * How dark the layer between a photo and the words is. Kept apart from the drawing code so a test can check the same
 * numbers against every photo.
 */
object Legibility {
    /** Darkness from the far side of the screen to the side the words are on, 0 to 1. */
    data class Side(val far: Float, val middle: Float, val near: Float) {
        /** [x] runs from 0 at the far (left) edge to 1 at the near (right) edge. */
        fun at(x: Float): Float = if (x < MIDDLE) far + (middle - far) * (x / MIDDLE) else middle + (near - middle) * ((x - MIDDLE) / (1 - MIDDLE))
    }

    const val MIDDLE = 0.5f

    /** The azan and radio screens: words on the right half only. */
    val HEADLINE = Side(far = 0.10f, middle = 0.74f, near = 0.88f)

    /** The recitation screen, whose verse runs most of the way across. */
    val VERSE = Side(far = 0.60f, middle = 0.78f, near = 0.88f)

    /** The dua, whose text fills the screen. */
    const val FULL = 0.82f
}
