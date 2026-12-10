<div align="center">

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/banner-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/banner.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/banner-m.svg"><img src="assets/readme/light/banner.svg" alt="Light Sky: Open-source weather for Android" width="100%"></picture>

<a href="https://github.com/kacigaya/light-sky/releases"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-download.svg"><img src="assets/readme/light/btn-download.svg" alt="Download APK"></picture></a>
<a href="ROADMAP.md"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-roadmap.svg"><img src="assets/readme/light/btn-roadmap.svg" alt="Roadmap"></picture></a>
<a href="CHANGELOG.md"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/btn-changelog.svg"><img src="assets/readme/light/btn-changelog.svg" alt="Changelog"></picture></a>

<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-adfree.svg"><img src="assets/readme/light/badge-adfree.svg" alt="No ads"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-server.svg"><img src="assets/readme/light/badge-server.svg" alt="No server"></picture>
<picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/badge-m3e.svg"><img src="assets/readme/light/badge-m3e.svg" alt="Material 3 Expressive"></picture>

</div>

<h2 id="features"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-features.svg"><img src="assets/readme/light/h-features.svg" alt="Features"></picture></h2>

<picture><source media="(prefers-color-scheme: dark) and (max-width: 640px)" srcset="assets/readme/dark/features-m.svg"><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/features.svg"><source media="(max-width: 640px)" srcset="assets/readme/light/features-m.svg"><img src="assets/readme/light/features.svg" alt="Features: next-hour rain, animated radar, rain alerts, forecast confidence, past weather, and private by design" width="100%"></picture>

<details>
<summary><b>All features</b></summary>

- Forecasts for your location and for saved places: current conditions, the next 24 hours, and 10 days. Search places by name.
- Minute-by-minute rain for the next hour. Light Sky uses MET Norway radar in the Nordics, LibreWXR radar and radar nowcast elsewhere, and Open-Meteo where there is no radar.
- An animated radar map with 2 hours of past radar and 1 hour of nowcast. Switch to satellite clouds or to a temperature map. Play the loop or move the time slider.
- Notifications when rain starts or stops near you, with three sensitivity levels and a 1-hour snooze. Official severe weather warnings (WMO and US NWS) for your place. An optional daily summary at 07:00.
- A day view with hourly temperature and rain chance, sunrise, sunset, UV, and wind.
- Forecast confidence: the likely range of the high and low, and how many of 40 model runs show rain.
- How a day compares with the last 30 years: the usual high and low, and the records.
- Past weather for any date since 1940.
- A home screen widget with current conditions, and the next-hour rain when it is wide.
- Units for temperature, wind, and precipitation. Light and dark themes, with Material You colors on Android 12 and later.
- The last forecast stays on your phone and shows when you are offline.

</details>

<details>
<summary><b>Screenshots</b></summary>

| Now | Radar | Alerts |
|---|---|---|
| <img src="app/src/test/screenshots/now-light.png" width="240" alt="Now screen, light theme"> | <img src="app/src/test/screenshots/radar-light.png" width="240" alt="Radar screen, light theme"> | <img src="app/src/test/screenshots/alerts-light.png" width="240" alt="Alerts screen, light theme"> |
| <img src="app/src/test/screenshots/now-dark.png" width="240" alt="Now screen, dark theme"> | <img src="app/src/test/screenshots/radar-dark.png" width="240" alt="Radar screen, dark theme"> | <img src="app/src/test/screenshots/alerts-dark.png" width="240" alt="Alerts screen, dark theme"> |

</details>

<h2 id="install"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-install.svg"><img src="assets/readme/light/h-install.svg" alt="Install"></picture></h2>

