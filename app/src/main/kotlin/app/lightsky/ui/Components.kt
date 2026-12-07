@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.data.RainIntensityLabel
import app.lightsky.data.RainLevel
import app.lightsky.data.skyCondition

fun ConditionIcon(condition: skyCondition) = when (condition) {
    skyCondition.Clear -> R.drawable.ic_sun
    skyCondition.PartlyCloudy -> R.drawable.ic_sun_cloud
    skyCondition.Cloudy -> R.drawable.ic_cloud
    skyCondition.LightRain -> R.drawable.ic_drizzle
    skyCondition.Rain -> R.drawable.ic_rain
    skyCondition.Storm -> R.drawable.ic_storm
    skyCondition.ClearNight -> R.drawable.ic_moon
}

fun ConditionLargeIcon(condition: skyCondition) = when (condition) {
    skyCondition.Clear -> R.drawable.ic_sun_large
    skyCondition.PartlyCloudy -> R.drawable.ic_sun_cloud_large
    skyCondition.Cloudy -> R.drawable.ic_cloud_large
    skyCondition.LightRain -> R.drawable.ic_drizzle_large
    skyCondition.Rain -> R.drawable.ic_rain_large
    skyCondition.Storm -> R.drawable.ic_storm_large
    skyCondition.ClearNight -> R.drawable.ic_moon_large
}

@Composable
fun ConditionBadge(condition: skyCondition, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (polygon, container) = when (condition) {
        skyCondition.Clear -> MaterialShapes.Sunny to scheme.tertiaryContainer
        skyCondition.PartlyCloudy -> MaterialShapes.SoftBurst to scheme.tertiaryContainer
        skyCondition.Cloudy -> MaterialShapes.Puffy to scheme.secondaryContainer
        skyCondition.LightRain, skyCondition.Rain -> MaterialShapes.Cookie12Sided to scheme.primaryContainer
        skyCondition.Storm -> MaterialShapes.Burst to scheme.tertiaryContainer
        skyCondition.ClearNight -> MaterialShapes.Cookie4Sided to scheme.secondaryContainer
    }
    Box(modifier.background(container, polygon.toShape()), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(ConditionLargeIcon(condition)),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.48f),
            tint = contentColorFor(container),
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.semantics { heading() },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun PrecipitationGraph(rainPerMinute: List<Float>, modifier: Modifier = Modifier) {
    val fill = MaterialTheme.colorScheme.primary
    val guide = LocalContentColor.current
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = guide.copy(alpha = 0.72f))
    val measurer = rememberTextMeasurer()
    val peak = rainPerMinute.maxOrNull() ?: 0f
    Canvas(
        modifier.semantics {
            contentDescription = "Rain intensity for the next 60 minutes. Peak: ${RainIntensityLabel(peak)}."
        },
    ) {
        val step = size.width / (rainPerMinute.size - 1).coerceAtLeast(1)
        val area = Path().apply {
            moveTo(0f, size.height)
            rainPerMinute.forEachIndexed { minute, rate -> lineTo(minute * step, size.height * (1f - RainLevel(rate))) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(area, fill)
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        listOf("Heavy", "Med", "Light").forEachIndexed { band, label ->
            val y = size.height * band / 3
            drawLine(guide.copy(alpha = 0.28f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = dash)
            val text = measurer.measure(label, labelStyle)
            drawText(text, topLeft = Offset(size.width - text.size.width, y + 4.dp.toPx()))
        }
        drawLine(guide, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
    }
}

@Composable
fun TemperatureRangeBar(low: Int, high: Int, weekLow: Int, weekHigh: Int, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val cool = MaterialTheme.colorScheme.primary
    val warm = MaterialTheme.colorScheme.tertiary
    Canvas(modifier.height(8.dp)) {
        val corner = CornerRadius(size.height / 2)
        val span = (weekHigh - weekLow).coerceAtLeast(1).toFloat()
        val start = size.width * (low - weekLow) / span
        val end = size.width * (high - weekLow) / span
        drawRoundRect(track, cornerRadius = corner)
        drawRoundRect(
            Brush.horizontalGradient(listOf(cool, warm), 0f, size.width),
            topLeft = Offset(start, 0f),
            size = Size(end - start, size.height),
            cornerRadius = corner,
        )
    }
}
