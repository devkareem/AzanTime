package com.azantime.tv

import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The test screen. It grows into the readiness page. */
class MainActivity : ComponentActivity() {
    private var log by mutableStateOf(emptyList<String>())
    private var armed by mutableStateOf<String?>(null)
    private var overlay by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TestScreen(overlay, armed, log) { delay ->
                AlarmScheduler.arm(this, System.currentTimeMillis() + delay.millis)
                refresh()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        overlay = Settings.canDrawOverlays(this)
        log = EventLog.read(this)
        armed = AlarmScheduler.dueAt(this)?.let {
            "الاختبار القادم عند " + SimpleDateFormat("h:mm:ss", Locale.US).format(Date(it))
        }
    }
}
