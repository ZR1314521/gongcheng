import { defineStore } from 'pinia'
import http from '@/api/http'
export interface MenuItem { id: number; parent_id: number; name: string; type: string; path: string; icon: string; permission?: string }
export interface UserProfile { id: number; username: string; realName: string; roles: string[]; permissions: string[]; menus: MenuItem[] }
export const useAuthStore = defineStore('auth', {
  state: () => ({ token: localStorage.getItem('inkflow_token') || '', user: null as UserProfile | null, ready: false }),
  getters: { isLogged: state => !!state.token },
  actions: {
    async login(username: string, password: string) {
      const data = await http.post('/auth/login', { username, password }) as unknown as { token: string; user: UserProfile }
      this.token = data.token; this.user = data.user; localStorage.setItem('inkflow_token', data.token); this.ready = true
    },
    async fetchProfile() { try { this.user = await http.get('/auth/profile') as unknown as UserProfile } finally { this.ready = true } },
    has(permission: string) { return !!this.user?.permissions?.includes(permission) },
    async logout() { try { await http.post('/auth/logout') } catch {} this.token = ''; this.user = null; localStorage.removeItem('inkflow_token') }
  }
})
