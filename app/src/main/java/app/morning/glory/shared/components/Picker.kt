package app.morning.glory.shared.components

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

@Composable
fun rememberPickerState() = remember { PickerState() }

class PickerState {
    var selectedItem by mutableStateOf("")
}

@Composable
fun Picker(
    items: List<String>,
    state: PickerState,
    modifier: Modifier = Modifier,
    startIndex: Int = 0,
    visibleItemsCount : Int = 5,
    textModifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val visibleItemsMiddle = visibleItemsCount / 2
    val listScrollCount = Integer.MAX_VALUE
    val listScrollMiddle = listScrollCount / 2
    val listStartIndex = listScrollMiddle - listScrollMiddle % items.size - visibleItemsMiddle + startIndex

    fun getItem(index: Int) = items[index % items.size]

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = listStartIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    // The size of the picker comes from measuring the items' text up front, and every item is given
    // exactly that size. Nothing is read back from layout, so the picker has its final size on the
    // very first frame and never changes it: sizing from the first item that gets laid out left it
    // zero high (only the colon between two pickers showed) and as wide as the few items on screen,
    // and a size read back from layout can still be a pixel off and make the picker move a frame
    // later (the home screen animates any size change of the pickers).
    val itemSize = rememberItemSize(items, textStyle)
    val itemHeightPixel = itemSize.height
    val itemHeightDp = pixelsToDp(itemHeightPixel)
    val itemWidthDp = pixelsToDp(itemSize.width)

    val fadingEdgeGradient = remember {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.5f to Color.Black,
            1f to Color.Transparent
        )
    }

    LaunchedEffect(listState, items, itemHeightPixel) {
        snapshotFlow {
            val index = listState.firstVisibleItemIndex
            val offsetItems = if (itemHeightPixel > 0) {
                (listState.firstVisibleItemScrollOffset.toFloat() / itemHeightPixel).roundToInt()
            } else 0
            getItem(index + offsetItems + visibleItemsMiddle)
        }
            .distinctUntilChanged()
            .collect { item -> state.selectedItem = item }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(itemHeightDp * visibleItemsCount)
            .fadingEdge(fadingEdgeGradient)
    ) {
        items(listScrollCount) { index ->
            // Every item is as tall as the tallest and as wide as the widest, so the column never
            // changes size, not even while it scrolls from 1-digit to 2-digit items.
            Box(
                modifier = Modifier.height(itemHeightDp).widthIn(min = itemWidthDp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = getItem(index),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = textStyle,
                    modifier = textModifier
                )
            }
        }
    }
}

private fun Modifier.fadingEdge(brush: Brush) = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(brush = brush, blendMode = BlendMode.DstIn)
    }

@Composable
private fun pixelsToDp(pixels: Int) = with(LocalDensity.current) { pixels.toDp() }

/** The widest and the tallest of [items] as [textStyle] draws them, in pixels. */
@Composable
private fun rememberItemSize(items: List<String>, textStyle: TextStyle): IntSize {
    val measurer = rememberTextMeasurer()
    // Material's Text draws exactly the style it is given (LocalTextStyle is only its default), so
    // this measures that same style.
    return remember(items, textStyle, measurer) {
        var width = 0
        var height = 0
        for (item in items) {
            val size = measurer.measure(text = item, style = textStyle, maxLines = 1).size
            width = maxOf(width, size.width)
            height = maxOf(height, size.height)
        }
        IntSize(width, height)
    }
}