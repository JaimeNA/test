import 'i18next'
import type { resources } from './i18n'

// Type-safe keys: t('login.headin') is a compile error.
declare module 'i18next' {
  interface CustomTypeOptions {
    defaultNS: 'translation'
    resources: (typeof resources)['en']
    keySeparator: false
  }
}
