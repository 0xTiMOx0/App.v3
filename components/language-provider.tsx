"use client"

import { createContext, useContext, useEffect, useState, useCallback } from "react"
import { dictionaries, getDir, type Lang, type TranslationKey } from "@/lib/i18n"

type LanguageContextValue = {
  lang: Lang
  dir: "rtl" | "ltr"
  t: (key: TranslationKey) => string
  setLang: (lang: Lang) => void
  toggleLang: () => void
}

const LanguageContext = createContext<LanguageContextValue | null>(null)

export function LanguageProvider({ children }: { children: React.ReactNode }) {
  const [lang, setLangState] = useState<Lang>("ar")

  useEffect(() => {
    const stored = (typeof window !== "undefined" && window.localStorage.getItem("lang")) as Lang | null
    if (stored === "ar" || stored === "en") setLangState(stored)
  }, [])

  useEffect(() => {
    const dir = getDir(lang)
    document.documentElement.lang = lang
    document.documentElement.dir = dir
  }, [lang])

  const setLang = useCallback((next: Lang) => {
    setLangState(next)
    if (typeof window !== "undefined") window.localStorage.setItem("lang", next)
  }, [])

  const toggleLang = useCallback(() => {
    setLang(lang === "ar" ? "en" : "ar")
  }, [lang, setLang])

  const t = useCallback(
    (key: TranslationKey) => (dictionaries[lang] as Record<string, string>)[key] ?? key,
    [lang],
  )

  return (
    <LanguageContext.Provider value={{ lang, dir: getDir(lang), t, setLang, toggleLang }}>
      {children}
    </LanguageContext.Provider>
  )
}

export function useLanguage() {
  const ctx = useContext(LanguageContext)
  if (!ctx) throw new Error("useLanguage must be used within LanguageProvider")
  return ctx
}
