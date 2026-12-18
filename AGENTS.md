# light-sky

Light Sky: a privacy-focused Android weather app in Jetpack Compose with Material 3 Expressive. It uses only free, keyless APIs (Open-Meteo, LibreWXR `api.librewxr.net`, MET Norway, OpenFreeMap). No backend, accounts, ads or telemetry. `ROADMAP.md` tracks milestones; update it after each completed feature.

## Toolchain

- Gradle wrapper 9.9.3, AGP 9.5.3 (built-in Kotlin), Kotlin 2.5.0, JDK 21.
- Compose BOM 2026.12.00, which resolves `androidx.compose.material3:material3` to 1.5.0.
- Android SDK with platform `android-37.2` and build-tools `36.0.0`. Set `sdk.dir` in `local.properties` (not committed). A git worktree has no `local.properties`; run Gradle there with `ANDROID_HOME` set. The app compiles against `android-37.2`. `minSdk` is 26.
- Host-specific setup (aarch64 Linux, emulators, manual baseline profile) is in `CONTRIBUTING.md`.
- kit (`github.com/kacigaya/kit`), the shared Compose design system, is a Git submodule at `kit/`. `settings.gradle.kts` includes it with `includeBuild("kit")`, and the app depends on `app.kit:ui`. Clone with `git clone --recursive https://github.com/kacigaya/light-sky.git`; in an existing clone run `git submodule update --init`. kit builds with its own `local.properties`: copy the app's file into `kit/`, or set `ANDROID_HOME`. kit must use the same AGP version as the app. Update it with `git submodule update --remote kit` and commit the new submodule commit. `kit/README.md` has its API and rules.

## Commands

```sh
./gradlew :app:assembleDebug          # build
./gradlew :app:testDebugUnitTest      # unit tests, and screenshot tests compared against app/src/test/screenshots/
./gradlew :app:lintDebug              # lint
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true   # write app/src/test/screenshots/*.png again
./gradlew :app:assembleRelease        # R8 + resource shrinking; signed only if LIGHTSKY_KEYSTORE, LIGHTSKY_KEYSTORE_PASSWORD, LIGHTSKY_KEY_ALIAS, LIGHTSKY_KEY_PASSWORD are all set
./gradlew :app:generateBaselineProfile   # runs the baselineprofile journey on a connected device (API 28 or later)
```

## Layout

- `domain/`: the contract between data and UI (`Model.kt`) and pure logic (`Precipitation.kt`, `DaySummary.kt`). No Android imports.
- `data/`: API clients, caches, settings (DataStore), location (`LocationManager`, coarse only). `appGraph` builds the singletons; `lightSkyApplication` owns it.
- `ui/`: Compose screens, `weatherViewModel`, the Navigation 3 shell, the widget (`ui/widget/`). `SampleData.kt` feeds previews and screenshot tests.
- `work/`: WorkManager workers.
- `baselineprofile/`: the `com.android.test` module that records the baseline profile (`baselineProfileGenerator`: start, forecast, scroll, radar, play). The profile is in `app/src/release/generated/baselineProfiles/`.
- `kit/`: the kit submodule. Do not edit it from this repo.
- `site/`: the download website. `tools/`: scripts. `docs/`: long-form documents. `assets/`: logo, README art, social card. `licenses/`: font license.

## Architecture

