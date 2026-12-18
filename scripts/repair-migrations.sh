#!/bin/sh
# Clears failed Flyway rows after a broken migration, without deleting your data or scratch work.
# Use it when startup says "Detected failed migration". Fix or delete the broken file first.
set -eu
cd "$(dirname "$0")/.."
. scripts/lab.env
for company in $LAB_COMPANIES; do
  docker compose exec -T -e MYSQL_PWD="$LAB_DB_PASSWORD" db mysql -u learner "$company" -e \
    "delete from flyway_schema_history where success=0;
     select '$company' company, version, description, success from flyway_schema_history order by installed_rank;" </dev/null
done
rm -rf backend/target/classes/db
echo "Removed stale compiled migrations. A failed DDL statement may have left a partial table:"
echo "compare SHOW TABLES with your migration before restarting the API."
