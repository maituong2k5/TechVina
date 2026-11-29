#!/usr/bin/env bash
# TechVina - kiem tra va trien khai migration MySQL RDS co kiem soat.
# Su dung: sudo bash deploy-database.sh <thu_muc_migration> [--check|--apply]
set -euo pipefail
umask 077

MIGRATION_DIR="${1:-}"
MODE="${2:---check}"
if [[ $# -gt 2 || -z "$MIGRATION_DIR" || ! -d "$MIGRATION_DIR" ]]; then
    echo 'ERROR: Usage: deploy-database.sh <migration-directory> [--check|--apply]' >&2
    exit 1
fi
if [[ "$MODE" != "--check" && "$MODE" != "--apply" ]]; then
    echo 'ERROR: Mode must be --check or --apply.' >&2
    exit 1
fi

# Khoa duoc giu trong suot thoi gian script chay, ke ca khi backup va thuc thi SQL.
LOCK_FILE='/var/lock/techvina-database-deploy.lock'
FAILED_MARKER='/var/lock/techvina-database-migration.failed'
for tool in flock mysql sha256sum sort awk basename df install date; do
    command -v "$tool" >/dev/null 2>&1 || { echo "ERROR: Missing tool: $tool" >&2; exit 1; }
done
exec 9>"$LOCK_FILE"
if ! flock -n 9; then
    echo 'ERROR: Another database deployment is running.' >&2
    exit 1
fi
echo 'Database deployment lock acquired.'
if [[ -e "$FAILED_MARKER" ]]; then
    echo "ERROR: Previous migration may have failed: $FAILED_MARKER" >&2
    echo 'Verify the database manually before removing this marker.' >&2
    exit 1
fi

echo '================================='
echo 'TechVina Database Migration'
echo "Mode: $MODE"
echo '================================='

# Chi doc 3 bien can thiet, khong source hoac in noi dung .env.
ENV_FILE='/home/ubuntu/projects/TechVina/backend/.env'
if [[ ! -r "$ENV_FILE" ]]; then
    echo 'ERROR: Backend .env is not readable.' >&2
    exit 1
fi
while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"
    case "$line" in
        DB_URL=*|DB_USERNAME=*|DB_PASSWORD=*)
            key="${line%%=*}"
            printf -v "$key" '%s' "${line#*=}"
            ;;
    esac
done < "$ENV_FILE"
for key in DB_URL DB_USERNAME DB_PASSWORD; do
    if [[ -z "${!key:-}" ]]; then
        echo "ERROR: Missing database configuration: $key" >&2
        exit 1
    fi
done

if [[ "$DB_URL" =~ ^jdbc:mysql://([^/:?]+)(:([0-9]+))?/([^/?]+)(\?.*)?$ ]]; then
    DB_HOST="${BASH_REMATCH[1]}"
    DB_PORT="${BASH_REMATCH[3]:-3306}"
    DB_NAME="${BASH_REMATCH[4]}"
else
    echo 'ERROR: Unsupported JDBC MySQL URL.' >&2
    exit 1
fi
if [[ ! "$DB_NAME" =~ ^[a-zA-Z0-9_]+$ ]]; then
    echo 'ERROR: Invalid database name.' >&2
    exit 1
fi

# MYSQL_PWD chi xuat hien trong environment cua lenh con, khong ghi vao log.
mysql_rds() {
    MYSQL_PWD="$DB_PASSWORD" mysql \
        --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" \
        --database="$DB_NAME" --batch --raw --skip-column-names "$@"
}

mysql_rds --execute='SELECT 1;' >/dev/null
echo 'MySQL RDS connection: SUCCESS'

TABLE_EXISTS="$(mysql_rds --execute="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'schema_migrations';")"
if [[ "$TABLE_EXISTS" != '1' ]]; then
    echo 'ERROR: Table schema_migrations does not exist. Aborting.' >&2
    exit 1
fi

declare -A recorded_filename=()
declare -A recorded_checksum=()
history_rows="$(mysql_rds --execute='SELECT version, filename, checksum FROM schema_migrations;')"
while IFS=$'\t' read -r version filename checksum; do
    [[ -z "$version" ]] && continue
    if [[ ! "$version" =~ ^V[1-9][0-9]*$ || ! "$checksum" =~ ^[a-fA-F0-9]{64}$ ]]; then
        echo "ERROR: Invalid schema_migrations record: $version" >&2
        exit 1
    fi
    recorded_filename["$version"]="$filename"
    recorded_checksum["$version"]="${checksum,,}"
done <<< "$history_rows"

shopt -s nullglob
migration_files=("$MIGRATION_DIR"/V*.sql)
shopt -u nullglob
if (( ${#migration_files[@]} == 0 )); then
    echo 'ERROR: No SQL migration files found.' >&2
    exit 1
fi
mapfile -t migration_files < <(printf '%s\n' "${migration_files[@]}" | LC_ALL=C sort -V)

declare -A local_versions=()
declare -a pending_files=()
declare -a pending_versions=()
declare -a pending_checksums=()
seen_pending=0

echo 'Migration execution order:'
for migration_file in "${migration_files[@]}"; do
    filename="$(basename "$migration_file")"
    if [[ ! "$filename" =~ ^(V[1-9][0-9]*)__[a-zA-Z0-9_]+\.sql$ ]]; then
        echo "ERROR: Invalid migration filename: $filename" >&2
        exit 1
    fi
    version="${BASH_REMATCH[1]}"
    if [[ -n "${local_versions[$version]:-}" ]]; then
        echo "ERROR: Duplicate migration version: $version" >&2
        exit 1
    fi
    local_versions["$version"]="$filename"
    if [[ ! -s "$migration_file" ]]; then
        echo "ERROR: Empty SQL migration: $filename" >&2
        exit 1
    fi
    checksum="$(sha256sum "$migration_file" | awk '{print $1}')"
    if [[ -n "${recorded_filename[$version]:-}" ]]; then
        if [[ "${recorded_filename[$version]}" != "$filename" || "${recorded_checksum[$version]}" != "$checksum" ]]; then
            echo "ERROR: Applied migration changed (filename or checksum): $version" >&2
            exit 1
        fi
        if (( seen_pending )); then
            echo "ERROR: Applied migration $version follows a pending migration. Review version order." >&2
            exit 1
        fi
        echo "  APPLIED: $filename"
    else
        seen_pending=1
        pending_files+=("$migration_file")
        pending_versions+=("$version")
        pending_checksums+=("$checksum")
        echo "  PENDING: $filename"
    fi
done

for version in "${!recorded_filename[@]}"; do
    if [[ -z "${local_versions[$version]:-}" ]]; then
        echo "ERROR: Applied migration $version is missing from migration files." >&2
        exit 1
    fi
done

echo 'Migration checksum verification: OK'
echo 'Migration history consistency: OK'
echo "Pending migrations: ${#pending_files[@]}"

if [[ "$MODE" == '--check' ]]; then
    echo 'CHECK ONLY: No SQL migrations executed.'
    exit 0
fi
if (( ${#pending_files[@]} == 0 )); then
    echo 'No new SQL migrations to apply.'
    exit 0
fi

# Bat buoc backup truoc khi thuc thi SQL. Backup luu TREN EC2, KHONG phai RDS snapshot.
# Can kiem tra dung luong dia va co phuong an khôi phuc ngoai may chu truoc khi dung production.
if ! command -v mysqldump >/dev/null 2>&1; then
    echo 'ERROR: mysqldump is required before applying migrations.' >&2
    exit 1
fi
BACKUP_DIR='/home/ubuntu/database-backups'
install -d -m 700 "$BACKUP_DIR"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
backup_file="$BACKUP_DIR/${DB_NAME}-${timestamp}.sql"
partial_file="${backup_file}.partial"
echo "Creating database backup: $backup_file"
# Kiểm tra tối thiểu còn dung lượng trống; backup vẫn có thể lớn hơn mức này.
free_kib="$(df -Pk "$BACKUP_DIR" | awk 'NR==2 {print $4}')"
if [[ ! "$free_kib" =~ ^[0-9]+$ || "$free_kib" -lt 524288 ]]; then
    echo 'ERROR: Less than 512 MiB available for DB backup; refusing to apply.' >&2
    exit 1
fi
if ! MYSQL_PWD="$DB_PASSWORD" mysqldump \
    --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" \
    --single-transaction --quick --routines --triggers --events \
    --no-tablespaces --set-gtid-purged=OFF "$DB_NAME" > "$partial_file"; then
    rm -f "$partial_file"
    echo 'ERROR: Database backup failed; no migration executed.' >&2
    exit 1
fi
if [[ ! -s "$partial_file" ]]; then
    rm -f "$partial_file"
    echo 'ERROR: Database backup is empty; no migration executed.' >&2
    exit 1
fi
mv -- "$partial_file" "$backup_file"
chmod 600 "$backup_file"
echo 'Database backup: SUCCESS'

# Marker duoc tao truoc SQL, va chi xoa neu SQL + INSERT history thanh cong.
# MySQL DDL co the tu COMMIT; marker de ngan tu dong chay lai khi loi giua chung.
for i in "${!pending_files[@]}"; do
    migration_file="${pending_files[$i]}"
    version="${pending_versions[$i]}"
    checksum="${pending_checksums[$i]}"
    filename="$(basename "$migration_file")"
    printf 'Migration %s started at %s UTC\n' "$version" "$(date -u +%FT%TZ)" > "$FAILED_MARKER"
    chmod 600 "$FAILED_MARKER"
    echo "APPLYING: $filename"
    if ! mysql_rds < "$migration_file"; then
        echo "ERROR: SQL failed for $version. Marker retained: $FAILED_MARKER" >&2
        exit 1
    fi
    # filename/version/checksum da duoc gioi han boi regex o phan preflight.
    if ! mysql_rds --execute="INSERT INTO schema_migrations (version, filename, checksum) VALUES ('$version', '$filename', '$checksum');"; then
        echo "ERROR: SQL ran, but history insert failed for $version. Marker retained." >&2
        exit 1
    fi
    rm -f "$FAILED_MARKER"
    echo "APPLIED: $filename"
done

echo 'Database migrations applied successfully.'
