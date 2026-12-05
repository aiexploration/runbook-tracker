#!/usr/bin/env bash
# Thin wrapper: same as './scripts/rbt.sh start [component] [options]'.
# See './scripts/rbt.sh start --help'.
set -euo pipefail
exec "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/rbt.sh" start "$@"
