# light-sky

Light Sky: a privacy-focused Android weather app in Jetpack Compose with Material 3 Expressive. It uses only free, keyless APIs (Open-Meteo, LibreWXR `api.librewxr.net`, MET Norway, OpenFreeMap). No backend, accounts, ads or telemetry. `ROADMAP.md` tracks milestones; update it after each completed feature.

## Layout

- `domain/`: the contract between data and UI (`Model.kt`) and pure logic (`Precipitation.kt`, `DaySummary.kt`). No Android imports.
- `data/`: API clients, caches, settings (DataStore), location (`LocationManager`, coarse only). `appGraph` builds the singletons; `lightSkyApplication` owns it.
- `baselineprofile/`: the `com.android.test` module that records the baseline profile (`baselineProfileGenerator`: start, forecast, scroll, radar, play). The profile is in `app/src/release/generated/baselineProfiles/`.
- `ui/`: Compose screens, `weatherViewModel`, Navigation 3 shell (`LightSkyApp.kt`: one back stack; the tabs `homeKey` (Now), `radarKey`, `alertsKey` sit on `homeKey`, and places, day, history, settings are pushed on top). `SampleData.kt` feeds previews and screenshot tests.

## Toolchain

- Gradle wrapper 9.9.2, AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, JDK 21. Verified on OpenJDK 21.0.13.1, aarch64 Linux (2026-12-07).
- Compose BOM 2026.11.01, which resolves `androidx.compose.material3:material3` to 1.5.0.
- Android SDK: `/home/ubuntu/android-sdk` (in `local.properties`, not committed). A git worktree has no `local.properties`; run Gradle there with `ANDROID_HOME=/home/ubuntu/android-sdk` (verified 2026-12-08). The app compiles against `android-37.2`. `minSdk` is 26.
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

On this host `./gradlew :app:installDebug` and `:app:generateBaselineProfile` fail ("Could not create ADB Bridge"): the SDK `platform-tools/adb` is an x86-64 binary. `/usr/bin/adb` is native arm64. Install with `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`. Verified 2026-12-07: debug APK 60 MB, release APK 44 MB (no ABI splits; add them only above 60 MB). The release build (R8, no extra keep rules) was checked on the emulator 2026-12-07: place search, forecast, nowcast and MapLibre radar work, no crash logs.

Baseline profile on this host (verified 2026-12-08, emulator-5554 API 35 arm64):

1. `./gradlew :app:assembleNonMinifiedRelease :baselineprofile:assembleNonMinifiedRelease`
2. `adb install -r` both APKs from `app/build/outputs/apk/nonMinifiedRelease/` and `baselineprofile/build/outputs/apk/nonMinifiedRelease/`.
3. `adb shell am instrument -w -e class app.lightsky.baselineprofile.baselineProfileGenerator app.lightsky.baselineprofile/androidx.test.runner.AndroidJUnitRunner`
4. Pull `/storage/emulated/0/Android/media/app.lightsky.baselineprofile/baselineProfileGenerator_Generate-startup-prof.txt` to `app/src/release/generated/baselineProfiles/startup-prof.txt` and to `baseline-prof.txt`. Benchmark 1.5.0 writes only the startup file.

`emulator-5554` and `127.0.0.1:5555` are the same device: the redroid 15 Docker container `android`. It renders on the CPU (SwiftShader through ANGLE). Without `androidboot.redroid_fps` its display runs at 15 Hz, so since 2026-12-08 it runs from image `android:hardened-fps60` with `androidboot.redroid_fps=60` (the 15 Hz original is the stopped container `android-15hz-backup`). Even at 60 Hz, frames at 1080 × 2400 take 16 to 35 ms to rasterize, and the MapLibre radar pans at about 2 fps. At `wm size 720x1600` with `wm density 280`, the Now scroll runs at a 10 ms median (verified 2026-12-08). Judge animation smoothness on a real device.

The emulator has no location fix, so the journey picks Berlin through place search. Macrobenchmark trace metrics (startup, frame timing) read no data on this emulator. Measure cold start with `am start -W` instead: after `cmd package compile -f -m speed-profile`, the median was 955 ms with library profiles only and 885 ms with the app profile.

## CI and releases

- `.github/workflows/ci.yml`: `testDebugUnitTest`, `lintDebug`, `assembleDebug` on pull requests and pushes to `main`. Uploads `app/build/reports/` and `app/build/outputs/roborazzi/` on failure.
- `.github/workflows/release.yml`: on a `v<version>` tag, `tools/release-notes.sh` checks that `versionName` matches and takes the notes from the `CHANGELOG.md` section. Then it tests, builds a signed release APK, checks it with `apksigner`, and publishes `light-sky-<version>.apk` and `SHA256SUMS.txt`. `0.x` and `-` versions are pre-releases. Repository secrets: `LIGHTSKY_KEYSTORE_BASE64`, `LIGHTSKY_KEYSTORE_PASSWORD`, `LIGHTSKY_KEY_ALIAS`, `LIGHTSKY_KEY_PASSWORD`.

