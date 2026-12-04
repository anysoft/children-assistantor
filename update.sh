#!/bin/sh
set -eu
cd "$(dirname "$0")"
export LC_ALL=C

# Required files for the release upgrading an existing V035 database.
for filename in \
  V036__recipe_labels.sql \
  V037__allergen_charset.sql \
  V038__agent_api_keys.sql \
  V039__child_alert_route.sql \
  V040__child_command_bot.sql \
  V041__app_bot_alert_chat.sql \
  V042__family_food.sql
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

if ! is_applied V035; then
  echo 'This updater requires an existing V035 database.' >&2
  exit 1
fi

echo 'Pulling backend and web images'
docker compose pull backend web

for migration in sqls/upgrade/V[0-9][0-9][0-9]__*.sql; do
  filename=${migration##*/}
  version=${filename%%__*}
  if [ "${version#V}" -le 35 ]; then continue; fi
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
