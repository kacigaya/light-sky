import paper from "paper";
import { PaperOffset } from "paperjs-offset";
import { writeFileSync, mkdirSync } from "node:fs";
import { dirname } from "node:path";

const SIZE = 120;
const S = SIZE / 24;
const W = 6;
const GAP = 4.5;
const TONE = 0.35;
const Wu = W / S;
const Gu = GAP / S;

paper.setup(new paper.Size(SIZE, SIZE));
const { Path, Point } = paper;

const pt = (x, y) => new Point(x, y);
const circle = (x, y, r) => new Path.Circle({ center: pt(x, y), radius: r, insert: false });
const line = (...xy) => new Path({ segments: Array.from({ length: xy.length / 2 }, (_, i) => pt(xy[2 * i], xy[2 * i + 1])), insert: false });
const poly = (...xy) => { const p = line(...xy); p.closed = true; return p; };
const rrect = (x, y, w, h, r) => new Path.Rectangle({ rectangle: new paper.Rectangle(x, y, w, h), radius: r, insert: false });
const polar = (cx, cy, r, a) => pt(cx + r * Math.cos((a * Math.PI) / 180), cy + r * Math.sin((a * Math.PI) / 180));
const union = (...a) => a.filter(Boolean).reduce((s, b) => s.unite(b, { insert: false }));
const minus = (a, ...b) => b.filter(Boolean).reduce((s, x) => s.subtract(x, { insert: false }), a);
const outline = (p) => PaperOffset.offsetStroke(p, Wu / 2, { cap: "round", join: "round", insert: false });
const grow = (p, d) => PaperOffset.offset(p, d, { join: "round", insert: false });
const rays = (cx, cy, r0, r1, angles) => angles.map((a) => { const p = polar(cx, cy, r0, a); const q = polar(cx, cy, r1, a); return line(p.x, p.y, q.x, q.y); });
const fmt = (d) => d.replace(/-?\d*\.\d+/g, (n) => String(Math.round(Number(n) * 10) / 10));
const data = (p) => { const c = p.clone({ insert: false }); c.scale(S, pt(0, 0)); return fmt(c.pathData); };
const dot = (x, y) => circle(x, y, Wu * 0.62);

function Cloud(cx, cy, s) {
  const c = union(rrect(-8.5, -3.5, 17, 7, 3.5), circle(1, -2.5, 5), circle(-4.5, -1, 3.5));
  c.scale(s, pt(0, 0));
  c.translate(pt(cx, cy));
  return c;
}

function Moon(cx, cy, r) {
  return minus(circle(cx, cy, r), circle(cx + r * 0.62, cy - r * 0.62, r * 0.8));
}

function Part(cls, { body, open = [], solids = [], front = false, origin, delay }) {
  const ink = union(body && outline(body), ...open.map(outline), ...solids);
  const tone = body && minus(body, ink);
  const part = { c: cls, i: data(ink) };
  if (tone && !tone.isEmpty()) part.t = data(tone);
  if (front) part.h = data(grow(body, Wu / 2 + Gu));
  if (origin) part.o = origin.map((v) => v * S);
  if (delay) part.d = delay;
  return part;
}

const ALL = [0, 45, 90, 135, 180, 225, 270, 315];
const Sun = (cx, cy, r, r0, r1, turn = 0) => [
  Part("sun spin", { open: rays(cx, cy, r0, r1, ALL.map((a) => a + turn)), origin: [cx, cy] }),
  Part("sun", { body: circle(cx, cy, r) }),
];
const Fall = (cls, lines) => lines.map((l, n) => Part(cls, { open: [l], delay: -0.47 * n }));
const Drops = (dots) => dots.map((d, n) => Part("water drop", { solids: [d], delay: -0.6 * n }));
const High = () => Part("sky", { body: Cloud(12, 10, 0.86) });
const Low = () => Part("sky drift", { body: Cloud(14, 15.2, 0.74), front: true });

