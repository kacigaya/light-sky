# Changelog

## 1.4.0 (2026-12-29)

- Now has a realistic sky for the current weather, the place and the time, with moving clouds, sun, moon, stars, rain, snow and lightning. Your phone draws it from the forecast, with no extra network requests.
- The next 24 hours sit on the sky. Drag them or press Play, and the light, the weather and the temperature follow.
- The official warning on Now moved up onto the sky, under the temperature.
- The tiles have pictures: grass bends with the wind, drops show the humidity, haze hides the hills, and the moon has its real phase.
- Day, Places and Alerts use the same sky and have more space.
- Now, days and Alerts open more smoothly.
- The sky is a still picture in battery saver, with animations off, and on phones with slow graphics.
- Settings: Dynamic color has its own icon, so it no longer looks like the Light theme.

## 1.3.0 (2026-12-27)

- A change between light and dark now fades, also in the sky on Now. The app no longer restarts its screen for it. The change is instant while animations are off.
- Now has fewer long pauses when you scroll, because the app draws the sky and the forecast sheet with less work. The 24-hour strip stops at each end and no longer stretches.
- Settings has a new layout with groups for units and appearance, and icons for the System, Light and Dark themes. On Android 13 or later, a new row opens the language setting of the app.
- With dynamic color off, the colors now follow the contrast setting of Android 14 or later. The text on the Now sky stays readable at high contrast.
- Places: a button clears the search.
- When Now cannot load, you can pull to try again, and the message scrolls on small screens.
- Switches show a check or a cross.

## 1.2.0 (2026-12-27)

- The app now looks for a new version when you open it, about once a day. It shows the release notes, downloads the APK for your phone after you accept, checks it and opens the Android installer. To check at any time, use the new row in Settings.
- To install updates, the app has a new permission, and Android asks you to allow it the first time. The check contacts GitHub and sends nothing about you or your places.
- Now: a sky for the current weather sits behind the temperature, and the forecast slides over it. The clouds move a little when you scroll, change the place or tilt the phone, but not if animations are off.
- The page is now darker than its cards in both themes, and page titles are bold.
- The navigation bar shrinks to the current tab when you scroll down, except with TalkBack.
- A day now opens from its row and closes back into it.
- "Good time outside" is shorter, and the List and Hourly buttons for the next 7 days are icons.

## 1.1.0 (2026-12-26)

- About: a new look with the app icon, and a "What's new" button that opens the notes of your version.
- Licenses: search by component or license name. Tap a component to see what its license allows, and open the full text from there.
- The Light theme should now stay light on a phone in dark mode with "Expanded dark theme" (Android 16 or later).
- On Android 12 or later, the start screen now follows the theme you choose in the app.

## 1.0.1 (2026-12-23)

- Much smaller download: about 10 MB with the APK for your phone's CPU type, or 25 MB with the universal APK. It was 50 MB.
- The status bar and navigation bar icons now follow the theme you choose in the app, not the phone theme.
- "Good time outside" and the "Next rain" chart: a tap now selects the bar under your finger. Near the edges it could select the hour next to it.
- "Good time outside": each time label now starts at its bar, and a line under the bars marks the best time.
- Tablets: the corners of the radar pane now match the timeline card inside it.

## 1.0.0 (2026-12-20)

- Now: swipe left or right to change the place. Dots under the place name show which place is open.
- Now: a line under the temperature compares it with the same hour yesterday.
- New tiles: "Good time outside" rates the next 24 hours for a walk, a run or a ride and names the best time. Moon shows the phase and the next full or new moon. Pollen shows the level and the main type (Europe only).
- Edit tiles: drag the tiles into your order, or turn off the ones you do not need.
- Next 7 days: switch between the list and one hourly chart with temperature, rain chance, nights and warnings. The list marks the temperature now. Day has hourly charts for more days.
- Places: every saved place shows its next 5 days. Tap a day to open it.
- Alerts: a morning notification for cold, high UV or strong wind, with your own limit for each.
- The alerts badge on the navigation bar is no longer cut off.

## 0.10.1 (2026-12-20)

- Smoother animations: opening the air quality card, switching tabs and zooming the radar do less work on each frame.
- Coming back to the app no longer restarts an update that is already running, and the app and widget no longer download the same rain forecast twice.
- License texts open without a pause, and settings changes and alert scheduling no longer run on the main thread.

## 0.10.0 (2026-12-20)

- Now opens faster: the last forecast shows at once while the app gets new data, and alerts and air quality load at the same time as the forecast.
- History shows the past day sooner, before the 30-year average arrives. Day loads its extra data in parallel.
- The animated weather icon on Now uses about a quarter less main-thread work, and scrubbing the Day chart is smoother.
- Day: on narrow phones, the chart picker shows an icon for each metric and the label only for the selected one.

