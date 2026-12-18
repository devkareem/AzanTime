package com.azantime.tv.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class RadioTest {
    @get:Rule val temp = TemporaryFolder()

    private val bundled = File("src/main/assets/quran_radios.json").readText()
    private val world = """[{"name":" Nogoum  FM ","url":"http://a/1","url_resolved":"https://a/1","countrycode":"EG"},
        {"name":"","url_resolved":"https://a/2","countrycode":"EG"},
        {"name":"No address","url_resolved":"","url":"","countrycode":"US"},
        {"name":"Miami Beach Radio","url_resolved":"https://a/3","countrycode":"US"}]"""

    private fun directory(fetch: (String) -> String) = RadioDirectory(bundled, temp.root, fetch)

    @Test fun `the Quran list inside the app is used with no internet`() {
        val list = directory { throw IOException("offline") }.quran()
        assertTrue(list.size > 150)
        assertEquals(listOf("القاهرة", "السعودية", "قطر", "نابلس"), list.take(4).map { it.note })
        assertTrue(list.any { it.name == "مشاري العفاسي" })
        assertEquals(list.size, list.map { it.url }.toSet().size)
    }

    @Test fun `channels that share a reciter's name are told apart`() {
        val notes = directory { "" }.quran().filter { it.name == "عبدالباسط عبدالصمد" }.map { it.note }.toSet()
        assertEquals(setOf("بث متواصل", "تلاوة مجودة", "رواية ورش"), notes)
    }

    @Test fun `a refreshed list replaces the one inside the app and is kept`() {
        val fresh = """{"radios":[${(1..60).joinToString(",") { """{"name":"قناة $it-","url":"https://q/$it"}""" }}]}"""
        val d = directory { fresh }
        assertEquals(64, d.refreshQuran().size)
        assertEquals("قناة 1", d.quran()[4].name)
        assertEquals(64, directory { throw IOException("offline") }.quran().size)
    }

    @Test fun `a broken or near-empty answer keeps the old list`() {
        val before = directory { "" }.quran().size
        assertEquals(before, directory { "<html>" }.refreshQuran().size)
        assertEquals(before, directory { """{"radios":[{"name":"x","url":"https://q/1"}]}""" }.refreshQuran().size)
    }

    @Test fun `a saved list that was cut short does not break the radio`() {
        File(temp.root, "quran.json").writeText("")
        assertTrue(directory { throw IOException("offline") }.quran().size > 150)
        File(temp.root, "quran.json").writeText("""[{"name":"x","url":"https://q/1"},{"name":""")
        assertTrue(directory { throw IOException("offline") }.quran().size > 150)

        val d = directory { world }
        d.world(WorldFilter.Arabic)
        temp.root.listFiles { f -> f.name.startsWith("world_") }!!.single().writeText("")
        assertNull(directory { throw IOException("offline") }.world(WorldFilter.Arabic))
    }

    @Test fun `saving leaves no half-written file behind`() {
        directory { world }.world(WorldFilter.Arabic)
        assertTrue(temp.root.listFiles()!!.none { it.name.endsWith(".part") })
    }

    @Test fun `world stations are cleaned up and named by country in Arabic`() {
        val list = RadioDirectory.parseWorld(world)
        assertEquals(listOf("Nogoum FM", "Miami Beach Radio"), list.map { it.name })
        assertEquals("مصر", list[0].note)
        assertEquals("https://a/1", list[0].url)
    }

    @Test fun `each directory server is tried until one answers`() {
        val asked = mutableListOf<String>()
        val d = directory { url ->
            asked += url.substringAfter("https://").substringBefore('.')
            if ("de1" in url) world else throw IOException("503")
        }
        assertEquals(2, d.world(WorldFilter.Arabic)!!.size)
        assertEquals(listOf("fi1", "de1"), asked)
    }

    @Test fun `with every server down the last saved answer is shown`() {
        directory { world }.world(WorldFilter.Country("EG"))
        val offline = directory { throw IOException("down") }
        assertEquals(2, offline.world(WorldFilter.Country("EG"))!!.size)
        assertNull(offline.world(WorldFilter.Country("US")))
    }

    @Test fun `a search is sent safely encoded`() {
        var asked = ""
        directory { asked = it; "[]" }.world(WorldFilter.Search("إذاعة القرآن & more"))
        assertTrue(asked, "name=%D8%A5%D8%B0%D8%A7%D8%B9%D8%A9+" in asked && "%26" in asked && "hidebroken=true" in asked)
    }

    @Test fun `country names are Arabic`() {
        assertEquals("الولايات المتحدة", RadioDirectory.countryName("US"))
        assertTrue(RadioDirectory.COUNTRIES.size == RadioDirectory.COUNTRIES.toSet().size)
    }
}
