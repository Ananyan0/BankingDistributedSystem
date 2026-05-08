#!/bin/bash

set -euo pipefail

SERVICE=${1:-"user-service"}
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo ""
echo "══════════════════════════════════════════"
echo "  Rebuilding: $SERVICE"
echo "══════════════════════════════════════════"

docker compose up "$SERVICE" --build -d

echo ""
echo "  Waiting 30s for $SERVICE to become healthy..."
sleep 30

echo ""
bash "$SCRIPT_DIR/smoke-test.sh"
