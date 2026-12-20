package app.lightsky.ui

import app.lightsky.R
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import kotlin.math.abs
import kotlin.math.hypot
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import kotlinx.coroutines.delay
import org.maplibre.compose.camera.CameraMoveReason
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import app.lightsky.lightSkyApplication
import org.maplibre.compose.expressions.dsl.asNumber
import org.maplibre.compose.expressions.dsl.exponential
import org.maplibre.compose.expressions.dsl.interpolate
import org.maplibre.compose.expressions.dsl.zoom
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.AndroidRenderMode
import org.maplibre.compose.map.CameraConstraints
import org.maplibre.compose.map.MapUiOptions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import app.lightsky.data.openmeteo.gridTemperature
import app.lightsky.domain.geoPoint
import app.lightsky.domain.temperatureUnit
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.maplibre.compose.expressions.dsl.asString
import org.maplibre.compose.expressions.dsl.convertToColor
import org.maplibre.compose.expressions.dsl.feature
import org.maplibre.compose.layers.SymbolLayer
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import app.lightsky.domain.radarFrame
import app.lightsky.domain.radarMaps
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.RasterLayer
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.sources.rememberRasterTileSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

private const val LightStyle = "https://tiles.openfreemap.org/styles/positron"
private const val DarkStyle = "https://tiles.openfreemap.org/styles/dark"
private const val RadarColorScheme = 2
private const val RadarMaxZoom = 10
private const val StartZoom = 7.5
private const val MinMapZoom = 2.0
private const val MaxMapZoom = RadarMaxZoom + 2.0
private const val ZoomSlack = 0.01
private const val CreditMillis = 5_000L
private const val LibreWxrCredit = "<a href=\"https://github.com/JoshuaKimsey/LibreWXR\">LibreWXR</a> (CC BY 4.0)"

fun RadarTileUrl(host: String, frame: radarFrame) = "$host${frame.path}/256/{z}/{x}/{y}/$RadarColorScheme/1_1.png"

fun SatelliteTileUrl(host: String, frame: radarFrame) = "$host${frame.path}/256/{z}/{x}/{y}/0/0_0.png"

data class radarView(val maps: radarMaps, val frames: List<radarFrame>, val current: Int, val satellite: Boolean)

@Stable
class radarCamera {
    var zoom by mutableDoubleStateOf(StartZoom)
    var bottomInset by mutableStateOf(0.dp)
    var endInset by mutableStateOf(0.dp)
    var request by mutableStateOf(0 to null as Double?)
        private set
    var onTap: () -> Unit = {}

    val canZoomIn by derivedStateOf { zoom < MaxMapZoom - ZoomSlack }
    val canZoomOut by derivedStateOf { zoom > MinMapZoom + ZoomSlack }

    fun Center() {
        request = request.first + 1 to null
    }

    fun ZoomBy(step: Double) {
        request = request.first + 1 to step
    }
}

@Composable
fun TemperatureScale(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    return if (dark) scheme.primaryContainer to scheme.tertiaryContainer else scheme.primary to scheme.tertiary
}

fun TemperatureRange(points: List<gridTemperature>): ClosedFloatingPointRange<Double> {
    val low = points.minOf { it.temperatureC }
    val high = points.maxOf { it.temperatureC }
    val pad = ((MinSpanC - (high - low)) / 2).coerceAtLeast(0.0)
    return (low - pad)..(high + pad)
}

fun TemperatureColor(celsius: Double, range: ClosedFloatingPointRange<Double>, scale: Pair<Color, Color>): Color =
    lerp(scale.first, scale.second, ((celsius - range.start) / (range.endInclusive - range.start)).coerceIn(0.0, 1.0).toFloat())

fun NearestTemperature(points: List<gridTemperature>, center: geoPoint?): gridTemperature? = center?.let { here ->
    points.minByOrNull { hypot(it.point.latitude - here.latitude, it.point.longitude - here.longitude) }
}