## 0.9.0 (2026-12-19)

- The phone now gives a light vibration when you choose an hour, a day or a radar layer, scrub a chart or the radar timeline, turn a switch on or off, open a card, snooze an alert or remove a place. It follows your system touch feedback setting.

## 0.8.0 (2026-12-18)

- Now: the card at the top is smaller and keeps the same height, so the page no longer moves when you change its view. Its chart uses the free space.
- Now: when you select an hour, a round button takes you back to now, so the "Next 24 hours" title stays on one line. The hour strip keeps its height when a new day starts.
- About and licenses: the last row is no longer hidden behind the navigation bar.

## 0.7.0 (2026-12-15)

- New About screen, opened from the last row of Settings: the developer, the source code, the data sources and the license of every open-source library the app uses.

## 0.6.0 (2026-12-14)

- Now: an official warning shows under the temperature; tap it to read it on Alerts. When you scroll, the temperature stays in the top bar. The hour strip says when a new day starts and shows sunrise and sunset. The wind tile has a direction arrow.
- Day: the chart can show temperature, wind or UV. Swipe left or right to change the day. Tiles say when the rain, wind and UV peak, and one Daylight tile shows the day length.
- Radar: on the current frame, a button says when rain reaches you. Stripes and a tag mark forecast frames. Tap the map to hide the controls. Tap the legend to read the rain rates.
- Alerts: a card shows when notifications are blocked, and another when all is clear. Recent alerts come first. Choose the time of the daily summary.
- The slide between Now and Radar no longer shows the map ahead of the page.

## 0.5.2 (2026-12-11)

- Tapping the city search field now opens the keyboard.

## 0.5.1 (2026-12-09)

- Radar: the card and the map buttons no longer move when you change layers. The rain bars and the Now button line up with the timeline.
- Radar times use the real clock, so an old frame no longer says "Now". The radar refreshes every 5 minutes while you look at it.
- Temperature layer: readable in dark theme, with your temperature and the local low and high in the card.
- Map place names are in the app language. Zoom stops before the map edge shows.
- The map credits show briefly when the map opens, and Settings lists every source with a link.

## 0.5.0 (2026-12-09)

- The Now card shows what matters at the moment: rain in the next hour, the next rain in 48 hours, UV, feels-like or daylight. Four buttons change it. Tap or drag a chart to read a value.
- Tap an hour on Now to see its wind, humidity, UV and visibility.
- New air quality tile on Now, with the European index and four pollutants, from Open-Meteo.
- Tap the place name on Now to switch between your places.
- The weather icon on Now, Day and Past weather is larger and animated.
- Day: switch days with chips, show the model range on the hourly chart, and compare the day with the usual range.
- Radar: the layer buttons sit on the right, in reach of the thumb. A Now button returns to the current frame, and bars show when rain reaches you.
- Alerts: undo a snooze, open a warning to read all of it, and pick the alert level with drop icons. Recent alerts are grouped by day.

## 0.4.0 (2026-12-08)

- While data loads, Now, Radar, Alerts, Past weather and place search show gray placeholders in the shape of the content. Radar no longer says "Radar unavailable" before the request is done.
- Each official weather warning shows once, in the app language. German warnings came up to three times, in German and English.
- The "Now" hour shows the current temperature, the same as the large temperature above it.

## 0.3.0 (2026-12-08)

- A floating tab bar on phones. Pages slide in from the side of the tab you pick, and Back from Radar or Alerts returns to Now.
- Back swipe shrinks the page to a card over the previous page, like Android Settings.
- Phones in landscape now use the floating tab bar instead of the side rail.

## 0.2.0 (2026-12-08)

- Tablets and foldables: a navigation rail, and Now and Radar side by side on wide screens.
- Faster cold start with a baseline profile.
- French translation. On Android 13 and later, pick the app language in system settings.

## 0.1.0 (2026-12-07)

First alpha.

- Forecasts for your location and saved places: now, 24 hours, 10 days, and a day view.
- Minute-by-minute rain for the next hour from radar nowcasts (MET Norway, LibreWXR, Open-Meteo).
- Animated radar with past and nowcast frames, satellite clouds, and a temperature map.
- Rain start and stop alerts, severe weather warnings, and a daily summary.
- Forecast confidence from 40 model runs, 30-year normals, and past weather since 1940.
- Home screen widget, units, dynamic color, and light and dark themes.
- Keyless public APIs only. No account, ads, or telemetry.
