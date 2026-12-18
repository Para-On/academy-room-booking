#!/bin/sh
# Prints the schema version and row counts per company, for release and recovery records.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
echo "== ${1:-counts}"
select="concat('schema V', (select max(version+0) from flyway_schema_history where success=1))"
for table in $LAB_COUNT_TABLES; do select="$select, concat('$table ', (select count(*) from $table))"; done
for company in $LAB_COMPANIES; do
  docker compose exec -T -e MYSQL_PWD="$LAB_DB_PASSWORD" db mysql -N -u learner "$company" \
    -e "select '$company', $select" </dev/null
done
