"use client";

import { useEffect, useRef, useState } from "react";
import type { SiteConfig } from "./config";

type Props = NonNullable<SiteConfig["screens"]> & { base: string };

function shownStyle(count: number) {
  const nth = Array.from({ length: count }, (_, i) => i + 1);
  const other = nth.map((n) => `.screens:has(label:nth-of-type(${n}) :checked) picture:not(:nth-of-type(${n}))`);
  return `.phone picture { display: block; } ${other.join(", ")} { display: none; } @supports not selector(:has(a)) { .picks, .phone picture:not(:first-of-type) { display: none; } }`;
}

export function Screens({ width, height, label, note, start, demoTitle, items, base }: Props) {
  const frame = useRef<HTMLIFrameElement>(null);
  const picked = useRef(items[0].file);
  const [demo, setDemo] = useState<"off" | "ask" | "loading" | "live">("off");

  useEffect(() => {
    if (!matchMedia("(hover: hover) and (pointer: fine)").matches) {
      setDemo("ask");
      return;
    }
    const load = () => setDemo("loading");
    if (document.readyState === "complete") load();
    else addEventListener("load", load, { once: true });
    return () => removeEventListener("load", load);
  }, []);

  useEffect(() => {
    const ready = (e: MessageEvent) => {
      if (e.source !== frame.current?.contentWindow || e.data !== "ready") return;
      setDemo("live");
      send();
    };
    addEventListener("message", ready);
    return () => removeEventListener("message", ready);
  }, []);

  const send = () => frame.current?.contentWindow?.postMessage(picked.current, location.origin);
  const pick = (file: string) => {
    picked.current = file;
    if (demo === "live") send();
  };

  return (
    <div className="screens">
      <style>{shownStyle(items.length)}</style>
      <fieldset className="picks">
        <legend>{label}</legend>
        {items.map((s, i) => (
          <label key={s.file}>
            <input type="radio" name="screen" value={s.file} defaultChecked={i === 0} onClick={() => pick(s.file)} />
            {s.name}
          </label>
        ))}
      </fieldset>
      <div className={demo === "live" ? "phone live" : "phone"}>
        <div className="display">
          {items.map((s, i) => (
            <picture key={s.file}>
              <source srcSet={`${base}/screens/${s.file}-dark.webp`} media="(prefers-color-scheme: dark)" />
              <img src={`${base}/screens/${s.file}-light.webp`} alt={s.alt} width={width} height={height} loading={i ? "lazy" : undefined} />
            </picture>
          ))}
          {(demo === "loading" || demo === "live") && (
            <iframe ref={frame} src={`${base}/phone.html`} title={demoTitle} />
          )}
          {demo === "ask" && (
            <button type="button" className="button try" onClick={() => setDemo("loading")}>
              {start}
            </button>
          )}
        </div>
      </div>
      <p className="note">{note}</p>
    </div>
  );
}
