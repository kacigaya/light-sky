import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import { site } from "./config";
import "./globals.css";

const sans = localFont({
  src: "./fonts/google-sans-flex.woff2",
  weight: "300 800",
  display: "swap",
  variable: "--font-sans",
});

const base = process.env.BASE_PATH;

export const metadata: Metadata = {
  metadataBase: new URL(`https://${site.repo.split("/")[0].toLowerCase()}.github.io/`),
  title: site.title,
  description: site.description,
  icons: { icon: `${base}/logo.svg` },
  openGraph: {
    title: site.name,
    description: site.description,
    type: "website",
    images: site.ogImage ? [{ url: `${base}/${site.ogImage}`, width: 1200, height: 630 }] : undefined,
  },
};

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: site.themeColor.light },
    { media: "(prefers-color-scheme: dark)", color: site.themeColor.dark },
  ],
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en" className={sans.variable} suppressHydrationWarning>
      <body>
        <script dangerouslySetInnerHTML={{ __html: `document.documentElement.classList.add("js")` }} />
        {children}
      </body>
    </html>
  );
}