- `docs/architecture.md` explains the data flow, the nowcast, and the caching.
- Navigation 3 shell (`LightSkyApp.kt`): one back stack. The tabs `homeKey` (Now), `radarKey`, `alertsKey` sit on `homeKey`, and places, day, history, settings, about, licenses and license text (`licenseKey`) are pushed on top.
- Background work (`work/`): `rainAlertWorker` every 15 min only while a rain or severe alert is on, `dailySummaryWorker` at the chosen time (`alertSettings.summaryMinute`, 05:00 to 11:00 in 30-minute steps, default 07:00) only when enabled; each time has its own unique work (`SummaryWorkName`, `KEEP`), so a new time replaces the schedule and app starts do not reset it. `ScheduleAlerts` is called from `weatherViewModel` whenever alert settings change. The widget (`ui/widget/`) refreshes after app refreshes and after each alert check, reusing cached data; Glance rows hold at most 10 children.
- Nowcast order (`nowcastRepository`): MET Norway inside lat 54–72, lon 3–32 when its radar coverage is ok; else LibreWXR point tiles (`/256/8/{lat}/{lon}/255/0_0.png`, raw grayscale, dBZ = pixel / 2 − 32, Marshall-Palmer A 200, B 1.6); else Open-Meteo `minutely_15`. Results are cached 5 minutes. Point-tile coordinates must contain a dot, or the server reads them as tile indices.
- Official alerts (`data/librewxr/Alerts.kt`): LibreWXR sends each DWD warning once per language (`/cap-feed/de/….DEU.xml` and `/cap-feed/en/….ENG.xml`, same file name otherwise) and keeps older issues of the same warning. `ParseAlerts` keeps the version in the app language (if there is none, the lowest URI, so German for DWD, whatever the feed order). Only warnings with several language copies feed the title and description translation map. Then it merges alerts with the same translated title, translated description, severity and end time, keeping the latest start (on a tie, the highest URI, so the kept URI and its notification do not change with feed order).
- The radar map uses OpenFreeMap `positron` (light) and `dark` styles (for a non-English app language, `mapStyleRepository` downloads the style and rewrites `["get","name_en"]` to prefer `name:<lang>`), LibreWXR radar tiles with color scheme 2 (`/256/{z}/{x}/{y}/2/1_1.png`, max zoom 10) and satellite tiles (`/0/0_0.png`). Zoom limits are 2 to 12 (`CameraConstraints`). The map renders into a `TextureView` (`AndroidRenderMode.Texture`), so it follows the tab slide, fade and back card; the default `SurfaceView` ignored them. A tap on the map (`radarCamera.onTap`) toggles the full map, which hides the legend, toolbars, timeline and floating bar. The map draws no MapLibre logo or attribution pill (`overlay = {}`). Its own credit line (`map_credit`) shows above the card when the map opens and fades after 5 s or on the first gesture, as the OSMF attribution guidelines allow; Settings → Data and credits lists every source, each opening its page (OpenStreetMap opens `/copyright`). The map's viewport insets follow the measured timeline card and toolbars. Radar time labels use the real clock (`HomeScreen(clock = …)`, `SampleNow` in previews), refreshed with the radar every 5 minutes; rain rates are read from `nowcast.start`. The timeline card keeps the radar card height on every layer and frame (`TimelineSizer`), so the toolbars do not move; the rain arrival pill (`RainArrival`) replaces the subtitle line and does not change the height. `StepX` copies the material3 1.5.0 stepped `Slider` thumb positions (inner steps inset by the 8 dp track corner, ends at the track ends). Temperature colors span the grid's own low to high (at least 6 °C, `TemperatureRange`), and the fill circle radius doubles with each zoom level so the rows overlap.
- Now card (`ui/MomentCard.kt`, logic in `domain/Moment.kt`): `MomentCard` opens it on rain, UV, feels-like or daylight, and four icon buttons change it. Thresholds: `LikelyRainPercent` 50, `HighUvIndex` 3, `HotFeelsLikeC` 30. The UV and feels-like charts show the next 24 hours from the current hour, because the forecast has no past hours. `Modifier.Scrub` (in `Components.kt`) reads a chart value on a tap or a horizontal drag. The card has a fixed height for every content: two title lines (three above 1.3× font scale), the readout pill and a 64 dp chart (`MomentChartHeight`), all from the type scale line heights. A one-line title gives its space to the chart. Band labels sit inside the chart on a container-colored chip and hide when they do not fit. `docs/mockups/moment-card.html` compares the old and the compact layout.
- Now: the most severe official warning shows under the temperature and opens it on Alerts (`HomeScreen` passes `openAlert`). The 24-hour strip (`StripItems`) adds a day label at midnight and sunrise and sunset marks. Day screen: swiping outside the chart changes the day, and day entries carry their date in metadata so the page slides the right way (`DaySide`).
- About (`ui/AboutScreen.kt`): the last row of Settings opens it. It uses kit's `AboutScreen`, `AboutDeveloperRow`, `LicensesScreen` and `LicenseTextScreen` inside `LightSkyTheme`; the app does not use `KitTheme`. Groups: Developer, Credits (source code, the app license, open-source licenses) and Data (Open-Meteo, LibreWXR, MET Norway, as in the README credits). Links open with `LocalUriHandler`. The license list is `ui/Licenses.kt`: one entry per library family with its version, grouped by license, and one text per license in `res/raw/license_*.txt` (the app's own is a copy of `LICENSE`).
- Air quality (`airQualityRepository`): Open-Meteo air quality API (`european_aqi`, `pm2_5`, `pm10`, `ozone`, `nitrogen_dioxide`), cached 60 minutes, loaded after the forecast on each refresh. Bands and limits are in `domain/AirQuality.kt`.
- Predictive back (`ui/BackCard.kt`): a `NavEntryDecorator` and `predictivePopTransitionSpec` on the `NavDisplay` in `HomeScreen`. Keep `entry` metadata maps stable (`remember` or top-level `val`), or the old page disappears 2 frames after release.
- Window layout: `NavigationSuiteScaffoldDefaults.navigationSuiteType` chooses. Compact width or compact height (below 480 dp, so phone landscape) gets the floating bar (`FloatingNavBar`); other windows get the `WideNavigationRail`. From 840 dp wide and 480 dp tall the Now tab shows Now and Radar side by side. `tablet-light` (1280 × 800 dp), `foldable-dark` (673 × 841 dp) and `now-landscape-light` (915 × 412 dp) mockups cover them.
- The floating bar floats over the content. Every scrolling list adds `LocalBottomBarSpace` to its bottom content padding; it is 0 dp with the rail. Selecting a tab resets the stack to `homeKey` plus that tab, so Back returns to Now.

