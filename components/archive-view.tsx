"use client"

import Link from "next/link"
import { useState, useTransition } from "react"
import { Library, Search, FileText, Trash2 } from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Card, Input, Button } from "@/components/ui"
import { StatusBadge, ConfidenceBar } from "@/components/document-bits"
import { formatDate, formatNumber } from "@/lib/utils"
import { listDocuments, deleteDocument } from "@/app/actions/documents"
import type { DocumentRow } from "@/lib/db/schema"

export function ArchiveView({ initialDocuments }: { initialDocuments: DocumentRow[] }) {
  const { t, lang } = useLanguage()
  const [docs, setDocs] = useState(initialDocuments)
  const [query, setQuery] = useState("")
  const [pending, startTransition] = useTransition()

  const onSearch = (value: string) => {
    setQuery(value)
    startTransition(async () => {
      const results = await listDocuments(value)
      setDocs(results)
    })
  }

  const onDelete = (e: React.MouseEvent, id: number) => {
    e.preventDefault()
    e.stopPropagation()
    if (!confirm(t("doc.deleteConfirm"))) return
    startTransition(async () => {
      await deleteDocument(id)
      setDocs((prev) => prev.filter((d) => d.id !== id))
    })
  }

  return (
    <div className="mx-auto max-w-5xl">
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight">{t("archive.title")}</h1>
        <p className="mt-1 text-muted-foreground">{t("archive.subtitle")}</p>
      </div>

      <div className="relative mb-6">
        <Search className="pointer-events-none absolute top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" style={{ insetInlineStart: "0.75rem" }} />
        <Input
          value={query}
          onChange={(e) => onSearch(e.target.value)}
          placeholder={t("archive.search.placeholder")}
          className="ps-9"
        />
      </div>

      {docs.length === 0 ? (
        <Card className="flex flex-col items-center gap-4 p-12 text-center">
          <Library className="h-10 w-10 text-muted-foreground" />
          <p className="text-muted-foreground">{t("archive.empty")}</p>
          <Link href="/upload">
            <Button>{t("home.hero.cta")}</Button>
          </Link>
        </Card>
      ) : (
        <div className={`grid gap-3 ${pending ? "opacity-60" : ""}`}>
          {docs.map((doc) => (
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
                <Button
                  variant="ghost"
                  size="icon"
                  onClick={(e) => onDelete(e, doc.id)}
                  aria-label={t("doc.delete")}
                  className="text-muted-foreground hover:text-destructive"
                >
                  <Trash2 className="h-4 w-4" />
                </Button>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
