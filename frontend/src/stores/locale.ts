import { defineStore } from 'pinia'
import { i18n } from '../i18n'

export type LocaleName = 'zh-CN' | 'en-US'

export const useLocaleStore = defineStore('locale', {
  state: () => ({
    locale: i18n.global.locale.value as LocaleName
  }),
  actions: {
    setLocale(locale: LocaleName) {
      this.locale = locale
      i18n.global.locale.value = locale
      localStorage.setItem('dockerpilot_locale', locale)
      document.documentElement.lang = locale
    },
    init() {
      this.setLocale(this.locale)
    }
  }
})
