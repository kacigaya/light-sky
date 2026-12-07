<div align="center">

<img src="assets/icon.svg" width="96" height="96" alt="">

<h1>Light Sky</h1>

<p>Open-source weather for Android, with minute-by-minute rain forecasts</p>

<a href="ROADMAP.md"><img src="https://img.shields.io/badge/Roadmap-5B5F97?style=for-the-badge" alt="Roadmap"></a>

<img src="https://img.shields.io/badge/No_ads-5B5F97" alt="No ads">
<img src="https://img.shields.io/badge/No_server-5B5F97" alt="No server">
<img src="https://img.shields.io/badge/No_API_keys-5B5F97" alt="No API keys">
<img src="https://img.shields.io/badge/Material_3_Expressive-5B5F97" alt="Material 3 Expressive">
<img src="https://img.shields.io/badge/Kotlin-Jetpack_Compose-5B5F97" alt="Kotlin, Jetpack Compose">

</div>

## Features

Light Sky is a free, open-source, privacy-focused weather app inspired by Dark Sky. It is in early development: the screens below are mockups on sample data. Live forecasts and the other features are planned. [ROADMAP.md](ROADMAP.md) has the current status of each milestone.

| Now | Radar | Alerts |
|---|---|---|
| <img src="mockups/now-light.png" width="240" alt="Now screen, light theme"> | <img src="mockups/radar-light.png" width="240" alt="Radar screen, light theme"> | <img src="mockups/alerts-light.png" width="240" alt="Alerts screen, light theme"> |
| <img src="mockups/now-dark.png" width="240" alt="Now screen, dark theme"> | <img src="mockups/radar-dark.png" width="240" alt="Radar screen, dark theme"> | <img src="mockups/alerts-dark.png" width="240" alt="Alerts screen, dark theme"> |

<details>
<summary><b>All features</b></summary>

Done:

- Hyperlocal forecasts for your location and for saved places, with place search: current conditions, the next 24 hours, and 10 days.
- Minute-by-minute rain for the next hour, from radar nowcasts (MET Norway in the Nordics, LibreWXR elsewhere).
- Animated radar with 2 hours of past and 1 hour of nowcast frames, satellite clouds, and a temperature map.
- Rain alerts when rain starts or stops near you, severe weather warnings, and an optional daily summary.
- A day view with hourly temperature and rain chance, forecast confidence from 40 model runs, and how the day compares with 30 years of history.
- Past weather for any date since 1940.
- A home screen widget with current conditions and the next hour.
- Settings for units, theme, and dynamic color. Light and dark themes, with dynamic color on Android 12 and later.
- Offline: the last forecast stays on the phone and shows when the network is down.
- The Allo typeface, with an optical size for each text role, and an icon set drawn for Light Sky.
- Tests: unit tests on recorded API responses, screenshot tests in light, dark and 200% text, and accessibility checks.

Planned: translations, a release build on GitHub, and more. See [ROADMAP.md](ROADMAP.md).

</details>

## Install

There is no release yet. To try Light Sky, [build it from source](#build-from-source). The app needs Android 8.0 or later.

## Build from source

Requirements: JDK 21 and the Android SDK with platform `android-37.2`. Set `sdk.dir` in `local.properties`.

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

<details>
<summary><b>Technical specifications</b></summary>

- **Core platform**: Kotlin 2.4.21, AGP 9.5.3, Gradle 9.9.2, JDK 21. Compile SDK 37, min SDK 26 (Android 8.0).
- **UI & design**: Jetpack Compose, Material 3 Expressive (`material3` 1.5.0), Navigation 3. Dynamic color on Android 12 and later, generated fallback colors otherwise. Light and dark themes. The Allo variable typeface (`res/font/allo_variable.ttf`, SIL Open Font License 1.1). A custom icon set drawn for Light Sky: outline icons with a 35% tint, no third-party icon library.
- **Weather data**: free, public APIs that need no key. [Open-Meteo](https://open-meteo.com) for forecasts, geocoding, the historical archive, and ensembles. The [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) public server (`api.librewxr.net`) for radar and satellite tiles, the 60-minute radar nowcast, and WMO and NWS alerts. [MET Norway](https://api.met.no) for the Nordic radar nowcast. [OpenFreeMap](https://openfreemap.org) for map tiles.
- **Storage**: DataStore for settings.
- **Requirements**: no account, no ads, no telemetry. Android 8.0 or later.

</details>

<details>
<summary><b>Project structure and tests</b></summary>

- Code: `app/src/main/kotlin/app/lightsky/` has `data/` (HTTP client, Open-Meteo client, forecast repository, settings, location), `domain/` (the weather model), and `ui/` (Compose screens and the theme). The screens still use the sample data in `data/Weather.kt`. The data layer is not connected to them yet.
- Tests: `:app:testDebugUnitTest` runs the unit tests and the screenshot tests. The unit tests use real Open-Meteo responses recorded in `app/src/test/resources/openmeteo/` and never call the network. The screenshot tests use Robolectric and Roborazzi, and compare the screens with the images in `mockups/`. To record new images after an intended change, run `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true`.

</details>

For how the app is built, see [docs/architecture.md](docs/architecture.md).

## Privacy

- No account, no analytics, no ads.
- Light Sky has no server. Your phone talks to the weather APIs directly.
- Your location stays on your phone. Coordinates are rounded to about 100 m before they leave the device.
- The User-Agent names the app only: `LightSky/<version> (Android; open source)`.

When the live data features are ready, the app will send requests to these services only:

| Service | Use | Data sent |
|---|---|---|
| [Open-Meteo](https://open-meteo.com) | Forecasts, place search, historical weather, forecast uncertainty | Rounded coordinates, or the place name you search for |
| [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) (`api.librewxr.net`) | Radar and satellite tiles, radar nowcast, severe weather alerts | Rounded coordinates, or the map tiles you view |
| [MET Norway](https://api.met.no) | Radar nowcast in the Nordic countries | Rounded coordinates |
| [OpenFreeMap](https://openfreemap.org) | Map tiles | The map tiles you view |

## FAQ

- **Is Light Sky free?** Yes. It is open source, with no ads, no analytics, and no account.
- **Can I download it?** Not yet. There is no release. You can [build it from source](#build-from-source).
- **Does it need an API key?** No. All data sources are free, public, and keyless.
- **Does it work now?** Yes, built from source. There is no published release yet. [ROADMAP.md](ROADMAP.md) shows what is done and what comes next.

## Credits

Weather data: [Open-Meteo](https://open-meteo.com), under CC BY 4.0. Radar, satellite, and alerts: the [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) public server, under CC-BY-4.0. Nordic radar nowcast: [MET Norway](https://api.met.no), under CC BY 4.0. Maps: [OpenFreeMap](https://openfreemap.org), [OpenMapTiles](https://openmaptiles.org), © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors. The icons are drawn for Light Sky. The app text uses the [Allo](https://github.com/joshpuckett/allo) typeface by Josh Puckett, under the SIL Open Font License 1.1 ([licenses/Allo-OFL.txt](licenses/Allo-OFL.txt)).

The license of the Light Sky code is to be decided. Light Sky is not affiliated with Dark Sky or Apple.

Planned features are in [ROADMAP.md](ROADMAP.md).
