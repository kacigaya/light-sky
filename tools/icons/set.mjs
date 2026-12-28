import paper from "paper";
import { PaperOffset } from "paperjs-offset";
import { writeFileSync, mkdirSync, rmSync } from "node:fs";

paper.setup(new paper.Size(48, 48));
const { Path, Point } = paper;

const SIZES = { 24: { s: 1, W: 2, GAP: 1.5 }, 48: { s: 2, W: 3, GAP: 2.5 } };
const TONE = 0.35;
let Wu = 2;
let Gu = 1.5;

const pt = (x, y) => new Point(x, y);
const circle = (x, y, r) => new Path.Circle({ center: pt(x, y), radius: r, insert: false });
const line = (...xy) => new Path({ segments: Array.from({ length: xy.length / 2 }, (_, i) => pt(xy[2 * i], xy[2 * i + 1])), insert: false });
const poly = (...xy) => { const p = line(...xy); p.closed = true; return p; };
const rrect = (x, y, w, h, r) => new Path.Rectangle({ rectangle: new paper.Rectangle(x, y, w, h), radius: r, insert: false });
const svgPath = (d) => paper.PathItem.create(d).clone({ insert: false });
const polar = (cx, cy, r, a) => pt(cx + r * Math.cos((a * Math.PI) / 180), cy + r * Math.sin((a * Math.PI) / 180));
const arc = (cx, cy, r, a0, a1) => new Path.Arc({ from: polar(cx, cy, r, a0), through: polar(cx, cy, r, (a0 + a1) / 2), to: polar(cx, cy, r, a1), insert: false });
const sector = (cx, cy, r, a0, a1) => { const a = arc(cx, cy, r, a0, a1); a.insert(0, pt(cx, cy)); a.closed = true; return a; };
const union = (...a) => a.filter(Boolean).reduce((s, b) => s.unite(b, { insert: false }));
const minus = (a, ...b) => b.filter(Boolean).reduce((s, x) => s.subtract(x, { insert: false }), a);
const outline = (p) => PaperOffset.offsetStroke(p, Wu / 2, { cap: "round", join: "round", insert: false });
const grow = (p, d) => PaperOffset.offset(p, d, { join: "round", insert: false });
const ink = (...paths) => union(...paths.map(outline));
const shield = (fill) => grow(fill, Wu / 2 + Gu);
const inside = (body) => minus(body, outline(body));
const rays = (cx, cy, r0, r1, angles) => angles.map((a) => { const p = polar(cx, cy, r0, a); const q = polar(cx, cy, r1, a); return line(p.x, p.y, q.x, q.y); });
const transform = (p, s, dx, dy) => { const c = p.clone({ insert: false }); c.scale(s, pt(0, 0)); c.translate(pt(dx, dy)); return c; };

function Cloud(cx, cy, s) {
  return transform(union(rrect(-8.5, -3.5, 17, 7, 3.5), circle(1, -2.5, 5), circle(-4.5, -1, 3.5)), s, cx, cy);
}

function Moon(cx, cy, r) {
  return minus(circle(cx, cy, r), circle(cx + r * 0.62, cy - r * 0.62, r * 0.8));
}

function SunParts(cx, cy, r, r0, r1) {
  return { disc: circle(cx, cy, r), rays: rays(cx, cy, r0, r1, [0, 45, 90, 135, 180, 225, 270, 315]) };
}

function Precipitation(cloud, marks, solids = []) {
  return { ink: union(outline(cloud), ...marks.map(outline), ...solids), tone: inside(cloud) };
}

const CLOUD_HIGH = () => Cloud(12, 10, 0.86);

