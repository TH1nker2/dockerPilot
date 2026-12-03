#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
docker compose down
if [ "${1:-}" = "--purge" ]; then
  rm -rf data logs .env
  echo "已删除 DockerPilot 容器、数据目录、日志与 .env"
else
  echo "已停止并删除 DockerPilot 容器；数据保留在 data/、logs/、.env"
  echo "如需彻底删除，请执行：$0 --purge"
fi
