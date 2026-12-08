import request from './request'

export interface HostView {
  cpuPercent?: number
  memTotal?: number
  memUsed?: number
  diskTotal?: number
  diskUsed?: number
}

export interface HostMetric extends HostView {
  id: number
  sampledAt: string
}

export interface ContainerView {
  containerId: string
  containerName: string
  cpuPercent: number
  memUsage: number
  memLimit: number
  netRx: number
  netTx: number
  blockRead: number
  blockWrite: number
  pids: number
}

export interface ContainerMetric {
  id: number
  containerId: string
  containerName?: string
  cpuPercent?: number
  memUsage?: number
  memLimit?: number
  netRx?: number
  netTx?: number
  blockRead?: number
  blockWrite?: number
  pids?: number
  sampledAt: string
}

export const getHost = () => request.get('/monitor/host') as Promise<HostView>
export const getHostHistory = (minutes = 30) =>
  request.get('/monitor/host/history', { params: { minutes } }) as Promise<HostMetric[]>
export const getContainers = () => request.get('/monitor/containers') as Promise<ContainerView[]>
export const getContainerHistory = (id: string, minutes = 30) =>
  request.get(`/monitor/containers/${id}/history`, { params: { minutes } }) as Promise<ContainerMetric[]>
