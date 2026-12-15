# 本地开发基础设施（MySQL / Redis / SeaweedFS）

按 `docs/design/02.整体架构设计.md` §2.9 / §5.5 约定，开发环境用 Docker Compose 提供依赖服务；Spring Boot 后端与 Vite 前端仍在宿主机运行。

前端开发端口：学员端 `5173`、管理端 `5174`（`pnpm dev` 同时启动）。生产 Nginx 示例：学员端 `80`、管理端 `8081`。

> 开发环境的 S3 兼容对象存储使用 **SeaweedFS**（S3 API 兼容，支持预签名 URL 与标准 S3 客户端）。

## 一键启动

Windows：

```bat
deploy\scripts\dev-up.bat
```

Git Bash / macOS / Linux：

```bash
bash deploy/scripts/dev-up.sh
```

脚本首次运行会自动把 `.env.example` 复制为 `.env`，然后启动容器。

手动启动（等价）：

```bash
cd deploy
docker compose -f docker-compose.dev.yml up -d
```

## 服务与默认连接信息

| 服务 | 地址 | 账号 / 密码 | 说明 |
|---|---|---|---|
| MySQL 8.0 | `127.0.0.1:3306`（本机 `.env` 覆盖为 `13306`） | `yunshu_app` / `yunshu_dev_app_2026` | 库 `yunshu_zhixue`，root 密码 `yunshu_dev_root_2026` |
| Redis 7 | `127.0.0.1:6379` | 密码 `yunshu_dev_redis_2026` | AOF 持久化，`maxmemory-policy noeviction` |
| SeaweedFS S3 API | `http://127.0.0.1:8333` | `yunshu_dev` / `yunshu_dev_secret_2026` | S3 兼容，Bucket `yunshu-zhixue` |
| SeaweedFS Master UI | `http://127.0.0.1:9333` | 无 | 集群状态与管理界面 |
| SeaweedFS Filer | `http://127.0.0.1:8888` | 无 | 文件浏览，Bucket 在 `/buckets` 下 |

- 所有端口都只绑定在 `127.0.0.1`，不对局域网暴露。
- 端口与数据库 / Redis 密码可在 `deploy/.env` 中修改（模板见 `.env.example`）。
- **端口冲突**：本机已运行 MySQL80（3306）和 MySQL3307（3307），因此当前 `deploy/.env` 把容器 MySQL 映射到 `13306`；换一台没有本地 MySQL 的机器可按模板使用 3306。
- S3 访问密钥同时写在 `deploy/seaweedfs/s3-config.json`，修改时两处必须一致。
- `.env.example` 末尾给出了可直接引用的 `DB_URL`、`REDIS_*`、`S3_*` 连接串。

## 数据库初始化

`scripts/sql/schema.sql` 以只读方式挂载到 MySQL 的 `/docker-entrypoint-initdb.d/`：

- **只在数据卷为空时执行一次**（首次 `up`）；
- 后续表结构变更按项目规则走 Flyway 迁移，不要改 schema.sql 指望自动生效；
- 需要重新初始化时执行下面的“重置数据”。

## 常用命令

```bash
# 查看状态
docker compose -f deploy/docker-compose.dev.yml ps

# 查看日志
docker compose -f deploy/docker-compose.dev.yml logs -f mysql redis seaweedfs

# 停止（保留数据）
bash deploy/scripts/dev-down.sh        # 或 deploy\scripts\dev-down.bat

# 重置：删除数据卷后重新初始化（会清空本地数据）
docker compose -f deploy/docker-compose.dev.yml down -v
docker compose -f deploy/docker-compose.dev.yml up -d

# 连接 MySQL
docker exec -it yunshu-mysql mysql -uyunshu_app -p yunshu_zhixue

# 连接 Redis
docker exec -it yunshu-redis redis-cli -a yunshu_dev_redis_2026

# 查看 S3 Bucket（容器内自带 weed shell）
docker exec -it yunshu-seaweedfs sh -c 'echo "s3.bucket.list" | weed shell -master=localhost:9333 -filer=localhost:8888'
```

## 说明

- **SeaweedFS 仅用于开发**：架构文档一期生产采用本地磁盘 + `file_asset` + 短期签名 URL；对象存储适配层预留 S3 接口，本 Compose 中的 SeaweedFS 用于开发期走 S3 兼容路径。
- `seaweedfs-init` 是一次性容器，负责创建 Bucket `yunshu-zhixue` 后退出；Bucket 保持私有，使用预签名 URL 访问。
- SeaweedFS 的 S3 访问密钥来自 `deploy/seaweedfs/s3-config.json`（挂载进容器），不是环境变量。
- `.env` 含开发密码，不要提交到仓库（`deploy/.gitignore` 已忽略）。
- 本文件只编排基础设施；后端 / Worker / 前端的编排在实施阶段补充到 `deploy/docker-compose.yml`。
## 生产部署

生产环境的 Compose、环境变量模板与 HTTPS / 备份说明见 [`PRODUCTION.md`](PRODUCTION.md)：

- `deploy/docker-compose.yml`：MySQL / Redis / MinIO / 后端 / 前端
- `deploy/.env.prod.example`：生产变量模板
- `deploy/Caddyfile.example`：宿主机 Caddy HTTPS 示例

```bash
cp deploy/.env.prod.example deploy/.env.prod
docker compose --env-file deploy/.env.prod -f deploy/docker-compose.yml up -d --build
```
