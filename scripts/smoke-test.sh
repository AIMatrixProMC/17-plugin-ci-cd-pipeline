#!/usr/bin/env bash
# Post-deploy smoke test: assert the server answers a status ping with valid JSON.
# Usage: ./scripts/smoke-test.sh <host> <port> [attempts]
set -euo pipefail

HOST="${1:?usage: smoke-test.sh <host> <port> [attempts]}"
PORT="${2:?usage: smoke-test.sh <host> <port> [attempts]}"
ATTEMPTS="${3:-12}"

echo "Waiting for $HOST:$PORT to answer a status ping..."

for i in $(seq 1 "$ATTEMPTS"); do
  if java scripts/StatusPing.java "$HOST" "$PORT" >/dev/null 2>&1; then
    echo "Smoke test passed on attempt $i."
    java scripts/StatusPing.java "$HOST" "$PORT" | head -n 1
    exit 0
  fi
  echo "  attempt $i/$ATTEMPTS failed, retrying in 5s..."
  sleep 5
done

echo "Smoke test FAILED: server did not answer after $ATTEMPTS attempts." >&2
exit 1
