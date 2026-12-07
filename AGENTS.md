# light-sky

Android weather app mockups in Jetpack Compose with Material 3 Expressive. All data is sample data in `app/src/main/kotlin/app/lightsky/data/Weather.kt`. No network, location, or notification code exists yet.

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
```

## Rules

- `mockups/*.png` are the reference images of `mockupScreenshotTest`. After a UI change, record them again, inspect them, then run the normal checks.
- The status bar and gesture handle in the mockups come from `DeviceChrome` in the test. The app does not draw them.
- Naming: PascalCase for functions, camelCase for classes.
- Colors come from `MaterialTheme.colorScheme` only. The fallback schemes in `Theme.kt` were generated with material-color-utilities 0.4.0 (tonal spot, 2021 spec, hue 269): primary chroma 52, secondary 18, tertiary hue 78 chroma 46, neutral 5, neutral variant 9.
- Icons are Material Symbols Rounded, filled (`<name>_fill1_24px.xml` in google/material-design-icons, without the `android:tint` attribute), as `res/drawable/ic_<name>.xml`.
- The typeface is Allo 1.2.4 by Josh Puckett (github.com/joshpuckett/allo), the variable font `AlloVariable.ttf` bundled unmodified as `res/font/allo_variable.ttf` under the SIL Open Font License 1.1, no Reserved Font Name. SHA-256 `216d1457…3c75` matches upstream `fonts/SHA256SUMS` at tag v1.2.4. Keep `licenses/Allo-OFL.txt` with it. Axes: `opsz` 9–32 (14 text, 32 display), `wght` 100–900, `ROND` 0–100 (50 default).
