import request from './request'
import type { PageResult } from './container'

export interface AuditLog {
  id: number
  module: string
  operation: string
  target?: string
  paramsSummary?: string
  result: string
  errorMsg?: string
  durationMs?: number
  createdAt: string
}

export function listAuditLogs(params: {
  module?: string
  result?: string
  keyword?: string
  page?: number
  pageSize?: number
}): Promise<PageResult<AuditLog>> {
  return request.get('/audit/logs', { params })
}