## Rules

- Naming: PascalCase for functions, camelCase for classes.
- When a runtime dependency changes (added, removed or a new version), update `ui/Licenses.kt` and `res/raw/` from `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`. Take each license from the artifact POM (every artifact, not one per group: some AndroidX artifacts repackage BSD-licensed protobuf) or the upstream LICENSE file at the release tag. Never guess a license. Also list bundled fonts and data.
- Work split: data and background code may be delegated to helper agents; UI code (`ui/`, `res/`, mockups) is written by the lead only.
- Dates in screens come from the data (forecast time), never from the real clock.
- Strings: every UI text is in `res/values/strings.xml`, with French in `res/values-fr/`. Lint fails on a missing translation. `domain/` returns data (`nextHour`, `daySummary`), and `ui/Strings.kt` turns it into text. `localeFilters` keeps only `en` and `fr` resources, and `generateLocaleConfig` lists them for the per-app language setting.
- Colors come from `MaterialTheme.colorScheme` only. One exception: the radar intensity legend uses the LibreWXR "Universal Blue" palette (color scheme 2, read from LibreWXR `color_table.csv`), because it must match the radar tiles. The fallback schemes in `Theme.kt` were generated with material-color-utilities 0.4.0 (tonal spot, 2021 spec, hue 269): primary chroma 52, secondary 18, tertiary hue 78 chroma 46, neutral 5, neutral variant 9.
- `docs/mockups/interactive.html` is a self-contained HTML prototype of proposed UI changes (Now, Day, Radar, Alerts), not a test reference. It embeds an Allo subset (Latin, `wght` 400–800) and icons copied from `res/drawable/`. `LightSkyMockupCheck()` in the browser console runs its self-check. Its animated hero icons come from `tools/icons/hero.mjs` (`npm run hero`, see `docs/icons.md`), which also writes `ui/HeroIconData.kt` for the app; do not edit that file by hand.
- README images: `uv run tools/readme-art.py` (adapted from muzik) writes `assets/readme/{light,dark}/*.svg` with Allo outlines and the theme colors. Run it after changing their texts.
- Icons are drawn for Light Sky (see `docs/icons.md`), generated by `tools/icons/set.mjs` into `res/drawable/ic_<name>.xml`. Do not add icons from a library.
- The typeface is Allo 1.2.4 by Josh Puckett (github.com/joshpuckett/allo), the variable font `AlloVariable.ttf` bundled unmodified as `res/font/allo_variable.ttf` under the SIL Open Font License 1.1, no Reserved Font Name. SHA-256 `216d1457…3c75` matches upstream `fonts/SHA256SUMS` at tag v1.2.4. Keep `licenses/Allo-OFL.txt` with it. Axes: `opsz` 9–32 (14 text, 32 display), `wght` 100–900, `ROND` 0–100 (50 default).

## Testing