const hero = {
  sun: () => Sun(12, 12, 4.2, 7, 8.7),
  moon: () => [
    Part("sun rock", { body: Moon(11, 13, 8.3), origin: [11, 13] }),
    Part("sun twinkle", { solids: [dot(15.4, 7)], origin: [15.4, 7] }),
    Part("sun twinkle", { solids: [dot(19.4, 9.8)], origin: [19.4, 9.8], delay: -1.5 }),
  ],
  sun_cloud: () => [...Sun(8.5, 8.5, 3.2, 5.4, 6.6, 22.5), Low()],
  moon_cloud: () => [Part("sun", { body: Moon(8.6, 9, 5.8) }), Low()],
  cloud: () => [
    Part("sky drift2", { body: Cloud(16.2, 9.4, 0.56) }),
    Part("sky drift", { body: Cloud(10.6, 15.2, 0.9), front: true }),
  ],
  fog: () => [
    Part("sky", { body: Cloud(12, 9.4, 0.82) }),
    Part("sky slide", { open: [line(4.5, 16.6, 19.5, 16.6)] }),
    Part("sky slide2", { open: [line(8, 20.4, 16, 20.4)] }),
  ],
  drizzle: () => [High(), ...Drops([dot(8.4, 18), dot(12, 20.4), dot(15.6, 18)])],
  rain: () => [High(), ...Fall("water fall", [line(8.6, 17.3, 7.6, 20), line(12.6, 17.3, 11.6, 20), line(16.6, 17.3, 15.6, 20)])],
  heavy_rain: () => [High(), ...Fall("water fall fast", [6.9, 10.3, 13.7, 17.1].map((x) => line(x + 0.8, 17.1, x - 0.6, 21)))],
  sleet: () => [High(), ...Fall("water fall", [line(8.6, 17.3, 7.6, 20), line(15.6, 17.3, 14.6, 20)]), ...Drops([dot(11.6, 19.6)])],
  snow: () => {
    const arms = [];
    for (const a of [30, 90, 150, 210, 270, 330]) {
      const tip = polar(12, 12, 9, a);
      const fork = polar(12, 12, 6.2, a);
      const l = polar(fork.x, fork.y, 2.4, a - 50);
      const r = polar(fork.x, fork.y, 2.4, a + 50);
      arms.push(line(12, 12, tip.x, tip.y), line(l.x, l.y, fork.x, fork.y, r.x, r.y));
    }
    return [Part("water turn", { open: arms, origin: [12, 12] })];
  },
  storm: () => [
    High(),
    Part("sun bolt", { body: poly(13.6, 12.2, 9.2, 17.6, 12.2, 17.6, 10.6, 21.6, 15.6, 15.6, 12.6, 15.6, 14.6, 12.2), front: true }),
  ],
};

const [jsonFile, svgDir, kotlinFile] = process.argv.slice(2);
const out = Object.fromEntries(Object.entries(hero).map(([name, draw]) => [name, draw()]));
mkdirSync(dirname(jsonFile), { recursive: true });
writeFileSync(jsonFile, JSON.stringify(out));
if (svgDir) {
  mkdirSync(svgDir, { recursive: true });
  for (const [name, parts] of Object.entries(out)) {
    const body = parts.map((p) => `${p.h ? `<path d="${p.h}" fill="#fff"/>` : ""}${p.t ? `<path d="${p.t}" fill="currentColor" fill-opacity="${TONE}" fill-rule="evenodd"/>` : ""}<path d="${p.i}" fill="currentColor" fill-rule="evenodd"/>`).join("");
    writeFileSync(`${svgDir}/${name}_hero.svg`, `<svg xmlns="http://www.w3.org/2000/svg" width="${SIZE}" height="${SIZE}" viewBox="0 0 ${SIZE} ${SIZE}" fill="none">${body}</svg>\n`);
  }
}
if (kotlinFile) {
  const tints = { sky: 0, sun: 1, water: 2 };
  const text = (v) => (v ? `"${v}"` : "null");
  const part = (p) => {
    const [tint, ...motion] = p.c.split(" ");
    const [x, y] = p.o ?? [0, 0];
    return `heroPart("${motion.join(" ")}", ${tints[tint]}, "${p.i}", ${text(p.t)}, ${text(p.h)}, ${x}f, ${y}f, ${p.d ?? 0}f)`;
  };
  const icons = Object.entries(out).map(([name, parts]) => `    "${name}" to listOf(\n${parts.map((p) => `        ${part(p)},`).join("\n")}\n    ),`);
  writeFileSync(kotlinFile, `package app.lightsky.ui\n\nval HeroIcons: Map<String, List<heroPart>> = mapOf(\n${icons.join("\n")}\n)\n`);
}
console.log(Object.keys(out).length, "hero icons");
