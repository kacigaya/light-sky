# Contributing

Thank you for your help with Light Sky. `AGENTS.md` has the project rules, and `docs/architecture.md` explains the code.

## Setup

1. Install JDK 21 and the Android SDK. The Gradle wrapper and `gradle/libs.versions.toml` set all other versions.
2. Install the SDK platform `android-37.2` and build-tools `36.0.0`.
3. Clone with `git clone --recursive`, because kit is a submodule in `kit/`. In an existing clone, run `git submodule update --init`.
4. Set `sdk.dir` in `local.properties`, and copy the file into `kit/`. This file is not committed. In a git worktree, set `ANDROID_HOME` instead.
5. For the website, install Node 24 or later. `site/README.md` has the commands.

## Make a change

1. Create a branch from `main`.
2. Keep each pull request to one topic.
3. Use Conventional Commits, for example `fix(radar): keep the slider steady`.
4. Put every UI text in `res/values/strings.xml` and the French text in `res/values-fr/strings.xml`.

## Verify

Run the same checks as CI:

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The screenshot tests compare each screen with its reference image. If you change the UI on purpose, record the images again, look at each changed image, and explain the change in the pull request:

```sh
./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true
```

Never record images again only to make a failed test pass.

## Host notes

### aarch64 Linux

- The SDK `aapt2` is an x86-64 binary. Point `android.aapt2FromMavenOverride` in `~/.gradle/gradle.properties` to a native arm64 `aapt2`.
- The SDK `platform-tools/adb` is an x86-64 binary, so `./gradlew :app:installDebug` and `:app:generateBaselineProfile` fail with "Could not create ADB Bridge". Install with a native `adb` instead: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- `android preview render` does not work, because layoutlib has no aarch64 Linux build. Use the Roborazzi tests.
- The screenshot references are recorded on aarch64 Linux. GitHub's x86 runners render anti-aliasing up to 2/255 off, so the comparison allows a color distance of 0.02.

### Baseline profile without the Gradle ADB bridge

1. `./gradlew :app:assembleNonMinifiedRelease :baselineprofile:assembleNonMinifiedRelease`
2. `adb install -r` both APKs from `app/build/outputs/apk/nonMinifiedRelease/` and `baselineprofile/build/outputs/apk/nonMinifiedRelease/`.
3. `adb shell am instrument -w -e class app.lightsky.baselineprofile.baselineProfileGenerator app.lightsky.baselineprofile/androidx.test.runner.AndroidJUnitRunner`
4. Pull `/storage/emulated/0/Android/media/app.lightsky.baselineprofile/baselineProfileGenerator_Generate-startup-prof.txt` to `app/src/release/generated/baselineProfiles/startup-prof.txt` and to `baseline-prof.txt`. Benchmark 1.5.0 writes only the startup file.

### Emulators

- An emulator without a location fix works: the baseline profile journey picks Berlin through place search.
- Macrobenchmark trace metrics (startup, frame timing) can read no data on an emulator. Measure cold start with `adb shell am start -W` after `adb shell cmd package compile -f -m speed-profile app.lightsky`.
- An emulator that renders on the CPU (SwiftShader) is too slow to judge animation. The MapLibre radar can pan at about 2 fps there. A smaller display (`wm size 720x1600`, `wm density 280`) helps, but judge smoothness on a real device.
- The in-app predictive back animation shows only with gesture navigation and the back animation setting on:

  ```sh
  adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural
  adb shell settings put global enable_back_animation 1
  ```

  After the check, enable `com.android.internal.systemui.navbar.threebutton` again and set `enable_back_animation` back to `0`.
- After a change to R8 or to dependencies, install the release build on a device. Check place search, the forecast, the nowcast, and the MapLibre radar, and look for crash logs.
