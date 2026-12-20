import { defineStore } from 'pinia'
import request from '@/utils/request'

// 购物车角标数量：只在顾客端使用；任何页面改动购物车后调用 refresh() 或 setCount()
export const useCartStore = defineStore('cart', {
  state: () => ({ count: 0 }),
  actions: {
    setCount(n) {
      this.count = Number(n) || 0
    },
    async refresh() {
      try {
        const data = await request.get('/cart')
        const items = (data && data.items) || []
        this.count = items.reduce((sum, it) => sum + (Number(it.quantity) || 0), 0)
      } catch (e) {
        // 未登录或网络异常时不打断页面
      }
    },
    clear() {
      this.count = 0
    }
  }
})
