import request from './request'
import type { PageResult, ContainerItem } from './container'
import type { SysTask } from './task'

export interface ComposeProject {
  id: number
  projectName: string
  description?: string
  projectDir: string
  composeFilePath: string
  envFilePath?: string
  source: string
  serviceCount: number
  lastDeployedAt?: string
  createdAt: string
  updatedAt: string
}

export interface ComposeVersionSummary {
  id: number
  versionNo: number
  changeNote?: string
  createdAt: string
}

export interface ComposeProjectDetail {
  project: ComposeProject
  yaml: string
  env: string
  versions: ComposeVersionSummary[]
}

export interface ComposeValidateResult {
  valid: boolean
  exitCode: number
  output: string
}

export interface ComposeVersion {
  id: number
  projectId: number
  versionNo: number
  yamlContent: string
  changeNote?: string
  createdAt: string
}

export interface ExternalProject {
  name: string
  workingDir?: string
  containerCount: number
}

export interface ComposeProjectPayload {
  name: string
  description?: string
  yaml: string
  env?: string
  source?: string
}

export function listProjects(params: {
  search?: string
  page?: number
  pageSize?: number
}): Promise<PageResult<ComposeProject>> {
  return request.get('/compose/projects', { params })
}

export function listExternalProjects(): Promise<ExternalProject[]> {
  return request.get('/compose/projects/external')
}

export function importDirectory(name: string, dir: string): Promise<ComposeProject> {
  return request.post('/compose/projects/import-dir', null, { params: { name, dir } })
}

export function createProject(payload: ComposeProjectPayload): Promise<ComposeProject> {
  return request.post('/compose/projects', payload)
}

export function getProject(id: number): Promise<ComposeProjectDetail> {
  return request.get(`/compose/projects/${id}`)
}

export function updateProject(id: number, payload: ComposeProjectPayload): Promise<ComposeProject> {
  return request.put(`/compose/projects/${id}`, payload)
}

export function deleteProject(id: number, removeVolumes: boolean, deleteFiles: boolean) {
  return request.delete(`/compose/projects/${id}`, { params: { removeVolumes, deleteFiles } })
}

export function validateProject(id: number): Promise<ComposeValidateResult> {
  return request.post(`/compose/projects/${id}/validate`)
}

export function upProject(id: number): Promise<SysTask> {
  return request.post(`/compose/projects/${id}/up`)
}

export function stopProject(id: number) {
  return request.post(`/compose/projects/${id}/stop`)
}

export function restartProject(id: number) {
  return request.post(`/compose/projects/${id}/restart`)
}

export function downProject(id: number, removeVolumes: boolean): Promise<SysTask> {
  return request.post(`/compose/projects/${id}/down`, null, { params: { removeVolumes } })
}

export function projectLogs(id: number, tail = 200): Promise<string> {
  return request.get(`/compose/projects/${id}/logs`, { params: { tail } })
}

export function projectContainers(id: number): Promise<ContainerItem[]> {
  return request.get(`/compose/projects/${id}/containers`)
}

export function listVersions(id: number): Promise<ComposeVersionSummary[]> {
  return request.get(`/compose/projects/${id}/versions`)
}

export function getVersion(id: number, versionNo: number): Promise<ComposeVersion> {
  return request.get(`/compose/projects/${id}/versions/${versionNo}`)
}

export function restoreVersion(id: number, versionNo: number): Promise<ComposeProjectDetail> {
  return request.post(`/compose/projects/${id}/versions/${versionNo}/restore`)
}
