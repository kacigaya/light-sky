package app.lightsky.ui.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.lightsky.data.BackgroundPoint
import app.lightsky.R
import app.lightsky.domain.NextHour
import app.lightsky.domain.RainLevel
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.nowcast
import app.lightsky.lightSkyApplication
import app.lightsky.mainActivity
import app.lightsky.ui.ConditionIcon
import app.lightsky.ui.FormatTemperature
import app.lightsky.ui.ConditionLabel
import app.lightsky.ui.NextHourText
import app.lightsky.ui.PlaceTitle
import app.lightsky.ui.theme.DarkColors
import app.lightsky.ui.theme.LightColors
import java.io.IOException
import kotlinx.coroutines.flow.first

private val Small = DpSize(110.dp, 110.dp)
private val Wide = DpSize(250.dp, 110.dp)
private const val Bars = 10

data class widgetData(val title: String, val forecast: forecast?, val nowcast: nowcast?, val settings: appSettings)

class lightSkyWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(Small, Wide))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = Load(context)
        provideContent {
            GlanceTheme(colors = if (android.os.Build.VERSION.SDK_INT >= 31 && data.settings.dynamicColor) GlanceTheme.colors else ColorProviders(LightColors, DarkColors)) {
                WidgetContent(data)
            }
        }
    }

    private suspend fun Load(context: Context): widgetData {
        val graph = (context.applicationContext as lightSkyApplication).graph
        val settings = graph.settings.settings.first()
        val point = BackgroundPoint(settings, graph.settings, graph.location::Current)
        val title = PlaceTitle(context.resources, settings.selectedPlace)
        if (point == null) return widgetData(title, null, null, settings)
        val forecast = try {
            graph.forecasts.Forecast(point).value
        } catch (e: IOException) {
            null
        }
        val nowcast = forecast?.let { graph.nowcasts.Nowcast(point, it.minutely15) }
        return widgetData(title, forecast, nowcast, settings)
    }
}

class lightSkyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = lightSkyWidget()
}

@Composable
fun WidgetContent(data: widgetData) {
    val colors = GlanceTheme.colors
    val open = actionStartActivity(Intent().setClassName("app.lightsky", mainActivity::class.java.name))
    val wide = LocalSize.current.width >= Wide.width
    val res = LocalContext.current.resources
    Column(
        GlanceModifier.fillMaxSize().background(colors.widgetBackground).cornerRadius(24.dp).padding(horizontal = 16.dp, vertical = 12.dp).clickable(open),
    ) {
        val forecast = data.forecast
        if (forecast == null) {
            Text(res.getString(R.string.widget_choose_place), style = TextStyle(color = colors.onSurface, fontSize = 14.sp))
            return@Column
        }
        val current = forecast.current
        val today = forecast.daily.firstOrNull()
        val unit = data.settings.temperature
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight()) {
                Text(data.title, style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp), maxLines = 1)
                Text(FormatTemperature(current.temperatureC, unit), style = TextStyle(color = colors.onSurface, fontSize = 34.sp, fontWeight = FontWeight.Bold))
            }
            Image(
                ImageProvider(ConditionIcon(current.condition, current.isDay)),
                contentDescription = ConditionLabel(res, current.condition, current.isDay),
                modifier = GlanceModifier.size(40.dp),
                colorFilter = ColorFilter.tint(colors.primary),
            )
        }
        Text(
            buildString {
                append(ConditionLabel(res, current.condition, current.isDay))
                if (today != null) append(" · ${FormatTemperature(today.maxC, unit)} / ${FormatTemperature(today.minC, unit)}")
            },
            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp),
            maxLines = 1,
        )
        val rates = data.nowcast?.ratesMmPerHour
        if (wide && rates != null) {
            Spacer(GlanceModifier.height(4.dp))
            Text(NextHourText(res, NextHour(rates)), style = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Spacer(GlanceModifier.height(4.dp))
            NextHourBars(rates)
        }
    }
}

@Composable
private fun NextHourBars(rates: List<Float>) {
    val colors = GlanceTheme.colors
    val summary = NextHourText(LocalContext.current.resources, NextHour(rates))
    val buckets = rates.drop(1).chunked(rates.size / Bars).take(Bars).map { it.max() }
    Row(
        GlanceModifier.fillMaxWidth().height(24.dp).semantics { contentDescription = summary },
        verticalAlignment = Alignment.Bottom,
    ) {
        buckets.forEach { rate ->
            Box(GlanceModifier.defaultWeight().height(24.dp).padding(horizontal = 2.dp), contentAlignment = Alignment.BottomCenter) {
                Box(
                    GlanceModifier.fillMaxWidth().height(if (rate > 0f) (6 + 18 * RainLevel(rate)).dp else 2.dp)
                        .background(if (rate > 0f) colors.primary else colors.outline)
                        .cornerRadius(3.dp),
                ) {}
            }
        }
    }
}
