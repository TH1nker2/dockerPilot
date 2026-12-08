#!/usr/bin/env bash
set -euo pipefail

scratch="$(mktemp -d)"
cp deploy/docker-compose.yml "$scratch/"
cp -R deploy/scripts "$scratch/"
cd "$scratch"

cleanup() {
  if [ "$1" -ne 0 ]; then
    docker compose logs --tail 100 || true
  fi
  docker compose down --timeout 5 || true
  sudo rm -rf -- "$scratch"
}
trap 'cleanup "$?"' EXIT

wait_for_health() {
  for _ in $(seq 1 90); do
    if curl -fsS http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q '"status":"UP"'; then
      return
    fi
    sleep 2
  done
  echo "Health check failed" >&2
  return 1
}

# Reproduce storage created by a root installer on Linux. Run the installer
# without sudo so the same test covers an operator in the Docker group.
sudo install -d -o root -g root -m 0755 data logs
bash scripts/install.sh
wait_for_health
docker compose exec -T docker-pilot sh -eu -c '
  test -s /app/data/docker-pilot.db
  test -s /app/logs/docker-pilot.log
  printf "preserve me\n" > /app/data/compose/storage-test.txt
'

if bash scripts/prepare-storage.sh --repair-existing; then
  echo "Repair unexpectedly accepted a running service" >&2
  exit 1
fi

# Simulate a restored or migrated installation with existing data whose
# mount roots and one nested file have incorrect ownership.
bash scripts/stop.sh
sudo chown root:root data logs data/compose/storage-test.txt
if bash scripts/start.sh; then
  echo "Startup unexpectedly accepted non-writable existing storage" >&2
  exit 1
fi
test "$(stat -c %u data)" = 0
bash scripts/prepare-storage.sh --repair-existing
bash scripts/start.sh
wait_for_health
bash scripts/restart.sh
wait_for_health
docker compose exec -T docker-pilot sh -eu -c '
  test -s /app/data/docker-pilot.db
  test -s /app/logs/docker-pilot.log
  test "$(cat /app/data/compose/storage-test.txt)" = "preserve me"
  test -w /app/data/compose/storage-test.txt
'
