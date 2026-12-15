# 云枢智学前端

Vue 3 + TypeScript + Vite + Vue Router + Pinia + Axios + Element Plus。

学员端与管理端使用**两个构建入口 / 两个端口**，共享同一套代码库：

| 端 | 开发端口 | 路由前缀 | 构建产物 |
|---|---|---|---|
| 学员端 | `5173` | `/` | `dist/student` |
| 管理端 | `5174` | `/admin` | `dist/admin` |

## 页面主题（2026-12-08）

- 学员端采用已选定的极光玻璃方案：首页、登录、注册 / 找回密码及学习、刷题、错题、面试、个人中心使用深蓝底和青紫色主题。
- 学员登录保留双栏结构、密码 / 验证码切换及原有注册和找回密码入口；首页统计栏横向排列，课程图片仍来自课程数据。
- 管理端采用白底淡紫方案：白色侧栏、浅紫导航选中态、轻量表格分隔；后台登录使用同一套浅色样式。
- `main.ts` 根据 `APP_SCOPE` 在 `html` 设置 `student-aurora` 或 `admin-clean`，使下拉框、提示、弹窗等传送到 `body` 的组件继承当前端的主题。
- 样式入口：`styles/student-aurora.css`、`styles/student-home.css`、`styles/admin-clean.css`。极光素材为 `assets/theme/aurora.png`。
- 学员导航和页脚在组件中直接使用 `--student-header-*`、`--student-nav-*` 和 `--student-footer-bg`，避免路由加载时组件 scoped 样式覆盖深色主题。
- 学员端背景缓慢移动、内容依次入场、卡片悬停和封面轻微放大；开启系统“减少动态效果”时停用动画。管理端保留轻微交互反馈。
- 选定效果图保存在 `docs/design/references/`。效果图中的账号、课程数量和封面仅为设计示意，运行页面使用接口实际数据；未添加业务功能。

## 本地运行

```bash
pnpm install
pnpm dev
```

`pnpm dev` 会同时启动：

- 学员端：<http://127.0.0.1:5173>
- 管理端：<http://127.0.0.1:5174/admin/login>

也可以分开启动：

```bash
pnpm dev:student   # 5173
pnpm dev:admin     # 5174
```

Vite 会把 `/api`、`/healthz`、`/readyz` 代理到 `http://127.0.0.1:8080`；可通过 `VITE_BACKEND_URL` 覆盖。

开发账号：

| 角色 | 账号 | 密码 |
|---|---|---|
| 学员 | `13800000000` | `Student@123` |
| 后台 | `admin` | 本地 `SEED_ADMIN_PASSWORD` 配置 |

验证码固定 `123456`（由后端 dev 配置控制）。

## 脚本

```bash
pnpm dev            # 同时启动 5173 / 5174
pnpm dev:student    # 仅学员端
pnpm dev:admin      # 仅管理端
pnpm build          # 类型检查 + 构建两端
pnpm build:student  # 仅构建学员端
pnpm build:admin    # 仅构建管理端
pnpm preview:student
pnpm preview:admin
pnpm type-check     # 仅类型检查
```

## 结构

```text
src/
├─ api/            # Axios 封装、会话 token、按领域请求
├─ components/     # common / admin / student 通用组件
├─ composables/    # 验证码倒计时等
├─ config/app.ts   # APP_SCOPE、跨端地址
├─ layouts/        # StudentLayout / AdminLayout
├─ router/         # 按 APP_SCOPE 注册学员端或管理端路由
├─ stores/         # Pinia 登录态
├─ styles/         # tokens.css、app.css、admin.css
├─ types/api/      # 接口类型
└─ views/          # student/*、admin/*、NotFound
```

### 两端隔离

- `vite --mode student` 注入 `__APP_SCOPE__=student`，只注册学员端路由；管理端页面不进入学员端产物。
- `vite --mode admin` 注入 `__APP_SCOPE__=admin`，只注册管理端路由；学员端页面不进入管理端产物。
- 页面加载时 `auth.restore()` 只恢复本端会话，避免跨端串登录。
- 学员端不提供管理端入口；管理端「返回学员端」打开 5173。

## 认证流程

- Access token 只保存在内存（`api/session.ts`），不写入 localStorage。
- Refresh token 由后端写入 httpOnly Cookie，两端 Cookie 路径不同。
- 页面刷新时，路由守卫调用 `auth.restore()`：通过本端 refresh Cookie 换取新 access；学员端再拉取 `/me`。
- Axios 响应拦截器遇到 401 时自动刷新并重试一次；刷新失败清除 token 并跳转本端登录。
- 学员与后台使用不同的 JWT 签名域，互不影响。

## 构建与部署

```bash
pnpm build
```

产物：

- `dist/student`：由学员端 Nginx `server` 托管。
- `dist/admin`：由管理端 Nginx `server` 托管。

`Dockerfile` 使用 Node 构建 + Nginx 托管；`nginx.conf` 提供两个 `server`：

- `80`：学员端
- `8081`：管理端

两端都把 `/api/v1` 反代到 `backend:8080`。管理端「返回学员端」的地址在开发环境默认使用当前 hostname + `5173`，生产构建默认使用 hostname（80/443）；自定义域名或端口时用 `VITE_STUDENT_APP_URL` 覆盖。

## 说明

- 端内路由按需懒加载；`element-plus` 与 `vue-vendor` 单独分包。
- 学员端已实现：登录 / 注册 / 找回密码、首页、学习（学习路线 / 我的学习：学习历史、课程收藏、课程笔记、学习计划）、刷题 / 模考 / 错题本、AI 面试与报告、个人中心（资料 / 头像 / 注销）与历史。
- 管理端已实现：后台登录、数据看板、内容管理、题库管理、学员管理、系统用户 / 角色 / 操作日志 / 系统设置。
- 练习记录按模式隔离，支持时间、方向 / 阶段、状态、结果排序与题量筛选；错题本支持 AI 讲解与薄弱点诊断。
- 登录页在 `import.meta.env.DEV` 下展示开发账号提示，生产构建不会出现。
