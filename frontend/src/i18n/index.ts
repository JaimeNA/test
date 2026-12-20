import i18n from 'i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import { initReactI18next } from 'react-i18next'
import localeEN from './locales/en/translation.json'
import localeES from './locales/es/translation.json'

export const resources = {
  en: { translation: localeEN },
  es: { translation: localeES },
} as const

export const SUPPORTED_LANGUAGES = ['en', 'es'] as const
export type SupportedLanguage = (typeof SUPPORTED_LANGUAGES)[number]

void i18n
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    resources,
    fallbackLng: 'en',
    // "es-AR" -> "es"
    supportedLngs: SUPPORTED_LANGUAGES,
    nonExplicitSupportedLngs: true,
    load: 'languageOnly',
    // Keys are flat ("login.heading"), the same shape as the old messages.properties.
    keySeparator: false,
    interpolation: { escapeValue: false }, // React already escapes
    detection: {
      order: ['localStorage', 'navigator'],
      caches: ['localStorage'],
    },
  })

// Keep <html lang> in sync for screen readers and browser translation.
const syncHtmlLang = (lng: string) => {
  document.documentElement.lang = lng.split('-')[0]
}
syncHtmlLang(i18n.resolvedLanguage ?? i18n.language ?? 'en')
i18n.on('languageChanged', syncHtmlLang)

export default i18n
