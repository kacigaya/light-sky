package app.lightsky.data.librewxr

import android.graphics.BitmapFactory
import kotlin.math.pow

fun PixelToDbz(value: Int): Double = value / 2.0 - 32

fun DbzToRate(dbz: Double): Double {
    if (dbz <= 0) return 0.0
    return (10.0.pow(dbz / 10) / 200).pow(1 / 1.6)
}

fun interface pngSampler {
    fun CenterRates(png: ByteArray): Double?
}

val bitmapSampler = pngSampler { png ->
    val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size) ?: return@pngSampler null
    try {
        val pixels = IntArray(9)
        bitmap.getPixels(pixels, 0, 3, bitmap.width / 2 - 1, bitmap.height / 2 - 1, 3, 3)
        pixels.map(::PixelRate).average()
    } finally {
        bitmap.recycle()
    }
}

private fun PixelRate(argb: Int): Double =
    if (argb ushr 24 == 0) 0.0 else DbzToRate(PixelToDbz(argb shr 16 and 0xff))
