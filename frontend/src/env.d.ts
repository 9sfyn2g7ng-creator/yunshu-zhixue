/// <reference types="vite/client" />

/** Vite mode 注入：student / admin */
declare const __APP_SCOPE__: 'student' | 'admin'

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}