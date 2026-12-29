import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { test } from "node:test";
import { Script } from "node:vm";
import { site } from "./config.ts";
import { motionStyle, spring } from "./motion.ts";
import { embed } from "../scripts/phone.mjs";

const css = readFileSync(new URL("./globals.css", import.meta.url), "utf8");

test("the site config has no TODO placeholders", () => {
  const left = JSON.stringify(site).match(/TODO[^"]*/g);
  assert.equal(left, null, `Fill in app/config.ts: ${left?.join("; ")}`);
});

test("the repo has the owner/name form", () => {
  assert.match(site.repo, /^[\w.-]+\/[\w.-]+$/);
});

test("the headline is short enough for display type", () => {
  const h = site.headline.before + site.headline.mark + site.headline.after;
  assert.ok(h.length <= 50, `The headline has ${h.length} characters; keep it at 50 or fewer`);
});

test("the underlined word fits on one line", () => {
  assert.ok(site.headline.mark.length <= 12, `headline.mark "${site.headline.mark}" is longer than 12 characters`);
  assert.doesNotMatch(site.headline.mark, /\s{2}|^\s|\s$/);
});

test("every feature has an outlined Material Symbols path", () => {
  for (const f of site.features.items) assert.match(f.icon, /^M[\d.-]/, `${f.name}: icon must be an SVG path d`);
});

test("the social preview image is in public/", () => {
  if (!site.ogImage) return;
  assert.ok(existsSync(new URL(`../public/${site.ogImage}`, import.meta.url)), `public/${site.ogImage} is missing`);
});

test("the phone screens have alt text, a portrait size and both themes", () => {
  if (!site.screens) return;
  assert.ok(site.screens.height > site.screens.width, "the screens must be portrait screenshots");
  for (const { name, file, alt } of site.screens.items) {
    assert.ok(alt.trim().length > 0, `${name}: alt is empty`);
    for (const theme of ["light", "dark"]) {
      assert.ok(existsSync(new URL(`../public/screens/${file}-${theme}.webp`, import.meta.url)), `public/screens/${file}-${theme}.webp is missing`);
    }
  }
});

test("the interactive phone runs and knows every screen button", () => {
  const html = embed(readFileSync(new URL("../../docs/mockups/living-sky.html", import.meta.url), "utf8"));
  const script = html.slice(html.lastIndexOf("<script>") + 8, html.lastIndexOf("</script>"));
  assert.doesNotThrow(() => new Script(script), "public/phone.html has a script error");
  const known = html.match(/const SCREENS = \{(.*)\};/)?.[1] ?? "";
  for (const { file } of site.screens?.items ?? []) assert.match(known, new RegExp(`\\b${file}: \\[`), `${file} has no screen in scripts/phone.mjs`);
});

test("globals.css has the app color scheme", () => {
  assert.doesNotMatch(css, /TODO/, "Paste the scripts/scheme.mjs output into app/globals.css");
});

const PAIRS = [
  ["on-primary", "primary"],
  ["on-primary-container", "primary-container"],
  ["on-secondary-container", "secondary-container"],
  ["on-tertiary-container", "tertiary-container"],
  ["on-surface", "surface"],
  ["on-surface-variant", "surface"],
  ["on-surface-variant", "surface-container"],
  ["on-surface-variant", "surface-container-low"],
  ["primary", "surface"],
  ["primary", "surface-container"],
  ["primary", "surface-container-low"],
  ["on-surface", "surface-container"],
  ["on-surface", "surface-container-high"],
  ["inverse-on-surface", "inverse-surface"],
  ["on-surface", "surface-container-highest"],
];

function roles(block: string) {
  const out = new Map<string, string>();
  for (const [, role, hex] of block.matchAll(/--md-sys-color-([a-z-]+):\s*(#[0-9a-f]{6})\s*;/gi)) out.set(role, hex);
  return out;
}

function contrast(a: string, b: string) {
  const lum = (hex: string) => {
    const [r, g, bl] = [1, 3, 5].map((i) => {
      const c = parseInt(hex.slice(i, i + 2), 16) / 255;
      return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
    });
    return 0.2126 * r + 0.7152 * g + 0.0722 * bl;
  };
  const [hi, lo] = [lum(a), lum(b)].sort((x, y) => y - x);
  return (hi + 0.05) / (lo + 0.05);
}

test("text keeps 4.5:1 contrast on every surface in both themes", () => {
  const dark = css.indexOf("@media (prefers-color-scheme: dark)");
  const themes = { light: roles(css.slice(0, dark)), dark: roles(css.slice(dark)) };
  for (const [name, colors] of Object.entries(themes)) {
    for (const [fg, bg] of PAIRS) {
      const a = colors.get(fg);
      const b = colors.get(bg);
      assert.ok(a && b, `${name}: --md-sys-color-${fg} or --md-sys-color-${bg} is missing`);
      const ratio = contrast(a, b);
      assert.ok(ratio >= 4.5, `${name}: ${fg} on ${bg} is ${ratio.toFixed(2)}:1`);
    }
  }
});

test("the springs overshoot only where they should", () => {
  const values = (curve: string) => curve.slice(7, -1).split(", ").map(Number);
  assert.ok(Math.max(...values(spring(0.6, 800)[0])) > 1);
  assert.ok(Math.max(...values(spring(1, 1600)[0])) <= 1);
  for (const name of ["--fs:", "--ds-ms:", "--de:"]) assert.ok(motionStyle().includes(name), name);
});
