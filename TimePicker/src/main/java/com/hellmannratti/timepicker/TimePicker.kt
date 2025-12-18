package com.hellmannratti.timepicker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hellmannratti.timepicker.internal.WheelPicker
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter

private const val REPEAT_BLOCK = 10_000

/**
 * A wheel-style time picker implemented with two snap-scrolling columns (hours and minutes).
 *
 * The picker behaves like an “infinite” wheel by repeating the underlying lists internally.
 * Changes are reported immediately via [onValueChange]. Optionally, you can show confirm/cancel
 * actions via [onConfirm] / [onCancel].
 *
 * @param value Current time value.
 * @param onValueChange Called whenever the selected hour or minute changes.
 * @param modifier Modifier applied to the outer container.
 * @param is24Hour When `true`, hours are `0..23`. When `false`, the hour wheel shows `0..11`
 * and [value.hour] is interpreted in 24-hour form to keep the current AM/PM half-day.
 * @param minuteStep Minute interval. For example, `5` results in `0, 5, 10, … 55`.
 * The current minute is coerced down to the nearest step.
 * @param itemHeight Height of each row in the wheels.
 * @param visibleItemCount Number of visible rows per wheel. Must be odd (center item is selected).
 * @param dividerThickness Thickness of the selection window dividers.
 * @param dividerColor Color of the selection window dividers.
 * @param fadingEdge Whether to draw a top/bottom fade overlay to mimic iOS-style pickers.
 * @param haptics Whether to perform haptic feedback when the selected item changes.
 * @param textStyle Text style used for hour/minute labels.
 * @param onConfirm If non-null, shows a “Confirm” button and invokes it with the current value.
 * The callback is invoked only after both wheels have become idle (no ongoing fling/snapping).
 * @param onCancel If non-null, shows a “Cancel” button and invokes it when pressed.
 */
@Composable
fun TimePicker(
    value: TimeValue,
    onValueChange: (TimeValue) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = true,
    minuteStep: Int = 1,
    itemHeight: Dp = 56.dp,
    visibleItemCount: Int = 3,
    dividerThickness: Dp = 1.dp,
    dividerColor: Color = Color(0x33000000),
    fadingEdge: Boolean = true,
    haptics: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    onConfirm: ((TimeValue) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
) {
    val hours = remember(is24Hour) { if (is24Hour) (0..23).toList() else (0..11).toList() }
    val minutes = remember(minuteStep) { (0..59 step minuteStep).toList() }

    var hourIdx by remember(value.hour, is24Hour) {
        mutableStateOf(if (is24Hour) value.hour.coerceIn(0, 23) else (value.hour % 12))
    }
    var minuteIdx by remember(value.minute, minuteStep) {
        mutableStateOf(minutes.indexOf(value.minute - (value.minute % minuteStep)).coerceAtLeast(0))
    }

    val hourScrollState = rememberLazyListState(initialFirstVisibleItemIndex = (REPEAT_BLOCK / 2) * hours.size + hourIdx)
    val minuteScrollState = rememberLazyListState(initialFirstVisibleItemIndex = (REPEAT_BLOCK / 2) * minutes.size + minuteIdx)
    val coroutineScope = rememberCoroutineScope()

    fun currentValue(): TimeValue {
        val h = if (is24Hour) hours[hourIdx] else {
            val base = hours[hourIdx]
            val isPm = value.hour >= 12
            (base % 12) + if (isPm) 12 else 0
        }
        val m = minutes[minuteIdx]
        return TimeValue(h, m)
    }

    fun emit() {
        onValueChange(currentValue())
    }

    Column(
        modifier
            .wrapContentSize()
            .semantics(mergeDescendants = true) { },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
        WheelPicker(
            items = hours,
            selectedIndex = hourIdx,
            onSelectedIndexChange = { hourIdx = it; emit() },
            modifier = Modifier.width(80.dp),
            itemContent = { hour, _ ->
                Text(
                    text = if (is24Hour) hour.toString().padStart(2, '0') else ((hour % 12).let { if (it == 0) 12 else it }).toString(),
                    style = textStyle,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            itemHeight = itemHeight,
            visibleItemCount = visibleItemCount,
            dividerThickness = dividerThickness,
            dividerColor = dividerColor,
            fadingEdge = fadingEdge,
            haptics = haptics,
            scrollState = hourScrollState,
        )

        Text(":", style = textStyle, modifier = Modifier.padding(horizontal = 8.dp))

        WheelPicker(
            items = minutes,
            selectedIndex = minuteIdx,
            onSelectedIndexChange = { minuteIdx = it; emit() },
            modifier = Modifier.width(80.dp),
            itemContent = { minute, _ ->
                Text(
                    text = minute.toString().padStart(2, '0'),
                    style = textStyle,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            itemHeight = itemHeight,
            visibleItemCount = visibleItemCount,
            dividerThickness = dividerThickness,
            dividerColor = dividerColor,
            fadingEdge = fadingEdge,
            haptics = haptics,
            scrollState = minuteScrollState,
        )
        }
        val isBusy by remember { derivedStateOf { hourScrollState.isScrollInProgress || minuteScrollState.isScrollInProgress } }

        if (onCancel != null || onConfirm != null) {
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onCancel != null) {
                    TextButton(onClick = onCancel) { Text("Cancel") }
                }
                Spacer(Modifier.weight(1f))
                    if (onConfirm != null) {
                    Button(
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        ),
                        onClick = {
                        coroutineScope.launch {
                            suspend fun awaitIdle(state: androidx.compose.foundation.lazy.LazyListState) {
                                snapshotFlow { state.isScrollInProgress }
                                    .filter { !it }
                                    .first()
                            }

                            // Wait for both pickers to finish any ongoing fling/snapping
                            awaitIdle(hourScrollState)
                            awaitIdle(minuteScrollState)

                            onConfirm.invoke(currentValue())
                        }
                    }) { Text("Confirm") }
                }
            }
        }
    }
}
