# 云枢智学后端

Java 17 + Spring Boot 3.3 + Spring Security + MyBatis-Plus + Flyway + MySQL 8 + Redis 7 + S3 兼容存储。

## 本地运行

依赖服务由 `deploy/docker-compose.dev.yml` 提供（MySQL `13306`、Redis `6379`、SeaweedFS `8333`）。

```bash
# 1. 启动依赖
bash ../deploy/scripts/dev-up.sh

# 2. 启动后端（默认 dev profile）
mvn spring-boot:run

# 或加载 backend/.env.local（AI / 短信 / PNVS）后启动
bash run-dev.sh

# 或打包运行
mvn -DskipTests package
java -jar target/yunshu-zhixue-api-0.1.0-SNAPSHOT.jar
```

> 直接 `mvn spring-boot:run` 不会加载 `backend/.env.local`；需要 AI 判分、AI 面试、错题 AI、短信 / PNVS 时请用 `bash run-dev.sh`。

- API：<http://127.0.0.1:8080>
- 健康检查：`/healthz`、`/readyz`
- Swagger UI：`/swagger-ui.html`；OpenAPI：`/v3/api-docs`

## 配置

- `application.yml`：通用配置。
- `application-dev.yml`：本地开发默认值（与 `deploy/.env` 对齐）。
- `application-prod.yml`：生产配置，敏感项必须由环境变量注入。
- `backend/.env.local`：本地 AI / 短信 / PNVS 配置，gitignored；由 `run-dev.sh` 加载。
- 环境变量模板：`.env.example`。

生产必须注入：`DB_*`、`REDIS_*`、`JWT_STUDENT_SECRET`、`JWT_ADMIN_SECRET`、`CONTACT_AES_KEY`、`CONTACT_HMAC_KEY`；`SEED_ENABLED=false`、`REFRESH_COOKIE_SECURE=true`、`DEV_FIXED_CODE` 为空。

## 开发种子账号

仅当 `app.seed.enabled=true`（dev 默认）时创建：

| 角色 | 账号 | 密码 |
|---|---|---|
| 学员 | `13800000000` | `Student@123` |
| 后台 | `admin` | 本地 `SEED_ADMIN_PASSWORD` 配置 |

开发验证码固定 `123456`（`DEV_FIXED_CODE`），生产必须为空。

## 端点（基础工程）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/healthz` | 进程存活 |
| GET | `/readyz` | MySQL / Redis 就绪 |
| POST | `/api/v1/auth/verification-codes` | 发送验证码 |
| POST | `/api/v1/auth/register` | 注册并自动登录 |
| POST | `/api/v1/auth/login` | 密码 / 验证码登录 |
| POST | `/api/v1/auth/refresh` | 刷新 access（轮换 refresh Cookie） |
| POST | `/api/v1/auth/logout` | 退出 |
| POST | `/api/v1/auth/password-reset` | 验证码重置密码 |
| GET | `/api/v1/me` | 当前学员资料 |
| POST | `/api/v1/admin/auth/login` | 后台登录 |
| POST | `/api/v1/admin/auth/refresh` | 后台刷新 |
| POST | `/api/v1/admin/auth/logout` | 后台退出 |
| GET | `/api/v1/admin/admin-users` | 后台用户列表（仅超管；角色 / 状态 / 分页） |
| POST | `/api/v1/admin/admin-users` | 创建后台用户（仅超管） |
| PATCH | `/api/v1/admin/admin-users/{id}` | 编辑后台用户（仅超管；`updated_at` 乐观锁） |
| POST | `/api/v1/admin/admin-users/{id}/disable` | 停用后台用户（仅超管） |
| POST | `/api/v1/admin/admin-users/{id}/enable` | 启用后台用户（仅超管） |
| POST | `/api/v1/admin/admin-users/{id}/reset-password` | 重置后台密码并吊销 refresh（仅超管） |
| GET | `/api/v1/admin/roles` | 固定三角色列表（仅超管） |
| GET | `/api/v1/admin/operation-logs` | 操作日志（仅超管；分页 / 操作人 / 对象 / 日期 / `deleted`；默认排除软删除；保留 180 天） |
| POST | `/api/v1/admin/operation-logs/batch-delete` | 批量软删除操作日志（仅超管；删除动作写审计记录，删除记录不可再操作） |
| POST | `/api/v1/admin/operation-logs/batch-restore` | 批量恢复已删除日志（仅超管；恢复动作写审计记录，恢复记录不可再操作） |
| GET | `/api/v1/admin/system-settings` | 系统设置（仅超管） |
| PATCH | `/api/v1/admin/system-settings` | 保存系统设置（仅超管；范围校验 + 审计） |
| GET | `/api/v1/system-settings/public` | 公开平台信息（平台名称；无需登录） |
| POST | `/api/v1/files` | 上传文件（multipart） |

> 以上仅列基础工程端点；学习路线 / 我的学习（历史与收藏）、刷题 / 模考、错题本、AI 面试、后台内容 / 题库 / 学员等业务端点见 `docs/design/04.API接口设计.md`。

统一响应：

```json
{ "data": {}, "meta": {}, "request_id": "req_..." }
```

错误响应：

```json
{ "error": { "code": "AUTH_INVALID_CREDENTIALS", "message": "账号或凭证不正确", "details": [] }, "request_id": "req_..." }
```

## 结构

```text
src/main/java/com/yunshu/zhixue/
├─ config/        # 配置、MyBatis-Plus、Jackson、OpenAPI、MinIO、种子数据
├─ common/        # 响应、错误、request_id、JWT、加密、限流、存储、时间
└─ modules/
   ├─ identity/   # 学员 / 后台认证、账号、个人资料
   ├─ catalog/     # 方向 / 阶段 / 课程
   ├─ content/     # 后台内容管理
   ├─ question/    # 刷题 / 面试题库
   ├─ learning/    # 学习记录、历史、收藏与进度
   ├─ practice/    # 练习 / 模考 / 错题 / 错题 AI
   ├─ interview/   # AI 面试与报告
   ├─ analytics/   # 数据看板
   ├─ student/     # 后台学员管理
   ├─ platform/file/
   └─ system/      # 健康检查、系统设置
```

## 数据库迁移

- 初始 DDL：`../scripts/sql/schema.sql`，由 MySQL 容器首次启动执行。
- 后续变更：Flyway，文件放在 `src/main/resources/db/migration/`，命名 `V{n}__{说明}.sql`。
- 开发环境 `baseline-on-migrate=true`，基线版本 1，不会重复执行初始 schema。

## 测试

```bash
mvn test
```

当前覆盖 JWT 签发 / 解析 / 域隔离、联系方式加密 / 解密 / 脱敏、练习判分（含简答 AI 判分成功 / 失败回退）。

## Docker

```bash
docker build -t yunshu-api .
docker run --rm -p 8080:8080 --env-file .env yunshu-api
```

镜像使用多阶段构建，运行用户为非 root。生产环境需提供 MySQL / Redis / S3 连接信息。