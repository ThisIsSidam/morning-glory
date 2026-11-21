package app.morning.glory.core.about

import org.junit.Assert.assertEquals
import org.junit.Test

class AboutInfoTest {

    @Test
    fun formatVersion_usesNameAndCode() =
        assertEquals("Version 1.1.0 (3)", AboutInfo.formatVersion("1.1.0", 3L))

    @Test
    fun formatVersion_handlesMissingName() =
        assertEquals("Version unknown (3)", AboutInfo.formatVersion(null, 3L))
}
