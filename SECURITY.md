# Security

## Supported versions

Light Sky is in pre-release (`0.x`). Only the newest release gets fixes. Update to the [newest release](https://github.com/kacigaya/light-sky/releases) before you report a problem.

## Report a vulnerability

1. Do not put the details of a vulnerability in a public issue.
2. Open an [issue](https://github.com/kacigaya/light-sky/issues/new) that asks for a private contact. Write only that you found a security problem.
3. Send the details through the private contact that you get.

Include the app version, the Android version, the steps to reproduce, and the effect.

## Scope

- The Light Sky app and its release APKs.
- The workflows in `.github/workflows/`.
- The website in `site/`.

The weather and map services (Open-Meteo, LibreWXR, MET Norway, OpenFreeMap) are not part of this project. Report their problems to them.

## Verify a download

Each release has a `SHA256SUMS.txt` file. Compare it with the checksum of your APK: `sha256sum -c SHA256SUMS.txt`.
