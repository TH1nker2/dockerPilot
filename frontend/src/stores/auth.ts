import { defineStore } from 'pinia'
import { login as loginApi } from '../api/auth'

interface LoginResult {
  token: string
  username: string
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('dockerpilot_token') || '',
    username: localStorage.getItem('dockerpilot_username') || ''
  }),
  actions: {
    async login(username: string, password: string) {
      const data = (await loginApi({ username, password })) as LoginResult
      this.token = data.token
      this.username = data.username
      localStorage.setItem('dockerpilot_token', data.token)
      localStorage.setItem('dockerpilot_username', data.username)
    },
    logout() {
      this.token = ''
      this.username = ''
      localStorage.removeItem('dockerpilot_token')
      localStorage.removeItem('dockerpilot_username')
    }
  }
})