## Website

- `site/`: Next.js 16 static export, adapted from the Muzik website (`kacigaya/muzik`, `web/`). `site/README.md` has the commands and layout. Colors in `site/app/globals.css` are copied from `ui/theme/Theme.kt`. Feature icons in `site/app/icons.tsx` are copied from `res/drawable/ic_<name>.xml`. Typeface: Google Sans Flex.
- Node 24 or later (checked with Node 26.14.0). In `site/`: `npm ci`, `npm test`, `npm run typecheck`, `GITHUB_TOKEN=$(gh auth token) NEXT_PUBLIC_BASE_PATH=/light-sky npm run build` (writes `out/`). `prebuild` copies `assets/icon.svg` to `public/logo.svg`.
- Base path `/light-sky`, URL `https://kacigaya.github.io/light-sky/`. The download card links the newest release's `light-sky-*.apk` (not `-debug`), and reads the GitHub releases API again in the browser.
- Social card: `uv run tools/readme-art.py` writes `assets/og.svg`. Convert it with `@resvg/resvg-js` 2.6.2 to `site/public/light-sky-og.png` (1200 × 630).
- `.github/workflows/pages.yml` deploys on a push to `main` that changes `site/`, `assets/icon.svg` or the workflow, after a successful `Release` workflow, on a release event (through the `redeploy` job), and on a manual run. Pages source is "GitHub Actions" (on since 2026-12-08).

## Rules

- Background work (`work/`): `rainAlertWorker` every 15 min only while a rain or severe alert is on, `dailySummaryWorker` at 07:00 only when enabled. `ScheduleAlerts` is called from `weatherViewModel` whenever alert settings change. The widget (`ui/widget/`) refreshes after app refreshes and after each alert check, reusing cached data; Glance rows hold at most 10 children.

- Nowcast order (`nowcastRepository`): MET Norway inside lat 54–72, lon 3–32 when its radar coverage is ok; else LibreWXR point tiles (`/256/8/{lat}/{lon}/255/0_0.png`, raw grayscale, dBZ = pixel / 2 − 32, Marshall-Palmer A 200, B 1.6); else Open-Meteo `minutely_15`. Results are cached 5 minutes. Point-tile coordinates must contain a dot, or the server reads them as tile indices.
- Official alerts (`data/librewxr/Alerts.kt`): LibreWXR sends each DWD warning once per language (`/cap-feed/de/….DEU.xml` and `/cap-feed/en/….ENG.xml`, same file name otherwise) and keeps older issues of the same warning. `ParseAlerts` keeps the version in the app language (if there is none, the lowest URI, so German for DWD, whatever the feed order). Only warnings with several language copies feed the title and description translation map. Then it merges alerts with the same translated title, translated description, severity and end time, keeping the latest start (on a tie, the highest URI, so the kept URI and its notification do not change with feed order).
- The radar map uses OpenFreeMap `positron` (light) and `dark` styles (for a non-English app language, `mapStyleRepository` downloads the style and rewrites `["get","name_en"]` to prefer `name:<lang>`), LibreWXR radar tiles with color scheme 2 (`/256/{z}/{x}/{y}/2/1_1.png`, max zoom 10) and satellite tiles (`/0/0_0.png`). MapLibre does not render under Robolectric, so `RadarScreen` takes the map as a slot and the screenshot tests pass `SampleRadarMap`. Zoom limits are 2 to 12 (`CameraConstraints`). The map draws no MapLibre logo or attribution pill (`overlay = {}`). Its own credit line (`map_credit`) shows above the card when the map opens and fades after 5 s or on the first gesture, as the OSMF attribution guidelines allow; Settings → Data and credits lists every source, each opening its page (OpenStreetMap opens `/copyright`). The map's viewport insets follow the measured timeline card and toolbars. Radar time labels use the real clock (`HomeScreen(clock = …)`, `SampleNow` in previews), refreshed with the radar every 5 minutes; rain rates are read from `nowcast.start`. The timeline card keeps the radar card height on every layer (`TimelineSizer`), so the toolbars do not move. `StepX` copies the material3 1.5.0 stepped `Slider` thumb positions (inner steps inset by the 8 dp track corner, ends at the track ends). Temperature colors span the grid's own low to high (at least 6 °C, `TemperatureRange`), and the fill circle radius doubles with each zoom level so the rows overlap.

