# Privacy

This page lists what Light Sky keeps on your phone and what it sends to each service.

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
| [GitHub](https://github.com/kacigaya/light-sky/releases) | Check for a new version of the app when you open it, about once a day, and the download if you accept it | Nothing about you or your places |

Every request carries the User-Agent `LightSky/<version> (Android; open source)`, with no personal data.

