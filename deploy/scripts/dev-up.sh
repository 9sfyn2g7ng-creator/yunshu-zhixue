#!/usr/bin/env bash
# 一键启动本地开发依赖：MySQL / Redis / SeaweedFS
set -euo pipefail

cd "$(dirname "$0")/.."

if [ ! -f .env ]; then
  cp .env.example .env
  echo "[init] 已根据 .env.example 生成 .env（开发默认值）"
fi

if ! docker info >/dev/null 2>&1; then
  echo "[error] Docker 未运行，请先启动 Docker Desktop" >&2
  exit 1
fi

echo "[1/2] 启动容器..."
docker compose -f docker-compose.dev.yml up -d

echo "[2/2] 当前状态："
docker compose -f docker-compose.dev.yml ps

# 从 .env 读取端口用于展示（缺省值与 compose 保持一致）
get() { grep -E "^$1=" .env 2>/dev/null | tail -n1 | cut -d= -f2- || true; }
MYSQL_PORT="$(get MYSQL_PORT)";       MYSQL_PORT="${MYSQL_PORT:-3306}"
REDIS_PORT="$(get REDIS_PORT)";       REDIS_PORT="${REDIS_PORT:-6379}"
S3_PORT="$(get S3_PORT)";       S3_PORT="${S3_PORT:-8333}"
S3_UI_PORT="$(get S3_UI_PORT)"; S3_UI_PORT="${S3_UI_PORT:-9333}"
FILER_PORT="$(get FILER_PORT)"; FILER_PORT="${FILER_PORT:-8888}"

cat <<EOF

开发依赖已启动：
  MySQL      127.0.0.1:${MYSQL_PORT}   数据库 yunshu_zhixue
  Redis      127.0.0.1:${REDIS_PORT}
  SeaweedFS  S3 http://127.0.0.1:${S3_PORT}   Master UI http://127.0.0.1:${S3_UI_PORT}   Filer http://127.0.0.1:${FILER_PORT}

账号密码见 deploy/.env；查看日志：docker compose -f deploy/docker-compose.dev.yml logs -f
EOF