Download `light-sky-<version>.apk` from the [newest release](https://github.com/kacigaya/light-sky/releases), then open it on your phone. The app needs Android 8.0 or later. Alpha releases are pre-releases.

Releases after 0.1.0 are signed with the release key. Version 0.1.0 was signed with a debug key, so uninstall it before you install a later release.

The website, [kacigaya.github.io/light-sky](https://kacigaya.github.io/light-sky/), always links the newest release. Its source is in `site/`.

<h2 id="build"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-build.svg"><img src="assets/readme/light/h-build.svg" alt="Build from source"></picture></h2>

Requirements: JDK 21 and the Android SDK with platform `android-37.2` and build-tools `36.0.0`. Set `sdk.dir` in `local.properties`.

```sh
git clone https://github.com/kacigaya/light-sky.git
cd light-sky
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

<details>
<summary><b>Technical specifications</b></summary>

- **Core platform**: Kotlin 2.4.21, AGP 9.5.3, Gradle 9.9.2, JDK 21. Compile SDK 37.2, min SDK 26 (Android 8.0).
- **UI & design**: Jetpack Compose, Material 3 Expressive (`material3` 1.5.0), Navigation 3. Dynamic color (Material You) on Android 12+, Light Sky's own scheme otherwise. Light and dark themes. The Allo variable typeface (`res/font/allo_variable.ttf`, SIL Open Font License 1.1). An icon set drawn for Light Sky ([docs/icons.md](docs/icons.md)).
- **Weather data**: [Open-Meteo](https://open-meteo.com) (forecast, places, ensemble, ERA5 archive), [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) (radar, satellite, nowcast, warnings), and [MET Norway](https://api.met.no) (Nordic nowcast). All free and keyless.
- **Map**: [MapLibre Compose](https://github.com/maplibre/maplibre-compose) with [OpenFreeMap](https://openfreemap.org) styles.
- **Storage**: DataStore for settings, places, and alert history. A disk cache for the last forecast and for history.
- **Background work**: WorkManager for rain alerts every 15 minutes and the daily summary.
- **Widget**: Jetpack Glance.
- **Tablets and foldables**: a navigation rail from 600 dp wide, and Now and Radar side by side from 840 dp.
- **Startup**: a baseline profile for app start, the forecast list and the radar.
- **Requirements**: no account, no ads, no analytics. Android 8.0 or later.

</details>

<details>
<summary><b>Project structure, tests, and release signing</b></summary>

- Code: `app/src/main/kotlin/app/lightsky/` has `domain/` (shared types and pure logic), `data/` (API clients, caches, settings, location), `work/` (alert workers), and `ui/` (Compose screens, the view model, and the widget). [docs/architecture.md](docs/architecture.md) explains the data flow, the nowcast, and the caching.
- Tests: `:app:testDebugUnitTest` runs the unit tests, the screenshot tests, and the accessibility tests. The unit tests use real API responses recorded in `app/src/test/resources/`. The screenshot tests use Robolectric and Roborazzi, and compare the screens and the widget with the images in `app/src/test/screenshots/`. To record new images after an intended change, add `-Proborazzi.test.record=true`.
- Release builds: `./gradlew :app:assembleRelease` shrinks the app with R8. Set `LIGHTSKY_KEYSTORE`, `LIGHTSKY_KEYSTORE_PASSWORD`, `LIGHTSKY_KEY_ALIAS`, and `LIGHTSKY_KEY_PASSWORD` to sign it. If any value is missing, the release APK stays unsigned. Keep keys outside the repository.
- CI: `.github/workflows/ci.yml` runs the unit tests, the screenshot tests, lint, and the debug build on each pull request and each push to `main`.
- Releases: `.github/workflows/release.yml` publishes a GitHub release when you push a `v<version>` tag. Versions `0.x` and versions with a `-` become pre-releases. To release:
  1. Set `versionName` and increase `versionCode` in `app/build.gradle.kts`.
  2. Add a `## <version> (<date>)` section to `CHANGELOG.md`. It becomes the release notes.
  3. Push the commit, then push the tag: `git tag v<version> && git push origin v<version>`.

  The workflow needs four repository secrets: `LIGHTSKY_KEYSTORE_BASE64` (the keystore, from `base64 -w0 release.jks`), `LIGHTSKY_KEYSTORE_PASSWORD`, `LIGHTSKY_KEY_ALIAS`, and `LIGHTSKY_KEY_PASSWORD`. Without them the release fails, and no unsigned APK is published.
- Baseline profile: `./gradlew :app:generateBaselineProfile` runs the journey in `baselineprofile/` on a connected device (API 28 or later) and writes `app/src/release/generated/baselineProfiles/`. Run it again after large UI changes.
- Icons: `cd tools/icons && npm install && npm run build` draws the app icons; `npm run launcher` draws the app icon.
- README images: `uv run tools/readme-art.py` builds the images in `assets/readme/`. Run it after a change to their texts.

</details>

<h2 id="privacy"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-privacy.svg"><img src="assets/readme/light/h-privacy.svg" alt="Privacy"></picture></h2>

- No account, no analytics, no ads.
- Light Sky has no server. Your phone talks to the weather services directly.
- Location is approximate and used only while the app is open. Light Sky never asks for background location. Background alerts use your chosen place, or the last location from when the app was open.
- Coordinates are rounded to about 100 m before they leave your phone. The temperature map asks for a grid snapped to 0.25°, so that request never contains your position.
- Places, settings, and alert history stay on your phone. Android cloud backup is off.

The app sends requests to these services only:

| Service | Use | Data sent |
|---|---|---|
| [Open-Meteo](https://open-meteo.com) | Forecast, place search, temperature map, forecast confidence, past weather | Rounded coordinates, the place names you search, and dates for past weather |
| [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) (`api.librewxr.net`) | Radar and satellite map, minute nowcast, warnings | Rounded coordinates, and the map tiles you view |
| [MET Norway](https://api.met.no) | Minute nowcast in the Nordics | Rounded coordinates, only inside its radar area |
| [OpenFreeMap](https://openfreemap.org) | Base map | The map tiles you view |

Every request carries the User-Agent `LightSky/<version> (Android; open source)`, with no personal data.

<h2 id="faq"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-faq.svg"><img src="assets/readme/light/h-faq.svg" alt="FAQ"></picture></h2>

- **Is Light Sky really free?** Yes. No ads, no analytics, and no account.
- **Does it need an API key?** No. Every data source is free, public, and keyless.
- **Why does it say "Current location" instead of my town?** None of the keyless services can turn coordinates into a place name. Search for your town and save it to see its name.
- **Why are there no rain alerts?** Allow notifications, and check that the alert is on in the Alerts tab. Alerts need a network connection and a battery that is not low.
- **Why is the satellite layer faint at night?** At night the satellite only sees cold cloud tops.
- **How do I verify a download?** Compare it with `SHA256SUMS.txt` of the release.

<h2 id="credits"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/readme/dark/h-credits.svg"><img src="assets/readme/light/h-credits.svg" alt="Credits"></picture></h2>

Weather data: [Open-Meteo](https://open-meteo.com) (CC BY 4.0), [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR) public server (CC BY 4.0), and [MET Norway](https://api.met.no) (CC BY 4.0). Map: [OpenFreeMap](https://openfreemap.org), © [OpenMapTiles](https://openmaptiles.org), © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors. Map rendering: [MapLibre](https://maplibre.org). The app text and the README images use the [Allo](https://allo.joshpuckett.me/) typeface by Josh Puckett, under the SIL Open Font License 1.1 ([licenses/Allo-OFL.txt](licenses/Allo-OFL.txt)). The app icons are drawn for Light Sky. The badge glyphs in this README are Material Symbols, under the Apache License 2.0.

The Light Sky code is free software under the [GNU General Public License v3.0 or later](LICENSE) (`GPL-3.0-or-later`). Light Sky is inspired by Dark Sky and is not affiliated with Dark Sky or Apple.

Version history is in [CHANGELOG.md](CHANGELOG.md). Planned features are in [ROADMAP.md](ROADMAP.md).
