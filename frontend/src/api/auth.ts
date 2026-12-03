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

export function changePassword(oldPassword: string, newPassword: string) {
  return request.post('/auth/password', { oldPassword, newPassword })
}
