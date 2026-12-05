#!/usr/bin/env bash
# Thin wrapper: same as './scripts/rbt.sh status [component] [options]'.
# See './scripts/rbt.sh status --help'.
set -euo pipefail
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/rbt.sh" status "$@"