const conditions = {
  sun() {
    const s = SunParts(12, 12, 4.2, 7, 8.7);
    return { ink: union(outline(s.disc), ...s.rays.map(outline)), tone: inside(s.disc) };
  },
  moon() {
    const m = Moon(11, 13, 8.3);
    return { ink: outline(m), tone: inside(m) };
  },
  sun_cloud() {
    const cloud = Cloud(14, 15.2, 0.74);
    const s = SunParts(8.5, 8.5, 3.2, 5.4, 6.6);
    const back = minus(union(outline(s.disc), ...s.rays.map(outline)), shield(cloud));
    return { ink: union(outline(cloud), back), tone: union(inside(cloud), minus(inside(s.disc), shield(cloud))) };
  },
  moon_cloud() {
    const cloud = Cloud(14, 15.2, 0.74);
    const m = Moon(8.6, 9, 5.8);
    return { ink: union(outline(cloud), minus(outline(m), shield(cloud))), tone: union(inside(cloud), minus(inside(m), shield(cloud))) };
  },
  cloud() {
    const c = Cloud(12, 13.75, 1);
    return { ink: outline(c), tone: inside(c) };
  },
  fog() {
    const c = Cloud(12, 9.4, 0.82);
    return Precipitation(c, [line(4.5, 16.6, 19.5, 16.6), line(8, 20.4, 16, 20.4)]);
  },
  drizzle() {
    const d = (x, y) => circle(x, y, Wu * 0.62);
    return Precipitation(CLOUD_HIGH(), [], [d(8.4, 18), d(12, 20.4), d(15.6, 18)]);
  },
  rain() {
    return Precipitation(CLOUD_HIGH(), [line(8.6, 17.3, 7.6, 20), line(12.6, 17.3, 11.6, 20), line(16.6, 17.3, 15.6, 20)]);
  },
  heavy_rain() {
    return Precipitation(CLOUD_HIGH(), [6.9, 10.3, 13.7, 17.1].map((x) => line(x + 0.8, 17.1, x - 0.6, 21)));
  },
  sleet() {
    const d = (x, y) => circle(x, y, Wu * 0.62);
    return Precipitation(CLOUD_HIGH(), [line(8.6, 17.3, 7.6, 20), line(15.6, 17.3, 14.6, 20)], [d(11.6, 19.6)]);
  },
  snow() {
    const arms = [];
    for (const a of [30, 90, 150, 210, 270, 330]) {
      const tip = polar(12, 12, 9, a);
      const fork = polar(12, 12, 6.2, a);
      arms.push(line(12, 12, tip.x, tip.y));
      const l = polar(fork.x, fork.y, 2.4, a - 50);
      const r = polar(fork.x, fork.y, 2.4, a + 50);
      arms.push(line(l.x, l.y, fork.x, fork.y, r.x, r.y));
    }
    return { ink: union(...arms.map(outline)), tone: null };
  },
  storm() {
    const cloud = CLOUD_HIGH();
    const bolt = poly(13.6, 12.2, 9.2, 17.6, 12.2, 17.6, 10.6, 21.6, 15.6, 15.6, 12.6, 15.6, 14.6, 12.2);
    const boltInk = outline(bolt);
    return { ink: union(minus(outline(cloud), shield(bolt)), boltInk), tone: union(minus(inside(cloud), shield(bolt)), inside(bolt)) };
  },
};

