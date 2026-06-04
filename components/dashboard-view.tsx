"use client"

import Link from "next/link"
import { FileText, Files, Type, Gauge, UploadCloud, ArrowLeft, ArrowRight } from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Button, Card } from "@/components/ui"
import { StatusBadge, ConfidenceBar } from "@/components/document-bits"
import { formatDate, formatNumber } from "@/lib/utils"
import type { DocumentRow } from "@/lib/db/schema"

type Stats = { documents: number; pages: number; words: number; avgConfidence: number }

export function DashboardView({ stats, documents }: { stats: Stats; documents: DocumentRow[] }) {
  const { t, lang } = useLanguage()
  const Arrow = lang === "ar" ? ArrowLeft : ArrowRight

  const cards = [
    { icon: FileText, label: t("dash.stat.documents"), value: formatNumber(stats.documents, lang) },
    { icon: Files, label: t("dash.stat.pages"), value: formatNumber(stats.pages, lang) },
    { icon: Type, label: t("dash.stat.words"), value: formatNumber(stats.words, lang) },
    {
      icon: Gauge,
      label: t("dash.stat.confidence"),
      value: stats.avgConfidence ? `${Math.round(stats.avgConfidence * 100)}%` : "—",
    },
  ]

  return (
    <div className="mx-auto max-w-6xl">
      <div className="mb-8 flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">{t("dash.title")}</h1>
          <p className="mt-1 text-muted-foreground">{t("dash.subtitle")}</p>
        </div>
        <Link href="/upload">
          <Button>
            <UploadCloud className="h-4 w-4" />
            {t("nav.upload")}
          </Button>
        </Link>
      </div>

      <div className="mb-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {cards.map((c) => {
          const Icon = c.icon
          return (
            <Card key={c.label} className="p-5">
              <div className="flex items-center justify-between">
                <span className="text-sm text-muted-foreground">{c.label}</span>
                <Icon className="h-5 w-5 text-primary" />
              </div>
              <div className="mt-3 text-3xl font-bold tabular-nums">{c.value}</div>
            </Card>
          )
        })}
      </div>

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-lg font-semibold">{t("dash.recent")}</h2>
        <Link href="/archive" className="text-sm font-medium text-primary hover:underline">
          {t("dash.viewAll")}
        </Link>
      </div>

      {documents.length === 0 ? (
        <Card className="flex flex-col items-center gap-4 p-12 text-center">
          <FileText className="h-10 w-10 text-muted-foreground" />
          <p className="text-muted-foreground">{t("dash.empty")}</p>
          <Link href="/upload">
            <Button>{t("home.hero.cta")}</Button>
          </Link>
        </Card>
      ) : (
        <div className="grid gap-3">
          {documents.map((doc) => (
            <Link key={doc.id} href={`/document/${doc.id}`}>
              <Card className="flex items-center gap-4 p-4 transition-colors hover:border-primary/40">
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-primary">
                  <FileText className="h-5 w-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="truncate font-medium">{doc.title}</div>
                  <div className="mt-0.5 text-sm text-muted-foreground">
                    {formatNumber(doc.pageCount, lang)} {t("doc.pages")} ·{" "}
                    {formatNumber(doc.wordCount, lang)} {t("doc.words")} · {formatDate(doc.createdAt, lang)}
                  </div>
                </div>
                <div className="hidden sm:block">
                  <ConfidenceBar value={doc.avgConfidence} />
                </div>
                <StatusBadge status={doc.status} />
                <Arrow className="h-4 w-4 shrink-0 text-muted-foreground" />
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
