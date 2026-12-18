#!/bin/sh
# T26 • Switches the release back to the previous image and keeps the current data (AC16).
#   scripts/recover.sh                 previous image from release/releases.log
#   scripts/recover.sh <image>         a named image, for example academy-room-booking:5b45628
#   scripts/recover.sh --restore ...   also restore the backup taken before the last release.
#                                      Use it only when the previous image cannot start on the new
#                                      schema; it discards every change made after that release.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
restore=no
[ "${1:-}" != "--restore" ] || { restore=yes; shift; }
log=release/releases.log
[ -s "$log" ] || { echo "No release recorded in $log"; exit 1; }
current=$(grep -v recovered "$log" | tail -n 1)
target=${1:-$(grep -v recovered "$log" | tail -n 2 | head -n 1 | cut -f2)}
if [ "$target" = "$(printf '%s' "$current" | cut -f2)" ]; then
  echo "No earlier image in $log. Pass one: scripts/recover.sh academy-$LAB_TRACK:<sha>"; exit 1
fi
scripts/counts.sh "before recovery"
docker compose --profile release stop app
if [ "$restore" = yes ]; then
  backup=$(printf '%s' "$current" | cut -f4)
  echo "Restoring $backup"
  docker compose exec -T -e MYSQL_PWD="$LAB_DB_PASSWORD" db mysql -u learner <"$backup"
fi
APP_VERSION="${target#*:}" docker compose --profile release up -d --no-deps app
scripts/health.sh
scripts/counts.sh "after recovery"
printf '%s\t%s\trecovered (restore=%s)\n' "$(date -u +%FT%TZ)" "$target" "$restore" >>"$log"
echo "Recovered to $target (restore=$restore)"
