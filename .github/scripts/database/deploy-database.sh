
#!/usr/bin/env bash

# Dừng script khi xảy ra lỗi.
set -euo pipefail


# Ngăn nhiều tiến trình triển khai Database chạy đồng thời trên EC2.
LOCK_FILE="/var/lock/techvina-database-deploy.lock"

if ! command -v flock >/dev/null 2>&1; then
    echo "ERROR: flock is not installed."
    exit 1
fi

exec 9>"$LOCK_FILE"

if ! flock -n 9; then
    echo "ERROR: Another database deployment is running."
    exit 1
fi

echo "Database deployment lock acquired."


# Thông báo bắt đầu triển khai.
echo "================================="
echo "TechVina Database Migration"
echo "================================="

# Thư mục chứa các file SQL migration.
MIGRATION_DIR="${1:-}"

# Kiểm tra đường dẫn migration được truyền vào.
if [[ -z "$MIGRATION_DIR" || ! -d "$MIGRATION_DIR" ]]; then
    echo "ERROR: Migration directory does not exist."
    exit 1
fi

echo "Migration directory: $MIGRATION_DIR"
echo "Migration script initialized successfully."


# Kiểm tra MySQL CLI.
if ! command -v mysql >/dev/null 2>&1; then
    echo "ERROR: MySQL CLI is not installed."
    exit 1
fi

# Kiểm tra công cụ tính SHA-256.
if ! command -v sha256sum >/dev/null 2>&1; then
    echo "ERROR: sha256sum is not installed."
    exit 1
fi

echo "MySQL CLI: OK"
echo "SHA-256: OK"


# Nạp cấu hình MySQL từ file .env trên EC2.
ENV_FILE="/home/ubuntu/projects/TechVina/backend/.env"

if [[ ! -f "$ENV_FILE" ]]; then
    echo "ERROR: Backend .env file not found."
    exit 1
fi


# Chỉ đọc các biến cần thiết từ file .env.
while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"

    case "$line" in
        DB_URL=*|DB_USERNAME=*|DB_PASSWORD=*)
            key="${line%%=*}"
            value="${line#*=}"
            printf -v "$key" '%s' "$value"
            ;;
    esac
done < "$ENV_FILE"


echo "Database environment loaded."


# Kiểm tra biến môi trường kết nối MySQL RDS.
for variable in DB_URL DB_USERNAME DB_PASSWORD; do
    if [[ -z "${!variable:-}" ]]; then
        echo "ERROR: Missing environment variable: $variable"
        exit 1
    fi
done

echo "Database environment variables: OK"


