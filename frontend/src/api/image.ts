import request from './request'
import type { PageResult } from './container'
import type { SysTask } from './task'

export interface ImageItem {
  id: string
  repoTags: string[]
  repoDigests: string[]
  size: number
  created: number
  containers: number
}

export interface ImageDetail {
  id: string
  repoTags: string[]
  repoDigests: string[]
  size: number
  created: string
  os: string
  author: string
  cmd: string[]
  env: string[]
}

export function listImages(params: {
  search?: string
  page?: number
  pageSize?: number
}): Promise<PageResult<ImageItem>> {
  return request.get('/images', { params })
}

export function getImage(id: string): Promise<ImageDetail> {
  return request.get(`/images/${id}`)
}

export function pullImage(repository: string, tag: string) {
  return request.post('/images/pull', { repository, tag })
}

export function tagImage(imageId: string, repository: string, tag: string) {
  return request.post('/images/tag', { imageId, repository, tag })
}

export function pushImage(repository: string, tag: string) {
  return request.post('/images/push', { repository, tag })
}

export function removeImage(id: string, force = true) {
  return request.delete(`/images/${id}`, { params: { force } })
}

export function imageContainers(id: string) {
  return request.get(`/images/${id}/containers`)
}

export function importImage(file: File, onProgress?: (percent: number) => void): Promise<SysTask> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/images/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (event: { loaded: number; total?: number }) => {
      if (onProgress && event.total) {
        onProgress(Math.round((event.loaded * 100) / event.total))
      }
    }
  })
}

export function exportImages(images: string[]): Promise<SysTask> {
  return request.post('/images/export', { images })
}

export function buildImage(file: File, tag: string, dockerfile?: string): Promise<SysTask> {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('tag', tag)
  if (dockerfile) {
    formData.append('dockerfile', dockerfile)
  }
  return request.post('/images/build', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export async function downloadExport(taskId: number, filename?: string) {
  const token = localStorage.getItem('dockerpilot_token') || ''
  const resp = await fetch(`/api/v1/images/export/${taskId}/download`, {
    headers: { Authorization: `Bearer ${token}` }
  })
  if (!resp.ok) {
    let message = `下载失败: HTTP ${resp.status}`
    try {
      const body = await resp.json()
      message = body.message || message
    } catch {
      // 忽略非 JSON 响应
    }
    throw new Error(message)
  }
  const blob = await resp.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename || `dockerpilot-export-${taskId}.tar`
  link.click()
  URL.revokeObjectURL(url)
}
