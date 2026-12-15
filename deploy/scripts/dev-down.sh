#!/usr/bin/env bash
# 停止本地开发依赖（保留数据卷）
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose -f docker-compose.dev.yml down