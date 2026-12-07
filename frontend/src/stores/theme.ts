import { defineStore } from 'pinia'

export type ThemeName = 'light' | 'dark'

const STORAGE_KEY = 'dockerpilot_theme'

function systemTheme(): ThemeName {
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

export const useThemeStore = defineStore('theme', {
  state: () => ({
    theme: 'light' as ThemeName
  }),
  actions: {
    init() {
      const saved = localStorage.getItem(STORAGE_KEY)
      this.theme = saved === 'light' || saved === 'dark' ? saved : systemTheme()
      this.apply()
    },
    toggle() {
      this.theme = this.theme === 'dark' ? 'light' : 'dark'
      localStorage.setItem(STORAGE_KEY, this.theme)
      this.apply()
    },
    apply() {
      document.documentElement.classList.toggle('dark', this.theme === 'dark')
      document.querySelector('meta[name="theme-color"]')?.setAttribute(
        'content',
        this.theme === 'dark' ? '#101820' : '#f4f6f8'
      )
    }
  }
})
