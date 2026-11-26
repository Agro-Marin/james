#!/usr/bin/env bash
set -euo pipefail

MARIN=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
REPO=$(git -C "$MARIN" rev-parse --show-toplevel)
. "$MARIN/lane/tools.sh"
export PG_BINDIR
exec python3 -I -B "$MARIN/tls-check/tls_check.py" "$LANE_CACHE/tls-check/$(date -u +%Y%m%dT%H%M%SZ)" "$REPO" "$(testssl)"
