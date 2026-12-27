import type { SiteConfig } from "./config";

type Props = NonNullable<SiteConfig["screens"]> & { base: string };

function shownStyle(count: number) {
  const nth = Array.from({ length: count }, (_, i) => i + 1);
  const other = nth.map((n) => `.screens:has(label:nth-of-type(${n}) :checked) picture:not(:nth-of-type(${n}))`);
  return `.phone picture { display: block; } ${other.join(", ")} { display: none; } @supports not selector(:has(a)) { .picks, .phone picture:not(:first-of-type) { display: none; } }`;
}

export function Screens({ width, height, label, items, base }: Props) {
  return (
    <div className="screens">
      <style>{shownStyle(items.length)}</style>
      <fieldset className="picks">
        <legend>{label}</legend>
        {items.map((s, i) => (
          <label key={s.file}>
            <input type="radio" name="screen" value={s.file} defaultChecked={i === 0} />
            {s.name}
          </label>
        ))}
      </fieldset>
      <div className="phone">
        {items.map((s, i) => (
          <picture key={s.file}>
            <source srcSet={`${base}/${s.file}-dark.webp`} media="(prefers-color-scheme: dark)" />
            <img src={`${base}/${s.file}-light.webp`} alt={s.alt} width={width} height={height} loading={i ? "lazy" : undefined} />
          </picture>
        ))}
      </div>
    </div>
  );
}
