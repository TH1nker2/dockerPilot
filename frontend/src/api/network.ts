import request from './request'

export interface NetworkItem {
  id: string
  name: string
  driver: string
  scope?: string
  subnet?: string
  gateway?: string
  containerCount: number
}

export interface ContainerRef {
  id: string
  name: string
}

export interface NetworkDetail extends NetworkItem {
  internal?: boolean
  attachable?: boolean
  containers: ContainerRef[]
}

export function listNetworks(search?: string): Promise<NetworkItem[]> {
  return request.get('/networks', { params: { search } })
}

export function getNetwork(id: string): Promise<NetworkDetail> {
  return request.get(`/networks/${id}`)
}

export function createNetwork(name: string, driver: string) {
  return request.post('/networks', { name, driver })
}

export function removeNetwork(id: string) {
  return request.delete(`/networks/${id}`)
}

export function networkContainers(id: string): Promise<ContainerRef[]> {
  return request.get(`/networks/${id}/containers`)
}

export function connectNetwork(id: string, containerId: string) {
  return request.post(`/networks/${id}/connect`, null, { params: { containerId } })
}

export function disconnectNetwork(id: string, containerId: string) {
  return request.post(`/networks/${id}/disconnect`, null, { params: { containerId } })
}
