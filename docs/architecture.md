# Architecture

Light Sky is one Android module (`app/`). Kotlin, Jetpack Compose, Material 3 Expressive (`material3` 1.5.0) and Navigation 3. There is no server: the phone talks to public weather APIs directly.

## Layers

```
ui/ ──► weatherViewModel ──► appGraph (data/) ──► HTTP APIs
 │                              │
 └── domain/ (Model.kt, pure logic) ◄┘
work/ ──► appGraph               ui/widget/ ──► appGraph
```

- **`domain/`** holds the types that the data and UI layers share (`Model.kt`), and pure logic: rain thresholds and the next-hour sentence (`Precipitation.kt`), and day summaries and condition names (`DaySummary.kt`). It has no Android imports, so plain JVM tests cover it.
- **`data/`** holds the API clients, caches, settings (DataStore) and location (`LocationManager`, coarse only). `appGraph` builds each singleton lazily, and `lightSkyApplication` owns the graph. Every network call goes through `urlConnectionClient`, which sets timeouts, the User-Agent `LightSky/<version> (Android; open source)` and the platform HTTP cache (20 MB).
- **`ui/`** holds the Compose screens. `LightSkyApp.kt` is the Navigation 3 shell: the home destination has the Now, Radar and Alerts tabs, plus places, day, history and settings destinations. `weatherViewModel` turns settings and loaded data into one `appState`.
- **`work/`** holds the WorkManager jobs for alerts and the daily summary.
- **`ui/widget/`** holds the Glance home-screen widget.

## Data sources and caching

| Data | Source | Cache |
|---|---|---|
| Forecast (current, 15-min, hourly 7 d plus the past 24 h, daily 10 d) | Open-Meteo `/v1/forecast` | Memory and disk, fresh 15 min; the cached copy shows at once while a refresh runs, and a stale copy is shown offline. `ParseForecast` drops the past hours and keeps only the temperature 24 h before the current hour (`yesterdayC`) |
| Saved places on the Places screen | Open-Meteo `/v1/forecast`, one request per place | Same forecast cache; loaded only while the Places screen is open |
| Air quality and pollen | Open-Meteo air quality (CAMS; pollen in Europe only) | Memory and disk, fresh 60 min |
| Place search | Open-Meteo geocoding | None |
| Minute nowcast | MET Norway `nowcast/2.0` (Nordics), LibreWXR point tiles, Open-Meteo `minutely_15` | 5 min per rounded point |
| Radar and satellite frames | LibreWXR `weather-maps.json` and tiles | Frame list 5 min; tiles in the MapLibre cache |
| Temperature map | Open-Meteo, 49-point grid snapped to 0.25° | Loaded when the Radar tab opens |
| Warnings | LibreWXR `/v2/alerts` (WMO CAP and US NWS) | Each refresh |
| Uncertainty | Open-Meteo ensemble (ICON, 40 runs) | 1 h |
| History and normals | Open-Meteo ERA5 archive (30 years) | Disk, 30 days |

### Nowcast pipeline

`nowcastRepository.Nowcast(point, minutely15)` returns 61 rain rates, one per minute, in mm/h:

1. **MET Norway**, inside lat 54–72 and lon 3–32, when its radar coverage is `ok`. Steps are 5 minutes.
2. **LibreWXR**: the newest observed radar frame and the six 10-minute nowcast frames. Each frame is sampled as a 256 px raw-grayscale tile centred on the point (`…/256/8/{lat}/{lon}/255/0_0.png`). The mean of the 3 × 3 centre pixels gives the rate: dBZ = pixel / 2 − 32, then Marshall-Palmer with A = 200 and B = 1.6.
3. **Open-Meteo** `minutely_15` as a fallback.

The points are linearly interpolated to minutes. The UI and the alert worker use the same series.

## Privacy

- Coordinates leave the device rounded to 3 decimals (about 100 m). The temperature grid is snapped to 0.25° and never contains the exact point.
- Location is coarse, used only in the foreground. Background alerts use the selected place, or the last rounded foreground location saved on the device. The app never requests background location.
- No analytics, crash reporting or accounts. Logs never contain coordinates or URLs.

## Battery and data

- The app refreshes when it opens or comes back to the foreground, and on pull to refresh. Fresh caches answer without network.
- Radar frames, satellite frames and the temperature grid load only when the Radar tab opens. Only the current and the next frame are live map layers.
- The alert worker runs every 15 minutes, and only while a rain or severe alert is on. It needs a network connection and a battery that is not low. It reuses the forecast and nowcast caches, and refreshes the widget from them.
- The daily summary runs once a day at the time chosen on Alerts (07:00 by default), and only when it is enabled.

## Tests

`./gradlew :app:testDebugUnitTest` runs:

- **Unit tests** for parsers, caches, nowcast math, alert rules and formatting. They use real API responses recorded in `app/src/test/resources/`, and never touch the network.
- **Screenshot tests** (Roborazzi under Robolectric). They compare the screens and the widget against `app/src/test/screenshots/*.png` in light, dark, 200% text and French. MapLibre cannot render under Robolectric, so the radar test draws `SampleRadarMap` in its place.
- **Accessibility tests**, which check that every clickable element on every screen has a label.

To record the screenshots again: `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true`.

## Adding a data source

1. Add a client in `data/<source>/` that returns `domain` types. Round coordinates with `RoundedCoordinate`.
2. Record a real response with curl into `app/src/test/resources/<source>/`, and test the parser on it.
3. Cache it in a repository with a freshness window that fits how often the source updates.
4. Expose it through `appGraph`, then `weatherViewModel`. Add the credit to `SettingsScreen` and to the README.
