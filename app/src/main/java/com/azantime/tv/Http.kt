package com.azantime.tv

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object Http {
    private const val TIMEOUT_MS = 12_000

    /** A plain name: nothing about this app or its owner is sent. */
    const val USER_AGENT = "radio-player/1.0"

    fun text(url: String): String = open(url) { it.inputStream.bufferedReader().use { reader -> reader.readText() } }

    fun download(url: String, to: File) = open(url) { connection ->
        connection.inputStream.use { input -> to.outputStream().use { input.copyTo(it) } }
    }

    private fun <T> open(url: String, read: (HttpURLConnection) -> T): T {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", USER_AGENT)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
            return read(connection)
        } finally {
            connection.disconnect()
        }
    }
}
