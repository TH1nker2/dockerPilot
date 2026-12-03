import { createI18n } from 'vue-i18n'
import zhCN from '../locales/zh-CN'
import enUS from '../locales/en-US'

const saved = localStorage.getItem('dockerpilot_locale')
const browserLocale = navigator.language?.toLowerCase().startsWith('zh') ? 'zh-CN' : 'en-US'
const initialLocale = saved === 'zh-CN' || saved === 'en-US' ? saved : browserLocale

export const i18n = createI18n({
  legacy: false,
  locale: initialLocale,
  fallbackLocale: 'zh-CN',
  missingWarn: false,
  fallbackWarn: false,
  missing: (_locale, key) => (key.startsWith('ui.') ? key.slice(3) : key),
  messages: {
    'zh-CN': zhCN,
    'en-US': enUS
  }
})

export default i18n
