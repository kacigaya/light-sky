# Light Sky website

The Next.js site published at <https://kacigaya.github.io/light-sky/>. It is a single-page
static export built with npm and deployed to GitHub Pages. It is made from the `android-site` skill template.

## Local development

```bash
cd site
npm install
npm run dev
```

Open <http://localhost:3000>. The local server uses no base path by default.

## Project layout

- `app/config.ts` holds all page text: headline, features, privacy table, install steps, and footer.
- `app/page.tsx`, `app/download.tsx`, `app/reveal.tsx`, `app/motion.ts`, and `app/demo.tsx` come from the template.
- `app/screens.tsx` is the phone in the hero and the buttons that change its screen. It shows app screenshots first. On a computer, the interactive demo (`phone.html`) then replaces them. On a touch screen, a button starts it, so the phone does not catch the page scroll. Without JavaScript, the buttons change the screenshot.
- `scripts/phone.mjs` makes `public/phone.html` from `docs/mockups/living-sky.html` before `dev` and `build`.
- `app/globals.css` defines the Light Sky color scheme (from `ui/theme/Theme.kt`) as CSS custom properties, light and dark.
- `app/release.ts` turns the GitHub releases API into the download card data. The card refetches on the client.
- `public/` holds files copied into the static export: the phone screens (`screens/`, made from the app screenshot tests by `tools/site-screens.sh`), the social card, `.nojekyll`, and the generated logo.

## Checks and static export

Run the same checks GitHub Actions runs:

```bash
npm ci
npm test
GITHUB_TOKEN=$(gh auth token) PAGES_BASE_PATH=/light-sky npm run build
```

The build writes the static site to `out/`. Set `PAGES_BASE_PATH` when serving the
export below a subpath. GitHub Pages uses `/light-sky`.

`public/light-sky-og.png` is the 1200x630 social card. `uv run tools/readme-art.py` writes
`assets/og.svg`; convert it with `@resvg/resvg-js` 2.6.2. `public/logo.svg` is generated from
`assets/icon.svg` by the `predev`/`prebuild` scripts and is gitignored.

## Deployment

The [Pages workflow](../.github/workflows/pages.yml) builds and deploys the site after a push to
`main` that changes `site/`, `assets/icon.svg`, or the workflow, after a successful `Release`
workflow, after a release event, or when started manually. Do not commit `out/`, `.next/`, or
`public/logo.svg`.
