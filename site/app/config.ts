export type Link = { text: string; href: string };

export type Part = string | Link;

export type SiteConfig = {
  name: string;
  repo: string;
  title: string;
  description: string;
  headline: { before: string; mark: string; after: string };
  lead: string;
  minAndroid: string;
  themeColor: { light: string; dark: string };
  ogImage: string | null;
  screens: { width: number; height: number; label: string; note: string; start: string; demoTitle: string; items: { name: string; file: string; alt: string }[] } | null;
  demo: { title: string; caption: string; video: string; poster: string; width: number; height: number } | null;
  features: { title: string; items: { name: string; text: string; icon: string }[]; aside: Part[] | null };
  privacy: {
    title: string;
    intro: string;
    services: { name: string; href: string; use: string; sent: string }[];
    outro: Part[];
  } | null;
  install: string[];
  closing: string;
  footer: { license: Part[]; links: Link[]; credits: Part[][] };
};

export const site: SiteConfig = {
  name: "Light Sky",
  repo: "kacigaya/light-sky",
  title: "Light Sky: open-source weather for Android",
  description:
    "Open-source weather for Android. Light Sky shows the rain for the next hour, the radar, and rain alerts, with no ads and no server.",
  headline: { before: "", mark: "Open-source", after: " weather for Android." },
  lead: "See the rain for the next hour, the radar, and the forecast for 10 days. No account, no ads, no analytics, and no server.",
  minAndroid: "Android 8.0 or later",
  themeColor: { light: "#faf8fe", dark: "#121317" },
  ogImage: "light-sky-og.png",
  screens: {
    width: 564,
    height: 1252,
    label: "Screen on the phone",
    note: "An interactive demo with sample weather. Scroll it, tap a day, or swipe to another place.",
    start: "Try the demo",
    demoTitle: "Interactive demo of Light Sky",
    items: [
      {
        name: "Now",
        file: "now",
        alt: "The Light Sky Now screen under a cloudy sky: 14° in Kreuzberg, 3° warmer than yesterday, a thunderstorm warning, a chart of rain starting in 12 minutes, and the next 24 hours.",
      },
      { name: "Sunny", file: "sunny", alt: "The Now screen on a sunny day: a sun with a warm glow over layers of clouds, 14°, the time until sunset, and dry hours." },
      { name: "Storm", file: "storm", alt: "The Now screen in a thunderstorm: rain falls beside the temperature, with a thunderstorm warning and the rain chart below." },
      { name: "Night", file: "night", alt: "The Now screen on a clear night: a moon and stars over layers of clouds, 11°, the time of sunrise, and dry hours." },
      { name: "Radar", file: "radar", alt: "The radar map of Berlin with rain near Kreuzberg, a rain scale, layer buttons, and a time slider set to 20 minutes ahead." },
      { name: "Alerts", file: "alerts", alt: "The Alerts screen: rain starting in 12 minutes, a thunderstorm warning, and the recent alerts." },
    ],
  },
  demo: null,
  features: {
    title: "What it does",
    items: [
      {
        name: "Next-hour rain",
        text: "Minute-by-minute rain for the next hour. MET Norway radar in the Nordics, LibreWXR radar nowcast elsewhere, and Open-Meteo where there is no radar.",
        icon: "M558-84q-15 8-30.5 2.5T504-102l-60-120q-8-15-2.5-30.5T462-276q15-8 30.5-2.5T516-258l60 120q8 15 2.5 30.5T558-84Zm240 0q-15 8-30.5 2.5T744-102l-60-120q-8-15-2.5-30.5T702-276q15-8 30.5-2.5T756-258l60 120q8 15 2.5 30.5T798-84Zm-480 0q-15 8-30.5 2.5T264-102l-60-120q-8-15-2.5-30.5T222-276q15-8 30.5-2.5T276-258l60 120q8 15 2.5 30.5T318-84Zm-18-236q-91 0-155.5-64.5T80-540q0-83 55-145t136-73q32-57 87.5-89.5T480-880q90 0 156.5 57.5T717-679q69 6 116 57t47 122q0 75-52.5 127.5T700-320H300Zm0-80h400q42 0 71-29t29-71q0-42-29-71t-71-29h-60v-40q0-66-47-113t-113-47q-48 0-87.5 26T333-704l-10 24h-25q-57 2-97.5 42.5T160-540q0 58 41 99t99 41Zm180-200Z",
      },
      {
        name: "Animated radar",
        text: "2 hours of past radar and 1 hour of nowcast. Switch to satellite clouds or to a temperature map, and move the time slider.",
        icon: "M480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q56 0 105.5-17.5T676-227l-57-57q-29 21-64.5 32.5T480-240q-100 0-170-70t-70-170q0-100 70-170t170-70q100 0 170 70t70 170q0 39-12 75t-33 65l57 57q32-41 50-91t18-106q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Zm0-160q22 0 42.5-5.5T561-342l-61-61q-5 2-10 2.5t-10 .5q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 6-.5 11.5T557-458l60 60q11-18 17-38.5t6-43.5q0-66-47-113t-113-47q-66 0-113 47t-47 113q0 66 47 113t113 47Z",
      },
      {
        name: "Rain alerts",
        text: "A notification when rain starts or stops near you, with three sensitivity levels. Official severe weather warnings, and an optional daily summary at the time you choose.",
        icon: "M200-200q-17 0-28.5-11.5T160-240q0-17 11.5-28.5T200-280h40v-280q0-83 50-147.5T420-792v-28q0-25 17.5-42.5T480-880q25 0 42.5 17.5T540-820v28q80 20 130 84.5T720-560v280h40q17 0 28.5 11.5T800-240q0 17-11.5 28.5T760-200H200Zm280-300Zm0 420q-33 0-56.5-23.5T400-160h160q0 33-23.5 56.5T480-80ZM320-280h320v-280q0-66-47-113t-113-47q-66 0-113 47t-47 113v280ZM120-560q-17 0-28.5-13T82-603q8-75 42-139.5T211-855q13-11 29.5-10t26.5 15q10 14 8 30t-15 28q-39 37-64 86t-33 106q-2 17-14 28.5T120-560Zm720 0q-17 0-29-11.5T797-600q-8-57-33-106t-64-86q-13-12-15-28t8-30q10-14 26.5-15t29.5 10q53 48 87 112.5T878-603q2 17-9.5 30T840-560Z",
      },
      {
        name: "Forecast confidence",
        text: "The likely range of the high and low, and how many of 40 model runs show rain.",
        icon: "M110-190 213-213q23-23 57-23t57 23l103 103 256-289q11-13 28.5-13t29.5 12q11 11 11.5 26.5T855-536L596-244q-23 26-57 27.5T480-240L380-340 170-130q-13 13-30 13t-30-13q-13-13-13-30t13-30Zm0-240 213-213q23-23 57-23t57 23l103 103 256-289q11-13 28.5-13t29.5 12q11 11 11.5 26.5T855-776L596-484q-23 26-57 27.5T480-480L380-580 170-370q-13 13-30 13t-30-13q-13-13-13-30t13-30Z",
      },
      {
        name: "Past weather",
        text: "How a day compares with the last 30 years: the usual high and low, and the records. Weather for any date since 1940.",
        icon: "M480-120q-126 0-223-76.5T131-392q-4-15 6-27.5t27-14.5q16-2 29 6t18 24q24 90 99 147t170 57q117 0 198.5-81.5T760-480q0-117-81.5-198.5T480-760q-69 0-129 32t-101 88h70q17 0 28.5 11.5T360-600q0 17-11.5 28.5T320-560H160q-17 0-28.5-11.5T120-600v-160q0-17 11.5-28.5T160-800q17 0 28.5 11.5T200-760v54q51-64 124.5-99T480-840q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-480q0 75-28.5 140.5t-77 114q-48.5 48.5-114 77T480-120Zm40-376 100 100q11 11 11 28t-11 28q-11 11-28 11t-28-11L452-452q-6-6-9-13.5t-3-15.5v-159q0-17 11.5-28.5T480-680q17 0 28.5 11.5T520-640v144Z",
      },
      {
        name: "Your places",
        text: "Forecasts for your location and for saved places: the next 24 hours and 10 days. Search places by name.",
        icon: "M480-186q122-112 181-203.5T720-552q0-109-69.5-178.5T480-800q-101 0-170.5 69.5T240-552q0 71 59 162.5T480-186Zm0 79q-14 0-28-5t-25-15q-65-60-115-117t-83.5-110.5q-33.5-53.5-51-103T160-552q0-150 96.5-239T480-880q127 0 223.5 89T800-552q0 45-17.5 94.5t-51 103Q698-301 648-244T533-127q-11 10-25 15t-28 5Zm0-453Zm0 80q33 0 56.5-23.5T560-560q0-33-23.5-56.5T480-640q-33 0-56.5 23.5T400-560q0 33 23.5 56.5T480-480Z",
      },
    ],
    aside: [
      "Works on phones, tablets, and foldables, with a home screen widget. Light and dark themes with Material You colors on Android 12 and later. English and French.",
    ],
  },
  privacy: {
    title: "What leaves your phone",
    intro:
      "Places, settings, and alert history stay on your phone. Light Sky has no server: your phone talks to the weather services directly. Coordinates are rounded to about 100 m before they leave your phone. The app sends requests to five services only:",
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
      {
        name: "GitHub",
        href: "https://github.com/kacigaya/light-sky/releases",
        use: "Check for a new app version about once a day, and its download if you accept it",
        sent: "Nothing about you or your places",
      },
    ],
    outro: [
      "Read the ",
      { text: "privacy policy", href: "file:PRIVACY.md" },
      " for location use and background alerts.",
    ],
  },
  install: [
    "Open the file. If Android asks, allow installs from your browser or file manager.",
    "Open Light Sky. Location access is optional: you can search for a place and save it.",
  ],
  closing: "Check the sky before you go out.",
  footer: {
    license: [
      "Light Sky is free software under the ",
      { text: "GNU GPL, version 3 or later", href: "file:LICENSE" },
      ". It is not affiliated with Dark Sky or Apple.",
    ],
    links: [
      { text: "Source code", href: "repo:" },
      { text: "Privacy policy", href: "file:PRIVACY.md" },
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
      ["Typeface: Google Sans Flex, ", { text: "SIL Open Font License 1.1", href: "file:site/app/fonts/OFL.txt" }, "."],
    ],
  },
};
