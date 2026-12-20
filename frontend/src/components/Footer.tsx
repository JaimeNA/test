import { useTranslation } from 'react-i18next'
import LanguageSwitcher from './LanguageSwitcher'

export default function Footer() {
  const { t } = useTranslation()
  return (
    <footer className="paw-footer">
      <span>{t('footer.copyright', { year: new Date().getFullYear() })}</span>
      <div style={{ marginTop: 10, display: 'flex', justifyContent: 'center' }}>
        <LanguageSwitcher />
      </div>
    </footer>
  )
}
