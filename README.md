<img src="assets/icon.svg" width="64" height="64" alt="">

# light-sky

Mockups of an Android weather app with minute-by-minute rain forecasts, built in Jetpack Compose with Material 3 Expressive. All screens use sample data.

| Now | Radar | Alerts |
|---|---|---|
| <img src="mockups/now-light.png" width="240" alt="Now screen, light theme"> | <img src="mockups/radar-light.png" width="240" alt="Radar screen, light theme"> | <img src="mockups/alerts-light.png" width="240" alt="Alerts screen, light theme"> |
| <img src="mockups/now-dark.png" width="240" alt="Now screen, dark theme"> | <img src="mockups/radar-dark.png" width="240" alt="Radar screen, dark theme"> | <img src="mockups/alerts-dark.png" width="240" alt="Alerts screen, dark theme"> |

## Build

Needs JDK 21 and the Android SDK (platform `android-37.2`).

```sh
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true
```

The last command writes the images in `mockups/` again.

## Licenses

Google Sans Flex: SIL Open Font License 1.1 (`licenses/GoogleSansFlex-OFL.txt`). Material Symbols: Apache License 2.0.