const interface_ = {
  location_arrow() {
    const a = poly(19.6, 4.4, 4.4, 10.8, 11.4, 12.6, 13.2, 19.6);
    return { ink: outline(a), tone: inside(a) };
  },
  search() {
    const lens = circle(10.3, 10.3, 6.3);
    return { ink: ink(lens, line(15, 15, 20.2, 20.2)), tone: inside(lens) };
  },
  radar() {
    const beam = line(12, 12, 18.2, 5.8);
    const cut = grow(outline(beam), Gu);
    const outer = minus(outline(arc(12, 12, 8.5, -30, 270)), cut);
    const inner = minus(outline(arc(12, 12, 4.6, -10, 250)), cut);
    const dot = circle(12, 12, Wu * 0.95);
    const all = union(outer, inner, outline(beam), dot);
    return { ink: all, tone: minus(sector(12, 12, 8.5, -30, 270), all, cut) };
  },
  bell() {
    const body = union(circle(12, 10, 5.6), rrect(6.4, 10, 11.2, 5.5, 0), rrect(4.2, 14.2, 15.6, 2.6, 1.3));
    return { ink: union(outline(body), outline(arc(12, 18.3, 2.2, 30, 150))), tone: inside(body) };
  },
  wind() {
    const a = svgPath("M3.5 9.3H14.6A2.75 2.75 0 1 0 11.85 6.55");
    const b = svgPath("M3.5 13H18.2A2.75 2.75 0 1 1 15.45 15.75");
    const c = line(3.5, 16.7, 10, 16.7);
    return { ink: ink(a, b, c), tone: null };
  },
  droplet() {
    const d = svgPath("M12 3.2C12 3.2 5.8 9.8 5.8 14.4A6.2 6.2 0 0 0 18.2 14.4C18.2 9.8 12 3.2 12 3.2Z");
    return { ink: outline(d), tone: inside(d) };
  },
  eye() {
    const almond = svgPath("M2.8 12C5.6 6.9 18.4 6.9 21.2 12C18.4 17.1 5.6 17.1 2.8 12Z");
    const pupil = circle(12, 12, 2.7);
    const all = union(outline(almond), outline(pupil));
    return { ink: all, tone: minus(inside(almond), all) };
  },
  play() {
    const t = poly(8, 5, 19, 12, 8, 19);
    return { ink: outline(t), tone: inside(t) };
  },
  pause() {
    const a = rrect(6, 5, 4, 14, 1.5);
    const b = rrect(14, 5, 4, 14, 1.5);
    return { ink: ink(a, b), tone: union(inside(a), inside(b)) };
  },
  crosshair() {
    const ring = circle(12, 12, 6);
    const ticks = rays(12, 12, 8, 9.4, [0, 90, 180, 270]);
    return { ink: union(outline(ring), ...ticks.map(outline), circle(12, 12, Wu * 1.1)), tone: null };
  },
  plus() {
    return { ink: ink(line(12, 5, 12, 19), line(5, 12, 19, 12)), tone: null };
  },
  walk() {
    const head = circle(13.4, 4.4, Wu * 1.05);
    return { ink: union(head, ink(line(12.6, 8.2, 11.2, 13.6), line(11.2, 13.6, 8.6, 20), line(11.2, 13.6, 13.8, 16.4, 14.4, 20), line(12.4, 9, 9, 11.4), line(12.4, 9, 15.6, 11.8))), tone: null };
  },
  run() {
    const head = circle(15.6, 4.4, Wu * 1.05);
    return { ink: union(head, ink(line(14.4, 8.2, 11.6, 13.4), line(11.6, 13.4, 8.4, 15, 4.8, 14.4), line(11.6, 13.4, 14.6, 16, 13.2, 20.2), line(13.8, 9.2, 9.8, 9.6, 7.4, 12), line(13.8, 9.2, 16.6, 12, 19.4, 11.4))), tone: null };
  },
  ride() {
    const frame = ink(line(6.8, 16, 11.8, 16, 15.2, 9.4), line(9.6, 9.4, 11.8, 16), line(15.2, 9.4, 17.2, 16), line(8.2, 9.4, 11, 9.4), line(13.8, 6.4, 16.2, 6.4, 15.2, 9.4));
    return { ink: union(outline(circle(6.8, 16, 3.8)), outline(circle(17.2, 16, 3.8)), frame), tone: null };
  },
  grip() {
    return { ink: union(...[6, 12, 18].flatMap((y) => [circle(9, y, Wu * 0.75), circle(15, y, Wu * 0.75)])), tone: null };
  },
  flower() {
    const petals = union(circle(12, 12, 4.5), ...[0, 72, 144, 216, 288].map((a) => { const c = polar(12, 12, 5, a - 90); return circle(c.x, c.y, 3.4); }));
    const heart = circle(12, 12, Wu * 0.9);
    const all = union(outline(petals), heart);
    return { ink: all, tone: minus(inside(petals), grow(heart, Gu)) };
  },
  minus() {
    return { ink: ink(line(5, 12, 19, 12)), tone: null };
  },
  umbrella() {
    const canopy = svgPath("M3.2 12.6A8.8 8.8 0 0 1 20.8 12.6Z");
    const handle = svgPath("M12 12.6V18.4A2 2 0 0 1 8 18.4");
    return { ink: union(outline(canopy), outline(handle)), tone: inside(canopy) };
  },
  warning() {
    const t = poly(12, 3.8, 21, 19.6, 3, 19.6);
    const marks = union(outline(line(12, 9.4, 12, 13.2)), circle(12, 16.4, Wu * 0.62));
    const all = union(outline(t), marks);
    return { ink: all, tone: minus(inside(t), all) };
  },
  check() {
    return { ink: ink(line(5, 12.5, 9.8, 17.2, 19, 7)), tone: null };
  },
  clock() {
    const face = circle(12, 12, 8.6);
    const all = union(outline(face), outline(line(12, 7.6, 12, 12, 15.2, 14)));
    return { ink: all, tone: minus(inside(face), all) };
  },
  alarm_clock() {
    const face = circle(12, 13, 7.4);
    const all = union(outline(face), outline(line(12, 9.4, 12, 13, 14.6, 14.6)), outline(line(3.6, 6.6, 6.4, 3.8)), outline(line(20.4, 6.6, 17.6, 3.8)));
    return { ink: all, tone: minus(inside(face), all) };
  },
  thermometer() {
    const body = union(rrect(9, 3.4, 6, 13, 3), circle(12, 17, 4.4));
    const level = line(12, 10, 12, 17);
    const all = union(outline(body), outline(level), circle(12, 17, Wu * 1.15));
    return { ink: all, tone: minus(inside(body), all) };
  },
  gauge() {
    const dial = arc(12, 13, 8.6, 150, 390);
    const needle = line(12, 13, 16.4, 8.6);
    return { ink: union(outline(dial), outline(needle), circle(12, 13, Wu)), tone: null };
  },
  sunrise() {
    return Horizon(true);
  },
  sunset() {
    return Horizon(false);
  },
  gear() {
    const teeth = [0, 45, 90, 135, 180, 225, 270, 315].map((a) => {
      const t = rrect(10.2, 2.6, 3.6, 5, 1.2);
      t.rotate(a, pt(12, 12));
      return t;
    });
    const body = union(circle(12, 12, 6.8), ...teeth);
    const hole = circle(12, 12, 2.8);
    const all = union(outline(body), outline(hole));
    return { ink: all, tone: minus(inside(body), grow(hole, Wu / 2)) };
  },
  arrow_back() {
    return { ink: ink(line(19, 12, 5.2, 12), line(11, 6, 5, 12, 11, 18)), tone: null };
  },
  close() {
    return { ink: ink(line(6, 6, 18, 18), line(18, 6, 6, 18)), tone: null };
  },
  history() {
    const loop = arc(12, 12, 8.4, 200, 500);
    return { ink: union(outline(loop), outline(ArrowHead(12, 12, 8.4, 200, -1)), outline(line(12, 8, 12, 12.2, 15, 14))), tone: null };
  },
  refresh() {
    const loop = arc(12, 12, 8, 20, 300);
    return { ink: union(outline(loop), outline(ArrowHead(12, 12, 8, 300, 1))), tone: null };
  },
  undo() {
    return { ink: ink(line(9, 4, 4, 9, 9, 14), line(4.8, 9, 14, 9), arc(14, 14.5, 5.5, -90, 90), line(14, 20, 10.5, 20)), tone: null };
  },
  chevron_right() {
    return { ink: ink(line(9, 5, 16, 12, 9, 19)), tone: null };
  },
  chevron_down() {
    return { ink: ink(line(5, 9, 12, 16, 19, 9)), tone: null };
  },
  star() {
    const pts = [];
    for (let i = 0; i < 10; i++) {
      const p = polar(12, 12.8, i % 2 ? 4 : 9, -90 + i * 36);
      pts.push(p.x, p.y);
    }
    const s = poly(...pts);
    return { ink: outline(s), tone: inside(s) };
  },
  trash() {
    const body = poly(6.2, 10, 17.8, 10, 16.8, 20.4, 7.2, 20.4);
    const lid = union(outline(line(4, 6.6, 20, 6.6)), outline(line(9.6, 6.6, 9.6, 4, 14.4, 4, 14.4, 6.6)));
    return { ink: union(outline(body), lid), tone: inside(body) };
  },
  info() {
    const face = circle(12, 12, 8.6);
    const marks = union(outline(line(12, 11, 12, 16.2)), circle(12, 7.9, Wu * 0.62));
    const all = union(outline(face), marks);
    return { ink: all, tone: minus(inside(face), all) };
  },
  pin() {
    const p = svgPath("M12 21.4C12 21.4 5 14.8 5 9.7A7 7 0 0 1 19 9.7C19 14.8 12 21.4 12 21.4Z");
    const hole = circle(12, 9.7, 2.4);
    const all = union(outline(p), outline(hole));
    return { ink: all, tone: minus(inside(p), grow(hole, Wu / 2)) };
  },
  calendar() {
    const frame = rrect(3.6, 5.2, 16.8, 15.4, 3.4);
    const all = union(outline(frame), outline(line(3.6, 10, 20.4, 10)), outline(line(8.4, 3, 8.4, 6.6)), outline(line(15.6, 3, 15.6, 6.6)));
    return { ink: all, tone: minus(inside(frame), all, rrect(3.6, 3, 16.8, 7.6, 0)) };
  },
  leaf() {
    const blade = svgPath("M6 18C4.4 11 9 5 19.6 4.4C19.6 14.4 14 19.6 6 18Z");
    const all = union(outline(blade), outline(line(3.6, 20.4, 13, 11)));
    return { ink: all, tone: minus(inside(blade), all) };
  },
  drops_1() {
    return Drops([12, 7.6]);
  },
  drops_2() {
    return Drops([7.4, 9.8], [16.6, 5.8]);
  },
  drops_3() {
    return Drops([12, 3], [7.4, 12.8], [16.6, 12.8]);
  },
  layers() {
    const top = poly(12, 3.8, 20.6, 8.6, 12, 13.4, 3.4, 8.6);
    const lower = line(3.4, 12.8, 12, 17.6, 20.6, 12.8);
    const lowest = line(3.4, 16.6, 12, 21.4, 20.6, 16.6);
    return { ink: union(outline(top), outline(lower), outline(lowest)), tone: inside(top) };
  },
  list() {
    const dots = [6, 12, 18].map((y) => circle(4.2, y, Wu * 0.62));
    return { ink: union(...[6, 12, 18].map((y) => outline(line(9, y, 20, y))), ...dots), tone: null };
  },
  chart() {
    const curve = "M3.4 14.4C7.4 14.4 7.4 6 11.6 6S16 12 20.6 8.6";
    const area = svgPath(`${curve}V20H3.4Z`);
    const all = union(outline(svgPath(curve)), outline(line(3.4, 20, 20.6, 20)));
    return { ink: all, tone: minus(area, all) };
  },
  download() {
    const tray = svgPath("M4.4 15.4V17A3.4 3.4 0 0 0 7.8 20.4H16.2A3.4 3.4 0 0 0 19.6 17V15.4");
    return { ink: ink(line(12, 3.8, 12, 14.6), line(7.4, 10, 12, 14.6, 16.6, 10), tray), tone: null };
  },
  open() {
    const box = svgPath("M11 4.6H8A3.4 3.4 0 0 0 4.6 8V16A3.4 3.4 0 0 0 8 19.4H16A3.4 3.4 0 0 0 19.4 16V13");
    return { ink: ink(box, line(11.8, 12.2, 19.4, 4.6), line(14, 4.6, 19.4, 4.6, 19.4, 10)), tone: null };
  },
  code() {
    return { ink: ink(line(8, 7, 3.4, 12, 8, 17), line(16, 7, 20.6, 12, 16, 17), line(13.6, 4.6, 10.4, 19.4)), tone: null };
  },
  document() {
    const page = svgPath("M7.8 3H13.8L18.6 7.8V18.6A2.4 2.4 0 0 1 16.2 21H7.8A2.4 2.4 0 0 1 5.4 18.6V5.4A2.4 2.4 0 0 1 7.8 3Z");
    const all = union(outline(page), outline(line(13.8, 3, 13.8, 7.8, 18.6, 7.8)), outline(line(8.8, 12.4, 15.2, 12.4)), outline(line(8.8, 16.6, 13, 16.6)));
    return { ink: all, tone: minus(inside(page), all, poly(13.8, 3, 18.6, 3, 18.6, 7.8)) };
  },
  language() {
    const globe = circle(12, 12, 8.6);
    return { ink: ink(globe, svgPath("M12 3.4A3.8 8.6 0 0 1 12 20.6A3.8 8.6 0 0 1 12 3.4Z"), line(3.4, 12, 20.6, 12)), tone: inside(globe) };
  },
  palette() {
    const board = svgPath("M12 3.4A8.6 8.6 0 0 0 12 20.6C13.7 20.6 14.4 19.4 13.9 18.1C13.3 16.5 14.2 15.4 15.8 15.4H17.4A3.2 3.2 0 0 0 20.6 12.2C20.6 7.3 16.8 3.4 12 3.4Z");
    const paints = [[8, 12.8], [9.5, 8.4], [14.5, 8.4]].map(([x, y]) => circle(x, y, Wu * 0.62));
    return { ink: union(outline(board), ...paints), tone: inside(board) };
  },
  phone() {
    const body = rrect(6.4, 3.4, 11.2, 17.2, 2.8);
    return { ink: ink(body, line(11, 17, 13, 17)), tone: inside(body) };
  },
  license() {
    const seal = circle(12, 8.2, 5.2);
    const tails = line(9.4, 12.4, 8.2, 21, 12, 18.8, 15.8, 21, 14.6, 12.4);
    return { ink: union(outline(seal), minus(outline(tails), shield(seal))), tone: inside(seal) };
  },
};

