import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
const http = axios.create({ baseURL: '/api/v1', timeout: 20000 })
http.interceptors.request.use(config => { const token = localStorage.getItem('inkflow_token'); if (token) config.headers.Authorization = `Bearer ${token}`; return config })
http.interceptors.response.use(response => {
  if (response.config.responseType === 'blob') return response
  const body = response.data
  if (body && body.code !== 0) { ElMessage.error(body.message || '操作未完成'); return Promise.reject(new Error(body.message)) }
  return body?.data
}, error => {
  if (error.response?.status === 401) { localStorage.removeItem('inkflow_token'); router.push('/login'); ElMessage.warning('登录状态已失效，请重新登录') }
  else if (error.response?.status === 403) ElMessage.error('当前角色没有此操作权限')
  else ElMessage.error(error.response?.data?.message || '网络连接异常，请稍后重试')
  return Promise.reject(error)
})
export async function download(url: string, data: unknown, filename: string) {
  const response = await http.post(url, data, { responseType: 'blob' }) as unknown as { data: Blob }
  const blobUrl = URL.createObjectURL(response.data); const a = document.createElement('a'); a.href = blobUrl; a.download = filename; a.click(); URL.revokeObjectURL(blobUrl)
}
export default http
