# 云枢智学 · 生产部署

> 目标：在单台云服务器上用 Docker Compose 跑起 MySQL、Redis、MinIO、Spring Boot 后端和 Vue 前端。
> 面向一期 1000 名以内学员；单机足够，不依赖 K8s。

## 1. 服务器准备

- Ubuntu 22.04 / 24.04，2 核 4G 起步，40–80G 磁盘
- Docker 24+ 与 Docker Compose v2
- 安全组/防火墙只放行 `80`、`443`（SSH 按需）
- 三个域名解析到服务器：
  - 学员端：`learn.example.com`
  - 管理端：`admin.example.com`
  - 文件：`files.example.com`（MinIO S3，用于 PDF / 上传文件签名链接）

## 2. 配置环境变量

```bash
cd /path/to/vibecoding
cp deploy/.env.prod.example deploy/.env.prod
```

编辑 `deploy/.env.prod`，至少修改：

- `MYSQL_PASSWORD`、`MYSQL_ROOT_PASSWORD`、`REDIS_PASSWORD`、`MINIO_ROOT_PASSWORD`
- `JWT_STUDENT_SECRET`、`JWT_ADMIN_SECRET`
- `CONTACT_AES_KEY`、`CONTACT_HMAC_KEY`
- `CORS_ALLOWED_ORIGINS`
- `S3_ENDPOINT`（必须是浏览器可访问的地址，例如 `https://files.example.com`）
- `AI_*`（面试模型）
- `AUTH_SMS_*` 或 `MAIL_*` + `AUTH_EMAIL_*`（验证码服务商）；使用号码认证服务时设 `AUTH_SMS_PROVIDER=pns` 并填 `AUTH_PNS_*`

生成随机密钥：

```bash
openssl rand -base64 48   # JWT / HMAC
openssl rand -base64 32   # CONTACT_AES_KEY（32 字节 base64）
```

> `.env.prod` 含有全部生产密钥，不要提交到 git，也不要发给前端。

## 3. 启动

```bash
docker compose --env-file deploy/.env.prod -f deploy/docker-compose.yml up -d --build
```

检查状态与日志：

```bash
docker compose --env-file deploy/.env.prod -f deploy/docker-compose.yml ps
docker compose --env-file deploy/.env.prod -f deploy/docker-compose.yml logs -f backend
```

- MySQL 首次启动时会执行 `scripts/sql/schema.sql`；后续增量由 Flyway 执行。
- 后端以 `SPRING_PROFILES_ACTIVE=prod` 启动，接口文档关闭。
- 前端 Nginx 学员端监听容器 `80`，管理端监听 `8081`。

## 4. 初始化内容

基础表结构已由 MySQL 初始化脚本创建；内容与题库需要手动导入：

```bash
set -a
. deploy/.env.prod
set +a

docker exec -i yunshu-prod-mysql mysql --default-character-set=utf8mb4 \
  -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < scripts/sql/seed-content.sql

docker exec -i yunshu-prod-mysql mysql --default-character-set=utf8mb4 \
  -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < scripts/sql/seed-questions.sql

docker exec -i yunshu-prod-mysql mysql --default-character-set=utf8mb4 \
  -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < scripts/sql/seed-questions-extra.sql

docker exec -i yunshu-prod-mysql mysql --default-character-set=utf8mb4 \
  -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" < scripts/sql/seed-interview-questions-extra.sql
```

> 种子数据包含开发演示账号 / 课程 / 题库；正式上线前应替换为审核后的正式内容。

### 首个管理员

首次部署可临时打开种子：

1. `deploy/.env.prod` 设置 `SEED_ENABLED=true`，并设置 `SEED_ADMIN_ACCOUNT` / `SEED_ADMIN_PASSWORD`
2. 重启后端：`docker compose ... up -d backend`
3. 确认管理员创建后，把 `SEED_ENABLED=false`，再次重启
4. 用该账号登录管理端并立即修改密码

生产默认关闭 seed，禁止把开发账号 `admin` 与开发默认密码带上线。

## 5. HTTPS

推荐在宿主机用 Caddy（示例 `deploy/Caddyfile.example`）：

1. 在 `.env.prod` 中把前端和 MinIO 绑定改为本机：
   ```bash
   STUDENT_BIND=127.0.0.1
   ADMIN_BIND=127.0.0.1
   STUDENT_HTTP_PORT=18080
   ADMIN_HTTP_PORT=18081
   MINIO_BIND=127.0.0.1
   ```
2. 重启 compose
3. 安装 Caddy，复制 `deploy/Caddyfile.example` 为 `/etc/caddy/Caddyfile`
4. 设置 `STUDENT_DOMAIN`、`ADMIN_DOMAIN`、`FILES_DOMAIN` 环境变量
5. `systemctl reload caddy`

也可以使用云负载均衡 / 宿主机 Nginx 终止 TLS，反代到 `127.0.0.1:18080`、`127.0.0.1:18081` 和 `127.0.0.1:9000`。

## 6. 验证

```bash
curl -I https://learn.example.com/
curl https://learn.example.com/healthz
curl https://learn.example.com/readyz
```

- 打开管理端登录，确认题库 / 内容 / 学员管理正常
- 学员端注册（需短信/邮件验证码已配置）或使用种子账号登录
- 做一次练习、生成一次 AI 面试报告并下载 PDF，确认 MinIO 签名链接可访问

## 7. 备份与升级

备份：

```bash
docker exec yunshu-prod-mysql mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --single-transaction "$MYSQL_DATABASE" | gzip > backup-$(date +%F).sql.gz
```

同时备份 MinIO 的 `minio_data` volume 与 `deploy/.env.prod`。

升级：

```bash
git pull
docker compose --env-file deploy/.env.prod -f deploy/docker-compose.yml up -d --build
```

Flyway 会在后端启动时执行新增迁移。

## 8. 上线前检查

- [ ] 短信 / 邮件验证码服务商已配置，`/auth/verification-codes` 可真实收到
- [ ] `DEV_FIXED_CODE` 为空（prod 配置已强制为空）
- [ ] 种子账号密码已修改，`SEED_ENABLED=false`
- [ ] JWT / AES / HMAC 密钥与数据库密码均为随机值
- [ ] `S3_ENDPOINT` 浏览器可访问，PDF 下载正常
- [ ] AI Key 只在服务端环境变量中，未进入前端或日志
- [ ] 管理端 8081 仅通过 HTTPS 域名或 IP 白名单访问
- [ ] MySQL / Redis / MinIO 控制台不直接暴露公网
- [ ] 备份任务与磁盘容量已检查
- [ ] 内容题库已由运营审核；AI 生成题目已抽查