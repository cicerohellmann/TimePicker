package com.hellmannratti.timepicker.internal

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue

private const val REPEAT_BLOCK = 10_000

/**
 * Internal wheel component used by [com.hellmannratti.timepicker.TimePicker].
 *
 * Displays a vertically scrolling list that snaps items to the center “selection window”. The list
 * is repeated internally to provide an infinite-wheel effect.
 *
 * @param items Items to display.
 * @param selectedIndex Currently selected index in [items].
 * @param onSelectedIndexChange Called when the centered item changes after scrolling settles.
 * @param modifier Modifier applied to the root container.
 * @param itemContent Composable responsible for rendering each item. The [isSelected] flag is
 * currently always `false` (selection styling is expected to be handled by the caller's layout).
 * @param itemHeight Height of each row.
 * @param visibleItemCount Number of visible rows. Must be odd so a single center item exists.
 * @param dividerThickness Thickness of the two horizontal dividers around the selected row.
 * @param dividerColor Color of the dividers.
 * @param fadingEdge Whether to draw a top/bottom fade overlay.
 * @param haptics Whether to trigger haptic feedback when selection changes.
 * @param scrollState Optional external [androidx.compose.foundation.lazy.LazyListState] to control
 * or observe scrolling. If `null`, an internal state is created.
 */
@Composable
internal fun <T> WheelPicker(
    items: List<T>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, isSelected: Boolean) -> Unit,
    itemHeight: Dp,
    visibleItemCount: Int,
    dividerThickness: Dp,
    dividerColor: Color,
    fadingEdge: Boolean,
    haptics: Boolean,
    scrollState: androidx.compose.foundation.lazy.LazyListState? = null,
) {
    require(visibleItemCount % 2 == 1) { "visibleItemCount must be odd" }

    val total = items.size
    val center = visibleItemCount / 2
    val startIndex = (REPEAT_BLOCK / 2) * total + selectedIndex

    val listState = scrollState ?: rememberLazyListState(startIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            val centerItem = listState.layoutInfo.visibleItemsInfo
                .minByOrNull { (it.offset + it.size / 2).absoluteValue }
            if (centerItem != null) {
                val absoluteIndex = centerItem.index
                val newSelected = ((absoluteIndex % total) + total) % total
                if (newSelected != selectedIndex) {
                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectedIndexChange(newSelected)
                }
            }
        }
    }

    Box(modifier = modifier) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).height(itemHeight * visibleItemCount)) {
            val dividerMod = Modifier
                .fillMaxWidth()
                .height(dividerThickness)
                .background(dividerColor)
            Spacer(Modifier.height(itemHeight * center))
            Box(dividerMod)
            Spacer(Modifier.height(itemHeight - dividerThickness))
            Box(dividerMod)
        }

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * visibleItemCount),
            contentPadding = PaddingValues(vertical = itemHeight * center)
        ) {
            items(count = total * REPEAT_BLOCK) { idx ->
                val real = ((idx % total) + total) % total
                Box(
                    Modifier.height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    // selection styling can be provided by caller if desired
                    itemContent(items[real], false)
                }
            }
        }

        if (fadingEdge) {
            // Fading mask at the top and bottom to mimic iOS-style picker transparency.
            // Uses the theme background color so it blends with the surrounding surface.
            val bg = MaterialTheme.colorScheme.surface
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to bg,
                                0.10f to bg.copy(alpha = 0.7f),
                                0.25f to Color.Transparent,
                                0.75f to Color.Transparent,
                                0.90f to bg.copy(alpha = 0.7f),
                                1.0f to bg,
                            )
                        )
                    )
            )
        }
    }
}
