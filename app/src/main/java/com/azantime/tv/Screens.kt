package com.azantime.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text

private val Night = Color(0xFF0E1730)
private val Panel = Color(0xFF2A3A66)
private val Light = Color(0xFFF4F1E8)
private val Muted = Color(0xFFB4BEDA)
private val Sun = Color(0xFFF5B83D)
private val Dusk = Color(0xFF6E2430)

data class TestDelay(val label: String, val millis: Long)

val TEST_DELAYS = listOf(
    TestDelay("بعد دقيقة", 60_000L),
    TestDelay("بعد دقيقتين", 2 * 60_000L),
    TestDelay("بعد ساعة", 60 * 60_000L),
    TestDelay("بعد 8 ساعات", 8 * 60 * 60_000L),
)

@Composable
fun TestScreen(overlayAllowed: Boolean, armedText: String?, log: List<String>, onTest: (TestDelay) -> Unit) = Rtl {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    Column(
        Modifier.fillMaxSize().background(Night).padding(horizontal = 48.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("اختبار الأذان", color = Light, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Text("اختر وقتًا، ثم شغّل تطبيقًا آخر أو أطفئ التلفاز بجهاز التحكم وانتظر.", color = Light, fontSize = 18.sp)
        Text(
            if (overlayAllowed) "الظهور فوق التطبيقات: مسموح" else "الظهور فوق التطبيقات: غير مسموح، أعد تشغيل برنامج التثبيت",
            color = if (overlayAllowed) Muted else Sun, fontSize = 16.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TEST_DELAYS.forEachIndexed { i, delay ->
                TvButton(delay.label, if (i == 0) Modifier.focusRequester(first) else Modifier) { onTest(delay) }
            }
        }
        Text(armedText ?: "لا يوجد اختبار قادم", color = Sun, fontSize = 18.sp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            log.takeLast(11).reversed().forEach {
                Text(
                    it, color = Muted, fontSize = 13.sp, maxLines = 1,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr),
                )
            }
        }
    }
}

@Composable
fun PlaybackScreen(onStop: () -> Unit) = Rtl {
    val stop = remember { FocusRequester() }
    LaunchedEffect(Unit) { stop.requestFocus() }
    Column(
        Modifier.fillMaxSize().background(Dusk).padding(48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start,
    ) {
        Column {
            Text("اختبار", color = Light, fontSize = 26.sp)
            Text("الأذان", color = Light, fontSize = 110.sp, fontWeight = FontWeight.Bold)
            Text("نجح الاختبار، وستعود الشاشة السابقة بعد دقيقة", color = Light, fontSize = 22.sp)
        }
        TvButton("إيقاف", Modifier.focusRequester(stop), onStop)
    }
}

@Composable
private fun TvButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.colors(
            containerColor = Panel, contentColor = Light,
            focusedContainerColor = Light, focusedContentColor = Night,
        ),
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun Rtl(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
