import paper from "paper";
import { PaperOffset } from "paperjs-offset";
import { writeFileSync } from "node:fs";

paper.setup(new paper.Size(108, 108));
const { Path, Point } = paper;
const Wu = 2.2;
const CANVAS = 108;
const CROP = 54;
const GLYPH = 46;
const TONE = 0.35;
const BLUE = "#315BB1";
const AMBER = "#FABB50";
const WHITE = "#FFFFFF";

const pt = (x, y) => new Point(x, y);
const circle = (x, y, r) => new Path.Circle({ center: pt(x, y), radius: r, insert: false });
const line = (x1, y1, x2, y2) => new Path.Line({ from: pt(x1, y1), to: pt(x2, y2), insert: false });
const rrect = (x, y, w, h, r) => new Path.Rectangle({ rectangle: new paper.Rectangle(x, y, w, h), radius: r, insert: false });
const union = (...a) => a.reduce((s, b) => s.unite(b, { insert: false }));
const outline = (p) => PaperOffset.offsetStroke(p, Wu / 2, { cap: "round", join: "round", insert: false });
const inside = (body) => body.subtract(outline(body), { insert: false });

function Cloud(cx, cy, s) {
  const c = union(rrect(-8.5, -3.5, 17, 7, 3.5), circle(1, -2.5, 5), circle(-4.5, -1, 3.5));
  c.scale(s, pt(0, 0));
  c.translate(pt(cx, cy));
  return c;
}

function Draw() {
  const cloud = Cloud(12, 8.2, 0.92);
  const bars = [0.2, 2.6, 4.8, 3.2, 1].map((h, i) => line(5.2 + i * 3.4, 22, 5.2 + i * 3.4, 22 - h));
  return [
    { path: inside(cloud), color: WHITE, opacity: TONE },
    { path: outline(cloud), color: WHITE },
    { path: union(outline(bars[0]), outline(bars[1]), outline(bars[3]), outline(bars[4])), color: WHITE },
    { path: outline(bars[2]), color: AMBER },
  ];
}

const fmt = (d) => d.replace(/-?\d*\.\d+/g, (n) => String(Math.round(Number(n) * 100) / 100));

function Place(layers, size) {
  const b = union(...layers.map((l) => l.path)).bounds;
  const s = GLYPH / Math.max(b.width, b.height);
  return layers.map((l) => {
    const p = l.path.clone({ insert: false });
    p.translate(pt(-b.center.x, -b.center.y));
    p.scale(s, pt(0, 0));
    p.translate(pt(size / 2, size / 2));
    return { ...l, d: fmt(p.pathData) };
  });
}

function Vector(layers, size, color) {
  const paths = layers.map((l) => {
    const alpha = l.opacity ? `\n        android:fillAlpha="${l.opacity}"` : "";
    return `    <path${alpha}\n        android:fillColor="${color ?? l.color}"\n        android:fillType="evenOdd"\n        android:pathData="${l.d}" />`;
  });
  return `<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="${size}dp"\n    android:height="${size}dp"\n    android:viewportWidth="${size}"\n    android:viewportHeight="${size}">\n${paths.join("\n")}\n</vector>\n`;
}

function Tile(layers) {
  const paths = layers.map((l) => `<path d="${l.d}" fill="${l.color}" fill-opacity="${l.opacity ?? 1}" fill-rule="evenodd"/>`).join("");
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72"><rect x="18" y="18" width="72" height="72" rx="20" fill="${BLUE}"/>${paths}</svg>\n`;
}

const [drawableDir, assetsDir] = process.argv.slice(2);
const glyph = Draw();
const layers = Place(glyph, CANVAS);
writeFileSync(`${drawableDir}/ic_launcher_foreground.xml`, Vector(layers, CANVAS));
writeFileSync(`${drawableDir}/ic_launcher_monochrome.xml`, Vector(layers, CANVAS, "#FF000000"));
writeFileSync(`${drawableDir}/ic_light_sky.xml`, Vector(Place(glyph, CROP), CROP, "#FF000000"));
writeFileSync(`${assetsDir}/icon.svg`, Tile(layers));
console.log("launcher icon written");
