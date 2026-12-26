package app.lightsky.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class licensesTest {
    private val res get() = RuntimeEnvironment.getApplication().resources

    @Test
    fun EveryLicenseHasARawText() {
        for (kind in OpenSourceLicenses + AppLicense) {
            val text = res.openRawResource(kind.text).bufferedReader().use { it.readText() }
            assertTrue(kind.name, text.isNotBlank())
        }
    }

    @Test
    fun NoLicenseGroupIsEmpty() {
        assertTrue(OpenSourceLicenses.isNotEmpty())
        OpenSourceLicenses.forEach { assertTrue(it.name, it.entries.isNotEmpty()) }
    }

    @Test
    fun EveryGroupFindsItsLicense() {
        OpenSourceLicenses.forEach { assertEquals(it, FindLicense(it.name)) }
    }

    @Test
    fun ParagraphsJoinWrappedLines() {
        assertEquals(listOf("MIT License", "Permission is hereby granted, free of charge.", "THE SOFTWARE"), LicenseParagraphs("MIT License\n\nPermission is hereby\n  granted, free of charge.\n \n\nTHE SOFTWARE\n"))
    }
}
