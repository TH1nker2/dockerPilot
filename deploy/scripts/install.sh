#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT_DIR"

info() { echo "[docker-pilot] $*"; }
fail() { echo "[docker-pilot] ERROR: $*" >&2; exit 1; }

command -v docker >/dev/null 2>&1 || fail "未检测到 docker"
docker compose version >/dev/null 2>&1 || fail "未检测到 Docker Compose V2"
[ -S /var/run/docker.sock ] || fail "未找到 /var/run/docker.sock"
command -v curl >/dev/null 2>&1 || fail "未检测到 curl（健康检查需要）"
if ss -ltn 2>/dev/null | grep -q ':8080 '; then
  fail "端口 8080 已被占用"
fi

mkdir -p data logs

if [ ! -f .env ]; then
  JWT_SECRET_VALUE="$(head -c 64 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 48)"
  ADMIN_PASSWORD_VALUE="$(head -c 32 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 16)"
  DOCKER_GID_VALUE="$(stat -c '%g' /var/run/docker.sock)"
  cat > .env <<EOF
JWT_SECRET=$JWT_SECRET_VALUE
ADMIN_USERNAME=admin
ADMIN_PASSWORD=$ADMIN_PASSWORD_VALUE
DOCKER_GID=$DOCKER_GID_VALUE
EOF
  chmod 600 .env
  info "已生成 .env（包含随机管理员密码）"
fi

if [ -f docker-pilot.tar ]; then
  info "加载离线镜像 docker-pilot.tar"
  docker load -i docker-pilot.tar
fi

info "启动 DockerPilot"
docker compose up -d

info "等待健康检查..."
for _ in $(seq 1 60); do
  if curl -fsS http://127.0.0.1:8080/actuator/health >/dev/null 2>&1; then
    info "DockerPilot 已启动：http://<服务器IP>:8080"
    info "管理员账号：$(grep '^ADMIN_USERNAME=' .env | cut -d= -f2)"
    info "管理员密码：$(grep '^ADMIN_PASSWORD=' .env | cut -d= -f2)"
    exit 0
  fi
  sleep 2
done

docker compose logs --tail 100
fail "健康检查超时，请查看上方日志"
