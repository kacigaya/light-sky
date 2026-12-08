export type Link = { text: string; href: string };

export type Part = string | Link;

export type SiteConfig = {
  name: string;
  repo: string;
  title: string;
  description: string;
  headline: string;
  lead: string;
  minAndroid: string;
  themeColor: { light: string; dark: string };
  demo: { video: string; poster: string; width: number; height: number; caption: string } | null;
  features: { title: string; items: { name: string; text: string }[]; aside: Part[] | null };
  privacy: {
    title: string;
    intro: string;
    services: { name: string; href: string; use: string; sent: string }[];
    outro: Part[];
  } | null;
  install: string[];
  footer: { license: Part[]; links: Link[]; credits: Part[][] };
};

export const site: SiteConfig = {
  name: "Light Sky",
  repo: "kacigaya/light-sky",
  title: "Light Sky: open-source weather for Android",
  description:
    "An open-source weather app for Android with next-hour rain, an animated radar, and rain alerts. No account, no ads, no server.",
  headline: "Open-source weather for Android, with rain for the next hour.",
  lead: "See the rain for the next hour, the radar, and the forecast for 10 days. Open source, no account, no ads, no analytics, no server.",
  minAndroid: "Android 8.0 or later",
  themeColor: { light: "#faf8fe", dark: "#121317" },
  demo: null,
  features: {
    title: "What it does",
    items: [
      {
        name: "Next-hour rain",
        text: "Minute-by-minute rain for the next hour. MET Norway radar in the Nordics, LibreWXR radar nowcast elsewhere, and Open-Meteo where there is no radar.",
      },
      {
        name: "Animated radar",
        text: "2 hours of past radar and 1 hour of nowcast. Switch to satellite clouds or to a temperature map.",
      },
      {
        name: "Rain alerts",
        text: "A notification when rain starts or stops near you, with three sensitivity levels. Official severe weather warnings, and an optional daily summary at 07:00.",
      },
      {
        name: "Forecast confidence",
        text: "The likely range of the high and low, and how many of 40 model runs show rain.",
      },
      {
        name: "Past weather",
        text: "How a day compares with the last 30 years, with the usual high and low and the records. Weather for any date since 1940.",
      },
      {
        name: "Any screen",
        text: "Phones, tablets, and foldables, and a home screen widget. Light and dark themes with Material You colors. English and French.",
      },
    ],
    aside: [
      "Weather data comes from ",
      { text: "Open-Meteo", href: "https://open-meteo.com" },
      ", ",
      { text: "LibreWXR", href: "https://github.com/JoshuaKimsey/LibreWXR" },
      ", and ",
      { text: "MET Norway", href: "https://api.met.no" },
      ". All are free and need no API key.",
    ],
  },
  privacy: {
    title: "What leaves your phone",
    intro:
      "Places, settings, and alert history stay on your phone. Light Sky has no server, and coordinates are rounded to about 100 m before they leave your phone. The app sends requests to four services only:",
    services: [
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
      { name: "OpenFreeMap", href: "https://openfreemap.org", use: "Base map", sent: "The map tiles you view" },
    ],
    outro: [
      "Location is approximate and used only while the app is open. Read the ",
      { text: "privacy section of the README", href: "repo:#privacy" },
      " for background alerts and the temperature map.",
    ],
  },
  install: [
    "Open the file. If Android asks, allow installs from your browser or file manager.",
    "Open Light Sky. Location access is optional: you can search for a place and save it.",
  ],
  footer: {
    license: [
      "Light Sky is free software under the ",
      { text: "GNU GPL, version 3 or later", href: "file:LICENSE" },
      ". It is not affiliated with Dark Sky or Apple.",
    ],
    links: [
      { text: "Source code", href: "repo:" },
      { text: "Changelog", href: "file:CHANGELOG.md" },
      { text: "Roadmap", href: "file:ROADMAP.md" },
      { text: "All releases", href: "repo:releases" },
    ],
    credits: [
      [
        "Weather data: Open-Meteo, LibreWXR, and MET Norway, under ",
        { text: "CC BY 4.0", href: "https://creativecommons.org/licenses/by/4.0/" },
        ".",
      ],
      [
        "Map: OpenFreeMap, © OpenMapTiles, © ",
        { text: "OpenStreetMap", href: "https://www.openstreetmap.org/copyright" },
        " contributors.",
      ],
      [
        "Typeface: Google Sans Flex, ",
        { text: "SIL Open Font License 1.1", href: "file:site/app/fonts/OFL.txt" },
        ".",
      ],
    ],
  },
};
