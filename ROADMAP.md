# Roadmap

Light Sky is a free, open-source, privacy-focused Android weather app inspired by Dark Sky. It talks only to free,
public, keyless APIs: [Open-Meteo](https://open-meteo.com), [LibreWXR](https://github.com/JoshuaKimsey/LibreWXR)
(`api.librewxr.net`), [MET Norway](https://api.met.no) and [OpenFreeMap](https://openfreemap.org). No backend, no
accounts, no advertisements, no telemetry.

Status: ✅ done · 🚧 in progress · ⏳ planned

## Principles

- **Privacy.** Coordinates go only to the weather APIs, rounded to 3 decimals (about 100 m). Device location stays on the device. The User-Agent names the app only.
- **Battery and data.** One forecast request per refresh and one air quality request per hour, HTTP caching, a disk copy of the last forecast, background work only for enabled alerts and widgets.
- **Material 3 Expressive.** Faithful to the screenshot references in `app/src/test/screenshots/`. Dynamic color, light and dark themes, 200% text, TalkBack.

## Data sources

| Need | Source | Notes |
|---|---|---|
| Forecast: current, 15-minutely, hourly, daily | Open-Meteo `/v1/forecast` | Best model per location |
| Place search | Open-Meteo geocoding | Name search only; no reverse geocoding |
| Minute nowcast (Nordics) | MET Norway `nowcast/2.0` | Radar, 5-minute steps |
| Minute nowcast (elsewhere) | LibreWXR point tiles | Radar and 60-minute radar nowcast frames, sampled at the location |
| Nowcast fallback | Open-Meteo `minutely_15` | Where radar is missing |
| Radar and satellite map | LibreWXR tiles over OpenFreeMap vector style | MapLibre |
| Severe weather alerts | LibreWXR `/v2/alerts` | WMO CAP and US NWS |
| Historical weather | Open-Meteo archive API | ERA5 |
| Forecast uncertainty | Open-Meteo ensemble API | Ensemble spread |
| Air quality | Open-Meteo air quality API | European AQI, PM2.5, PM10, ozone, nitrogen dioxide (CAMS) |

## Milestones

### M0 Mockups ✅
- Now, Radar and Alerts screens on sample data, screenshot tests in light, dark and 200% text.

### M1 Typography and icons ✅
- Allo variable font (OFL 1.1, verified), optical size per role, emphasized styles.
- Own icon set (outline + tint), see `docs/icons.md`.

### M2 Forecast data ✅ (P0)
- HTTP client: HttpURLConnection, response cache, generic User-Agent, timeouts.
- Open-Meteo forecast client and parser, domain model, unit tests on recorded responses.
- Forecast repository: memory and disk cache with freshness windows, offline fallback.
- Settings store (DataStore): units, theme, dynamic color, saved places, alert options.
- Device location: platform `LocationManager`, coarse, last known first.

### M3 Now screen on live data ✅ (P0)
- Navigation 3 shell: Now, Radar, Alerts tabs; place search, day detail and settings destinations.
- Loading, error and offline states; pull to refresh.
- Day detail with hourly temperature and rain chance; settings for units, theme and dynamic color.
- Place search with Open-Meteo geocoding; saved places.

### M4 Precipitation nowcasting ✅ (P0)
- LibreWXR point sampling: past and nowcast frames at the location, dBZ to mm/h (Marshall-Palmer).
- MET Norway nowcast inside its coverage area.
- Merge to a 61-minute series with source attribution; Open-Meteo fallback.

### M5 Animated radar ✅ (P0)
- MapLibre map with the OpenFreeMap style in light and dark. Place names in the app language (`name:<lang>`, then English).
- LibreWXR radar frames (past and nowcast) and satellite layer, timeline, play and pause.
- Temperature layer from a 7 × 7 Open-Meteo grid snapped to 0.25° (the request never contains the exact location).
- Radar frames and grid load when the Radar tab opens, then every 5 minutes while it stays visible; only the current and next frame layers are live.

### M6 Rain and weather alerts ✅ (P1)
- Background check with WorkManager, only while alerts are on; network constraint.
- Rain starting and stopping notifications from the nowcast; sensitivity levels; snooze.
- Severe weather from LibreWXR alerts; daily summary notification.

### M7 Forecast uncertainty ✅ (P1)
- Open-Meteo ensemble: temperature range and precipitation chance from members.
- Confidence band on the day detail screen.

### M8 Historical weather ✅ (P2)
- Open-Meteo archive: any past date; same day in past years; "warmer than usual" comparison.

### M9 Widgets ✅ (P1)
- One responsive Glance widget: current conditions at 2 × 2, plus next-hour summary and rain bars when wider.
- Updates shared with the alert worker; no extra requests.

### M10 Quality ✅ (P1)
- Settings screen: units, theme, dynamic color, data credits.
- Accessibility: every clickable element labelled (tested), graphs and map described, 200% text screenshots.
- R8 release build (44 MB), checked on the emulator.
- Battery and data: refresh on open and resume only, lazy radar (5-minute refresh while visible), cached nowcast and forecast, constrained background work.
- Background alerts use the last foreground location instead of background location access.
- Documentation: README, `docs/architecture.md`, `docs/icons.md`.

### M11 Next ⏳
- Translations: UI strings in resources, French first, per-app language on Android 13+. (P1) ✅
- Release pipeline: CI checks, signed GitHub releases from `v*` tags. (P2) ✅
- Adaptive layout for tablets and foldables: `WideNavigationRail` from 600 dp, two-pane Now and Radar from 840 dp. (P2) ✅
- Baseline profile for startup and first radar frame: cold start about 7% faster on the emulator. (P2) ✅
- A LICENSE for the code: GPL-3.0-or-later. ✅
- Predictive back: the page shrinks to a card over the previous page, like Android Settings. (P2) ✅
- Floating bottom navbar (`HorizontalFloatingToolbar`) in `NavigationSuiteScaffold`, Now/Radar/Alerts in the Nav3 back stack, tab-direction page slides. (P2) ✅
- Loading skeletons on Now, Radar, Alerts, past weather and place search, with `*-loading-*` mockups. (P2) ✅
- About screen from kit: developer, credits, weather data credits and every open-source license, opened from Settings. The app icon and a What's new button at the top; the licenses have a search field and open in place. (P2) ✅
- Haptic feedback: ticks on chart scrub, radar frames and selections, toggle feedback on switches and expanding cards, a confirm on snooze, place removal, past weather and refresh; no vibration on playback or on a re-tap. (P2) ✅
- Day chart picker with icons: below 400 dp the selected metric shows its icon and label, the others their icon only (`docs/mockups/day-metric-icons.html`). (P2) ✅

### M12 Interface update ✅ (P1)
- Now: a card for the moment (rain in the next hour, next rain in 48 hours, UV, feels-like, daylight) with charts you can scrub; hour details in the tiles; an air quality tile; an animated condition icon.
- Day: day chips, one hourly chart with a model range overlay, usual range bars.
- Radar: vertical layer toolbar, legend on top, rain at your location over the timeline, a Now button.
- Alerts: snooze state with undo, warnings that open, alert levels with icons, recent alerts by day.
- An earlier version of `docs/mockups/interactive.html` is the prototype these changes came from.
- Place sheet: the place name on Now opens a sheet with your places and a button to search; the search icon still opens the Places screen.

### M13 Interface update 2 ✅ (P2)
`docs/mockups/interactive.html` is the prototype these changes came from.
- Now: an official warning under the temperature, a compact header on scroll, a 24-hour strip with a day label and sun times, a wind direction dial. The header fades in place and the strip stops without stretching at either end.
- Day: a chart metric (temperature, wind, UV), swipe between days, tiles with the hour of each peak and one Daylight tile, a confidence meter.
- Radar: a rain arrival chip, the forecast part marked on the timeline, a full map on tap, legend values.
- Alerts: a card when notifications are blocked, an all-clear card, recent alerts above the switches, a time for the daily summary.
- Radar map in a `TextureView`, so the Now to Radar slide no longer shows the map ahead of the page.

### M14 Ideas from other weather apps ✅ (P2)
`docs/mockups/ideas.html` is the prototype these changes came from.
- Now: swipe between places with page dots, a line that compares the temperature with yesterday (`past_hours=24`).
- Tiles: "Good time outside" for walk, run or ride (best window in the next 24 hours, scrub for the reason), moon phase computed on the device, pollen from the air quality request (Europe only), and a tile editor to order and hide tiles.
- Next 7 days: a List or Hourly view; the hourly chart shows temperature, rain chance, nights and warnings (`forecast_hours=168`). The list marks the temperature now on today's bar.
- Places: each saved place shows its next 5 days; a day opens that place's Day screen. One forecast request per place, only while the screen is open.
- Alerts: condition alerts for cold, high UV and strong wind with a limit each, checked by the daily worker once a day.

### M15 Depth ✅ (P2)
The Today view of `docs/mockups/living-sky.html` shows the prototype these changes came from.
- Page tones: the page is darker than the cards, so the cards come forward.
- Now: a layered sky for the current condition behind the temperature, with small movement on scroll, place swipe and tilt; the forecast is a sheet that slides over it. The sky caches cloud edges and shadows, and the sheet reuses its rounded edge and shadow until the corners flatten.
- The picked hour lifts 4 dp; the Now card label follows its point on the chart.
- "Good time outside" has one short line, and List and Hourly are icons.
- Page titles are bold.
- The floating bar from muzik: brighter, with a fade behind it. It shrinks to the current tab on scroll down. The icons and labels fade without separate offscreen buffers.
- A day opens from its row and returns to it, and the page steps back behind the place and tile sheets.

### M16 Updates inside the app ✅ (P2)
- The app looks for a new GitHub release about once a day with kit's `kit-update`, shows the release notes, downloads the APK for the phone's CPU type, checks it and opens the Android installer. Settings has a row to check now.

### M17 kit 0.5.0 ✅ (P2)
- Light and dark fade with kit's `KitTheme`, without recreating the activity, and the fallback colors have medium and high contrast versions.
- Settings, the search in Places, pull to refresh, the error page, the notifications message and the loading screens use kit's components. Settings has a language row.

### M18 Living sky ✅ (P2)
`docs/mockups/living-sky.html` is the prototype these changes came from.
- Now: a realistic sky for the current weather, drawn on the device from the forecast. Clouds move with the wind, the sun and moon follow the place and the time, rain runs down the glass.
- The next 24 hours sit on the sky. Drag them, or press play, and the light, the weather and the temperature follow. The warning sits under the temperature.
- Tiles with pictures: grass bends with the wind, haze hides the hills, drops show the humidity, and the moon has tonight's phase.
- Day, Places and Alerts use the same sky. More space, and one corner size for the cards on these screens.
- The sky draws on its own thread, lowers its quality on slow phones, and falls back to a still sky.
- Pages build over several frames, and the lists prepare the next rows while the app is idle, so tabs and days open without a long frame.
