# Icons

## Origin

Drawn for Light Sky; no icon library. The style is "outline + tint", chosen on 2026-12-07 from three candidates (rounded outline, outline + tint, soft solid). It takes its weight and roundness from the UI: Allo at ROND 50 with 14 sp / 500 labels gives strokes of about 2 px at 24 dp. The fully rounded Material 3 Expressive containers set round caps and joins. The tonal surfaces set a body filled at 35 % of the line color.

## Rules

- Canvas 24 × 24, one unit = 1 dp. Live area 2–22: centerlines inside 3–21, outer ink edge inside 2–22.
- Stroke 2, round caps and joins, every line the same width. Strokes are outlined to fills, so the drawables carry fills only.
- Tone: the closed body of the object (cloud, lens, bell, canopy, dial face) is filled with the line color at opacity 0.35. Tone never overlaps ink (`tone − ink`). Open icons (arrows, plus, check, chevron, wind, snowflake) have no tone.
- Minimum gap 1.5 between separate pieces. A front shape hides what is behind it with a gap of 1.5 beyond its outer edge (`shield`).
- Small solid marks (dots of drizzle, sleet, warning, info) have a radius of 0.62 × stroke.
- Signature: the cloud. One keyshape (pill 17 × 7, r 3.5, plus circles r 5 at (1, −2.5) and r 3.5 at (−4.5, −1) around its center) is reused at scale 1 (cloud), 0.86 (with precipitation, center (12, 10)) and 0.74 (behind the sun or moon, center (14, 15.2)).
- Sun: disc r 4.2 and eight rays from r 7 to r 8.7. Moon: circle minus a circle offset by 0.62 r at 0.8 r.
- Colour: `#FF000000` in the drawables. Compose `Icon` tints them, and the 0.35 alpha stays.

## Sizes

| Display size | Canvas | Stroke | Gap | Icons |
|---|---|---|---|---|
| 24 dp (also 18 and 20 dp inline) | 24 | 2 | 1.5 | all |
| 48 dp (the error state) | 48 | 3 | 2.5 | `ic_cloud_large` only |
| 104 to 120 dp (hero condition on Now, Day and Past weather, without a container) | 120 | 6 | 4.5 | weather conditions only, `tools/icons/hero.mjs` |

The large drawing reuses the 24-unit geometry scaled by 2, with a relatively thinner stroke and wider gaps. The other 48-unit condition drawings were removed on 2026-12-09, when the hero drawings replaced the condition badge.

## Pipeline

`tools/icons/set.mjs` draws every icon with paper.js and paperjs-offset. Each icon is a function in 24-unit coordinates that returns `{ ink, tone }`. `Render` sets the stroke and gap for the size, scales the result and writes SVGs plus Android vector drawables.

```sh
cd tools/icons && npm install && npm run build
```

`npm run build` overwrites `app/src/main/res/drawable/ic_<name>.xml` for every icon it knows.

## Hero drawings

`npm run hero` writes `build/hero.json`, static SVGs in `build/hero/` and `app/src/main/kotlin/app/lightsky/ui/HeroIconData.kt`. `ui/HeroIcon.kt` draws and animates the parts (`HeroMotion`); `docs/mockups/interactive.html` embeds the JSON. The user asked on 2026-12-08 for a bigger, animated hero icon without the `MaterialShapes` container.

- Same 24-unit geometry at scale 5. An icon is a list of parts, so that parts move separately. A part has classes `c`, ink `i`, tone `t`, halo `h`, transform origin `o` and animation delay `d` (seconds).
- Halo: a front part carries its body grown by stroke / 2 + gap, painted in the surface colour. It replaces the static `shield` cut, so the gap stays right while parts move. It needs a known background colour.
- Colour per part, from the colour scheme: sky (cloud, fog lines) `onSurfaceVariant`; sun (sun, moon, stars, bolt) `tertiary`; water (rain, drizzle, sleet, snow) `primary`.
- Added detail: `cloud` has a second cloud at scale 0.56, centre (16.2, 9.4), behind the front one at scale 0.9, centre (10.6, 15.2). `moon` has two stars (marks of radius 0.62 × stroke) at (15.4, 7) and (19.4, 9.8), inside the hollow of the crescent. The rays of `sun_cloud` are turned 22.5°, so no ray is half hidden at rest.
- In the app the motion is still when the system animator scale is 0, and in tests.
- Motion, in 120-unit coordinates: sun rays turn once in 40 s and the snowflake in 30 s; the moon rocks ±5° in 7 s; clouds and fog lines move ±3 in 5 to 8 s; rain lines fall along their slant (from (3, −8) to (−3, 9)) in 1.4 s, heavy rain in 0.9 s, drizzle dots fall 14 in 1.8 s, each staggered; stars fade to 0.25 and shrink to 0.6 in 3 s; the bolt tone flashes to full once every 4 s. Reduced motion stops all of it.
- A cloud with precipitation does not drift, because the drops must stay under it.

## App icon

"Next hour": the cloud keyshape over five rain-graph bars, chosen on 2026-12-07 from four candidates (sun and cloud, next hour, first light, rain then sun). It shows the feature that sets the app apart, and it stays readable at 32 px and as a themed icon.

- `tools/icons/launcher.mjs` draws it (`npm run launcher`) and writes `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `assets/icon.svg` (the README tile) and `ic_light_sky.xml`, the monochrome glyph on a 54 canvas for the About screen.
- Adaptive icon canvas 108, glyph scaled so its longer side is 46 (inside the 66 safe zone), centred on (54, 54).
- Drawn in the 24-unit geometry with stroke 2.2: cloud keyshape at scale 0.92, centre (12, 8.2); bars at x = 5.2 + 3.4 n from the baseline y = 22, heights 0.2, 2.6, 4.8, 3.2, 1.
- Colours are fixed, not themed: background `#315BB1` (`@color/launcher_background`), ink white, cloud body white at 0.35, tallest bar `#FABB50`. The monochrome layer uses the same paths in one colour.

## Decisions

- The snowflake is a single large flake without a cloud. A cloud with flakes was too dense at 24 dp, and dots read as drizzle. The branches fork outward (±50°) at r 6.2, so adjacent arms keep a 2.6 gap.
- Sunrise and sunset are the same half sun on a horizon. Only the chevron at the top differs: up for sunrise, down for sunset. They have no rays at 90°, to make room for the chevron.
- The radar is two open rings with a gap at the top right, where the beam passes. Its tone is the sector the rings cover, not the full disc.
- The UV index uses the sun icon, and humidity uses the droplet. Neither has a letter or percent sign, because text inside icons does not scale or translate.
- Marks inside a tinted body (warning, info, thermometer, the rib of the leaf) sit directly on the tone, without a halo cut around them.
- The rain alert levels use one, two and three small drops (`drops_1` to `drops_3`, added 2026-12-08). A small drop is the droplet keyshape at scale 0.46, placed by its tip: (12, 7.6); (7.4, 9.8) and (16.6, 5.8); (12, 3), (7.4, 12.8) and (16.6, 12.8). The drizzle, rain and heavy rain icons were dropped for this, because their three clouds look alike at 20 dp.
- The radar layer buttons use the umbrella for rain, not the rain cloud, so that Rain and Clouds are not both clouds. The umbrella already means rain in the Now card and in Alerts.
- Air quality uses the leaf (added 2026-12-08, for the air quality tile). A gust with particles read as wind with drizzle, and a ring with dots showed no object, so both were dropped.

## Neighbors

Render new icons beside `cloud`, `rain`, `bell` and `radar`.
