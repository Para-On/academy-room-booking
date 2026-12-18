#!/bin/sh
# T26 • Builds an image of the current commit, backs up the three company catalogs,
# then starts it on 127.0.0.1:LAB_RELEASE_PORT beside your dev API. Local only.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
version=$(git rev-parse --short HEAD)
git diff --quiet HEAD -- backend frontend || version="$version-dirty"
image="academy-$LAB_TRACK:$version"
mkdir -p release
log=release/releases.log
schema() {
  docker compose exec -T -e MYSQL_PWD="$LAB_DB_PASSWORD" db mysql -N -u learner acacia -e \
    "select coalesce(max(version+0),0) from flyway_schema_history where success=1" </dev/null
}

docker compose up -d --wait db
echo "Building $image"
(cd frontend && npm ci --no-audit --no-fund >/dev/null && npm run build >/dev/null)
(cd backend && ./mvnw -q -B -ntp package -DskipTests)
docker build -q -t "$image" . >/dev/null

backup="release/backup-$(date -u +%Y%m%dT%H%M%SZ).sql"
docker compose exec -T -e MYSQL_PWD="$LAB_DB_PASSWORD" db mysqldump -u learner --no-tablespaces \
  --single-transaction --add-drop-database --databases $LAB_COMPANIES </dev/null >"$backup"
scripts/counts.sh "before release"
before=$(schema)
previous=$(tail -n 1 "$log" 2>/dev/null | cut -f2 || true)
echo "Compatibility • running schema V$before • image $image • previous image ${previous:-none}"
echo "Migrations bundled in this image:"
ls backend/src/main/resources/db/migration

APP_VERSION="$version" docker compose --profile release up -d --no-deps app
scripts/health.sh
scripts/counts.sh "after release"
after=$(schema)
printf '%s\t%s\tschema V%s->V%s\t%s\n' "$(date -u +%FT%TZ)" "$image" "$before" "$after" "$backup" >>"$log"
echo "Released $image on http://127.0.0.1:$LAB_RELEASE_PORT • schema V$after • backup $backup"
