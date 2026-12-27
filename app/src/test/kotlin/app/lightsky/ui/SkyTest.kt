package app.lightsky.ui

import android.view.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.lightsky.domain.skyCondition
import app.lightsky.ui.theme.LightSkyBrand
import app.lightsky.ui.theme.PageTones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class skyTest {
    private fun Contrast(a: Color, b: Color): Float {
        val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
        return (high + 0.05f) / (low + 0.05f)
    }

    @Test
    fun TextIsReadableOnEverySky() {
        val pale = with(LightSkyBrand) { listOf(light, lightMediumContrast, lightHighContrast) }.map { it.PageTones(0f) }
        val deep = with(LightSkyBrand) { listOf(dark, darkMediumContrast, darkHighContrast) }.map { it.PageTones(1f) }
        for (scheme in pale + deep)
            for (condition in skyCondition.entries) for (day in listOf(true, false)) for (tone in SkyTones(scheme, condition, day).behindText)
                for (text in listOf(scheme.onSurface, scheme.onSurfaceVariant)) {
                    val contrast = Contrast(text, tone)
                    assertTrue("$condition day=$day: $contrast", contrast >= 4.5f)
                }
    }

    @Test
    fun AHeldPoseIsTheRestOfTheTilt() {
        val filter = tiltFilter()
        assertEquals(Offset.Zero, filter.Next(0f, 7f, Surface.ROTATION_0))
        assertTrue(filter.Next(-3f, 7f, Surface.ROTATION_0).x > 0f)
        assertEquals(-1f, filter.Next(9.8f, 7f, Surface.ROTATION_0).x, 0.001f)
        repeat(400) { filter.Next(-3f, 7f, Surface.ROTATION_0) }
        assertEquals(0f, filter.Next(-3f, 7f, Surface.ROTATION_0).x, 0.001f)
    }
}
