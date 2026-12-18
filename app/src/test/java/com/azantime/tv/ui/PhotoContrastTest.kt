package com.azantime.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.pow

/** Checks the real photos against the real darkening numbers, for the areas where words sit on each screen. */
class PhotoContrastTest {
    private val photos = File("src/main/assets/photos").listFiles { f -> f.extension == "jpg" }!!.sortedBy { it.name }

    // The scrim colours of Theme.kt, as red, green, blue. Compose types cannot be loaded in a plain test.
    private val moods = mapOf(
        "fajr" to intArrayOf(0x0E, 0x12, 0x2E), "dhuhr" to intArrayOf(0x08, 0x22, 0x36), "asr" to intArrayOf(0x2E, 0x1C, 0x08),
        "maghrib" to intArrayOf(0x24, 0x09, 0x11), "isha" to intArrayOf(0x09, 0x0C, 0x22), "sea" to intArrayOf(0x05, 0x1C, 0x28),
    )
    /**
     * Each photo's pixels, read once. Android's test classpath has no image classes, though the Java running the test
     * does, so they are reached by name.
     */
    private val pixels: Map<String, IntArray> by lazy {
        val imageIo = Class.forName("javax.imageio.ImageIO").getMethod("read", File::class.java)
        photos.associate { photo ->
            val image = imageIo.invoke(null, photo)
            val type = image.javaClass
            assertEquals(WIDTH, type.getMethod("getWidth").invoke(image))
            assertEquals(HEIGHT, type.getMethod("getHeight").invoke(image))
            val ints = Int::class.javaPrimitiveType
            val read = type.getMethod("getRGB", ints, ints, ints, ints, IntArray::class.java, ints, ints)
            photo.name to read.invoke(image, 0, 0, WIDTH, HEIGHT, null, 0, WIDTH) as IntArray
        }
    }

    private val textLuminance = luminance(0xF4, 0xF1, 0xE8)

    private fun channel(v: Double) = (v / 255).let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
    private fun luminance(r: Int, g: Int, b: Int) = luminance(r.toDouble(), g.toDouble(), b.toDouble())
    private fun luminance(r: Double, g: Double, b: Double) = 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)

    /**
     * The lowest contrast of the text against any [BLOCK]-pixel patch of the darkened photo inside the given area.
     * Patches rather than single pixels, because a letter is read against its surroundings, not one bright dot.
     */
    private fun worst(photo: String, mood: IntArray, x0: Int, x1: Int, y0: Int, y1: Int, alpha: (Float) -> Float): Double {
        val image = pixels.getValue(photo)
        var lowest = Double.MAX_VALUE
        for (by in y0 until y1 step BLOCK) for (bx in x0 until x1 step BLOCK) {
            var total = 0.0
            var count = 0
            for (y in by until minOf(by + BLOCK, y1) step 4) for (x in bx until minOf(bx + BLOCK, x1) step 4) {
                val rgb = image[y * WIDTH + x]
                val a = alpha(x.toFloat() / WIDTH).toDouble()
                fun mix(photoValue: Int, scrimValue: Int) = photoValue * (1 - a) + scrimValue * a
                total += luminance(mix(rgb shr 16 and 255, mood[0]), mix(rgb shr 8 and 255, mood[1]), mix(rgb and 255, mood[2]))
                count++
            }
            lowest = minOf(lowest, (textLuminance + 0.05) / (total / count + 0.05))
        }
        return lowest
    }

    private fun check(screen: String, x0: Int, x1: Int, y0: Int, y1: Int, alpha: (Float) -> Float) {
        val failures = photos.flatMap { photo ->
            moods.mapNotNull { (name, mood) ->
                val contrast = worst(photo.name, mood, x0, x1, y0, y1, alpha)
                if (contrast < 4.5) "${photo.name} $name ${"%.1f".format(contrast)}" else null
            }
        }
        assertTrue("$screen text falls below 4.5 to 1 over: $failures", failures.isEmpty())
    }

    @Test fun `there are about twenty photos under ten megabytes with credits`() {
        assertTrue(photos.size in 18..24)
        assertTrue(photos.sumOf { it.length() } < 10_000_000)
        val credits = File("src/main/assets/photos/credits.json").readText()
        photos.forEach { assertTrue(it.name, "\"${it.name}\"" in credits) }
    }

    @Test fun `azan and radio headline stays readable over every photo`() =
        check("headline", 824, 1824, 150, 720, Legibility.HEADLINE::at)

    @Test fun `recitation title and verse stay readable over every photo`() =
        check("verse", 440, 1824, 84, 600, Legibility.VERSE::at)

    @Test fun `dua stays readable over every photo`() = check("dua", 96, 1824, 84, 800) { Legibility.FULL }

    private companion object {
        const val BLOCK = 48
        const val WIDTH = 1920
        const val HEIGHT = 1080
    }
}