@Composable
fun LiveRadarMap(
    view: radarView?,
    center: geoPoint?,
    camera: radarCamera,
    modifier: Modifier = Modifier,
    temperatures: List<gridTemperature> = emptyList(),
    unit: temperatureUnit = temperatureUnit.Celsius,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val styleUrl = if (dark) DarkStyle else LightStyle
    val language = LocalConfiguration.current.locales[0].language
    val graph = (LocalContext.current.applicationContext as lightSkyApplication).graph
    val style by produceState<BaseStyle?>(null, styleUrl, language) {
        value = if (language == "en") {
            BaseStyle.Uri(styleUrl)
        } else {
            graph.mapStyles.Localized(styleUrl, language)?.let { BaseStyle.Json(it) } ?: BaseStyle.Uri(styleUrl)
        }
    }
    val base = style
    if (base == null) {
        Box(modifier)
        return
    }
    val marker = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.surface
    val scale = TemperatureScale()
    val label = MaterialTheme.colorScheme.onSurface
    val start = center ?: geoPoint(50.0, 10.0)
    val state = rememberMapState(
        baseStyle = base,
        initialCameraPosition = CameraPosition(center = Position(start.longitude, start.latitude), zoom = if (center == null) 4.0 else StartZoom),
    ) {
        if (view != null) {
            view.frames.forEachIndexed { index, frame ->
                if (index == view.current || index == (view.current + 1) % view.frames.size) {
                    key(frame.path, view.satellite) {
                        val url = if (view.satellite) SatelliteTileUrl(view.maps.host, frame) else RadarTileUrl(view.maps.host, frame)
                        val source = rememberRasterTileSource(tiles = listOf(url), tileSize = 256) {
                            maxZoom = RadarMaxZoom
                            attributionHtml = LibreWxrCredit
                        }
                        RasterLayer(
                            id = "frame-${frame.path}",
                            source = source,
                            opacity = const(if (index == view.current) 0.8f else 0f),
                        )
                    }
                }
            }
        }
        val grid = if (temperatures.isNotEmpty()) rememberGeoJsonSource(GeoJsonData.Features(TemperatureFeatures(temperatures, center, scale, unit))) else null
        if (grid != null) {
            CircleLayer(id = "temp-fill", source = grid, color = feature.get("color").convertToColor(), radius = interpolate(exponential(2f), zoom(), 2 to const(2.dp), 12 to const(2036.dp)), blur = const(1f), opacity = const(0.45f))
        }
        if (center != null) {
            val here = rememberGeoJsonSource(GeoJsonData.Features(Point(Position(center.longitude, center.latitude))))
            CircleLayer(id = "here-halo", source = here, color = const(marker.copy(alpha = 0.2f)), radius = const(18.dp))
            CircleLayer(id = "here", source = here, color = const(marker), radius = const(7.dp), strokeColor = const(ring), strokeWidth = const(3.dp))
        }
        if (grid != null) {
            SymbolLayer(
                id = "temp-label",
                source = grid,
                sortKey = feature.get("rank").asNumber(),
                textField = feature.get("label").asString().cast(),
                textFont = const(listOf("Noto Sans Regular")),
                textColor = const(label),
                textHaloColor = const(ring),
                textHaloWidth = const(1.5.dp),
            )
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.cameraPosition.zoom }.collect { camera.zoom = it }
    }
    LaunchedEffect(center) {
        val target = center ?: return@LaunchedEffect
        val here = state.cameraPosition.center
        if (abs(here.latitude - target.latitude) > 0.05 || abs(here.longitude - target.longitude) > 0.05) {
            state.animateCamera(CameraUpdate(center = Position(target.longitude, target.latitude), zoom = StartZoom))
        }
    }
    LaunchedEffect(camera.request) {
        val (count, zoom) = camera.request
        if (count == 0) return@LaunchedEffect
        val target = center
        if (zoom == null && target != null) {
            state.animateCamera(CameraUpdate(center = Position(target.longitude, target.latitude), zoom = StartZoom))
        } else if (zoom != null) {
            state.animateCamera(CameraUpdate(zoom = (state.cameraPosition.zoom + zoom).coerceIn(MinMapZoom, MaxMapZoom)))
        }
    }
    var creditShown by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(CreditMillis)
        creditShown = false
    }
    LaunchedEffect(state) {
        snapshotFlow { state.cameraMoveReason }.collect { if (it == CameraMoveReason.Gesture) creditShown = false }
    }
    val description = stringResource(R.string.map_description)
    Box(modifier) {
        MaplibreMap(
            modifier = Modifier.fillMaxSize().semantics { contentDescription = description },
            state = state,
            viewportInsets = PaddingValues(top = 72.dp, end = camera.endInset, bottom = camera.bottomInset),
            cameraConstraints = CameraConstraints { minZoom = MinMapZoom; maxZoom = MaxMapZoom },
            interactions = remember(camera) {
                MapInteractions(MapInteractions.Standard) {
                    callbacks { click { onUnhandled { camera.onTap(); ClickResult.Consume } } }
                }
            },
            uiOptions = TextureUi,
            overlay = {},
        )
        AnimatedVisibility(
            visible = creditShown,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = camera.endInset + 8.dp, bottom = camera.bottomInset + 8.dp),
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.slowEffectsSpec()),
        ) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Text(
                    stringResource(R.string.map_credit),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val MinSpanC = 6.0
private val TextureUi = MapUiOptions(MapUiOptions.Standard) { renderMode = AndroidRenderMode.Texture }

private fun TemperatureFeatures(points: List<gridTemperature>, center: geoPoint?, scale: Pair<Color, Color>, unit: temperatureUnit) = TemperatureRange(points).let { range ->
    FeatureCollection(points.map { point ->
        val rank = if (center == null) 0.0 else hypot(point.point.latitude - center.latitude, point.point.longitude - center.longitude)
        Feature(
            Point(Position(point.point.longitude, point.point.latitude)),
            buildJsonObject {
                put("color", "#%06X".format(TemperatureColor(point.temperatureC, range, scale).toArgb() and 0xFFFFFF))
                put("label", FormatTemperature(point.temperatureC, unit))
                put("rank", rank)
            },
        )
    })
}
