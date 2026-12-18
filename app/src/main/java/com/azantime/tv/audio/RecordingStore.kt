package com.azantime.tv.audio

import com.azantime.tv.Choices
import com.azantime.tv.Http
import java.io.File
import java.io.IOException
import java.security.MessageDigest

enum class Kind { AZAN, FAJR, DUA }

/**
 * Keeps the chosen azan, Fajr azan and dua on the TV, and nothing else, so that they play without the internet.
 * Recordings the viewer added from a USB drive are kept until removed.
 */
class RecordingStore(private val folder: File, private val download: (String, File) -> Unit = Http::download) {
    init {
        folder.mkdirs()
    }

    /**
     * Fetches what is missing. A recording replaces the previous one only after it has arrived whole, so a failed
     * download never leaves a prayer silent. True when every choice is in place.
     */
    @Synchronized
    fun sync(choices: Choices): Boolean {
        val wanted = buildList {
            add(Kind.AZAN to choices.azan)
            add(Kind.FAJR to choices.fajrAzan)
            if (choices.duaOn) add(Kind.DUA to choices.dua)
        }
        return wanted.map { (kind, id) -> keep(kind, id) }.all { it }
    }

    fun isKept(kind: Kind, id: String): Boolean = if (isCustom(id)) custom(id).exists() else kept(kind, id).exists()

    /** Where to play a choice from: its own file, else the previous choice, else the internet. */
    fun source(kind: Kind, id: String): String {
        val file = if (isCustom(id)) custom(id) else kept(kind, id)
        if (file.exists()) return file.path
        previous(kind)?.let { return it.path }
        return (entry(kind, id) ?: list(kind).first()).url
    }

    fun customs(): List<Recording> = folder.listFiles { f -> f.name.startsWith(CUSTOM_PREFIX) }.orEmpty().sortedBy { it.name }
        .map { Recording(CUSTOM_ID + it.name.removePrefix(CUSTOM_PREFIX), it.nameWithoutExtension.removePrefix(CUSTOM_PREFIX), it.length().toInt(), it.path, "") }

    /** Copies a recording in, so it still plays once the drive is gone. Returns its id. */
    fun import(name: String, copy: (File) -> Unit): String {
        val safe = name.replace(Regex("[^\\p{L}\\p{N} ._-]"), "_").take(80)
        val part = File(folder, "part_import")
        try {
            copy(part)
            if (part.length() == 0L) throw IOException("empty file")
            if (!part.renameTo(File(folder, CUSTOM_PREFIX + safe))) throw IOException("could not save")
        } finally {
            part.delete()
        }
        return CUSTOM_ID + safe
    }

    fun removeCustom(id: String) = custom(id).delete()

    fun bytesUsed(): Long = folder.listFiles().orEmpty().sumOf { it.length() }

    private fun keep(kind: Kind, id: String): Boolean {
        if (isCustom(id)) {
            // The viewer's own recording takes the place of the fetched one, which is then no longer needed.
            if (custom(id).exists()) others(kind).forEach { it.delete() }
            return custom(id).exists()
        }
        val file = kept(kind, id)
        if (!file.exists() && !fetch(entry(kind, id) ?: return false, file)) return false
        others(kind).filter { it != file }.forEach { it.delete() }
        return true
    }

    private fun fetch(recording: Recording, to: File): Boolean {
        val part = File(folder, "part_${recording.id}")
        return try {
            download(recording.url, part)
            sha256(part) == recording.sha256 && part.renameTo(to)
        } catch (_: IOException) {
            false
        } finally {
            part.delete()
        }
    }

    private fun previous(kind: Kind): File? = others(kind).maxByOrNull { it.lastModified() }
    private fun others(kind: Kind) = folder.listFiles { f -> f.name.startsWith("${kind.name}_") }.orEmpty().toList()
    private fun kept(kind: Kind, id: String) = File(folder, "${kind.name}_$id.mp3")
    private fun custom(id: String) = File(folder, CUSTOM_PREFIX + id.removePrefix(CUSTOM_ID))
    private fun entry(kind: Kind, id: String) = list(kind).firstOrNull { it.id == id }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val CUSTOM_ID = "custom:"
        private const val CUSTOM_PREFIX = "custom_"

        fun isCustom(id: String) = id.startsWith(CUSTOM_ID)

        fun list(kind: Kind): List<Recording> = when (kind) {
            Kind.AZAN -> Catalog.AZANS
            Kind.FAJR -> Catalog.FAJR_AZANS
            Kind.DUA -> Catalog.DUAS
        }
    }
}
