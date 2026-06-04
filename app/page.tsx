"use client"

import Link from "next/link"
import Image from "next/image"
import {
  FileText,
  Languages,
  Files,
  Gauge,
  Search,
  Sparkles,
  ArrowLeft,
  ArrowRight,
} from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Button, Card, Badge } from "@/components/ui"
import type { TranslationKey } from "@/lib/i18n"

const features: { icon: typeof FileText; title: TranslationKey; desc: TranslationKey }[] = [
  { icon: FileText, title: "feat.markdown.title", desc: "feat.markdown.desc" },
  { icon: Languages, title: "feat.arabic.title", desc: "feat.arabic.desc" },
  { icon: Files, title: "feat.multipage.title", desc: "feat.multipage.desc" },
  { icon: Gauge, title: "feat.confidence.title", desc: "feat.confidence.desc" },
  { icon: Search, title: "feat.search.title", desc: "feat.search.desc" },
  { icon: Sparkles, title: "feat.export.title", desc: "feat.export.desc" },
]

export default function HomePage() {
  const { t, lang } = useLanguage()
  const Arrow = lang === "ar" ? ArrowLeft : ArrowRight

  return (
    <div>
      {/* Hero */}
      <section className="container grid items-center gap-10 py-16 lg:grid-cols-2 lg:py-24">
        <div className="flex flex-col items-start gap-6">
          <Badge variant="success" className="gap-1.5 px-3 py-1">
            <Sparkles className="h-3.5 w-3.5" />
            {t("home.hero.badge")}
          </Badge>
          <h1 className="text-balance text-4xl font-bold leading-tight tracking-tight lg:text-5xl">
            {t("home.hero.title")}
          </h1>
          <p className="text-pretty text-lg leading-relaxed text-muted-foreground">
            {t("home.hero.subtitle")}
          </p>
          <div className="flex flex-wrap items-center gap-3">
            <Link href="/upload">
              <Button size="lg">
                {t("home.hero.cta")}
                <Arrow className="h-4 w-4" />
              </Button>
            </Link>
            <Link href="/archive">
              <Button size="lg" variant="outline">
                {t("home.hero.secondary")}
              </Button>
            </Link>
          </div>
        </div>
        <div className="relative">
          <div className="absolute inset-0 -z-10 rounded-3xl bg-primary/5 blur-2xl" />
          <Image
            src="/hero-document.png"
            alt={t("home.hero.title")}
            width={720}
            height={560}
            priority
            className="w-full rounded-2xl"
          />
        </div>
      </section>

      {/* Features */}
      <section className="border-t border-border bg-card/40">
        <div className="container py-16 lg:py-20">
          <div className="mx-auto mb-12 max-w-2xl text-center">
            <h2 className="text-balance text-3xl font-bold tracking-tight">
              {t("home.features.title")}
            </h2>
            <p className="mt-3 text-pretty text-muted-foreground">{t("home.features.subtitle")}</p>
          </div>
          <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {features.map((f) => {
              const Icon = f.icon
              return (
                <Card key={f.title} className="p-6">
                  <div className="mb-4 flex h-11 w-11 items-center justify-center rounded-lg bg-primary/10 text-primary">
                    <Icon className="h-6 w-6" />
                  </div>
                  <h3 className="mb-1.5 text-lg font-semibold">{t(f.title)}</h3>
                  <p className="text-sm leading-relaxed text-muted-foreground">{t(f.desc)}</p>
                </Card>
              )
            })}
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="container py-16 lg:py-20">
        <Card className="flex flex-col items-center gap-6 bg-primary px-6 py-12 text-center text-primary-foreground">
          <h2 className="text-balance text-3xl font-bold">{t("home.hero.title")}</h2>
          <Link href="/upload">
            <Button size="lg" variant="secondary">
              {t("home.hero.cta")}
              <Arrow className="h-4 w-4" />
            </Button>
          </Link>
        </Card>
      </section>
    </div>
  )
}
