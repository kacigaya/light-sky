import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import "./globals.css";

const sans = localFont({
  src: "./fonts/google-sans-flex.woff2",
  weight: "300 800",
  display: "swap",
  variable: "--font-sans",
});

const description =
  "Open-source weather for Android. Light Sky shows the rain for the next hour, the radar, and rain alerts, with no ads and no server.";

export const metadata: Metadata = {
  metadataBase: new URL("https://kacigaya.github.io/"),
  title: "Light Sky: open-source weather for Android",
  description,
  icons: { icon: `${process.env.BASE_PATH}/logo.svg` },
  openGraph: {
    title: "Light Sky",
    description,
    type: "website",
    images: [{ url: `${process.env.BASE_PATH}/light-sky-og.png`, width: 1200, height: 630 }],
  },
};

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#FAF8FE" },
    { media: "(prefers-color-scheme: dark)", color: "#121317" },
  ],
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={sans.variable}>
      <body>
        <script dangerouslySetInnerHTML={{ __html: `document.documentElement.classList.add("js")` }} />
        {children}
      </body>
    </html>
  );
}
