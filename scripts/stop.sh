#!/usr/bin/env bash
# Thin wrapper: same as './scripts/rbt.sh stop [component] [options]'.
# See './scripts/rbt.sh stop --help'.
set -euo pipefail
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/rbt.sh" stop "$@"
