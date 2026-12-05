import request from './request'
import i18n from '../i18n'

export interface SystemInfo {
  version: string
  javaVersion: string
  os: string
  arch: string
  dataDir: string
  dockerHost: string
  serverTime: string
}

export interface BackupInfo {
  name: string
  size: number
  createdAt: string
}

export interface HealthCheck {
  name: string
  status: string
  message: string
}

export interface RegistryMirrorState {
  status: 'AVAILABLE' | 'UNREACHABLE' | 'UNSUPPORTED'
  endpoint: string
  engineId: string | null
  engineName: string | null
  operatingSystem: string | null
  checkedAt: string
  mirrors: string[] | null
}

export const getSystemInfo = () => request.get('/system/info') as Promise<SystemInfo>
export const getSystemConfig = () => request.get('/system/config') as Promise<Record<string, string>>
export const updateSystemConfig = (values: Record<string, string>) => request.put('/system/config', values)
export const createBackup = () => request.post('/system/backup') as Promise<BackupInfo>
export const listBackups = () => request.get('/system/backups') as Promise<BackupInfo[]>
export const getSystemHealth = () => request.get('/system/health') as Promise<HealthCheck[]>
export const getRegistryMirrors = () =>
  request.get<RegistryMirrorState>('/system/registry-mirrors', { silent: true })

export async function downloadBackup(name: string) {
  const token = localStorage.getItem('dockerpilot_token') || ''
  const resp = await fetch(`/api/v1/system/backups/${encodeURIComponent(name)}/download`, {
    headers: { Authorization: `Bearer ${token}` }
  })
  if (!resp.ok) {
    throw new Error(i18n.global.t('error.downloadFailed'))
  }
  const blob = await resp.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = name
  link.click()
  URL.revokeObjectURL(url)
}

export function restoreBackup(file: File): Promise<string> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/system/restore', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
