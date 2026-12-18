#!/bin/sh
# Waits up to 60 s for the released app's health endpoint, then prints it.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
url="http://127.0.0.1:${1:-$LAB_RELEASE_PORT}/actuator/health"
i=0
until curl -fsS "$url" 2>/dev/null; do
  i=$((i+1)); [ $i -lt 60 ] || { echo "Not healthy: $url"; docker compose --profile release logs --tail 40 app; exit 1; }
  sleep 1
done
echo
