"use client"

import Link from "next/link"
import Image from "next/image"
import { useRouter } from "next/navigation"
import { useState, useTransition } from "react"
import ReactMarkdown from "react-markdown"
import remarkGfm from "remark-gfm"
import {
  ArrowLeft,
  ArrowRight,
  Copy,
  Check,
  Download,
  FileJson,
  Trash2,
  FileText,
  Eye,
  Code2,
  Image as ImageIcon,
  AlertCircle,
} from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Button, Card, Badge } from "@/components/ui"
import { StatusBadge, ConfidenceBar } from "@/components/document-bits"
import { formatBytes, formatDate, formatNumber } from "@/lib/utils"
import { deleteDocument } from "@/app/actions/documents"
import type { DocumentRow, DocumentPageRow } from "@/lib/db/schema"

type FullDoc = DocumentRow & { pages: DocumentPageRow[] }

function download(filename: string, content: string, type: string) {
  const blob = new Blob([content], { type })
  const url = URL.createObjectURL(blob)
  const a = document.createElement("a")
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export function DocumentView({ document: doc }: { document: FullDoc }) {
  const { t, lang } = useLanguage()
  const router = useRouter()
  const Back = lang === "ar" ? ArrowRight : ArrowLeft
  const [tab, setTab] = useState<"preview" | "markdown" | "source">("preview")
  const [activePage, setActivePage] = useState(0)
  const [copied, setCopied] = useState(false)
  const [pending, startTransition] = useTransition()

  const fullMarkdown = doc.pages.map((p) => p.markdown).join("\n\n---\n\n")
  const current = doc.pages[activePage]

  const copyMarkdown = async () => {
    await navigator.clipboard.writeText(fullMarkdown)
    setCopied(true)
    setTimeout(() => setCopied(false), 1500)
  }

  const exportMd = () =>
    download(`${doc.title}.md`, fullMarkdown, "text/markdown;charset=utf-8")

  const exportJson = () =>
    download(
      `${doc.title}.json`,
      JSON.stringify(
        {
          title: doc.title,
          fileName: doc.fileName,
          language: doc.language,
          model: doc.modelUsed,
          pageCount: doc.pageCount,
          wordCount: doc.wordCount,
          avgConfidence: doc.avgConfidence,
          pages: doc.pages.map((p) => ({
            page: p.pageNo,
            markdown: p.markdown,
            wordCount: p.wordCount,
            confidence: p.confidence,
          })),
        },
        null,
        2,
      ),
      "application/json;charset=utf-8",
    )

  const onDelete = () => {
    if (!confirm(t("doc.deleteConfirm"))) return
    startTransition(async () => {
      await deleteDocument(doc.id)
      router.push("/archive")
    })
  }

  const tabs = [
    { id: "preview" as const, label: t("doc.preview"), icon: Eye },
    { id: "markdown" as const, label: t("doc.markdown"), icon: Code2 },
    ...(doc.fileDataUrl ? [{ id: "source" as const, label: t("doc.source"), icon: ImageIcon }] : []),
  ]

  return (
    <div className="mx-auto max-w-5xl">
      <Link
        href="/archive"
        className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-muted-foreground hover:text-foreground"
      >
        <Back className="h-4 w-4" />
        {t("doc.back")}
      </Link>

      {/* Header */}
      <div className="mb-6 flex flex-wrap items-start justify-between gap-4">
        <div className="min-w-0">
          <h1 className="text-2xl font-bold tracking-tight">{doc.title}</h1>
          <div className="mt-2 flex flex-wrap items-center gap-3 text-sm text-muted-foreground">
            <StatusBadge status={doc.status} />
            <span>{doc.fileName}</span>
            <span>·</span>
            <span>{formatBytes(doc.fileSize)}</span>
            <span>·</span>
            <span>{formatDate(doc.createdAt, lang)}</span>
            {doc.language && <Badge variant="outline">{doc.language.toUpperCase()}</Badge>}
          </div>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button variant="outline" size="sm" onClick={copyMarkdown}>
            {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
            {copied ? t("doc.copied") : t("doc.copy")}
          </Button>
          <Button variant="outline" size="sm" onClick={exportMd}>
            <Download className="h-4 w-4" />
            {t("doc.export.md")}
          </Button>
          <Button variant="outline" size="sm" onClick={exportJson}>
            <FileJson className="h-4 w-4" />
            {t("doc.export.json")}
          </Button>
          <Button
            variant="outline"
            size="sm"
            onClick={onDelete}
            disabled={pending}
            className="text-destructive hover:bg-destructive/10"
          >
            <Trash2 className="h-4 w-4" />
            {t("doc.delete")}
          </Button>
        </div>
      </div>

      {/* Stats */}
      <div className="mb-6 grid gap-3 sm:grid-cols-3">
        <Card className="p-4">
          <div className="text-sm text-muted-foreground">{t("doc.pages")}</div>
          <div className="mt-1 text-2xl font-bold">{formatNumber(doc.pageCount, lang)}</div>
        </Card>
        <Card className="p-4">
          <div className="text-sm text-muted-foreground">{t("dash.stat.words")}</div>
          <div className="mt-1 text-2xl font-bold">{formatNumber(doc.wordCount, lang)}</div>
        </Card>
        <Card className="p-4">
          <div className="mb-2 text-sm text-muted-foreground">{t("doc.confidence")}</div>
          <ConfidenceBar value={doc.avgConfidence} />
        </Card>
      </div>

      {doc.status === "failed" && (
        <Card className="mb-6 flex items-start gap-3 border-destructive/30 bg-destructive/5 p-4">
          <AlertCircle className="h-5 w-5 shrink-0 text-destructive" />
          <div>
            <p className="font-medium text-destructive">{t("status.failed")}</p>
            <p className="mt-1 text-sm text-muted-foreground">{doc.errorMessage}</p>
          </div>
        </Card>
      )}

      {doc.pages.length > 0 && (
        <>
          {/* Tabs */}
          <div className="mb-4 flex items-center gap-1 rounded-lg border border-border bg-card p-1">
            {tabs.map((tb) => {
              const Icon = tb.icon
              return (
                <button
                  key={tb.id}
                  onClick={() => setTab(tb.id)}
                  className={`flex flex-1 items-center justify-center gap-2 rounded-md px-3 py-2 text-sm font-medium transition-colors ${
                    tab === tb.id
                      ? "bg-primary text-primary-foreground"
                      : "text-muted-foreground hover:bg-secondary"
                  }`}
                >
                  <Icon className="h-4 w-4" />
                  {tb.label}
                </button>
              )
            })}
          </div>

          {/* Page selector */}
          {doc.pages.length > 1 && tab !== "source" && (
            <div className="mb-4 flex flex-wrap gap-2">
              {doc.pages.map((p, i) => (
                <button
                  key={p.id}
                  onClick={() => setActivePage(i)}
                  className={`rounded-md border px-3 py-1.5 text-sm font-medium transition-colors ${
                    activePage === i
                      ? "border-primary bg-primary/10 text-primary"
                      : "border-border text-muted-foreground hover:bg-secondary"
                  }`}
                >
                  {t("doc.page")} {formatNumber(i + 1, lang)}
                </button>
              ))}
            </div>
          )}

          <Card className="p-6">
            {tab === "preview" && current && (
              <div className="prose-ocr max-w-none">
                <ReactMarkdown remarkPlugins={[remarkGfm]}>{current.markdown}</ReactMarkdown>
              </div>
            )}
            {tab === "markdown" && current && (
              <pre className="overflow-x-auto whitespace-pre-wrap break-words font-mono text-sm leading-relaxed text-foreground">
                {current.markdown}
              </pre>
            )}
            {tab === "source" && doc.fileDataUrl && (
              <div className="flex justify-center">
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src={doc.fileDataUrl || "/placeholder.svg"}
                  alt={doc.title}
                  className="max-h-[80vh] rounded-lg border border-border"
                />
              </div>
            )}
            {tab !== "source" && current && (
              <div className="mt-4 flex items-center justify-between border-t border-border pt-4 text-sm text-muted-foreground">
                <span>
                  {formatNumber(current.wordCount, lang)} {t("doc.words")}
                </span>
                <div className="flex items-center gap-2">
                  <span>{t("doc.confidence")}</span>
                  <ConfidenceBar value={current.confidence} />
                </div>
              </div>
            )}
          </Card>
        </>
      )}

      {doc.pages.length === 0 && doc.status !== "failed" && (
        <Card className="flex flex-col items-center gap-3 p-12 text-center">
          <FileText className="h-10 w-10 text-muted-foreground" />
          <p className="text-muted-foreground">{t("status.processing")}</p>
        </Card>
      )}
    </div>
  )
}
