// Mistral Document AI — OCR client
// Docs: https://docs.mistral.ai/capabilities/document_ai/basic_ocr/

const MISTRAL_OCR_URL = "https://api.mistral.ai/v1/ocr"
export const OCR_MODEL = "mistral-ocr-latest"

export type OcrPage = {
  index: number
  markdown: string
  dimensions?: { dpi?: number; height?: number; width?: number } | null
}

export type OcrResult = {
  pages: OcrPage[]
  model: string
  pagesProcessed: number
}

type MistralOcrResponse = {
  pages?: Array<{
    index: number
    markdown?: string
    dimensions?: { dpi?: number; height?: number; width?: number } | null
  }>
  model?: string
  usage_info?: { pages_processed?: number; doc_size_bytes?: number }
}

/**
 * Runs Mistral OCR on a base64 data URL.
 * Images use the image_url document type; PDFs use document_url.
 */
export async function runOcr(dataUrl: string, fileType: string): Promise<OcrResult> {
  const apiKey = process.env.MISTRAL_API_KEY
  if (!apiKey) {
    throw new Error("MISTRAL_API_KEY is not configured")
  }

  const isPdf = fileType === "application/pdf" || dataUrl.startsWith("data:application/pdf")

  const document = isPdf
    ? { type: "document_url" as const, document_url: dataUrl }
    : { type: "image_url" as const, image_url: dataUrl }

  const res = await fetch(MISTRAL_OCR_URL, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({
      model: OCR_MODEL,
      document,
      include_image_base64: false,
    }),
  })

  if (!res.ok) {
    const text = await res.text().catch(() => "")
    throw new Error(`Mistral OCR failed (${res.status}): ${text.slice(0, 500)}`)
  }

  const data = (await res.json()) as MistralOcrResponse
  const pages: OcrPage[] = (data.pages ?? []).map((p) => ({
    index: p.index ?? 0,
    markdown: p.markdown ?? "",
    dimensions: p.dimensions ?? null,
  }))

  return {
    pages,
    model: data.model ?? OCR_MODEL,
    pagesProcessed: data.usage_info?.pages_processed ?? pages.length,
  }
}

/** Rough word count that handles both Arabic and Latin scripts. */
export function countWords(markdown: string): number {
  const cleaned = markdown
    .replace(/[#>*`_~\-|]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
  if (!cleaned) return 0
  return cleaned.split(" ").filter(Boolean).length
}

/**
 * Heuristic per-page confidence estimate. Mistral's basic OCR response does not
 * expose per-page confidence, so we approximate it from extraction density and
 * the ratio of recognizable word characters vs. replacement/garbage characters.
 */
export function estimateConfidence(markdown: string): number | null {
  const total = markdown.length
  if (total === 0) return null
  // count "good" characters: letters (Arabic + Latin), digits, common punctuation, whitespace
  const good = (markdown.match(/[\p{L}\p{N}\s.,،؛:؟?!()\[\]{}"'%/\\#>*`_~\-|=+@$]/gu) || []).length
  const ratio = good / total
  // map ratio (0..1) to a confidence band roughly 0.6..0.99
  const score = 0.6 + ratio * 0.39
  return Math.min(0.99, Math.max(0.5, Number(score.toFixed(2))))
}

export function detectLanguage(markdown: string): string {
  const arabic = (markdown.match(/[\u0600-\u06FF]/g) || []).length
  const latin = (markdown.match(/[A-Za-z]/g) || []).length
  if (arabic === 0 && latin === 0) return "unknown"
  if (arabic > latin * 1.2) return "ar"
  if (latin > arabic * 1.2) return "en"
  return "mixed"
}
