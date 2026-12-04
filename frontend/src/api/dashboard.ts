import request from './request'

export interface ExitedContainer {
  id: string
  name: string
  status: string
}

export interface DashboardSummary {
  connected: boolean
  engineVersion?: string
  apiVersion?: string
  error?: string
  osType?: string
  osVersion?: string
  architecture?: string
  kernelVersion?: string
  cpuCount?: number
  containerTotal: number
  containersRunning: number
  containersStopped: number
  containersPaused: number
  imageCount: number
  networkCount: number
  volumeCount: number
  cpuPercent?: number
  memTotal?: number
  memUsed?: number
  diskTotal?: number
  diskUsed?: number
  recentExited: ExitedContainer[]
}

export function getDashboardSummary(): Promise<DashboardSummary> {
  return request.get('/dashboard/summary', { silent: true })
}
