"use client"

import { Badge } from "@/components/ui"
import { useLanguage } from "@/components/language-provider"
import { cn } from "@/lib/utils"
import type { TranslationKey } from "@/lib/i18n"
import { CheckCircle2, Clock, Loader2, XCircle } from "lucide-react"

export function StatusBadge({ status }: { status: string }) {
  const { t } = useLanguage()
  const map: Record<string, { variant: "success" | "warning" | "destructive" | "default"; icon: typeof Clock; key: TranslationKey }> = {
    completed: { variant: "success", icon: CheckCircle2, key: "status.completed" },
    processing: { variant: "warning", icon: Loader2, key: "status.processing" },
    pending: { variant: "default", icon: Clock, key: "status.pending" },
    failed: { variant: "destructive", icon: XCircle, key: "status.failed" },
  }
  const conf = map[status] ?? map.pending
  const Icon = conf.icon
  return (
    <Badge variant={conf.variant}>
      <Icon className={cn("h-3.5 w-3.5", status === "processing" && "animate-spin")} />
      {t(conf.key)}
    </Badge>
  )
}

export function ConfidenceBar({ value, className }: { value: number | null; className?: string }) {
  if (value === null || value === undefined) {
    return <span className="text-xs text-muted-foreground">—</span>
  }
  const pct = Math.round(value * 100)
  const color =
    pct >= 85 ? "bg-success" : pct >= 70 ? "bg-warning" : "bg-destructive"
  return (
    <div className={cn("flex items-center gap-2", className)}>
      <div className="h-2 w-20 overflow-hidden rounded-full bg-secondary">
        <div className={cn("h-full rounded-full", color)} style={{ width: `${pct}%` }} />
      </div>
      <span className="text-xs font-medium tabular-nums">{pct}%</span>
    </div>
  )
}
