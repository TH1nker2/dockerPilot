#!/usr/bin/env bash
set -euo pipefail

usage() {
  echo "usage: package.sh <version> <amd64|arm64v8> <image.tar> <output-dir>" >&2
  exit 2
}

[[ $# -eq 4 ]] || usage

version="$1"
arch="$2"
image_tar="$3"
output_dir="$4"
root_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+([.-][0-9A-Za-z.-]+)?$ ]] || {
  echo "Invalid version: $version" >&2
  exit 1
}

case "$arch" in
  amd64)
    platform="linux/amd64"
    ;;
  arm64v8)
    platform="linux/arm64"
    ;;
  *)
    echo "Unsupported architecture: $arch" >&2
    exit 1
    ;;
esac

[[ -f "$image_tar" ]] || {
  echo "Image archive not found: $image_tar" >&2
  exit 1
}

package_name="DockerPilot-v${version}-linux-${arch}"
work_dir="$(mktemp -d)"
trap 'rm -rf "$work_dir"' EXIT

stage_root="$work_dir/stage"
package_dir="$stage_root/$package_name"
mkdir -p "$package_dir/scripts" "$package_dir/config" "$output_dir"
output_dir="$(cd "$output_dir" && pwd)"

cp "$image_tar" "$package_dir/docker-pilot.tar"
cp "$root_dir/deploy/docker-compose.yml" "$package_dir/docker-compose.yml"
cp "$root_dir/deploy/.env.example" "$package_dir/.env.example"
cp "$root_dir/deploy/config/application-prod.yml" "$package_dir/config/application-prod.yml"
cp "$root_dir"/deploy/scripts/*.sh "$package_dir/scripts/"
chmod 0755 "$package_dir"/scripts/*.sh

sed \
  -e "s/__VERSION__/$version/g" \
  -e "s/__ARCH__/$arch/g" \
  -e "s#__PLATFORM__#$platform#g" \
  "$root_dir/deploy/release/README.template.md" \
  > "$package_dir/README.md"

if find "$package_dir" -type f \( -name 'Dockerfile' -o -name '*.bat' \) | grep -q .; then
  echo "Release package contains forbidden files" >&2
  exit 1
fi

(
  cd "$package_dir"
  find . -type f ! -name 'CHECKSUMS.txt' -print0 \
    | sort -z \
    | xargs -0 sha256sum > CHECKSUMS.txt
)

(
  cd "$stage_root"
  7z a -tzip -mx=5 "$output_dir/$package_name.zip" "$package_name" >/dev/null
  7z a -t7z -mx=5 "$output_dir/$package_name.7z" "$package_name" >/dev/null
)

echo "Created:"
echo "  $output_dir/$package_name.zip"
echo "  $output_dir/$package_name.7z"
