# Security

## Supported versions

Light Sky is in pre-release (`0.x`). Only the newest release gets fixes. Update to the [newest release](https://github.com/kacigaya/light-sky/releases) before you report a problem.

## Report a vulnerability

1. Do not put the details of a vulnerability in a public issue.
2. Open a [private vulnerability report](https://github.com/kacigaya/light-sky/security/advisories/new) on GitHub.

Include the app version, the Android version, the steps to reproduce, and the effect.

## Scope

- The Light Sky app and its release APKs.
- The workflows in `.github/workflows/`.
- The website in `site/`.

The weather and map services (Open-Meteo, LibreWXR, MET Norway, OpenFreeMap) are not part of this project. Report their problems to them.

## Verify a download

Each release has a `SHA256SUMS.txt` file. Compare it with the checksum of your APK: `sha256sum -c --ignore-missing SHA256SUMS.txt`.
