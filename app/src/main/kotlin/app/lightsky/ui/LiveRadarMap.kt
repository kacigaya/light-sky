package app.lightsky.ui

import app.lightsky.R
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import kotlin.math.abs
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
import org.maplibre.compose.overlay.MapOverlay
import org.maplibre.compose.overlay.include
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
private const val LibreWxrCredit = "<a href=\"https://github.com/JoshuaKimsey/LibreWXR\">LibreWXR</a> (CC BY 4.0)"

fun RadarTileUrl(host: String, frame: radarFrame) = "$host${frame.path}/256/{z}/{x}/{y}/$RadarColorScheme/1_1.png"

fun SatelliteTileUrl(host: String, frame: radarFrame) = "$host${frame.path}/256/{z}/{x}/{y}/0/0_0.png"

data class radarView(val maps: radarMaps, val frames: List<radarFrame>, val current: Int, val satellite: Boolean)

@Composable
fun LiveRadarMap(
    view: radarView?,
    center: geoPoint?,
    zoomRequest: Pair<Int, Double?>,
    modifier: Modifier = Modifier,
    temperatures: List<gridTemperature> = emptyList(),
    unit: temperatureUnit = temperatureUnit.Celsius,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val marker = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.surface
    val cold = MaterialTheme.colorScheme.primary
    val warm = MaterialTheme.colorScheme.tertiary
    val label = MaterialTheme.colorScheme.onSurface
    val start = center ?: geoPoint(50.0, 10.0)
    val state = rememberMapState(
        baseStyle = BaseStyle.Uri(if (dark) DarkStyle else LightStyle),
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
        if (temperatures.isNotEmpty()) {
            val grid = rememberGeoJsonSource(GeoJsonData.Features(TemperatureFeatures(temperatures, cold, warm, unit)))
            CircleLayer(id = "temp-fill", source = grid, color = feature.get("color").convertToColor(), radius = const(56.dp), blur = const(1f), opacity = const(0.45f))
            SymbolLayer(
                id = "temp-label",
                source = grid,
                textField = feature.get("label").asString().cast(),
                textFont = const(listOf("Noto Sans Regular")),
                textColor = const(label),
                textHaloColor = const(ring),
                textHaloWidth = const(1.5.dp),
            )
        }
        if (center != null) {
            val here = rememberGeoJsonSource(GeoJsonData.Features(Point(Position(center.longitude, center.latitude))))
            CircleLayer(id = "here-halo", source = here, color = const(marker.copy(alpha = 0.2f)), radius = const(18.dp))
            CircleLayer(id = "here", source = here, color = const(marker), radius = const(7.dp), strokeColor = const(ring), strokeWidth = const(3.dp))
        }
    }
    LaunchedEffect(center) {
        val target = center ?: return@LaunchedEffect
        val here = state.cameraPosition.center
        if (abs(here.latitude - target.latitude) > 0.05 || abs(here.longitude - target.longitude) > 0.05) {
            state.animateCamera(CameraUpdate(center = Position(target.longitude, target.latitude), zoom = StartZoom))
        }
    }
    LaunchedEffect(zoomRequest) {
        val (count, zoom) = zoomRequest
        if (count == 0) return@LaunchedEffect
        val target = center
        if (zoom == null && target != null) {
            state.animateCamera(CameraUpdate(center = Position(target.longitude, target.latitude), zoom = StartZoom))
        } else if (zoom != null) {
            state.animateCamera(CameraUpdate(zoom = (state.cameraPosition.zoom + zoom).coerceIn(2.0, RadarMaxZoom + 2.0)))
        }
    }
    val description = stringResource(R.string.map_description)
    MaplibreMap(
        modifier = modifier.semantics { contentDescription = description },
        state = state,
        viewportInsets = PaddingValues(top = 72.dp, bottom = 232.dp),
        overlay = { include(MapOverlay.AttributionOnly) },
    )
}

private const val ColdC = -10.0
private const val WarmC = 30.0

private fun TemperatureFeatures(points: List<gridTemperature>, cold: Color, warm: Color, unit: temperatureUnit) = FeatureCollection(
    points.map { point ->
        val share = ((point.temperatureC - ColdC) / (WarmC - ColdC)).coerceIn(0.0, 1.0).toFloat()
        Feature(
            Point(Position(point.point.longitude, point.point.latitude)),
            buildJsonObject {
                put("color", "#%06X".format(lerp(cold, warm, share).toArgb() and 0xFFFFFF))
                put("label", FormatTemperature(point.temperatureC, unit))
            },
        )
    },
)
