import { DownloadCard } from "./download";
import { ICONS } from "./icons";
import { Reveal } from "./reveal";
import { REPO, latestDownloads, type Downloads } from "./release";

const base = process.env.BASE_PATH;
const repoUrl = `https://github.com/${REPO}`;
const fileUrl = (path: string) => `${repoUrl}/blob/main/${path}`;

const FEATURES: { name: string; text: string; accent: string; icon: string }[] = [
  {
    name: "Next-hour rain",
    text: "Minute-by-minute rain for the next hour. MET Norway radar in the Nordics, LibreWXR radar nowcast elsewhere, and Open-Meteo where there is no radar.",
    accent: "a1",
    icon: "rain",
  },
  {
    name: "Animated radar",
    text: "2 hours of past radar and 1 hour of nowcast. Switch to satellite clouds or to a temperature map, and move the time slider.",
    accent: "a2",
    icon: "radar",
  },
  {
    name: "Rain alerts",
    text: "A notification when rain starts or stops near you, with three sensitivity levels. Official severe weather warnings, and an optional daily summary at 07:00.",
    accent: "a3",
    icon: "bell",
  },
  {
    name: "Forecast confidence",
    text: "The likely range of the high and low, and how many of 40 model runs show rain.",
    accent: "a1",
    icon: "layers",
  },
  {
    name: "Past weather",
    text: "How a day compares with the last 30 years: the usual high and low, and the records. Weather for any date since 1940.",
    accent: "a2",
    icon: "history",
  },
  {
    name: "Your places",
    text: "Forecasts for your location and for saved places: the next 24 hours and 10 days. Search places by name.",
    accent: "a3",
    icon: "pin",
  },
];

const SERVICES = [
  {
    name: "Open-Meteo",
    href: "https://open-meteo.com",
    use: "Forecast, place search, temperature map, forecast confidence, past weather",
    sent: "Rounded coordinates, the place names you search, and dates for past weather",
  },
  {
    name: "LibreWXR",
    href: "https://github.com/JoshuaKimsey/LibreWXR",
    use: "Radar and satellite map, minute nowcast, warnings",
    sent: "Rounded coordinates, and the map tiles you view",
  },
  {
    name: "MET Norway",
    href: "https://api.met.no",
    use: "Minute nowcast in the Nordics",
    sent: "Rounded coordinates, only inside its radar area",
  },
  {
    name: "OpenFreeMap",
    href: "https://openfreemap.org",
    use: "Base map",
    sent: "The map tiles you view",
  },
];

function fallbackDownloads(): Downloads {
  return {
    tag: "",
    notesUrl: `${repoUrl}/releases`,
    publishedAt: null,
    prerelease: false,
    apk: { url: `${repoUrl}/releases/latest`, size: 0 },
    checksumsUrl: null,
  };
}

export default async function Home() {
  const d = await latestDownloads(process.env.GITHUB_TOKEN).catch(fallbackDownloads);
  return (
    <>
      <div className="amb-layer" aria-hidden="true">
        <div className="amb a" />
        <div className="amb b" />
        <div className="amb c" />
      </div>
      <Reveal />

      <header className="top">
        <div className="bar">
          <a className="brand" href={`${base}/`}>
            <img src={`${base}/logo.svg`} alt="" width={40} height={40} />
            Light Sky
          </a>
          <a className="nav-cta" href={repoUrl}>
            Source code
          </a>
        </div>
      </header>

      <main>
        <section className="hero" aria-labelledby="title">
          <div className="hero-text rv">
            <h1 id="title">
              <span className="hl">Open-source</span> weather for Android.
            </h1>
            <p className="lead">
              See the rain for the next hour, the radar, and the forecast for 10 days. No account, no ads, no
              analytics, and no server.
            </p>

            <DownloadCard initial={d} />
          </div>
        </section>

        <section className="features" aria-labelledby="features-title">
          <div className="head rv">
            <h2 id="features-title">What it does</h2>
          </div>
          <dl className="grid">
            {FEATURES.map((f) => (
              <div key={f.name} className={`card rv pop ${f.accent}`}>
                <span className="ico" aria-hidden="true">
                  {ICONS[f.icon]}
                </span>
                <dt>{f.name}</dt>
                <dd>{f.text}</dd>
              </div>
            ))}
          </dl>
          <p className="aside rv">
            Works on phones, tablets, and foldables, with a home screen widget. Light and dark themes with Material You
            colors on Android 12 and later. English and French.
          </p>
        </section>

        <section className="privacy" aria-labelledby="privacy-title">
          <div className="privacy-inner">
            <div className="head rv">
              <h2 id="privacy-title">What leaves your phone</h2>
            </div>
            <p className="rv">
              Places, settings, and alert history stay on your phone. Light Sky has no server: your phone talks to the
              weather services directly. Coordinates are rounded to about 100 m before they leave your phone. The app
              sends requests to four services only:
            </p>
            <div className="table-wrap rv pop">
              <table>
                <thead>
                  <tr>
                    <th scope="col">Service</th>
                    <th scope="col">Use</th>
                    <th scope="col">Data sent</th>
                  </tr>
                </thead>
                <tbody>
                  {SERVICES.map((s) => (
                    <tr key={s.name}>
                      <th scope="row">
                        <a href={s.href}>{s.name}</a>
                      </th>
                      <td data-label="Use">{s.use}</td>
                      <td data-label="Data sent">{s.sent}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <p className="rv">
              Read the <a href={`${repoUrl}/blob/main/README.md#privacy`}>privacy section of the README</a> for location
              use and background alerts.
            </p>
          </div>
        </section>

        <section className="install" aria-labelledby="install-title">
          <div className="head rv">
            <h2 id="install-title">Install</h2>
          </div>
          <ol className="steps">
            <li className="rv pop">
              <span>
                On your Android phone, select <a href="#download">Download APK</a>.
              </span>
            </li>
            <li className="rv pop">
              <span>Open the file. If Android asks, allow installs from your browser or file manager.</span>
            </li>
            <li className="rv pop">
              <span>Open Light Sky. Location access is optional: you can search for a place and save it.</span>
            </li>
          </ol>
        </section>
      </main>

      <footer>
        <div className="cols">
          <div>
            <p>
              Light Sky is free software under the <a href={fileUrl("LICENSE")}>GNU GPL, version 3 or later</a>. It is not
              affiliated with Dark Sky or Apple.
            </p>
            <p className="credits">
              Weather data: Open-Meteo, LibreWXR, and MET Norway, under{" "}
              <a href="https://creativecommons.org/licenses/by/4.0/">CC BY 4.0</a>. Map: OpenFreeMap, © OpenMapTiles, ©{" "}
              <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors. Typeface: Google Sans Flex,{" "}
              <a href="https://github.com/google/fonts/tree/main/ofl/googlesansflex">SIL Open Font License 1.1</a>.
            </p>
          </div>
          <ul className="links">
            <li>
              <a href={repoUrl}>Source code</a>
            </li>
            <li>
              <a href={fileUrl("CHANGELOG.md")}>Changelog</a>
            </li>
            <li>
              <a href={fileUrl("ROADMAP.md")}>Roadmap</a>
            </li>
            <li>
              <a href={`${repoUrl}/releases`}>All releases</a>
            </li>
          </ul>
        </div>
      </footer>
    </>
  );
}
