package com.azantime.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Anything the remote can land on and press. It turns light while the remote is on it, the one sign of focus used
 * everywhere, and [content] is given the ink colour to draw with.
 */
@Composable
fun Press(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rest: Color = Ink.Panel,
    restInk: Color = Ink.Light,
    radius: Int = 14,
    onFocus: (() -> Unit)? = null,
    align: Alignment = Alignment.Center,
    content: @Composable (ink: Color) -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    // Read straight from the focus system. Listening for focus events instead can miss one that arrives as the item
    // first appears, leaving the item focused but drawn as if it were not.
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus?.invoke()
            }
            .clip(RoundedCornerShape(radius.dp))
            .background(if (focused) Ink.Light else rest)
            .clickable(source, indication = null, onClick = onClick),
        contentAlignment = align,
    ) { content(if (focused) Ink.Night else restInk) }
}

@Composable
fun Btn(label: String, modifier: Modifier = Modifier, rest: Color = Ink.Chosen, onClick: () -> Unit) {
    Press(onClick, modifier.defaultMinSize(minHeight = 80.dp), rest) { ink ->
        Txt(label, 34, Modifier.padding(horizontal = 44.dp), ink, FontWeight.SemiBold, maxLines = 1)
    }
}

/** A full-width row: a title with an optional note under it, and a value at the far end. */
@Composable
fun Line(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    value: String? = null,
    chosen: Boolean = false,
    ticked: Boolean? = null,
    onFocus: (() -> Unit)? = null,
    trailing: (@Composable RowScope.(Color) -> Unit)? = null,
    onClick: () -> Unit,
) {
    Press(onClick, modifier.fillMaxWidth().heightIn(min = 80.dp), if (chosen) Ink.Chosen else Ink.Panel, onFocus = onFocus) { ink ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (ticked != null) Tick(if (ticked) ink else Color.Transparent)
            Column(Modifier.weight(1f)) {
                Txt(title, 34, color = ink, weight = if (chosen) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                if (note != null) Txt(note, 28, color = if (ink == Ink.Night) Ink.Night else Ink.Muted, maxLines = 1)
            }
            if (value != null) Txt(value, 32, color = ink, weight = FontWeight.SemiBold, maxLines = 1)
            trailing?.invoke(this, ink)
        }
    }
}

@Composable
fun Switch(title: String, on: Boolean, modifier: Modifier = Modifier, note: String? = null, onChange: (Boolean) -> Unit) {
    Line(title, modifier, note, trailing = { ink ->
        Txt(if (on) "مفعّل" else "متوقف", 30, color = ink)
        Box(
            Modifier.size(84.dp, 46.dp).clip(RoundedCornerShape(23.dp)).background(if (on) Ink.Sun else Color(0xFF4A5A86)).padding(5.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(36.dp).clip(RoundedCornerShape(18.dp)).background(Ink.Night)) }
    }) { onChange(!on) }
}

@Composable
fun Tick(color: Color) {
    Canvas(Modifier.size(34.dp)) {
        val path = Path().apply {
            moveTo(5.dp.toPx(), 18.dp.toPx()); lineTo(13.dp.toPx(), 26.dp.toPx()); lineTo(29.dp.toPx(), 8.dp.toPx())
        }
        drawPath(path, color, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) = Txt(text, 44, modifier, weight = FontWeight.SemiBold)

@Composable
fun SubHeading(text: String) = Txt(text, 32, Modifier.padding(top = 12.dp), Ink.Muted, FontWeight.Medium)

@Composable
fun ProgressLine(fraction: Float, track: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val y = size.height / 2
        drawLine(track, Offset(0f, y), Offset(size.width, y), size.height, StrokeCap.Round)
        // Fills from the right, the way Arabic reads.
        val end = size.width * (1f - fraction.coerceIn(0f, 1f))
        if (fraction > 0f) drawLine(Ink.Light, Offset(size.width, y), Offset(end, y), size.height, StrokeCap.Round)
    }
}

data class Option(val title: String, val note: String? = null)

/** A list to pick one thing from. It opens on the current choice. */
@Composable
fun ChoiceDialog(title: String, options: List<Option>, selected: Int, arabicDigits: Boolean, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    Overlay(arabicDigits, onDismiss) {
        Txt(title, 44, weight = FontWeight.SemiBold)
        val first = remember { FocusRequester() }
        val start = selected.coerceIn(0, (options.size - 1).coerceAtLeast(0))
        val state = rememberLazyListState(start)
        LazyColumn(Modifier.heightIn(max = 740.dp), state, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(options) { i, option ->
                Line(
                    option.title, if (i == start) Modifier.focusRequester(first) else Modifier,
                    note = option.note, ticked = i == selected, chosen = i == selected,
                ) { onPick(i) }
            }
        }
        LaunchedEffect(Unit) { first.requestFocus() }
    }
}

/** Asks for a line of text with the TV's on-screen keyboard. */
@Composable
fun TextDialog(title: String, hint: String, arabicDigits: Boolean, onDismiss: () -> Unit, onDone: (String) -> Unit) {
    Overlay(arabicDigits, onDismiss) {
        Txt(title, 44, weight = FontWeight.SemiBold)
        var text by remember { mutableStateOf("") }
        val field = remember { FocusRequester() }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink.Light).padding(horizontal = 32.dp, vertical = 20.dp)) {
            if (text.isEmpty()) Txt(hint, 34, color = Color(0xFF5A6480))
            BasicTextField(
                text, { text = it }, Modifier.fillMaxWidth().focusRequester(field), singleLine = true,
                textStyle = TextStyle(color = Ink.Night, fontSize = 34.sp, fontFamily = Plex),
                cursorBrush = SolidColor(Ink.Night),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onDone(text.trim()) }),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Btn("تم") { if (text.isNotBlank()) onDone(text.trim()) }
            Btn("إلغاء", rest = Ink.Panel, onClick = onDismiss)
        }
        LaunchedEffect(Unit) { field.requestFocus() }
    }
}

@Composable
fun Overlay(arabicDigits: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false)) {
        // A dialog is its own window, so the design canvas is set up again inside it.
        Stage(arabicDigits) {
            BackHandler(onBack = onDismiss)
            Box(Modifier.fillMaxSize().background(Color(0xE60A1124)), contentAlignment = Alignment.Center) {
                Column(
                    Modifier.width(1000.dp).clip(RoundedCornerShape(20.dp)).background(Ink.Night).padding(PaddingValues(48.dp)),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) { content() }
            }
        }
    }
}
