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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.RainIntensity
import app.lightsky.domain.RainLevel
import app.lightsky.domain.skyCondition

fun ConditionIcon(condition: skyCondition, isDay: Boolean = true) = when (condition) {
    skyCondition.Clear -> if (isDay) R.drawable.ic_sun else R.drawable.ic_moon
    skyCondition.PartlyCloudy -> if (isDay) R.drawable.ic_sun_cloud else R.drawable.ic_moon_cloud
    skyCondition.Cloudy -> R.drawable.ic_cloud
    skyCondition.Fog -> R.drawable.ic_fog
    skyCondition.Drizzle -> R.drawable.ic_drizzle
    skyCondition.Rain -> R.drawable.ic_rain
    skyCondition.HeavyRain -> R.drawable.ic_heavy_rain
    skyCondition.Snow -> R.drawable.ic_snow
    skyCondition.Sleet -> R.drawable.ic_sleet
    skyCondition.Storm -> R.drawable.ic_storm
}

fun ConditionLargeIcon(condition: skyCondition, isDay: Boolean = true) = when (condition) {
    skyCondition.Clear -> if (isDay) R.drawable.ic_sun_large else R.drawable.ic_moon_large
    skyCondition.PartlyCloudy -> if (isDay) R.drawable.ic_sun_cloud_large else R.drawable.ic_moon_cloud_large
    skyCondition.Cloudy -> R.drawable.ic_cloud_large
    skyCondition.Fog -> R.drawable.ic_fog_large
    skyCondition.Drizzle -> R.drawable.ic_drizzle_large
    skyCondition.Rain -> R.drawable.ic_rain_large
    skyCondition.HeavyRain -> R.drawable.ic_heavy_rain_large
    skyCondition.Snow -> R.drawable.ic_snow_large
    skyCondition.Sleet -> R.drawable.ic_sleet_large
    skyCondition.Storm -> R.drawable.ic_storm_large
}

@Composable
fun ConditionBadge(condition: skyCondition, isDay: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val (polygon, container) = when (condition) {
        skyCondition.Clear -> if (isDay) MaterialShapes.Sunny to scheme.tertiaryContainer else MaterialShapes.Cookie4Sided to scheme.secondaryContainer
        skyCondition.PartlyCloudy -> MaterialShapes.SoftBurst to if (isDay) scheme.tertiaryContainer else scheme.secondaryContainer
        skyCondition.Cloudy, skyCondition.Fog -> MaterialShapes.Puffy to scheme.secondaryContainer
        skyCondition.Drizzle, skyCondition.Rain, skyCondition.HeavyRain -> MaterialShapes.Cookie12Sided to scheme.primaryContainer
        skyCondition.Snow, skyCondition.Sleet -> MaterialShapes.Flower to scheme.primaryContainer
        skyCondition.Storm -> MaterialShapes.Burst to scheme.tertiaryContainer
    }
    Box(modifier.background(container, polygon.toShape()), contentAlignment = Alignment.Center) {
        Icon(
            painterResource(ConditionLargeIcon(condition, isDay)),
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
    val description = stringResource(R.string.graph_description, RainIntensityLabel(LocalResources.current, RainIntensity(peak)))
    val bands = listOf(stringResource(R.string.graph_heavy), stringResource(R.string.graph_medium), stringResource(R.string.graph_light))
    Canvas(
        modifier.semantics {
            contentDescription = description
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
        bands.forEachIndexed { band, label ->
            val y = size.height * band / 3
            drawLine(guide.copy(alpha = 0.28f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = dash)
            val text = measurer.measure(label, labelStyle)
            drawText(text, topLeft = Offset(size.width - text.size.width, y + 4.dp.toPx()))
        }
        drawLine(guide, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
    }
}

@Composable
fun TemperatureRangeBar(low: Double, high: Double, weekLow: Double, weekHigh: Double, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val cool = MaterialTheme.colorScheme.primary
    val warm = MaterialTheme.colorScheme.tertiary
    Canvas(modifier.height(8.dp)) {
        val corner = CornerRadius(size.height / 2)
        val span = (weekHigh - weekLow).coerceAtLeast(1.0).toFloat()
        val start = size.width * (low - weekLow).toFloat() / span
        val end = size.width * (high - weekLow).toFloat() / span
        drawRoundRect(track, cornerRadius = corner)
        drawRoundRect(
            Brush.horizontalGradient(listOf(cool, warm), 0f, size.width),
            topLeft = Offset(start, 0f),
            size = Size(end - start, size.height),
            cornerRadius = corner,
        )
    }
}
