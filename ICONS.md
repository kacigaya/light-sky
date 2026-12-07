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
| 48 dp and larger (hero condition badge, about 54 dp) | 48 | 3 | 2.5 | weather conditions only, `ic_<name>_large` |

The large drawings reuse the 24-unit geometry scaled by 2, with relatively thinner strokes and wider gaps.

## Pipeline

`tools/icons/set.mjs` draws every icon with paper.js and paperjs-offset. Each icon is a function in 24-unit coordinates that returns `{ ink, tone }`. `Render` sets the stroke and gap for the size, scales the result and writes SVGs plus Android vector drawables.

```sh
cd tools/icons && npm install && npm run build
```

`npm run build` overwrites `app/src/main/res/drawable/ic_<name>.xml` for every icon it knows.

## App icon

"Next hour": the cloud keyshape over five rain-graph bars, chosen on 2026-12-07 from four candidates (sun and cloud, next hour, first light, rain then sun). It shows the feature that sets the app apart, and it stays readable at 32 px and as a themed icon.

- `tools/icons/launcher.mjs` draws it (`npm run launcher`) and writes `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` and `assets/icon.svg` (the README tile).
- Adaptive icon canvas 108, glyph scaled so its longer side is 46 (inside the 66 safe zone), centred on (54, 54).
- Drawn in the 24-unit geometry with stroke 2.2: cloud keyshape at scale 0.92, centre (12, 8.2); bars at x = 5.2 + 3.4 n from the baseline y = 22, heights 0.2, 2.6, 4.8, 3.2, 1.
- Colours are fixed, not themed: background `#315BB1` (`@color/launcher_background`), ink white, cloud body white at 0.35, tallest bar `#FABB50`. The monochrome layer uses the same paths in one colour.

## Decisions

- The snowflake is a single large flake without a cloud. A cloud with flakes was too dense at 24 dp, and dots read as drizzle. The branches fork outward (±50°) at r 6.2, so adjacent arms keep a 2.6 gap.
- Sunrise and sunset are the same half sun on a horizon. Only the chevron at the top differs: up for sunrise, down for sunset. They have no rays at 90°, to make room for the chevron.
- The radar is two open rings with a gap at the top right, where the beam passes. Its tone is the sector the rings cover, not the full disc.
- The UV index uses the sun icon, and humidity uses the droplet. Neither has a letter or percent sign, because text inside icons does not scale or translate.
- Marks inside a tinted body (warning, info, thermometer) sit directly on the tone, without a halo cut around them.

## Neighbors

Render new icons beside `cloud`, `rain`, `bell` and `radar`.
