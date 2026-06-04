import type { Metadata, Viewport } from "next"
import { IBM_Plex_Sans_Arabic, IBM_Plex_Mono } from "next/font/google"
import { LanguageProvider } from "@/components/language-provider"
import { ThemeProvider } from "@/components/theme-provider"
import { AppShell } from "@/components/app-shell"
import "./globals.css"

const sans = IBM_Plex_Sans_Arabic({
  subsets: ["arabic", "latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-sans",
})

const mono = IBM_Plex_Mono({
  subsets: ["latin"],
  weight: ["400", "500", "600"],
  variable: "--font-mono",
})

export const metadata: Metadata = {
  title: "Mostanad AI — Arabic Document Intelligence",
  description:
    "Turn your Arabic documents into searchable knowledge with Mistral Document AI. Structured Markdown OCR, multi-page processing, and an AI-ready archive.",
  generator: "v0.app",
}

export const viewport: Viewport = {
  themeColor: "#0d6b60",
  userScalable: true,
}

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ar" dir="rtl" className={`${sans.variable} ${mono.variable} bg-background`} suppressHydrationWarning>
      <body className="font-sans antialiased">
        <ThemeProvider>
          <LanguageProvider>
            <AppShell>{children}</AppShell>
          </LanguageProvider>
        </ThemeProvider>
      </body>
    </html>
  )
}
