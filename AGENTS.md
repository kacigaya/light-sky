# light-sky

Light Sky: a privacy-focused Android weather app in Jetpack Compose with Material 3 Expressive. It uses only free, keyless APIs (Open-Meteo, LibreWXR `api.librewxr.net`, MET Norway, OpenFreeMap). No backend, accounts, ads or telemetry. `ROADMAP.md` tracks milestones; update it after each completed feature.

## Layout

- `domain/`: the contract between data and UI (`Model.kt`) and pure logic (`Precipitation.kt`, `DaySummary.kt`). No Android imports.
- `data/`: API clients, caches, settings (DataStore), location (`LocationManager`, coarse only). `appGraph` builds the singletons; `lightSkyApplication` owns it.
- `ui/`: Compose screens, `weatherViewModel`, Navigation 3 shell (`LightSkyApp.kt`: home with Now/Radar/Alerts tabs, places, day, settings). `SampleData.kt` feeds previews and screenshot tests.

## Toolchain

- Gradle wrapper 9.9.2, AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, JDK 21. Verified on OpenJDK 21.0.13.1, aarch64 Linux (2026-12-07).
- Compose BOM 2026.11.01, which resolves `androidx.compose.material3:material3` to 1.5.0.
- Android SDK: `/home/ubuntu/android-sdk` (in `local.properties`, not committed). The app compiles against `android-37.2`. `minSdk` is 26.
- `~/.gradle/gradle.properties` on this host overrides aapt2 with a native arm64 build.
- `android preview render` does not work on this host: layoutlib has no aarch64 Linux build. Use the Roborazzi tests.

## Commands

```sh
./gradlew :app:assembleDebug          # build
./gradlew :app:testDebugUnitTest      # unit tests, and screenshot tests compared against mockups/
./gradlew :app:lintDebug              # lint
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true   # write mockups/*.png again
./gradlew :app:assembleRelease        # R8 + resource shrinking; signed only if LIGHTSKY_KEYSTORE, LIGHTSKY_KEYSTORE_PASSWORD, LIGHTSKY_KEY_ALIAS, LIGHTSKY_KEY_PASSWORD are all set
```

On this host `./gradlew :app:installDebug` fails ("Could not create ADB Bridge"). Install with `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`. Verified 2026-12-07: debug APK 60 MB, release APK 44 MB (no ABI splits; add them only above 60 MB). The release build (R8, no extra keep rules) was checked on the emulator 2026-12-07: place search, forecast, nowcast and MapLibre radar work, no crash logs.

## CI and releases

- `.github/workflows/ci.yml`: `testDebugUnitTest`, `lintDebug`, `assembleDebug` on pull requests and pushes to `main`. Uploads `app/build/reports/` and `app/build/outputs/roborazzi/` on failure.
- `.github/workflows/release.yml`: on a `v<version>` tag, `tools/release-notes.sh` checks that `versionName` matches and takes the notes from the `CHANGELOG.md` section. Then it tests, builds a signed release APK, checks it with `apksigner`, and publishes `light-sky-<version>.apk` and `SHA256SUMS.txt`. `0.x` and `-` versions are pre-releases. Repository secrets: `LIGHTSKY_KEYSTORE_BASE64`, `LIGHTSKY_KEYSTORE_PASSWORD`, `LIGHTSKY_KEY_ALIAS`, `LIGHTSKY_KEY_PASSWORD`.

## Rules

- Background work (`work/`): `rainAlertWorker` every 15 min only while a rain or severe alert is on, `dailySummaryWorker` at 07:00 only when enabled. `ScheduleAlerts` is called from `weatherViewModel` whenever alert settings change. The widget (`ui/widget/`) refreshes after app refreshes and after each alert check, reusing cached data; Glance rows hold at most 10 children.

- Nowcast order (`nowcastRepository`): MET Norway inside lat 54–72, lon 3–32 when its radar coverage is ok; else LibreWXR point tiles (`/256/8/{lat}/{lon}/255/0_0.png`, raw grayscale, dBZ = pixel / 2 − 32, Marshall-Palmer A 200, B 1.6); else Open-Meteo `minutely_15`. Results are cached 5 minutes. Point-tile coordinates must contain a dot, or the server reads them as tile indices.
- The radar map uses OpenFreeMap `positron` (light) and `dark` styles, LibreWXR radar tiles with color scheme 2 (`/256/{z}/{x}/{y}/2/1_1.png`, max zoom 10) and satellite tiles (`/0/0_0.png`). MapLibre does not render under Robolectric, so `RadarScreen` takes the map as a slot and the screenshot tests pass `SampleRadarMap`.

- `mockups/*.png` are the reference images of `mockupScreenshotTest`. The comparison allows a color distance of 0.02 (`SimpleImageComparator`), because GitHub's x86 runners render anti-aliasing up to 2/255 off from this aarch64 host. Mockups are recorded on this host. After a UI change, record them again, inspect them, then run the normal checks.
- The status bar and gesture handle in the mockups come from `DeviceChrome` in the test. The app does not draw them.
- Naming: PascalCase for functions, camelCase for classes.
- Work split: data and background code may be delegated to helper agents; UI code (`ui/`, `res/`, mockups) is written by the lead only.
- Screenshot tests run with the `en-rGB` locale so clocks render in 24 h, matching the mockups. Dates in screens come from the data (forecast time), never from the real clock.
- `app/src/test/resources/openmeteo/*.json` are real Open-Meteo responses recorded with curl on 2026-12-07. The forecast fixture uses `forecast_days=2`; the app requests 10. Tests never call the network.
- Colors come from `MaterialTheme.colorScheme` only. One exception: the radar intensity legend uses the LibreWXR "Universal Blue" palette (color scheme 2, read from LibreWXR `color_table.csv`), because it must match the radar tiles. The fallback schemes in `Theme.kt` were generated with material-color-utilities 0.4.0 (tonal spot, 2021 spec, hue 269): primary chroma 52, secondary 18, tertiary hue 78 chroma 46, neutral 5, neutral variant 9.
- README images: `uv run tools/readme-art.py` (adapted from muzik) writes `assets/readme/{light,dark}/*.svg` with Allo outlines and the theme colors. Run it after changing their texts.
- Icons are drawn for Light Sky (see `ICONS.md`), generated by `tools/icons/set.mjs` into `res/drawable/ic_<name>.xml`. Do not add icons from a library.
- The typeface is Allo 1.2.4 by Josh Puckett (github.com/joshpuckett/allo), the variable font `AlloVariable.ttf` bundled unmodified as `res/font/allo_variable.ttf` under the SIL Open Font License 1.1, no Reserved Font Name. SHA-256 `216d1457…3c75` matches upstream `fonts/SHA256SUMS` at tag v1.2.4. Keep `licenses/Allo-OFL.txt` with it. Axes: `opsz` 9–32 (14 text, 32 display), `wght` 100–900, `ROND` 0–100 (50 default).
