"use client"

import { useRef, useState, useTransition } from "react"
import { useRouter } from "next/navigation"
import Image from "next/image"
import { UploadCloud, FileText, X, Loader2, AlertCircle, Sparkles } from "lucide-react"
import { useLanguage } from "@/components/language-provider"
import { Button, Card, Input } from "@/components/ui"
import { formatBytes } from "@/lib/utils"
import { processDocument } from "@/app/actions/documents"

const ACCEPTED = ["image/png", "image/jpeg", "image/jpg", "image/webp", "application/pdf"]
const MAX_SIZE = 20 * 1024 * 1024

function fileToDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(reader.result as string)
    reader.onerror = reject
    reader.readAsDataURL(file)
  })
}

export function UploadView() {
  const { t } = useLanguage()
  const router = useRouter()
  const inputRef = useRef<HTMLInputElement>(null)
  const [file, setFile] = useState<File | null>(null)
  const [preview, setPreview] = useState<string | null>(null)
  const [title, setTitle] = useState("")
  const [error, setError] = useState<string | null>(null)
  const [dragOver, setDragOver] = useState(false)
  const [pending, startTransition] = useTransition()

  const handleFile = (f: File | undefined) => {
    setError(null)
    if (!f) return
    if (!ACCEPTED.includes(f.type)) {
      setError(t("upload.error.type"))
      return
    }
    if (f.size > MAX_SIZE) {
      setError(t("upload.error.size"))
      return
    }
    setFile(f)
    setTitle(f.name.replace(/\.[^.]+$/, ""))
    if (f.type.startsWith("image/")) {
      setPreview(URL.createObjectURL(f))
    } else {
      setPreview(null)
    }
  }

  const reset = () => {
    setFile(null)
    setPreview(null)
    setTitle("")
    setError(null)
    if (inputRef.current) inputRef.current.value = ""
  }

  const onSubmit = () => {
    if (!file) return
    setError(null)
    startTransition(async () => {
      try {
        const dataUrl = await fileToDataUrl(file)
        const result = await processDocument({
          title: title.trim() || file.name,
          fileName: file.name,
          fileType: file.type,
          fileSize: file.size,
          dataUrl,
        })
        if (result.ok) {
          router.push(`/document/${result.id}`)
        } else {
          setError(result.error)
        }
      } catch (err) {
        setError(err instanceof Error ? err.message : "Upload failed")
      }
    })
  }

  return (
    <div className="mx-auto max-w-3xl">
      <div className="mb-8">
        <h1 className="text-2xl font-bold tracking-tight">{t("upload.title")}</h1>
        <p className="mt-1 text-muted-foreground">{t("upload.subtitle")}</p>
      </div>

      {!file ? (
        <Card
          role="button"
          tabIndex={0}
          onClick={() => inputRef.current?.click()}
          onKeyDown={(e) => (e.key === "Enter" || e.key === " ") && inputRef.current?.click()}
          onDragOver={(e) => {
            e.preventDefault()
            setDragOver(true)
          }}
          onDragLeave={() => setDragOver(false)}
          onDrop={(e) => {
            e.preventDefault()
            setDragOver(false)
            handleFile(e.dataTransfer.files?.[0])
          }}
          className={`flex cursor-pointer flex-col items-center gap-4 border-2 border-dashed p-12 text-center transition-colors ${
            dragOver ? "border-primary bg-primary/5" : "border-border hover:border-primary/50"
          }`}
        >
          <div className="flex h-16 w-16 items-center justify-center rounded-full bg-primary/10 text-primary">
            <UploadCloud className="h-8 w-8" />
          </div>
          <div>
            <p className="font-medium">{t("upload.drop")}</p>
            <p className="mt-1 text-sm text-muted-foreground">{t("upload.hint")}</p>
          </div>
          <input
            ref={inputRef}
            type="file"
            accept={ACCEPTED.join(",")}
            className="hidden"
            onChange={(e) => handleFile(e.target.files?.[0])}
          />
        </Card>
      ) : (
        <Card className="p-6">
          <div className="flex items-start gap-4">
            {preview ? (
              <Image
                src={preview}
                alt={file.name}
                width={96}
                height={96}
                className="h-24 w-24 rounded-lg border border-border object-cover"
              />
            ) : (
              <div className="flex h-24 w-24 items-center justify-center rounded-lg bg-secondary text-muted-foreground">
                <FileText className="h-10 w-10" />
              </div>
            )}
            <div className="min-w-0 flex-1">
              <label className="mb-1.5 block text-sm font-medium">{t("upload.selected")}</label>
              <Input value={title} onChange={(e) => setTitle(e.target.value)} disabled={pending} />
              <p className="mt-2 truncate text-sm text-muted-foreground">
                {file.name} · {formatBytes(file.size)}
              </p>
            </div>
            {!pending && (
              <Button variant="ghost" size="icon" onClick={reset} aria-label={t("upload.remove")}>
                <X className="h-5 w-5" />
              </Button>
            )}
          </div>

          {error && (
            <div className="mt-4 flex items-center gap-2 rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{error}</span>
            </div>
          )}

          <div className="mt-6 flex justify-end gap-3">
            {!pending && (
              <Button variant="outline" onClick={reset}>
                {t("upload.remove")}
              </Button>
            )}
            <Button onClick={onSubmit} disabled={pending}>
              {pending ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  {t("upload.processing")}
                </>
              ) : (
                <>
                  <Sparkles className="h-4 w-4" />
                  {t("upload.process")}
                </>
              )}
            </Button>
          </div>
        </Card>
      )}

      {error && !file && (
        <div className="mt-4 flex items-center gap-2 rounded-lg bg-destructive/10 px-3 py-2 text-sm text-destructive">
          <AlertCircle className="h-4 w-4 shrink-0" />
          <span>{error}</span>
        </div>
      )}
    </div>
  )
}
