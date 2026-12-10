#!/usr/bin/env bash
# Manual deploy with automatic rollback if the smoke test fails.
# Usage: ./scripts/deploy.sh <jar> <host> <user>
set -euo pipefail

JAR="${1:?usage: deploy.sh <jar> <host> <user>}"
HOST="${2:?usage: deploy.sh <jar> <host> <user>}"
USER="${3:?usage: deploy.sh <jar> <host> <user>}"

REMOTE_DIR="/opt/mc/plugins"
BACKUP="/opt/mc/plugins/$(basename "$JAR").bak.$(date +%s)"

echo "Backing up current plugin..."
ssh "$USER@$HOST" "cp '$REMOTE_DIR/$(basename "$JAR")' '$BACKUP' 2>/dev/null || true"

echo "Uploading $JAR..."
scp "$JAR" "$USER@$HOST:$REMOTE_DIR/"

echo "Restarting server..."
ssh "$USER@$HOST" "sudo systemctl restart paper"

if ./scripts/smoke-test.sh "$HOST" 25565; then
  echo "Deploy succeeded."
else
  echo "Smoke test failed — rolling back." >&2
  ssh "$USER@$HOST" "mv '$BACKUP' '$REMOTE_DIR/$(basename "$JAR")' && sudo systemctl restart paper"
  exit 1
fi
