import request from './request'
import i18n from '../i18n'

export function getSystemLogs(lines = 200, keyword?: string): Promise<string> {
  return request.get('/logs/system', { params: { lines, keyword } })
}

export async function downloadSystemLog() {
  const token = localStorage.getItem('dockerpilot_token') || ''
  const resp = await fetch('/api/v1/logs/system/download', {
    headers: { Authorization: `Bearer ${token}` }
  })
  if (!resp.ok) {
    throw new Error(i18n.global.t('error.downloadFailed'))
  }
  const blob = await resp.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'docker-pilot.log'
  link.click()
  URL.revokeObjectURL(url)
}
