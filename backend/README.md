# TechVina Backend

Spring Boot 3.5, Java 21, Maven và MySQL 8. Mở [BackendApplication](src/main/java/com/phoneshop/BackendApplication.java) để tìm điểm khởi động. Frontend nằm ở [thư mục kế bên](../frontend/README.md).

## Tìm mã theo chức năng

Trong [com.phoneshop](src/main/java/com/phoneshop), chọn controller theo URL trước rồi lần theo phương thức service mà nó gọi.

| Thư mục trong controller | Chức năng |
| --- | --- |
| [account](src/main/java/com/phoneshop/controller/account) | Đăng nhập, liên kết Cognito, hồ sơ, địa chỉ |
| [catalog](src/main/java/com/phoneshop/controller/catalog) | Danh mục, thương hiệu, phiên bản, giá, ảnh và phụ kiện |
| [orders](src/main/java/com/phoneshop/controller/orders) | Giỏ hàng, đặt đơn, thanh toán, theo dõi và bảo hành |
| [community](src/main/java/com/phoneshop/controller/community) | Đánh giá, bình chọn hữu ích và hỏi đáp |
| [admin](src/main/java/com/phoneshop/controller/admin) | Quản trị dữ liệu, nhân viên, tồn kho và báo cáo |

Tên package giúp tìm tệp. Quyền thực tế phụ thuộc vào [SecurityConfig](src/main/java/com/phoneshop/config/SecurityConfig.java) và kiểm tra chủ sở hữu trong nghiệp vụ.

## Đọc một luồng từ đầu đến cuối

Ví dụ khách gửi yêu cầu bảo hành cho một máy trong đơn có nhiều máy cùng phiên bản.

1. [WarrantyController](src/main/java/com/phoneshop/controller/orders/WarrantyController.java) nhận đường dẫn và mô tả lỗi. Chủ tài khoản lấy từ JWT.
2. [WarrantyDTO](src/main/java/com/phoneshop/dto/WarrantyDTO.java) mô tả trường JSON. `line` là mã dòng đơn, `unit` là số thứ tự máy trong dòng đó.
3. [WarrantyService](src/main/java/com/phoneshop/service/WarrantyService.java) mở giao dịch, kiểm tra hạn theo giờ Việt Nam và chặn phiếu trùng đang mở.
4. [WarrantyRepository](src/main/java/com/phoneshop/repository/WarrantyRepository.java) khóa máy theo chủ đơn, ghi vào `yeucaubaohanh` và đọc danh sách mới. Khóa ghép gồm `MaCTDH` và `ThuTu`.
5. [WarrantyTest](src/test/java/com/phoneshop/WarrantyTest.java) kiểm tra hai máy khác hạn, quyền sở hữu và chuyển trạng thái phiếu.

## Quan hệ giữa Java và MySQL

- [Entity](src/main/java/com/phoneshop/entity) mô tả bảng dùng JPA. Đọc `@Table`, `@Id`, `@Column` và `@JoinColumn` để lần theo quan hệ. DTO là dữ liệu giao tiếp, có thể ghép từ nhiều bảng.
- [Repository](src/main/java/com/phoneshop/repository) sử dụng cả Spring Data JPA và JDBC. JDBC phù hợp với truy vấn tổng hợp và khóa dòng. Ví dụ thông tin vận chuyển, lịch sử đơn và bảo hành không cần entity riêng.
- [DonHangService](src/main/java/com/phoneshop/service/DonHangService.java) lấy danh sách mã đơn của khách trước khi tải chi tiết theo nhóm. Giá trên đơn lấy từ `chitietdonhang`. Ảnh đại diện lấy theo `ThuTuHienThi` rồi `MaAnh` trong [AnhRepository](src/main/java/com/phoneshop/repository/AnhRepository.java).
- [GioHangService](src/main/java/com/phoneshop/service/GioHangService.java) đọc tổng tồn qua [TonKhoRepository](src/main/java/com/phoneshop/repository/TonKhoRepository.java). Báo giá không giữ hàng. Phân bổ tồn cho từng dòng đơn nằm ở `phanbotonkho`.
- [RefreshToken](src/main/java/com/phoneshop/entity/RefreshToken.java) có hai cột chủ sở hữu. MySQL yêu cầu đúng một trong hai mã khách hoặc nhân viên có giá trị.

Cấu hình [application.properties](src/main/resources/application.properties) đặt `ddl-auto=validate` và tắt Open Session in View. Khi thay đổi cấu trúc, đối chiếu cả [migration](../database/migrations) và [bộ SQL khởi tạo](../database/full). Kiểm tra phiên bản đã áp dụng trước khi chạy migration. Không nhập lại bản dump lên dữ liệu đang dùng.

## Chạy và kiểm tra

Chạy tại thư mục backend với Java 21. Khai báo các biến môi trường theo `.env.example` trong cấu hình chạy của IDE hoặc shell. Không đưa thông tin đăng nhập vào mã nguồn. Nếu dùng PowerShell trên Windows, có thể dùng `mvn.cmd` thay cho `mvn`.

| Lệnh | Mục đích |
| --- | --- |
| `mvn spring-boot:run` | Khởi động API với cấu hình đang chọn |
| `mvn test` | Chạy nhóm kiểm thử mặc định |
| `mvn -Dtest=WarrantyTest test` | Kiểm tra luồng bảo hành trên H2 |
| `mvn clean package` | Biên dịch lại và đóng gói, loại bỏ class cũ sau khi đổi package |

Để chạy nhóm MySQL, chọn cơ sở dữ liệu thử có sản phẩm và tài khoản đã liên kết có đơn hàng. Đặt `TECHVINA_MYSQL_TEST=true`, `SPRING_SQL_INIT_MODE=never` và `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` trong tiến trình kiểm thử. Xem [OrderReadMySqlTest](src/test/java/com/phoneshop/OrderReadMySqlTest.java) và [AdminSanPhamMySqlTest](src/test/java/com/phoneshop/AdminSanPhamMySqlTest.java). Kiểm tra số bài bị bỏ qua trong báo cáo Maven.

## Kết quả rà soát và việc còn lại

Trên MySQL cục bộ ngày 23/12/2026, dự án có 49 bảng, 36 entity và 61 ràng buộc khóa ngoại gồm 62 cột. Kiểm tra dữ liệu không thấy dòng mồ côi, kể cả khóa ghép bảo hành. Đối chiếu 178 cột khai báo trong Java, trong đó có 42 cột liên kết. Tám cột trong các bảng đã ánh xạ không có trường JPA tương ứng gồm trạng thái hãng, trạng thái kho, cờ Flash Sale và năm trường mở rộng của địa chỉ. Các cột này có giá trị mặc định hoặc chấp nhận NULL. Khi thêm chức năng sửa chúng, cần kiểm tra câu SQL thực tế.

- Danh sách đơn vẫn trả toàn bộ lịch sử. Bổ sung phân trang máy chủ cùng bộ lọc trạng thái, thời gian và tên sản phẩm nếu số đơn tăng.
- Các controller hãng, phiên bản mua hàng, đánh giá và hỏi đáp vẫn gọi repository trực tiếp. Khi mở rộng nghiệp vụ ở đây, tách kiểm tra quyền và giao dịch sang service.
- Báo giá đã tải tồn theo nhóm nhưng giá gốc và khuyến mãi vẫn tính theo từng phiên bản. Đo số truy vấn với giỏ lớn trước khi tối ưu tiếp.
- Kiểm thử quyền bằng MockMvc không thay thế đăng nhập Cognito thật. Kiểm thử đối soát cần tài khoản và đơn thử riêng.
