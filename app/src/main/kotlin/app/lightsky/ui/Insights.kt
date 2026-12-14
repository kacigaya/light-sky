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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import android.content.res.Resources
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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

fun ConfidenceLevel(day: dayUncertainty): Int {
    val spread = day.highHighC - day.highLowC
    return when {
        spread <= 2.0 -> 3
        spread <= 5.0 -> 2
        else -> 1
    }
}

fun ConfidenceLabel(res: Resources, day: dayUncertainty): String = res.getString(
    when (ConfidenceLevel(day)) {
        3 -> R.string.confidence_high
        2 -> R.string.confidence_medium
        else -> R.string.confidence_low
    },
)

fun RainAgreement(res: Resources, day: dayUncertainty): String = when {
    day.wetChance >= 90 -> res.getString(R.string.models_almost_all_rain)
    day.wetChance <= 10 -> res.getString(R.string.models_almost_all_dry)
    else -> res.getString(R.string.models_rain_share, day.wetChance)
}

fun DifferenceText(res: Resources, forecastHighC: Double, usualHighC: Double): String {
    val difference = (forecastHighC - usualHighC).roundToInt()
    return when {
        difference == 0 -> res.getString(R.string.as_warm_as_usual)
        difference > 0 -> res.getString(R.string.warmer_than_usual, difference)
        else -> res.getString(R.string.colder_than_usual, abs(difference))
    }
}

@Composable
fun ConfidenceCard(day: dayUncertainty, unit: temperatureUnit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val level = ConfidenceLevel(day)
    val scheme = MaterialTheme.colorScheme
    val meter = @Composable {
        Canvas(Modifier.size(width = 64.dp, height = 8.dp).clearAndSetSemantics {}) {
            val gap = 3.dp.toPx()
            val bar = (size.width - 2 * gap) / 3
            repeat(3) {
                drawRoundRect(
                    if (it < level) scheme.primary else scheme.outlineVariant,
                    topLeft = Offset(it * (bar + gap), 0f),
                    size = Size(bar, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            }
        }
    }
    InsightCard(R.drawable.ic_layers, stringResource(R.string.forecast_confidence), ConfidenceLabel(res, day), modifier, trailing = meter) {
        Text(
            stringResource(
                R.string.confidence_range,
                FormatTemperature(day.highLowC, unit),
                FormatTemperature(day.highHighC, unit),
                FormatTemperature(day.lowLowC, unit),
                FormatTemperature(day.lowHighC, unit),
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            pluralStringResource(R.plurals.model_runs, day.members, RainAgreement(res, day), day.members),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun NormalCard(normal: climateNormal, forecastHighC: Double?, unit: temperatureUnit, modifier: Modifier = Modifier, forecastLowC: Double? = null) {
    val headline = forecastHighC?.let { DifferenceText(LocalResources.current, it, normal.usualHighC) } ?: stringResource(R.string.usual_for_date)
    InsightCard(R.drawable.ic_history, stringResource(R.string.compared_to_past_years), headline, modifier) {
        Text(
            stringResource(R.string.usual_range, FormatTemperature(normal.usualHighC, unit), FormatTemperature(normal.usualLowC, unit)),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (forecastHighC != null && forecastLowC != null) {
            RangeCompare(forecastLowC, forecastHighC, normal.usualLowC, normal.usualHighC, unit, Modifier.padding(vertical = 4.dp))
        }
        Text(
            stringResource(
                R.string.records,
                FormatTemperature(normal.recordHigh.maxC, unit),
                normal.recordHigh.date.year,
                FormatTemperature(normal.recordLow.minC, unit),
                normal.recordLow.date.year,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            pluralStringResource(R.plurals.era5_years, normal.years, normal.years),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun InsightCard(icon: Int, label: String, headline: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                trailing()
            }
            Text(headline, style = MaterialTheme.typography.titleLargeEmphasized)
            content()
        }
    }
}
