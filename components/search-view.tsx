"use client"

import Link from "next/link"
import { useState, useTransition } from "react"
import { Search, FileText, Loader2, SearchX } from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Card, Input } from "@/components/ui"
import { formatNumber } from "@/lib/utils"
import { searchContent, type SearchHit } from "@/app/actions/documents"

function Highlight({ text, query }: { text: string; query: string }) {
  if (!query) return <>{text}</>
  const parts = text.split(new RegExp(`(${query.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")})`, "gi"))
  return (
    <>
      {parts.map((part, i) =>
        part.toLowerCase() === query.toLowerCase() ? (
          <mark key={i} className="rounded bg-warning/40 px-0.5 text-foreground">
            {part}
          </mark>
        ) : (
          <span key={i}>{part}</span>
        ),
      )}
    </>
  )
}

export function SearchView() {
  const { t, lang } = useLanguage()
  const [query, setQuery] = useState("")
  const [results, setResults] = useState<SearchHit[] | null>(null)
  const [pending, startTransition] = useTransition()

  const onSearch = (value: string) => {
    setQuery(value)
    if (!value.trim()) {
      setResults(null)
      return
    }
    startTransition(async () => {
      const hits = await searchContent(value)
      setResults(hits)
    })
  }

  return (
    <div className="mx-auto max-w-3xl">
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight">{t("search.title")}</h1>
        <p className="mt-1 text-muted-foreground">{t("search.subtitle")}</p>
      </div>

      <div className="relative mb-6">
        {pending ? (
          <Loader2 className="pointer-events-none absolute top-1/2 h-4 w-4 -translate-y-1/2 animate-spin text-muted-foreground" style={{ insetInlineStart: "0.75rem" }} />
        ) : (
          <Search className="pointer-events-none absolute top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" style={{ insetInlineStart: "0.75rem" }} />
        )}
        <Input
          autoFocus
          value={query}
          onChange={(e) => onSearch(e.target.value)}
          placeholder={t("search.placeholder")}
          className="ps-9 text-base"
        />
      </div>

      {results === null ? (
        <Card className="flex flex-col items-center gap-3 p-12 text-center">
          <Search className="h-10 w-10 text-muted-foreground" />
          <p className="text-muted-foreground">{t("search.empty")}</p>
        </Card>
      ) : results.length === 0 ? (
        <Card className="flex flex-col items-center gap-3 p-12 text-center">
          <SearchX className="h-10 w-10 text-muted-foreground" />
          <p className="text-muted-foreground">{t("search.noResults")}</p>
        </Card>
      ) : (
        <>
          <p className="mb-3 text-sm text-muted-foreground">
            {formatNumber(results.length, lang)} {t("search.results")}
          </p>
          <div className="grid gap-3">
            {results.map((hit, i) => (
              <Link key={`${hit.documentId}-${hit.pageNo}-${i}`} href={`/document/${hit.documentId}`}>
                <Card className="p-4 transition-colors hover:border-primary/40">
                  <div className="mb-1.5 flex items-center gap-2 text-sm font-medium text-primary">
                    <FileText className="h-4 w-4" />
                    <span className="truncate">{hit.title}</span>
                    <span className="text-muted-foreground">
                      · {t("doc.page")} {formatNumber(hit.pageNo + 1, lang)}
                    </span>
                  </div>
                  <p className="text-sm leading-relaxed text-muted-foreground">
                    <Highlight text={hit.snippet} query={query} />
                  </p>
                </Card>
              </Link>
            ))}
          </div>
        </>
      )}
    </div>
  )
}
