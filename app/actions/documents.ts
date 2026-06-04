"use server"

import { db } from "@/lib/db"
import { documents, documentPages } from "@/lib/db/schema"
import { and, desc, eq, ilike, sql } from "drizzle-orm"
import { revalidatePath } from "next/cache"
import {
  runOcr,
  countWords,
  estimateConfidence,
  detectLanguage,
  OCR_MODEL,
} from "@/lib/mistral"

export type ProcessResult =
  | { ok: true; id: number }
  | { ok: false; error: string }

export async function processDocument(input: {
  title: string
  fileName: string
  fileType: string
  fileSize: number
  dataUrl: string
}): Promise<ProcessResult> {
  // Store the original (images only — PDFs can be large) for preview.
  const storeOriginal = input.fileType.startsWith("image/")

  const [doc] = await db
    .insert(documents)
    .values({
      title: input.title || input.fileName,
      fileName: input.fileName,
      fileType: input.fileType,
      fileSize: input.fileSize,
      fileDataUrl: storeOriginal ? input.dataUrl : null,
      status: "processing",
      modelUsed: OCR_MODEL,
    })
    .returning({ id: documents.id })

  try {
    const result = await runOcr(input.dataUrl, input.fileType)

    let totalWords = 0
    const confidences: number[] = []
    const langs: string[] = []

    if (result.pages.length > 0) {
      await db.insert(documentPages).values(
        result.pages.map((p) => {
          const words = countWords(p.markdown)
          const conf = estimateConfidence(p.markdown)
          totalWords += words
          if (conf !== null) confidences.push(conf)
          langs.push(detectLanguage(p.markdown))
          return {
            documentId: doc.id,
            pageNo: p.index,
            markdown: p.markdown,
            wordCount: words,
            confidence: conf,
            dimensions: p.dimensions ?? null,
          }
        }),
      )
    }

    const avgConfidence =
      confidences.length > 0
        ? Number((confidences.reduce((a, b) => a + b, 0) / confidences.length).toFixed(2))
        : null

    const language =
      langs.includes("mixed") || (langs.includes("ar") && langs.includes("en"))
        ? "mixed"
        : langs.find((l) => l === "ar") ?? langs.find((l) => l === "en") ?? "unknown"

    await db
      .update(documents)
      .set({
        status: "completed",
        pageCount: result.pages.length,
        wordCount: totalWords,
        avgConfidence,
        language,
        completedAt: new Date(),
      })
      .where(eq(documents.id, doc.id))

    revalidatePath("/dashboard")
    revalidatePath("/archive")
    return { ok: true, id: doc.id }
  } catch (err) {
    const message = err instanceof Error ? err.message : "Unknown error"
    await db
      .update(documents)
      .set({ status: "failed", errorMessage: message })
      .where(eq(documents.id, doc.id))
    revalidatePath("/dashboard")
    revalidatePath("/archive")
    return { ok: false, error: message }
  }
}

export async function getDashboardStats() {
  const [row] = await db
    .select({
      docs: sql<number>`count(*)::int`,
      pages: sql<number>`coalesce(sum(${documents.pageCount}), 0)::int`,
      words: sql<number>`coalesce(sum(${documents.wordCount}), 0)::int`,
      avgConf: sql<number>`coalesce(avg(${documents.avgConfidence}), 0)::float`,
    })
    .from(documents)
    .where(eq(documents.status, "completed"))

  return {
    documents: row?.docs ?? 0,
    pages: row?.pages ?? 0,
    words: row?.words ?? 0,
    avgConfidence: row?.avgConf ?? 0,
  }
}

export async function listDocuments(query?: string) {
  if (query && query.trim()) {
    return db
      .select()
      .from(documents)
      .where(ilike(documents.title, `%${query.trim()}%`))
      .orderBy(desc(documents.createdAt))
  }
  return db.select().from(documents).orderBy(desc(documents.createdAt))
}

export async function getDocument(id: number) {
  const [doc] = await db.select().from(documents).where(eq(documents.id, id))
  if (!doc) return null
  const pages = await db
    .select()
    .from(documentPages)
    .where(eq(documentPages.documentId, id))
    .orderBy(documentPages.pageNo)
  return { ...doc, pages }
}

export async function deleteDocument(id: number) {
  await db.delete(documentPages).where(eq(documentPages.documentId, id))
  await db.delete(documents).where(eq(documents.id, id))
  revalidatePath("/dashboard")
  revalidatePath("/archive")
}

export type SearchHit = {
  documentId: number
  title: string
  pageNo: number
  snippet: string
}

export async function searchContent(query: string): Promise<SearchHit[]> {
  const q = query.trim()
  if (!q) return []
  const rows = await db
    .select({
      documentId: documentPages.documentId,
      pageNo: documentPages.pageNo,
      markdown: documentPages.markdown,
      title: documents.title,
    })
    .from(documentPages)
    .innerJoin(documents, eq(documents.id, documentPages.documentId))
    .where(ilike(documentPages.markdown, `%${q}%`))
    .limit(50)

  return rows.map((r) => {
    const idx = r.markdown.toLowerCase().indexOf(q.toLowerCase())
    const start = Math.max(0, idx - 60)
    const end = Math.min(r.markdown.length, idx + q.length + 60)
    const snippet =
      (start > 0 ? "…" : "") +
      r.markdown.slice(start, end).replace(/\s+/g, " ").trim() +
      (end < r.markdown.length ? "…" : "")
    return {
      documentId: r.documentId,
      title: r.title,
      pageNo: r.pageNo,
      snippet,
    }
  })
}
