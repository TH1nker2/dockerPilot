import request from './request'
import type { ContainerRef } from './network'

export interface VolumeItem {
  name: string
  driver: string
  mountpoint: string
  scope?: string
}

export interface VolumeDetail extends VolumeItem {
  labels?: Record<string, string>
  options?: Record<string, string>
  containers: ContainerRef[]
}

export function listVolumes(search?: string): Promise<VolumeItem[]> {
  return request.get('/volumes', { params: { search } })
}

export function getVolume(name: string): Promise<VolumeDetail> {
  return request.get(`/volumes/${name}`)
}

export function createVolume(name: string, driver: string) {
  return request.post('/volumes', { name, driver })
}

export function removeVolume(name: string, force = false) {
  return request.delete(`/volumes/${name}`, { params: { force }, silent: !force })
}

export function volumeContainers(name: string): Promise<ContainerRef[]> {
  return request.get(`/volumes/${name}/containers`)
}
