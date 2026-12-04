#!/usr/bin/env bash
set -euo pipefail

tag="${1:?usage: verify-release-version.sh <tag>}"

if [[ ! "$tag" =~ ^v([0-9]+\.[0-9]+\.[0-9]+([.-][0-9A-Za-z.-]+)?)$ ]]; then
  echo "Invalid release tag: $tag" >&2
  exit 1
fi

version="${BASH_REMATCH[1]}"

backend_version="$(
  python3 - <<'PY'
import xml.etree.ElementTree as ET

root = ET.parse("backend/pom.xml").getroot()
print(root.find("{http://maven.apache.org/POM/4.0.0}version").text)
PY
)"
frontend_version="$(python3 -c "import json; print(json.load(open('frontend/package.json'))['version'])")"
lock_version="$(
  python3 - <<'PY'
import json

data = json.load(open("frontend/package-lock.json"))
print(data["packages"][""]["version"])
PY
)"
application_version="$(
  awk '/^dockerpilot:/{found=1; next} found && /^  version:/{print $2; exit}' \
    backend/src/main/resources/application.yml
)"
compose_version="$(
  sed -n 's/^[[:space:]]*image: docker-pilot:\([^[:space:]]*\)$/\1/p' \
    deploy/docker-compose.yml
)"

cat <<EOF
tag=$tag
version=$version
backend=$backend_version
frontend=$frontend_version
lock=$lock_version
application=$application_version
compose=$compose_version
EOF

for actual in \
  "$backend_version" \
  "$frontend_version" \
  "$lock_version" \
  "$application_version" \
  "$compose_version"; do
  if [[ "$actual" != "$version" ]]; then
    echo "Version mismatch: expected $version, got $actual" >&2
    exit 1
  fi
done

grep -Fq "docker-pilot-backend-${version}.jar" deploy/Dockerfile || {
  echo "deploy/Dockerfile does not reference version ${version}" >&2
  exit 1
}

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  echo "version=$version" >> "$GITHUB_OUTPUT"
fi

echo "Release version validation passed: $version"
