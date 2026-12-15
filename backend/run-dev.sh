#!/usr/bin/env bash
# 本地启动脚本：加载 backend/.env.local（gitignore）后启动 Spring Boot。
set -euo pipefail
cd "$(dirname "$0")"

if [ -f .env.local ]; then
  set -a
  # shellcheck disable=SC1091
  . ./.env.local
  set +a
fi

exec mvn spring-boot:run