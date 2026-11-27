package app.morning.glory.shared.components

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards (a JVM test cannot lay out Compose) for the pickers' size: they must have
 * their final size on the first frame and never change it, because the home screen animates any
 * size change of its pickers (it looks like the picker jumping).
 */
class PickerSourceTest {

    private val source = File("src/main/java/app/morning/glory/shared/components/Picker.kt").readText()

    @Test
    fun theSizeComesFromMeasuringTheTextNotFromZero() {
        assertFalse("a size of 0 makes the picker invisible until an item is laid out",
            Regex("""mutableIntStateOf\(\s*0\s*\)""").containsMatchIn(source))
        assertTrue(source.contains("rememberTextMeasurer()"))
        assertTrue(source.contains("val itemHeightPixel = itemSize.height"))
    }

    @Test
    fun nothingIsReadBackFromLayoutSoTheSizeCannotChangeAfterTheFirstFrame() {
        assertFalse(source.contains("onSizeChanged"))
        assertFalse(source.contains("onGloballyPositioned"))
    }

    @Test
    fun everyItemIsAsTallAndAsWideAsTheLargestSoTheColumnNeverChangesSize() {
        assertTrue(source.contains("Modifier.height(itemHeightDp).widthIn(min = itemWidthDp)"))
    }

    @Test
    fun theMeasuredStyleIsTheOneTextDraws() {
        assertTrue(source.contains("style = textStyle, maxLines = 1"))
        assertTrue(source.contains("style = textStyle,\n"))
        assertFalse("Material's Text does not merge LocalTextStyle into a style it is given", source.contains("LocalTextStyle.current"))
    }
}
