#!/usr/bin/env bash
# Restores a completed Goho snapshot into a throwaway, offline stack and checks it.
# Run as production with backup.env loaded: restore-drill.sh <server-image> [snapshot-id]
# It never touches production containers, networks, volumes or data, and removes
# everything it created when it exits, pass or fail.

set -euo pipefail

readonly image="${1:?Usage: restore-drill.sh <server-image> [snapshot-id]}"
readonly snapshot="${2:-latest}"
# The same paths the backup job uses, so they match the paths inside the snapshot.
readonly dump_path="${GOHO_BACKUP_WORK_DIR:-/var/cache/goho-backup}/goho.dump"
readonly uploads_path="${GOHO_UPLOADS_HOST_DIRECTORY:-/var/lib/goho/receipt-uploads}"

fail() {
  printf 'Restore drill failed: %s\n' "$1" >&2
  exit 1
}

# Retries a command every 2 seconds, up to the given number of attempts.
wait_for() {
  local attempts="$1"
  shift
  until "$@" >/dev/null 2>&1; do
    attempts=$((attempts - 1))
    ((attempts > 0)) || return 1
    sleep 2
  done
}

restore="$(mktemp -d /var/tmp/goho-restore.XXXXXXXXXX)"
network=""
postgres=""
server=""

# Removes only what this run created, by ID; -v also drops Postgres's anonymous volume.
# Containers are created before they start, so a failed start is still cleaned up.
cleanup() {
  if [[ -n "$server" ]]; then docker rm -fv "$server" >/dev/null || true; fi
  if [[ -n "$postgres" ]]; then docker rm -fv "$postgres" >/dev/null || true; fi
  if [[ -n "$network" ]]; then docker network rm "$network" >/dev/null || true; fi
  rm -rf -- "$restore"
}
trap cleanup EXIT

# restic ignores --tag for an explicit ID, so check the ID is a completed snapshot.
if [[ "$snapshot" != latest ]]; then
  restic snapshots --tag goho-backup --json | grep -Fq "\"id\":\"$snapshot" ||
    fail "$snapshot is not a completed (goho-backup) snapshot."
fi
restic restore "$snapshot" --tag goho-backup --target "$restore"
dump="$restore$dump_path"
uploads="$restore$uploads_path"
[[ -s "$dump" && -d "$uploads" ]] || fail "snapshot has no $dump_path or $uploads_path."

# --internal: no outside access, so pending jobs fail in the copy without calling out.
network="$(docker network create --internal "$(basename "$restore")")"
postgres="$(docker create --network "$network" --network-alias postgres \
  -e POSTGRES_DB=goho -e POSTGRES_USER=goho -e POSTGRES_PASSWORD=restore postgres:18-alpine)"
docker start "$postgres" >/dev/null
wait_for 60 docker exec "$postgres" pg_isready -h 127.0.0.1 -U goho -d goho ||
  fail "Postgres did not become ready."
docker exec -i "$postgres" pg_restore --exit-on-error --single-transaction \
  --no-owner --no-privileges -U goho -d goho <"$dump"

# The server applies any newer migrations to the copy, then serves the restored files read-only.
server="$(docker create --network "$network" --user "$(id -u):$(id -g)" \
  -e DATABASE_URL=postgresql://goho:restore@postgres:5432/goho \
  -e GOHO_UPLOADS_DIRECTORY=/var/lib/goho/receipt-uploads \
  -e OPENAI_API_KEY=restore-drill -e OPENAI_MODEL=gpt-5-mini \
  -v "$uploads:/var/lib/goho/receipt-uploads:ro" "$image")"
docker start "$server" >/dev/null
wait_for 90 docker exec "$server" node -e \
  "fetch('http://127.0.0.1:13000/health').then((r) => process.exit(r.ok ? 0 : 1), () => process.exit(1))" ||
  {
    docker logs --tail 50 "$server" >&2 || true
    fail "the server did not become healthy."
  }

sql() { docker exec "$postgres" psql -X -v ON_ERROR_STOP=1 -U goho -d goho -At -c "$1"; }

sql "SELECT 'receipts', count(*) FROM receipts UNION ALL SELECT 'books', count(*) FROM books
     UNION ALL SELECT 'recipes', count(*) FROM recipes"

file_ids="$(sql "SELECT file_id FROM receipt_uploads UNION SELECT file_id FROM book_uploads
  UNION SELECT image_file_id FROM books WHERE image_file_id IS NOT NULL
  UNION SELECT image_file_id FROM recipes WHERE image_file_id IS NOT NULL")"
checked=0
missing=0
while IFS= read -r id; do
  [[ -n "$id" ]] || continue
  checked=$((checked + 1))
  [[ -f "$uploads/$id" ]] || {
    printf 'missing: %s\n' "$id"
    missing=$((missing + 1))
  }
done <<<"$file_ids"
((missing == 0)) || fail "$missing of $checked referenced files are missing."

receipt="$(sql "SELECT receipt_id FROM receipt_uploads WHERE receipt_id IS NOT NULL
  ORDER BY receipt_id DESC LIMIT 1")"
if [[ -n "$receipt" ]]; then
  docker exec -e RECEIPT="$receipt" "$server" node -e "
    fetch('http://127.0.0.1:13000/receipts/' + process.env.RECEIPT + '/image').then(async (r) => {
      const type = r.headers.get('content-type') ?? '';
      console.log('receipt ' + process.env.RECEIPT + ' image: ' + r.status + ' ' + type);
      process.exit(r.ok && type.startsWith('image/') && (await r.arrayBuffer()).byteLength > 0 ? 0 : 1);
    }, () => process.exit(1))" || fail "receipt $receipt image could not be read."
fi

printf 'Restore drill passed: snapshot %s, %d referenced files present.\n' "$snapshot" "$checked"
