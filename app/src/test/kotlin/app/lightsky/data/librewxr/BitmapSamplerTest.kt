package app.lightsky.data.librewxr

import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class bitmapSamplerTest {
    @Test
    fun SamplesCenterOfRecordedTile() {
        val png = javaClass.getResource("/librewxr/tile_berlin_nowcast.png")!!.readBytes()
        val rate = bitmapSampler.CenterRates(png)
        assertTrue(rate != null && rate >= 0.0)
    }

    @Test
    fun ReturnsNullForUndecodableBytes() {
        assertNull(bitmapSampler.CenterRates(byteArrayOf(1, 2, 3)))
    }
}