# Tách thông tin kết nối từ JDBC URL.
if [[ "$DB_URL" =~ ^jdbc:mysql://([^/:?]+)(:([0-9]+))?/([^?]+) ]]; then
    DB_HOST="${BASH_REMATCH[1]}"
    DB_PORT="${BASH_REMATCH[3]:-3306}"
    DB_NAME="${BASH_REMATCH[4]}"
else
    echo "ERROR: Invalid MySQL JDBC URL."
    exit 1
fi

echo "Database connection configuration: OK"


# Kiểm tra kết nối MySQL RDS trước khi triển khai.
echo "Checking MySQL RDS connection..."

if ! MYSQL_PWD="$DB_PASSWORD" mysql \
    --host="$DB_HOST" \
    --port="$DB_PORT" \
    --user="$DB_USERNAME" \
    --database="$DB_NAME" \
    --batch \
    --skip-column-names \
    --execute="SELECT 1;" >/dev/null; then

    echo "ERROR: Cannot connect to MySQL RDS."
    exit 1
fi

echo "MySQL RDS connection: SUCCESS"


# Kiểm tra bảng lưu lịch sử SQL migration.
echo "Checking migration history table..."

TABLE_EXISTS=$(MYSQL_PWD="$DB_PASSWORD" mysql \
    --host="$DB_HOST" \
    --port="$DB_PORT" \
    --user="$DB_USERNAME" \
    --database="$DB_NAME" \
    --batch \
    --skip-column-names \
    --execute="SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'schema_migrations';")

if [[ "$TABLE_EXISTS" != "1" ]]; then
    echo "ERROR: Table schema_migrations does not exist."
    exit 1
fi

echo "Migration history table: OK"


# Đọc danh sách migration đã triển khai trên RDS.
echo "Checking applied migrations..."

MYSQL_PWD="$DB_PASSWORD" mysql \
    --host="$DB_HOST" \
    --port="$DB_PORT" \
    --user="$DB_USERNAME" \
    --database="$DB_NAME" \
    --batch \
    --skip-column-names \
    --execute="SELECT version, filename, checksum FROM schema_migrations ORDER BY version;"

echo "Migration history loaded successfully."


# Kiểm tra các file migration không trùng phiên bản.
declare -A MIGRATION_VERSIONS=()

for migration_file in "$MIGRATION_DIR"/V*.sql; do
    [[ -f "$migration_file" ]] || continue

    filename="$(basename "$migration_file")"

    if [[ ! "$filename" =~ ^(V[1-9][0-9]*)__[a-zA-Z0-9_]+\.sql$ ]]; then
        echo "ERROR: Invalid migration filename: $filename"
        exit 1
    fi

    version="${BASH_REMATCH[1]}"

    if [[ -n "${MIGRATION_VERSIONS[$version]:-}" ]]; then
        echo "ERROR: Duplicate migration version: $version"
        exit 1
    fi

    MIGRATION_VERSIONS["$version"]="$filename"
done

echo "Migration versions: OK"


# Kiểm tra checksum của các migration đã triển khai.
echo "Verifying applied migration checksums..."

# Kiểm tra thư mục có file SQL migration.
shopt -s nullglob
migration_files=("$MIGRATION_DIR"/V*.sql)
shopt -u nullglob


# Sắp xếp migration theo số phiên bản.

mapfile -t migration_files < <(
    printf '%s\n' "${migration_files[@]}" | sort -V
)

echo "Migration execution order:"

for migration_file in "${migration_files[@]}"; do
    echo "  $(basename "$migration_file")"
done


if (( ${#migration_files[@]} == 0 )); then
    echo "ERROR: No SQL migration files found."
    exit 1
fi

echo "SQL migration files found: ${#migration_files[@]}"



for migration_file in "$MIGRATION_DIR"/V*.sql; do
    [[ -f "$migration_file" ]] || continue

    filename="$(basename "$migration_file")"
    version="${filename%%__*}"

    # Kiểm tra quy tắc đặt tên file migration.
    if [[ ! "$filename" =~ ^V[0-9]+__[a-zA-Z0-9_]+\.sql$ ]]; then
        echo "ERROR: Invalid migration filename: $filename"
        exit 1
    fi

    # Chuẩn hóa số phiên bản migration.
    version_number="${version#V}"

    # Không cho phép phiên bản bắt đầu bằng số 0.
    if [[ ! "$version_number" =~ ^[1-9][0-9]*$ ]]; then
        echo "ERROR: Invalid migration version: $version"
        exit 1
    fi

  echo "Migration version validated: $version"


    # Tính SHA-256 của file migration hiện tại.
    checksum="$(sha256sum "$migration_file" | awk '{print $1}')"

    echo "Checking migration: $version"


# Kiểm tra tên file migration đã ghi nhận trên RDS.
saved_filename="$(MYSQL_PWD="$DB_PASSWORD" mysql \
    --host="$DB_HOST" \
    --port="$DB_PORT" \
    --user="$DB_USERNAME" \
    --database="$DB_NAME" \
    --batch \
    --skip-column-names \
    --execute="SELECT filename FROM schema_migrations WHERE version = '$version';")"

if [[ -n "$saved_filename" && "$saved_filename" != "$filename" ]]; then
    echo "ERROR: Migration filename mismatch for $version"
    exit 1
fi

    # Đọc checksum đã lưu trên RDS.
    saved_checksum="$(MYSQL_PWD="$DB_PASSWORD" mysql \
        --host="$DB_HOST" \
        --port="$DB_PORT" \
        --user="$DB_USERNAME" \
        --database="$DB_NAME" \
        --batch \
        --skip-column-names \
        --execute="SELECT checksum FROM schema_migrations WHERE version = '$version';")"

    if [[ -n "$saved_checksum" && "$saved_checksum" != "$checksum" ]]; then
        echo "ERROR: Checksum mismatch for $filename"
        exit 1
    fi


    if [[ -z "$saved_checksum" ]]; then
        echo "PENDING: Migration $filename has not been applied."
    else
        echo "APPLIED: Migration $filename already exists."
    fi

done

echo "Migration checksum verification: OK"


# Kiểm tra các migration đã triển khai có còn trong thư mục SQL.
echo "Checking migration history consistency..."

saved_versions="$(MYSQL_PWD="$DB_PASSWORD" mysql \
    --host="$DB_HOST" \
    --port="$DB_PORT" \
    --user="$DB_USERNAME" \
    --database="$DB_NAME" \
    --batch \
    --skip-column-names \
    --execute="SELECT version FROM schema_migrations;")"

while IFS= read -r version; do
    [[ -z "$version" ]] && continue

    if [[ -z "${MIGRATION_VERSIONS[$version]:-}" ]]; then
        echo "ERROR: Applied migration $version is missing from migration files."
        exit 1
    fi
done <<< "$saved_versions"

echo "Migration history consistency: OK"


