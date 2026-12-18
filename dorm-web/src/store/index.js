import { defineStore } from 'pinia'
import { getMenus } from '@/utils/menu'

const TOKEN_KEY = 'dorm_web_token'
let pending

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: null
  }),
  getters: {
    roleId: state => state.user?.roleId || 0,
    roleName: state => state.user?.roleName || '',
    realName: state => state.user?.realName || state.user?.username || '',
    permissions: state => state.user?.permissions || [],
    can() { return key => this.permissions.includes(key) },
    menus() { return getMenus(this.permissions, this.roleId) },
    landingPath() {
      const first = this.menus[0]
      return first?.path || first?.children?.[0]?.path || '/no-access'
    }
  },
  actions: {
    login({ token, user }) {
      this.token = token
      this.user = user
      localStorage.setItem(TOKEN_KEY, token)
      localStorage.removeItem('dorm_web_user')
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem('dorm_web_user')
    },
    async refreshUser(force = false) {
      const token = this.token
      if (!token) return
      if (!force && pending?.token === token) return pending.promise
      const task = { token }
      pending = task
      task.promise = import('@/utils/request').then(({ default: api }) =>
        api.get('/auth/info', { silent: true })
      ).then(user => {
        if (this.token === token && pending === task) this.user = user
      }).finally(() => {
        if (pending === task) pending = null
      })
      return task.promise
    }
  }
})
