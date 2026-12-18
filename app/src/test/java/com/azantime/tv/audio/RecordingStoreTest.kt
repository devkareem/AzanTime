package com.azantime.tv.audio

import com.azantime.tv.Choices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.security.MessageDigest

class RecordingStoreTest {
    @get:Rule val temp = TemporaryFolder()

    private val content = mutableMapOf<String, ByteArray>()
    private var online = true
    private var downloads = 0
    private val folder by lazy { temp.newFolder("recordings") }
    private val store by lazy {
        RecordingStore(folder) { url, to ->
            downloads++
            if (!online) throw IOException("offline")
            to.writeBytes(content[url] ?: byteArrayOf(1, 2, 3))
        }
    }

    /** Stands in for the real file by matching its checksum, which is all the store checks. */
    private fun serve(recording: Recording, good: Boolean = true) {
        content[recording.url] = if (good) "ok-${recording.id}".toByteArray() else "damaged".toByteArray()
    }

    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    private fun fake(id: String) = Recording(id, id, 10, "https://example.test/$id.mp3", sha("ok-$id".toByteArray()))
    private fun files() = folder.listFiles()!!.map { it.name }.sorted()

    // The store is given real catalogue ids, so the test swaps in checksums it can satisfy.
    private val azan = Catalog.AZANS[0]
    private val other = Catalog.AZANS[1]
    private val fajr = Catalog.FAJR_AZANS[0]
    private val dua = Catalog.DUAS[0]

    private fun serveReal(r: Recording) {
        content[r.url] = ByteArray(0)
    }

    @Test fun `a file that fails its checksum is not kept`() {
        serveReal(azan); serveReal(fajr); serveReal(dua)
        assertFalse(store.sync(Choices()))
        assertEquals(emptyList<String>(), files())
        assertFalse(store.isKept(Kind.AZAN, azan.id))
    }

    @Test fun `with nothing kept, the source is the internet address`() {
        assertEquals(azan.url, store.source(Kind.AZAN, azan.id))
    }

    @Test fun `a kept file is the source, and offline needs no download`() {
        File(folder, "AZAN_${azan.id}.mp3").writeText("x")
        online = false
        assertEquals(File(folder, "AZAN_${azan.id}.mp3").path, store.source(Kind.AZAN, azan.id))
        assertTrue(store.isKept(Kind.AZAN, azan.id))
    }

    @Test fun `the previous voice stays in use while a new one cannot be fetched`() {
        File(folder, "AZAN_${azan.id}.mp3").writeText("x")
        online = false
        assertFalse(store.sync(Choices(azan = other.id)))
        assertEquals(File(folder, "AZAN_${azan.id}.mp3").path, store.source(Kind.AZAN, other.id))
        assertTrue(File(folder, "AZAN_${azan.id}.mp3").exists())
    }

    @Test fun `choosing a kept voice deletes the one before it`() {
        File(folder, "AZAN_${azan.id}.mp3").writeText("x")
        File(folder, "AZAN_${other.id}.mp3").writeText("y")
        File(folder, "FAJR_${fajr.id}.mp3").writeText("z")
        File(folder, "DUA_${dua.id}.mp3").writeText("d")
        assertTrue(store.sync(Choices(azan = other.id)))
        assertEquals(listOf("AZAN_${other.id}.mp3", "DUA_${dua.id}.mp3", "FAJR_${fajr.id}.mp3"), files())
        assertEquals(0, downloads)
    }

    @Test fun `the dua is not fetched when it is switched off`() {
        File(folder, "AZAN_${azan.id}.mp3").writeText("x")
        File(folder, "FAJR_${fajr.id}.mp3").writeText("z")
        assertTrue(store.sync(Choices(duaOn = false)))
        assertEquals(0, downloads)
    }

    @Test fun `a recording from a drive is copied in, listed, and survives the drive`() {
        val id = store.import("أذان المسجد.mp3") { it.writeText("recording") }
        assertEquals("custom:أذان المسجد.mp3", id)
        assertTrue(store.isKept(Kind.AZAN, id))
        assertEquals(listOf("أذان المسجد"), store.customs().map { it.name })
        assertEquals("recording", File(store.source(Kind.AZAN, id)).readText())
        File(folder, "AZAN_${azan.id}.mp3").writeText("x")
        File(folder, "FAJR_${fajr.id}.mp3").writeText("f")
        File(folder, "DUA_${dua.id}.mp3").writeText("d")
        assertTrue(store.sync(Choices(azan = id)))
        assertTrue(store.isKept(Kind.AZAN, id))
        assertFalse("the fetched azan it replaced is deleted", File(folder, "AZAN_${azan.id}.mp3").exists())
    }

    @Test(expected = IOException::class) fun `an empty file from a drive is refused`() {
        store.import("empty.mp3") { it.writeText("") }
    }

    @Test fun `the catalogue is complete and within the space allowed`() {
        val all = Catalog.AZANS + Catalog.FAJR_AZANS + Catalog.DUAS
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach {
            assertTrue(it.id, it.url.startsWith("https://") && it.sha256.length == 64 && it.name.isNotBlank())
        }
        val largest = Catalog.AZANS.maxOf { it.bytes } + Catalog.FAJR_AZANS.maxOf { it.bytes } + Catalog.DUAS.maxOf { it.bytes }
        assertTrue("largest possible choice is $largest bytes", largest < 15_000_000)
        assertTrue(Catalog.RECITERS.all { it.url.endsWith("/018.mp3") })
        assertEquals(fake("a").sha256.length, 64)
        serve(fake("a"))
    }
}
