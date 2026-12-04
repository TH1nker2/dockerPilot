import { useI18n } from 'vue-i18n'

export function useStatusLabel() {
  const { t, te } = useI18n()

  return (value?: string | null) => {
    if (!value) {
      return '—'
    }
    const key = `status.${value.toLowerCase()}`
    return te(key) ? t(key) : value
  }
}
