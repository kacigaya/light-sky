# Light Sky website

Single-page Next.js 16 static export (`output: "export"`), made from the `android-site` skill
template. `app/config.ts` holds all page text; change content there, not in `app/page.tsx`.
`app/globals.css` holds the Light Sky fallback color scheme from `ui/theme/Theme.kt`, light and dark,
with the Google Sans Flex variable font in `app/fonts/`. `app/release.ts` reads the GitHub releases
API at build time. `npm test` runs `app/*.test.ts` with `node --test`. `public/logo.svg` is generated
from `assets/icon.svg` by the `predev`/`prebuild` scripts.

<!-- BEGIN:nextjs-agent-rules -->

# This is NOT the Next.js you know

This version has breaking changes — APIs, conventions, and file structure may all differ from your training data. Read the relevant guide in `node_modules/next/dist/docs/` (resolved from this file's directory; in monorepos the `next` package may not be visible from the repo root) before writing any code. Heed deprecation notices.

This block is written and re-added by `next dev` — verify at `node_modules/next/dist/server/lib/generate-agent-files.js`. Removing it from a diff only re-creates the uncommitted change; committing it with your work keeps the tree clean.

<!-- END:nextjs-agent-rules -->
