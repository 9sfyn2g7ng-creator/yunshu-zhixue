import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean
    scope?: 'student' | 'admin'
    superAdminOnly?: boolean
    roles?: string[]
    title?: string
  }
}