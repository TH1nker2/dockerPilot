import request from './request'
import { fetchResource } from './errorMessages'
import i18n from '../i18n'

export interface ContainerItem {
  self?: boolean
  id: string
  name: string
  image: string
  state: string
  status: string
  created: number
  ports: string
  composeProject?: string
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  pageSize: number
}

export interface ContainerDetail {
  id: string
  name: string
  image: string
  imageId: string
  state: string
  running: boolean
  created: string
  env: string[]
  cmd: string[]
  entrypoint: string[]
  ports: string[]
  binds: string[]
  networks: string[]
  restartPolicy: string
  privileged: boolean
  healthStatus?: string
}

export function listContainers(params: {
  search?: string
  status?: string
  page?: number
  pageSize?: number
}): Promise<PageResult<ContainerItem>> {
  return request.get('/containers', { params })
}

export function getContainer(id: string): Promise<ContainerDetail> {
  return request.get(`/containers/${id}`)
}

export interface ContainerCreatePayload {
  image: string
  name?: string
  command?: string
  entrypoint?: string
  env?: string[]
  ports?: string[]
  binds?: string[]
  network?: string
  restartPolicy?: string
  privileged?: boolean
  dns?: string[]
  cpuLimit?: number
  memoryLimit?: number
}

export function createContainer(payload: ContainerCreatePayload): Promise<{ id: string }> {
  return request.post('/containers', payload)
}

export function startContainer(id: string) {
  return request.post(`/containers/${id}/start`)
}

export function stopContainer(id: string) {
  return request.post(`/containers/${id}/stop`)
}

export function restartContainer(id: string) {
  return request.post(`/containers/${id}/restart`)
}

export function pauseContainer(id: string) {
  return request.post(`/containers/${id}/pause`)
}

export function resumeContainer(id: string) {
  return request.post(`/containers/${id}/resume`)
}

export function removeContainer(id: string, force = true) {
  return request.delete(`/containers/${id}`, { params: { force } })
}

export function renameContainer(id: string, name: string) {
  return request.post(`/containers/${id}/rename`, null, { params: { name } })
}

export async function downloadContainerLogs(id: string) {
  const token = localStorage.getItem('dockerpilot_token') || ''
  const resp = await fetchResource(`/api/v1/containers/${id}/logs/download?tail=2000`, {
    headers: { Authorization: `Bearer ${token}` }
  }, 'container.logsFailed')
  const blob = await resp.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `container-${id.slice(0, 12)}.log`
  link.click()
  URL.revokeObjectURL(url)
}

export async function streamContainerLogs(
  id: string,
  signal: AbortSignal,
  onOpen: () => void,
  onMessage: (text: string) => void
): Promise<void> {
  const token = localStorage.getItem('dockerpilot_token') || ''
  const resp = await fetchResource(`/api/v1/containers/${id}/logs?tail=300&timestamps=true`, {
    signal,
    headers: {
      Authorization: `Bearer ${token}`,
      Accept: 'text/event-stream'
    }
  }, 'error.logRequestFailed')
  if (!resp.body) {
    throw new Error(i18n.global.t('error.logRequestFailed'))
  }
  const reader = resp.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  try {
    if (signal.aborted) return
    onOpen()
    while (!signal.aborted) {
      const { done, value } = await reader.read()
      if (done || signal.aborted) {
        break
      }
      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''
      for (const line of lines) {
        if (line.startsWith('data:')) {
          onMessage(line.slice(5).replace(/^\s/, ''))
        }
      }
    }
  } finally {
    reader.releaseLock()
  }
}
