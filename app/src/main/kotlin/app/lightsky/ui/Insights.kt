package app.lightsky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.climateNormal
import app.lightsky.domain.dayUncertainty
import app.lightsky.domain.temperatureBand
import app.lightsky.domain.temperatureUnit
import kotlin.math.abs
import kotlin.math.roundToInt

fun ConfidenceLabel(day: dayUncertainty): String {
    val spread = day.highHighC - day.highLowC
    return when {
        spread <= 2.0 -> "High confidence"
        spread <= 5.0 -> "Medium confidence"
        else -> "Low confidence"
    }
}

fun RainAgreement(day: dayUncertainty): String = when {
    day.wetChance >= 90 -> "Almost all models show rain"
    day.wetChance <= 10 -> "Almost all models stay dry"
    else -> "${day.wetChance}% of models show rain"
}

fun DifferenceText(forecastHighC: Double, usualHighC: Double): String {
    val difference = (forecastHighC - usualHighC).roundToInt()
    return when {
        difference == 0 -> "As warm as usual"
        difference > 0 -> "$difference° warmer than usual"
        else -> "${abs(difference)}° colder than usual"
    }
}

@Composable
fun ConfidenceCard(day: dayUncertainty, bands: List<temperatureBand>, unit: temperatureUnit, modifier: Modifier = Modifier) {
    InsightCard(R.drawable.ic_layers, "Forecast confidence", ConfidenceLabel(day), modifier) {
        Text(
            "High ${FormatTemperature(day.highLowC, unit)} to ${FormatTemperature(day.highHighC, unit)} · " +
                "low ${FormatTemperature(day.lowLowC, unit)} to ${FormatTemperature(day.lowHighC, unit)}",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "${RainAgreement(day)} · ${day.members} model runs",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (bands.size >= 2) BandChart(bands, Modifier.fillMaxWidth().height(96.dp))
    }
}

@Composable
fun NormalCard(normal: climateNormal, forecastHighC: Double?, unit: temperatureUnit, modifier: Modifier = Modifier) {
    val headline = forecastHighC?.let { DifferenceText(it, normal.usualHighC) } ?: "Usual for this date"
    InsightCard(R.drawable.ic_history, "Compared to past years", headline, modifier) {
        Text(
            "Usually ${FormatTemperature(normal.usualHighC, unit)} / ${FormatTemperature(normal.usualLowC, unit)} around this date",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            "Record high ${FormatTemperature(normal.recordHigh.maxC, unit)} in ${normal.recordHigh.date.year} · " +
                "record low ${FormatTemperature(normal.recordLow.minC, unit)} in ${normal.recordLow.date.year}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Based on ${normal.years} years of ERA5 data",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun InsightCard(icon: Int, label: String, headline: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(headline, style = MaterialTheme.typography.titleLargeEmphasized)
            content()
        }
    }
}

@Composable
private fun BandChart(bands: List<temperatureBand>, modifier: Modifier = Modifier) {
    val fill = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
    val line = MaterialTheme.colorScheme.tertiary
    val low = bands.minOf { it.lowC }
    val high = bands.maxOf { it.highC }
    Canvas(modifier.clearAndSetSemantics { contentDescription = "Range of possible temperatures through the day" }) {
        val span = (high - low).coerceAtLeast(1.0)
        val step = size.width / (bands.size - 1)
        val y = { c: Double -> size.height * (1f - ((c - low) / span).toFloat()) }
        val band = Path().apply {
            bands.forEachIndexed { i, b -> if (i == 0) moveTo(0f, y(b.highC)) else lineTo(i * step, y(b.highC)) }
            bands.indices.reversed().forEach { i -> lineTo(i * step, y(bands[i].lowC)) }
            close()
        }
        drawPath(band, fill)
        val median = Path().apply { bands.forEachIndexed { i, b -> if (i == 0) moveTo(0f, y(b.medianC)) else lineTo(i * step, y(b.medianC)) } }
        drawPath(median, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
