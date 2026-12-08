import { site, type Part } from "./config";
import { Demo } from "./demo";
import { DownloadCard } from "./download";
import { latestDownloads } from "./release";

const base = process.env.BASE_PATH;
const repoUrl = `https://github.com/${site.repo}`;

function resolve(href: string) {
  if (href.startsWith("file:")) return `${repoUrl}/blob/HEAD/${href.slice(5)}`;
  if (href.startsWith("repo:")) return href.length > 5 ? `${repoUrl}/${href.slice(5)}` : repoUrl;
  return href;
}

function Text({ parts }: { parts: Part[] }) {
  return parts.map((p, i) =>
    typeof p === "string" ? (
      p
    ) : (
      <a key={i} href={resolve(p.href)}>
        {p.text}
      </a>
    ),
  );
}

export default async function Home() {
  const d = await latestDownloads(site.repo, process.env.GITHUB_TOKEN);

  return (
    <>
      <header className="bar">
        <a className="brand" href={`${base}/`}>
          <img src={`${base}/logo.svg`} alt="" width={40} height={40} />
          {site.name}
        </a>
        <a href={repoUrl}>Source code</a>
      </header>

      <main>
        <section className={site.demo ? "hero" : "hero hero-solo"} aria-labelledby="title">
          <div className="hero-text">
            <h1 id="title">{site.headline}</h1>
            <p className="lead">{site.lead}</p>

            <DownloadCard initial={d} />
          </div>

          {site.demo && (
            <Demo
              src={`${base}/${site.demo.video}`}
              poster={`${base}/${site.demo.poster}`}
              width={site.demo.width}
              height={site.demo.height}
              caption={site.demo.caption}
            />
          )}
        </section>

        <section className="features" aria-labelledby="features-title">
          <h2 id="features-title">{site.features.title}</h2>
          <dl>
            {site.features.items.map((f) => (
              <div key={f.name}>
                <dt>{f.name}</dt>
                <dd>{f.text}</dd>
              </div>
            ))}
          </dl>
          {site.features.aside && (
            <p className="aside">
              <Text parts={site.features.aside} />
            </p>
          )}
        </section>

        {site.privacy && (
          <section className="privacy" aria-labelledby="privacy-title">
            <div className="privacy-inner">
              <h2 id="privacy-title">{site.privacy.title}</h2>
              <p>{site.privacy.intro}</p>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th scope="col">Service</th>
                      <th scope="col">Use</th>
                      <th scope="col">Data sent</th>
                    </tr>
                  </thead>
                  <tbody>
                    {site.privacy.services.map((s) => (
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
              <p>
                <Text parts={site.privacy.outro} />
              </p>
            </div>
          </section>
        )}

        <section className="install" aria-labelledby="install-title">
          <h2 id="install-title">Install</h2>
          <ol>
            <li>
              <span>
                On your Android device, select <a href="#download">Download APK</a>.
              </span>
            </li>
            {site.install.map((step) => (
              <li key={step}>
                <span>{step}</span>
              </li>
            ))}
          </ol>
        </section>
      </main>

      <footer>
        <p>
          <Text parts={site.footer.license} />
        </p>
        <p className="links">
          {site.footer.links.map((l) => (
            <a key={l.text} href={resolve(l.href)}>
              {l.text}
            </a>
          ))}
        </p>
        {site.footer.credits.map((line, i) => (
          <p key={i} className="credits">
            <Text parts={line} />
          </p>
        ))}
      </footer>
    </>
  );
}