- `app/src/test/screenshots/*.png` are the reference images of `mockupScreenshotTest` and `widgetScreenshotTest`. The comparison allows a color distance of 0.02 (`SimpleImageComparator`), because GitHub's x86 runners render anti-aliasing up to 2/255 off from aarch64 Linux, where the references are recorded. After a UI change, record them again, inspect them, then run the normal checks.
- The status bar and gesture handle in the mockups come from `DeviceChrome` in the test. The app does not draw them.
- `about-{light,dark}` and `licenses-{light,dark}` were recorded on GitHub's x86 runner, not on aarch64 Linux. The Licenses image changes when the license list changes; record it again then.
- Screenshot tests run with the `en-rGB` locale so clocks render in 24 h, matching the mockups. The `now-full-fr-light`, `now-hour-fr-dark` (an hour selected, with the back-to-now button) and `alerts-full-fr-light` mockups use the `fr-rFR` locale.
- MapLibre does not render under Robolectric, so `RadarScreen` takes the map as a slot and the screenshot tests pass `SampleRadarMap`.
- `app/src/test/resources/openmeteo/*.json` are real Open-Meteo responses recorded with curl on 2026-12-07. The forecast fixture uses `forecast_days=2`; the app requests 10. Tests never call the network.
- `android preview render` needs layoutlib, which has no aarch64 Linux build. On aarch64 Linux, use the Roborazzi tests.

## Releases

- `.github/workflows/ci.yml`: `testDebugUnitTest`, `lintDebug`, `assembleDebug` on pull requests and pushes to `main`. `ci.yml` and `release.yml` check out with `submodules: recursive`; Dependabot also updates the kit submodule weekly. Uploads `app/build/reports/` and `app/build/outputs/roborazzi/` on failure.
- `.github/workflows/release.yml`: on a `v<version>` tag, `tools/release-notes.sh` checks that `versionName` matches and takes the notes from the `CHANGELOG.md` section. Then it tests, builds a signed release APK, checks it with `apksigner`, fails if the signer certificate SHA-256 differs from `CERT_SHA256`, and publishes `light-sky-<version>.apk` and `SHA256SUMS.txt`. `0.x` and `-` versions are pre-releases. Repository secrets: `LIGHTSKY_KEYSTORE_BASE64`, `LIGHTSKY_KEYSTORE_PASSWORD`, `LIGHTSKY_KEY_ALIAS`, `LIGHTSKY_KEY_PASSWORD`.
- The release build uses R8 with no extra keep rules. The APK has no ABI splits; add them only above 60 MB.
- `.github/dependabot.yml`: weekly grouped updates for Gradle, GitHub Actions, and npm in `site/`.

## Website

- `site/`: Next.js 16 static export, made from the `android-site` skill template. All page text is in `site/app/config.ts`; the page, CSS and scripts come from the template. `site/README.md` has the commands and layout. The 18 color roles in `site/app/globals.css` are copied from `LightColors` and `DarkColors` in `ui/theme/Theme.kt`. Feature icons are outlined Material Symbols Rounded paths (`rainy`, `radar`, `notifications_active`, `stacked_line_chart`, `history`, `location_on`), as the template requires; the app's own icon rule covers `res/drawable/` only. `ogImage` is `light-sky-og.png`. Typeface: Google Sans Flex (`site/app/fonts/OFL.txt`).
- Node 24 or later. In `site/`: `npm ci`, `npm test` (config, contrast, springs, release picking), `GITHUB_TOKEN=$(gh auth token) PAGES_BASE_PATH=/light-sky npm run build` (writes `out/`; `next build` also type-checks). Keep TypeScript on 6.x: TypeScript 7 has no JavaScript API for the Next.js type check, so Dependabot ignores its major updates. `prebuild` copies `assets/icon.svg` to `public/logo.svg`. If a local build links an old release, delete `site/.next/cache/fetch-cache`.
- Base path `/light-sky`, URL `https://kacigaya.github.io/light-sky/`. The download card and the closing panel link the newest non-draft release's APK, and read the GitHub releases API again in the browser. The build fails if that release has no single APK.
- Phone screenshot: `site/public/screen.webp` is `app/src/test/screenshots/now-light.png` and `site/public/screen-dark.webp` is `now-dark.png`, each scaled to 564 px wide (`ffmpeg -i … -vf "scale=564:-2:flags=lanczos" -c:v libwebp -quality 82`). The page shows the dark one through `<picture>` when the system theme is dark. Make them again after those images change, and update `screen` in `config.ts`.
- Social card: `uv run tools/readme-art.py` writes `assets/og.svg`. Convert it with `@resvg/resvg-js` 2.6.2 to `site/public/light-sky-og.png` (1200 × 630).
- `.github/workflows/pages.yml` deploys on a push to `main` that changes `site/`, `assets/icon.svg` or the workflow, after a successful `Release` workflow, on a release event (through the `redeploy` job), and on a manual run. Pages source is "GitHub Actions".