- Now card (`ui/MomentCard.kt`, logic in `domain/Moment.kt`): `MomentCard` opens it on rain, UV, feels-like or daylight, and four icon buttons change it. Thresholds: `LikelyRainPercent` 50, `HighUvIndex` 3, `HotFeelsLikeC` 30. The UV and feels-like charts show the next 24 hours from the current hour, because the forecast has no past hours. `Modifier.Scrub` (in `Components.kt`) reads a chart value on a tap or a horizontal drag.
- Air quality (`airQualityRepository`): Open-Meteo air quality API (`european_aqi`, `pm2_5`, `pm10`, `ozone`, `nitrogen_dioxide`), cached 60 minutes, loaded after the forecast on each refresh. Bands and limits are in `domain/AirQuality.kt`.
- Predictive back (`ui/BackCard.kt`): a `NavEntryDecorator` and `predictivePopTransitionSpec` on the `NavDisplay` in `HomeScreen`. Keep `entry` metadata maps stable (`remember` or top-level `val`), or the old page disappears 2 frames after release. On emulator-5554 the in-app animation shows only with gesture navigation (`cmd overlay enable com.android.internal.systemui.navbar.gestural`) and `settings put global enable_back_animation 1`. Restore `navbar.threebutton` and `0` after a check.
- Window layout: `NavigationSuiteScaffoldDefaults.navigationSuiteType` chooses. Compact width or compact height (below 480 dp, so phone landscape) gets the floating bar (`FloatingNavBar`); other windows get the `WideNavigationRail`. From 840 dp wide and 480 dp tall the Now tab shows Now and Radar side by side. `tablet-light` (1280 × 800 dp), `foldable-dark` (673 × 841 dp) and `now-landscape-light` (915 × 412 dp) mockups cover them.
- The floating bar floats over the content. Every scrolling list adds `LocalBottomBarSpace` to its bottom content padding; it is 0 dp with the rail. Selecting a tab resets the stack to `homeKey` plus that tab, so Back returns to Now.
- `mockups/*.png` are the reference images of `mockupScreenshotTest`. The comparison allows a color distance of 0.02 (`SimpleImageComparator`), because GitHub's x86 runners render anti-aliasing up to 2/255 off from this aarch64 host. Mockups are recorded on this host. After a UI change, record them again, inspect them, then run the normal checks.
- The status bar and gesture handle in the mockups come from `DeviceChrome` in the test. The app does not draw them.
- `mockups/interactive.html` is a self-contained HTML prototype of proposed UI changes (Now, Day, Radar, Alerts), not a test reference. It embeds an Allo subset (Latin, `wght` 400–800) and icons copied from `res/drawable/`. `LightSkyMockupCheck()` in the browser console runs its self-check. Its animated hero icons come from `tools/icons/hero.mjs` (`npm run hero`, see `ICONS.md`), which also writes `ui/HeroIconData.kt` for the app; do not edit that file by hand.
- Naming: PascalCase for functions, camelCase for classes.
- Work split: data and background code may be delegated to helper agents; UI code (`ui/`, `res/`, mockups) is written by the lead only.
- Screenshot tests run with the `en-rGB` locale so clocks render in 24 h, matching the mockups. Dates in screens come from the data (forecast time), never from the real clock.
- `app/src/test/resources/openmeteo/*.json` are real Open-Meteo responses recorded with curl on 2026-12-07. The forecast fixture uses `forecast_days=2`; the app requests 10. Tests never call the network.
- Strings: every UI text is in `res/values/strings.xml`, with French in `res/values-fr/`. Lint fails on a missing translation. `domain/` returns data (`nextHour`, `daySummary`), and `ui/Strings.kt` turns it into text. `localeFilters` keeps only `en` and `fr` resources, and `generateLocaleConfig` lists them for the per-app language setting. The `now-full-fr-light` and `alerts-full-fr-light` mockups use the `fr-rFR` locale.
- Colors come from `MaterialTheme.colorScheme` only. One exception: the radar intensity legend uses the LibreWXR "Universal Blue" palette (color scheme 2, read from LibreWXR `color_table.csv`), because it must match the radar tiles. The fallback schemes in `Theme.kt` were generated with material-color-utilities 0.4.0 (tonal spot, 2021 spec, hue 269): primary chroma 52, secondary 18, tertiary hue 78 chroma 46, neutral 5, neutral variant 9.
- README images: `uv run tools/readme-art.py` (adapted from muzik) writes `assets/readme/{light,dark}/*.svg` with Allo outlines and the theme colors. Run it after changing their texts.
- Icons are drawn for Light Sky (see `ICONS.md`), generated by `tools/icons/set.mjs` into `res/drawable/ic_<name>.xml`. Do not add icons from a library.
- The typeface is Allo 1.2.4 by Josh Puckett (github.com/joshpuckett/allo), the variable font `AlloVariable.ttf` bundled unmodified as `res/font/allo_variable.ttf` under the SIL Open Font License 1.1, no Reserved Font Name. SHA-256 `216d1457…3c75` matches upstream `fonts/SHA256SUMS` at tag v1.2.4. Keep `licenses/Allo-OFL.txt` with it. Axes: `opsz` 9–32 (14 text, 32 display), `wght` 100–900, `ROND` 0–100 (50 default).
