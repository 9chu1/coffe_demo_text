import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'

const service = axios.create({
  // 默认走相对路径 /api（同源或 Vite 代理）；线上可通过 VITE_API_BASE_URL 指向独立后端地址
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000
})

// 请求拦截：自动携带 token
service.interceptors.request.use(
  (config) => {
    const authStore = useAuthStore()
    if (authStore.token) {
      config.headers.Authorization = `Bearer ${authStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截：统一处理后端 Result 结构
service.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res.code === 200) {
      return res.data
    }
    // 账号被禁用 / token 失效时后端业务码为 401（HTTP 状态仍为 200），需要清理登录态
    if (res.code === 401) {
      ElMessage.error(res.message || '登录已过期，请重新登录')
      const authStore = useAuthStore()
      authStore.logout()
      if (router.currentRoute.value.path !== '/login') {
        router.push('/login')
      }
    } else {
      ElMessage.error(res.message || '请求失败')
    }
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    const status = error.response ? error.response.status : null
    const resData = error.response ? error.response.data : null
    if (status === 401) {
      ElMessage.error('登录已过期，请重新登录')
      const authStore = useAuthStore()
      authStore.logout()
      router.push('/login')
    } else if (status === 403) {
      ElMessage.error(resData && resData.message ? resData.message : '没有操作权限')
    } else {
      ElMessage.error((resData && resData.message) || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default service
