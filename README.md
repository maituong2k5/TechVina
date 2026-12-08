# TechVina

Website thương mại điện tử bán điện thoại và phụ kiện công nghệ.

## 1. Công nghệ sử dụng

- Frontend: ReactJS
- Backend: Spring Boot, Java 21, Maven
- Database: MySQL
- Authentication: AWS Cognito
- Containerization: Docker, Docker Compose
- CI/CD: GitHub Actions

## 2. Yêu cầu môi trường

- Git
- Docker Desktop
- MySQL Server
- Java 21 và Maven nếu chạy Backend trực tiếp.
- Node.js nếu phát triển Frontend.

## 3. Cấu hình cơ sở dữ liệu

- Khởi động MySQL Server.
- Tạo cơ sở dữ liệu `phone_store`.
- Import dữ liệu từ các file SQL phù hợp trong thư mục `database`.
- Cấu hình tài khoản MySQL có quyền truy cập cơ sở dữ liệu.

## 4. Cấu hình biến môi trường

Tại thư mục gốc dự án, chạy:

```cmd
copy backend\.env.example backend\.env
```

Chỉ thực hiện nếu chưa có file `.env`.

Mở file `backend/.env` và cập nhật thông tin MySQL, JWT và AWS Cognito phù hợp với môi trường phát triển.

Khi chạy Backend bằng Docker Desktop:

```env
DB_URL=jdbc:mysql://host.docker.internal:3306/phone_store
```

Khi chạy Backend trực tiếp bằng Spring Tools hoặc Eclipse:

```env
DB_URL=jdbc:mysql://localhost:3306/phone_store
```

Không đưa file `.env`, mật khẩu, token hoặc khóa bí mật lên GitHub.

## 5. Khởi động Backend bằng Docker

Mở Docker Desktop và chạy các lệnh sau tại thư mục gốc dự án:

```cmd
docker compose up -d --build
```

Kiểm tra container:

```cmd
docker compose ps
```

Kiểm tra trạng thái Backend:

```cmd
curl http://localhost:8080/actuator/health
```

Kết quả mong đợi:

```json
{"status":"UP"}
```

Xem log Backend:

```cmd
docker compose logs -f backend
```

Dừng container:

```cmd
docker compose down
```

## 6. Kiểm tra API

| Method | Endpoint | Xác thực |
|---|---|---|
| GET | /actuator/health | Không |
| GET | /api/danh-muc | Không |
| GET | /api/san-pham/noi-bat | Không |
| GET | /api/account-link/me | Cognito Token |
| GET | /api/admin/test | Cognito Token và quyền Admin |

## 7. Quy trình làm việc nhóm

- Không push trực tiếp lên nhánh `master`.
- Phát triển chức năng trên nhánh được phân công.
- Tạo Pull Request khi hoàn thành chức năng.
- Yêu cầu ít nhất một thành viên review và approve.
- Kiểm tra GitHub Actions trước khi merge vào `master`.