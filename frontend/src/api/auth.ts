import request from './request'

export function login(payload: { username: string; password: string }) {
  return request.post('/auth/login', payload)
}

export function logout() {
  return request.post('/auth/logout')
}

export function me() {
  return request.get('/auth/me')
}
