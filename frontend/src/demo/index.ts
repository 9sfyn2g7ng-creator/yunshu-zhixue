import axios from 'axios'
import { http, rawHttp } from '@/api/client'
import { setAccessToken } from '@/api/session'
import { demoAdapter } from './adapter'

/**
 * 演示模式：所有 API 请求由内存数据响应，并预置一个已登录学员，
 * 用于 GitHub Pages 等纯静态托管环境展示真实前端界面。
 */
export function installDemo(): void {
  axios.defaults.adapter = demoAdapter
  http.defaults.adapter = demoAdapter
  rawHttp.defaults.adapter = demoAdapter
  setAccessToken('student', 'demo-token')
}