import request from './request'

export interface DockerConnectionStatus {
  connected: boolean
  engineVersion?: string
  apiVersion?: string
  error?: string
}

export function getDockerConnection(): Promise<DockerConnectionStatus> {
  return request.get('/docker/connection')
}
