import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store'
import router, { refreshAccess } from '@/router'

const service = axios.create({
  baseURL: '/api',
  timeout: 20000
})

// 请求拦截器：携带 Authorization Bearer token
service.interceptors.request.use(
  config => {
    const store = useUserStore()
    if (store.token) {
      config.headers.Authorization = 'Bearer ' + store.token
    }
    return config
  },
  error => Promise.reject(error)
)

function handleUnauthorized(msg) {
  const store = useUserStore()
  store.logout()
  ElMessage.error(msg || '登录已过期，请重新登录')
  if (router.currentRoute.value.path !== '/login') {
    router.replace('/login')
  }
}

// 响应拦截器：code===200 返回 data；code===401 清 token 跳登录；其他报错
service.interceptors.response.use(
  async response => {
    let res = response.data
    if (res instanceof Blob) {
      if (res.type.startsWith('image/') || res.type.includes('spreadsheetml.sheet')) return res
      res = JSON.parse(await res.text())
    }
    if (res && res.code === 200) {
      return res.data
    }
    if (res && res.code === 401) {
      handleUnauthorized(res.msg)
      return Promise.reject(new Error(res.msg || '登录已过期'))
    }
    if (res?.code === 403 && response.config.url !== '/auth/info') {
      refreshAccess(true).catch(() => {})
    }
    const msg = (res && res.msg) || '操作失败'
    if (!response.config.silent) ElMessage.error(msg)
    return Promise.reject(new Error(msg))
  },
  error => {
    const res = error.response && error.response.data
    const silent = !!(error.config && error.config.silent)
    if (res && res.code === 401) {
      handleUnauthorized(res.msg)
    } else if (res && res.code === 403) {
      if (!silent) ElMessage.error(res.msg || '无权限访问')
    } else {
      const status = error.response && error.response.status
      const msg = (res && res.msg) || (status ? '请求失败（HTTP ' + status + '）' : '网络异常，请确认后端服务已启动')
      if (!silent) ElMessage.error(msg)
    }
    return Promise.reject(error)
  }
)

export default service
