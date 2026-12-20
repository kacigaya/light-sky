package app.lightsky.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class geoPoint(val latitude: Double, val longitude: Double)

data class place(
    val name: String,
    val region: String?,
    val point: geoPoint,
    val isDeviceLocation: Boolean = false,
)

enum class skyCondition {
    Clear,
    PartlyCloudy,
    Cloudy,
    Fog,
    Drizzle,
    Rain,
    HeavyRain,
    Snow,
    Sleet,
    Storm,
}

data class currentWeather(
    val time: Instant,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val condition: skyCondition,
    val isDay: Boolean,
    val humidityPercent: Int,
    val dewPointC: Double,
    val windSpeedKmh: Double,
    val windGustKmh: Double,
    val windDirectionDegrees: Int,
    val uvIndex: Double,
    val visibilityMeters: Double,
    val pressureHpa: Double,
)

data class precipitationStep(val start: Instant, val precipitationMm: Double)

data class hourForecast(
    val time: Instant,
    val temperatureC: Double,
    val condition: skyCondition,
    val isDay: Boolean,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val feelsLikeC: Double = temperatureC,
    val humidityPercent: Int = 0,
    val dewPointC: Double = 0.0,
    val windSpeedKmh: Double = 0.0,
    val windGustKmh: Double = 0.0,
    val windDirectionDegrees: Int = 0,
    val uvIndex: Double = 0.0,
    val visibilityMeters: Double = 0.0,
)

data class dayForecast(
    val date: LocalDate,
    val condition: skyCondition,
    val minC: Double,
    val maxC: Double,
    val precipitationProbability: Int,
    val precipitationSumMm: Double,
    val sunrise: Instant?,
    val sunset: Instant?,
    val uvIndexMax: Double,
    val windMaxKmh: Double,
)

data class forecast(
    val point: geoPoint,
    val zone: ZoneId,
    val fetchedAt: Instant,
    val current: currentWeather,
    val minutely15: List<precipitationStep>,
    val hourly: List<hourForecast>,
    val daily: List<dayForecast>,
    val yesterdayC: Double? = null,
)

enum class nowcastSource { MetNorway, LibreWxr, OpenMeteo }

data class nowcast(
    val start: Instant,
    val ratesMmPerHour: List<Float>,
    val source: nowcastSource,
)

enum class alertSeverity { Minor, Moderate, Severe, Extreme, Unknown }

data class weatherAlert(
    val title: String,
    val severity: alertSeverity,
    val start: Instant?,
    val end: Instant?,
    val description: String,
    val regions: String,
    val uri: String,
)

data class cached<T>(val value: T, val fetchedAt: Instant, val isStale: Boolean)

enum class temperatureUnit { Celsius, Fahrenheit }
enum class windUnit { KilometersPerHour, MilesPerHour, MetersPerSecond, Knots }
enum class precipitationUnit { Millimeters, Inches }
enum class themeMode { System, Light, Dark }
enum class rainSensitivity { AnyRain, Moderate, HeavyOnly }

data class alertSettings(
    val rainStarting: Boolean = true,
    val rainStopping: Boolean = false,
    val severeWeather: Boolean = true,
    val dailySummary: Boolean = false,
    val sensitivity: rainSensitivity = rainSensitivity.AnyRain,
    val snoozedUntil: Instant? = null,
    val summaryMinute: Int = DefaultSummaryMinute,
    val conditions: Map<conditionKind, conditionAlert> = DefaultConditions,
)

const val DefaultSummaryMinute = 7 * 60
val SummaryMinutes = 5 * 60..11 * 60
const val SummaryStepMinutes = 30

data class appSettings(
    val temperature: temperatureUnit = temperatureUnit.Celsius,
    val wind: windUnit = windUnit.KilometersPerHour,
    val precipitation: precipitationUnit = precipitationUnit.Millimeters,
    val theme: themeMode = themeMode.System,
    val dynamicColor: Boolean = true,
    val alerts: alertSettings = alertSettings(),
    val savedPlaces: List<place> = emptyList(),
    val selectedPlace: place? = null,
    val tiles: List<tileSetting> = DefaultTiles,
    val activity: outsideActivity = outsideActivity.Walk,
    val weekHourly: Boolean = false,
)

data class radarFrame(val time: Instant, val path: String, val isForecast: Boolean)

data class radarMaps(val host: String, val radar: List<radarFrame>, val satellite: List<radarFrame>)

enum class alertKind { RainStarting, RainStopping, Severe, DailySummary, Condition }

data class sentAlert(val kind: alertKind, val title: String, val detail: String, val time: Instant)

data class temperatureBand(val time: Instant, val lowC: Double, val medianC: Double, val highC: Double)

data class dayUncertainty(
    val date: LocalDate,
    val highLowC: Double,
    val highHighC: Double,
    val lowLowC: Double,
    val lowHighC: Double,
    val wetChance: Int,
    val members: Int,
)

data class forecastUncertainty(val hourly: List<temperatureBand>, val daily: List<dayUncertainty>)

data class pastDay(val date: LocalDate, val condition: skyCondition, val minC: Double, val maxC: Double, val precipitationMm: Double)

data class climateNormal(
    val date: LocalDate,
    val usualHighC: Double,
    val usualLowC: Double,
    val recordHigh: pastDay,
    val recordLow: pastDay,
    val years: Int,
)

enum class airQualityBand { Good, Fair, Moderate, Poor, VeryPoor, ExtremelyPoor }
enum class airPollutant { Pm25, Pm10, Ozone, NitrogenDioxide }

data class airQualityHour(
    val time: Instant,
    val europeanAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val nitrogenDioxide: Double,
    val pollen: Map<pollenKind, Double> = emptyMap(),
)

data class airQuality(val point: geoPoint, val hourly: List<airQualityHour>)
