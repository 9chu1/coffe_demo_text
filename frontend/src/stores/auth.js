import { defineStore } from 'pinia'

const TOKEN_KEY = 'coffee_token'
const USER_KEY = 'coffee_user'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  }),
  getters: {
    isLogin: (state) => !!state.token,
    role: (state) => (state.user ? state.user.role : ''),
    userId: (state) => (state.user ? state.user.id : null)
  },
  actions: {
    setLogin(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem(TOKEN_KEY, token)
      localStorage.setItem(USER_KEY, JSON.stringify(user))
    },
    // 个人资料保存后同步顶栏 / 本地存储中的用户信息
    updateUser(patch) {
      if (!this.user) return
      this.user = { ...this.user, ...patch }
      localStorage.setItem(USER_KEY, JSON.stringify(this.user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})
