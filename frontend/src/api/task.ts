import request from './request'

export interface SysTask {
  id: number
  taskType: string
  taskName: string
  status: string
  params?: string
  result?: string
  errorMsg?: string
  progress: number
  output?: string
  createdAt: string
  startedAt?: string
  finishedAt?: string
}

export interface TaskPage {
  items: SysTask[]
  total: number
  page: number
  pageSize: number
}

export function listTasks(params: { status?: string; page?: number; pageSize?: number }): Promise<TaskPage> {
  return request.get('/tasks', { params })
}

export function getTask(id: number): Promise<SysTask> {
  return request.get(`/tasks/${id}`)
}

export function cancelTask(id: number) {
  return request.post(`/tasks/${id}/cancel`)
}
