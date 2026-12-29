import { readFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";

const CSS = `
html,body{margin:0;height:100%;overflow:hidden}
.lsm .top,.lsm .notes{display:none!important}
.lsm .stage{display:block}
.lsm .phone{width:100%;height:100vh;border:0;border-radius:0}
.lsm #page,.lsm .ghost{border-radius:0}
`;

const JS = `
{
const system = matchMedia("(prefers-color-scheme: dark)"), MatchSystem = () => Theme(system.matches ? "dark" : "light");
system.addEventListener("change", MatchSystem);
MatchSystem();
const SCREENS = { now: ["now", null], sunny: ["now", 1], storm: ["now", 3], night: ["now", 4], radar: ["radar"], alerts: ["alerts"] };
addEventListener("message", e => {
  if (e.origin !== location.origin || !Object.hasOwn(SCREENS, e.data)) return;
  const [tab, sky] = SCREENS[e.data];
  if ($("#over").firstChild) Sheet(false);
  if (sky !== undefined) { S.sky = sky; S.place = 0; S.hour = 0; S.card = null; }
  LapseSet(false);
  S.tab = tab;
  Show();
  $("#view .screen").scrollTop = 0;
});
parent.postMessage("ready", location.origin);
}
`;

function put(html, at, text) {
  const i = html.lastIndexOf(at);
  if (i < 0) throw new Error(`docs/mockups/living-sky.html has no "${at.trim()}"`);
  return html.slice(0, i) + text + html.slice(i);
}

export function embed(html) {
  const styled = put(html, "</style>", CSS);
  const scripted = put(styled, "})();\n</script>", JS);
  return put(scripted, "<title>", '<meta name="robots" content="noindex">\n').replace(/<title>.*<\/title>/, "<title>Light Sky demo</title>");
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const mockup = new URL("../../docs/mockups/living-sky.html", import.meta.url);
  writeFileSync(new URL("../public/phone.html", import.meta.url), embed(readFileSync(mockup, "utf8")));
}
