#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
FILE="backup-$(date +%Y%m%d-%H%M%S).tar.gz"
tar czf "$FILE" data logs .env
echo "备份完成：$(pwd)/$FILE"