function Drops(...tips) {
  const drops = tips.map(([x, y]) => transform(svgPath("M0 0C0 0 -6.2 6.6 -6.2 11.2A6.2 6.2 0 0 0 6.2 11.2C6.2 6.6 0 0 0 0Z"), 0.46, x, y));
  return { ink: union(...drops.map(outline)), tone: union(...drops.map(inside)) };
}

function Horizon(rising) {
  const y = 19.6;
  const sun = arc(12, y, 5.4, 180, 360);
  const r = rays(12, y, 7.6, 9.2, [200, 240, 300, 340]);
  const arrow = rising ? line(9.6, 6, 12, 3.6, 14.4, 6) : line(9.6, 3.6, 12, 6, 14.4, 3.6);
  const horizon = line(3, y, 21, y);
  const half = sector(12, y, 5.4, 180, 360);
  const all = union(outline(sun), ...r.map(outline), outline(arrow), outline(horizon));
  return { ink: all, tone: minus(half, all) };
}

function ArrowHead(cx, cy, r, a, turn) {
  const p = polar(cx, cy, r, a);
  const rad = (a * Math.PI) / 180;
  const dir = Math.atan2(Math.cos(rad) * turn, -Math.sin(rad) * turn);
  const len = 3.4;
  const back = (o) => pt(p.x - len * Math.cos(dir + o), p.y - len * Math.sin(dir + o));
  const l = back(0.75);
  const q = back(-0.75);
  return line(l.x, l.y, p.x, p.y, q.x, q.y);
}

