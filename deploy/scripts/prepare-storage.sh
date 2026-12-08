#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

fail() { echo "[docker-pilot] ERROR: $*" >&2; exit 1; }

[ "$#" -le 1 ] || fail "用法：$0 [--repair-existing]"
case "${1:-}" in
  "") repair_existing=false ;;
  --repair-existing) repair_existing=true ;;
  *) fail "用法：$0 [--repair-existing]" ;;
esac

image="$(docker compose config --images docker-pilot)" || fail "无法读取 DockerPilot 镜像配置"
docker image inspect "$image" >/dev/null 2>&1 || fail "本机未加载镜像 $image，请先运行安装脚本"

if $repair_existing; then
  container="$(docker compose ps -a -q docker-pilot)"
  if [ -n "$container" ]; then
    case "$(docker inspect --format '{{.State.Status}}' "$container")" in
      created|exited|dead) ;;
      *) fail "修复已有数据前，请先执行 bash scripts/stop.sh 并备份 data 和 logs" ;;
    esac
  fi
fi

for dir in data logs; do
  [ ! -L "$dir" ] || fail "$PWD/$dir 是符号链接，请使用实际目录"
  mkdir -p -- "$dir" || fail "无法创建宿主机目录 $PWD/$dir"
done

# Use the same bind paths and SELinux sharing mode as the app. The helpers
# receive only the two storage mounts and run without a network.
storage_args=(
  --rm --pull never --network none
  -v "$PWD/data:/app/data:z"
  -v "$PWD/logs:/app/logs:z"
  --entrypoint sh
)

probe_storage() {
  docker run "${storage_args[@]}" "$image" -eu -c '
    check_dir() {
      if ! probe=$(mktemp "$1/.dockerpilot-write.XXXXXX" 2>/dev/null); then
        stat -c "%n owner=%u:%g mode=%a" "$1" >&2
        echo "DockerPilot uid:gid $(id -u):$(id -g) cannot write to $1" >&2
        exit 1
      fi
      rm "$probe"
    }

    check_dir /app/data
    check_dir /app/logs
    for entry in compose uploads exports backups temp; do
      path="/app/data/$entry"
      if [ -e "$path" ] || [ -L "$path" ]; then
        [ -d "$path" ] && [ ! -L "$path" ] || { echo "$path must be a directory" >&2; exit 1; }
        check_dir "$path"
      fi
    done

    for path in /app/data/docker-pilot.db /app/data/docker-pilot.db-wal +                /app/data/docker-pilot.db-shm /app/logs/docker-pilot.log; do
      if [ -e "$path" ] || [ -L "$path" ]; then
        if [ -L "$path" ] || [ ! -f "$path" ] || [ ! -r "$path" ] || [ ! -w "$path" ]; then
          stat -c "%n owner=%u:%g mode=%a" "$path" >&2
          echo "DockerPilot uid:gid $(id -u):$(id -g) cannot read/write a regular file at $path" >&2
          exit 1
        fi
      fi
    done
  '
}

if ! $repair_existing && probe_storage 2>/dev/null; then
  exit 0
fi

# Fix empty directories automatically. Changing ownership of existing data
# requires the explicit repair option and a stopped application.
if ! docker run "${storage_args[@]}" --user 0:0 "$image" -eu -c '
  owner="$(id -u dockerpilot):$(id -g dockerpilot)"
  for path in /app/data /app/logs; do
    if [ "$1" = true ]; then
      # Do not follow symlinks or change multiply linked files. Prune nested
      # filesystems so repair only affects the two application directories.
      device=$(stat -c %d "$path")
      find "$path" -xdev \( -type d -o -type f -links 1 \) -exec sh -eu -c '"'"'
        owner=$1
        device=$2
        shift 2
        for entry do
          [ "$(stat -c %d "$entry")" = "$device" ] || continue
          chown -h "$owner" "$entry"
          if [ -d "$entry" ]; then
            chmod u+rwx "$entry"
          else
            chmod u+rw "$entry"
          fi
        done
      '"'"' sh "$owner" "$device" {} +
    elif [ -z "$(find "$path" -mindepth 1 -maxdepth 1 -print -quit)" ]; then
      chown -h "$owner" "$path"
      chmod u+rwx "$path"
    fi
  done
' sh "$repair_existing"; then
  fail "无法准备 $PWD/data 和 $PWD/logs，请检查宿主机挂载和文件权限"
fi

if ! probe_storage; then
  fail "存储检查失败：$PWD/data 或 $PWD/logs 不可读写。已有部署请停服并备份，然后运行 bash scripts/prepare-storage.sh --repair-existing"
fi
