import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

function handleUnauthorized() {
  const userStore = useUserStore()
  userStore.logout()
  const currentRoute = router.currentRoute.value
  if (currentRoute.path !== '/login') {
    router.push({
      path: '/login',
      query: currentRoute.fullPath && currentRoute.fullPath !== '/' ? { redirect: currentRoute.fullPath } : undefined
    })
  }
}

request.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers.Authorization = `Bearer ${userStore.token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      ElMessage.error(res.message || '请求失败')
      if (res.code === 401) {
        handleUnauthorized()
      }
      return Promise.reject(new Error(res.message || 'Error'))
    }
    return res
  },
  (error) => {
    const status = error.response?.status
    const serverMsg = error.response?.data?.message
    if (status === 401) {
      handleUnauthorized()
    }
    ElMessage.error(serverMsg || error.message || '网络异常，请检查网关是否启动')
    return Promise.reject(error)
  }
)

export default request