const fmt = (d) => d.replace(/-?\d*\.\d+/g, (n) => String(Math.round(Number(n) * 100) / 100));

function Render(draw, size) {
  const { s, W, GAP } = SIZES[size];
  Wu = W / s;
  Gu = GAP / s;
  const r = draw();
  const inkPath = transform(r.ink, s, 0, 0);
  const tonePath = r.tone ? transform(minus(r.tone, r.ink), s, 0, 0) : null;
  return { ink: fmt(inkPath.pathData), tone: tonePath && !tonePath.isEmpty() ? fmt(tonePath.pathData) : null };
}

function Svg({ ink, tone }, size) {
  const t = tone ? `<path d="${tone}" fill="currentColor" fill-opacity="${TONE}" fill-rule="evenodd"/>` : "";
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}" fill="none">${t}<path d="${ink}" fill="currentColor" fill-rule="evenodd"/></svg>\n`;
}

function Vector({ ink, tone }, size) {
  const t = tone ? `\n    <path\n        android:fillAlpha="${TONE}"\n        android:fillColor="#FF000000"\n        android:fillType="evenOdd"\n        android:pathData="${tone}" />` : "";
  return `<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="${size}dp"\n    android:height="${size}dp"\n    android:viewportWidth="${size}"\n    android:viewportHeight="${size}">${t}\n    <path\n        android:fillColor="#FF000000"\n        android:fillType="evenOdd"\n        android:pathData="${ink}" />\n</vector>\n`;
}

const [svgDir, drawableDir] = process.argv.slice(2);
rmSync(svgDir, { recursive: true, force: true });
mkdirSync(svgDir, { recursive: true });
const jobs = [
  ...Object.entries({ ...conditions, ...interface_ }).map(([n, d]) => [n, d, 24]),
  ["cloud_large", conditions.cloud, 48],
];
for (const [name, draw, size] of jobs) {
  const r = Render(draw, size);
  writeFileSync(`${svgDir}/${name}.svg`, Svg(r, size));
  if (drawableDir) writeFileSync(`${drawableDir}/ic_${name}.xml`, Vector(r, size));
}
console.log(jobs.length, "icons");
