import { responseMessage } from './errorMessages'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import i18n from '../i18n'

export class ApiError extends Error {
  readonly code?: number

  constructor(message: string, code?: number) {
    super(message)
    this.name = 'ApiError'
    this.code = code
  }
}

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 30000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('dockerpilot_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 0) {
      return body.data
    }
    if (body && body.code === 401) {
      localStorage.removeItem('dockerpilot_token')
      localStorage.removeItem('dockerpilot_username')
      sessionStorage.setItem('dockerpilot_login_expired', '1')
      window.location.href = '/login'
      return Promise.reject(new ApiError(i18n.global.t('error.401'), 401))
    }
    const message = responseMessage(body?.code, body?.message)
    if (!(response.config as any).silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new ApiError(message, body?.code))
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.removeItem('dockerpilot_token')
      localStorage.removeItem('dockerpilot_username')
      sessionStorage.setItem('dockerpilot_login_expired', '1')
      window.location.href = '/login'
    }
    const code = error.response?.data?.code ?? error.response?.status
    const fallback = error.response ? 'error.generic' : error.code === 'ECONNABORTED' ? 'error.timeout' : 'error.network'
    const message = responseMessage(code, error.response?.data?.message, fallback)
    if (error.response?.status !== 401 && !(error.config as any)?.silent) {
      ElMessage.error(message)
    }
    return Promise.reject(new ApiError(message, code))
  }
)

export interface RequestClient {
  get<T = any>(url: string, config?: any): Promise<T>
  post<T = any>(url: string, data?: any, config?: any): Promise<T>
  put<T = any>(url: string, data?: any, config?: any): Promise<T>
  delete<T = any>(url: string, config?: any): Promise<T>
}

export default request as unknown as RequestClient
