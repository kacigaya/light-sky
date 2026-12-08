# Light Sky website

Single-page Next.js 16 static export (`output: "export"`) in `app/`, adapted from the Muzik website
(github.com/kacigaya/muzik, `web/`). `app/globals.css` holds the Light Sky fallback color scheme from
`ui/theme/Theme.kt` as CSS custom properties, light and dark, with the Google Sans Flex variable font
bundled in `app/fonts/`. `app/icons.tsx` holds the app's own icons, copied from
`app/src/main/res/drawable/ic_<name>.xml`. `app/release.ts` reads the GitHub releases API at build
time and `app/release.test.ts` tests it with `node --test`. `public/logo.svg` is generated from
`assets/icon.svg` by the `predev`/`prebuild` scripts.

<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->
