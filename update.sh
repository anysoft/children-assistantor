#!/bin/sh
set -eu
cd "$(dirname "$0")"
export LC_ALL=C

baseline=V041
for filename in V042__family_food.sql V043__agent_business_grants.sql V044__meal_composition_template.sql
do
  if [ ! -s "sqls/upgrade/$filename" ]; then
    echo "Missing migration: $filename" >&2
    exit 1
  fi
done

mysql_exec() {
  docker compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 -N -B -u "$MYSQL_USER" "$MYSQL_DATABASE"'
}

is_applied() {
  result=$(printf "SELECT COUNT(*) FROM schema_version WHERE version = '%s';\n" "$1" | mysql_exec) || exit 1
  case "$result" in
    1) return 0 ;;
    0) return 1 ;;
    *) echo "Unexpected migration status for $1: $result" >&2; exit 1 ;;
  esac
}

if ! is_applied "$baseline"; then
  echo "Migration $baseline must be recorded before upgrading." >&2
  exit 1
fi

echo 'Pulling backend and web images'
docker compose pull backend web

for migration in sqls/upgrade/V[0-9][0-9][0-9]__*.sql; do
  filename=${migration##*/}
  version=${filename%%__*}
  if [ "${version#V}" -le "${baseline#V}" ]; then continue; fi
  if is_applied "$version"; then
    echo "$version already applied"
    continue
  fi
  echo "Applying $filename"
  mysql_exec < "$migration"
  if ! is_applied "$version"; then
    echo "$filename did not record $version; stopping." >&2
    exit 1
  fi
done

echo 'Migrations verified. Recreating backend and web.'
docker compose up -d --no-deps --no-build --pull never --force-recreate backend web
docker compose ps backend web
