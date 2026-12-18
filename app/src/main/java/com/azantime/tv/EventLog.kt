package com.azantime.tv

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What happened and when, kept on the TV so a test run overnight can be read in the morning. */
object EventLog {
    private const val TAG = "AzanTime"
    private const val MAX_LINES = 200

    @Synchronized
    fun add(context: Context, message: String) {
        Log.i(TAG, message)
        val file = file(context)
        val stamp = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(Date())
        val lines = (read(context) + "$stamp  $message").takeLast(MAX_LINES)
        file.writeText(lines.joinToString("\n"))
    }

    @Synchronized
    fun read(context: Context): List<String> =
        file(context).takeIf { it.exists() }?.readLines().orEmpty()

    /** In the app's own shared folder, so a computer can read it over ADB from a build that cannot be debugged. */
    private fun file(context: Context) = File(context.getExternalFilesDir(null) ?: context.filesDir, "events.txt")
}
