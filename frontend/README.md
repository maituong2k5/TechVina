# TechVina Frontend

Ứng dụng bán điện thoại dùng React, React Router, Vite và SCSS. Frontend gọi Spring Boot qua HTTP. Dữ liệu MySQL và các migration nằm ở dự án cấp trên.

## Chạy trên máy cá nhân

Chạy lệnh trong thư mục `frontend`. Nếu đã cài đúng các gói trong `package-lock.json`, có thể bỏ qua bước cài đặt.

1. Chạy `npm ci` để cài các gói.
2. Đối chiếu cấu hình với `.env.example`. Đặt giá trị riêng của máy trong `.env.local`. Biến có tiền tố `VITE_` được đóng gói cho trình duyệt, vì vậy đừng đặt mật khẩu MySQL hoặc khóa bí mật ở đây.
3. Khởi động backend và kiểm tra `VITE_API_BASE_URL`. Địa chỉ chuyển hướng đăng nhập và đăng xuất phải khớp với cấu hình Cognito.
4. Chạy `npm run dev` và mở địa chỉ mà Vite in ra.

## Đọc mã từ đâu?

| Muốn tìm hiểu | Tệp nên mở trước |
| --- | --- |
| Khởi tạo React, khôi phục phiên Cognito | [main.jsx](src/main.jsx), [AuthContext.jsx](src/context/AuthContext.jsx) |
| URL nào hiển thị trang nào | [AppRoutes.jsx](src/routes/AppRoutes.jsx) |
| Kiểm tra đăng nhập, vai trò và trang quay lại | [ProtectedRoute.jsx](src/routes/ProtectedRoute.jsx), [RoleBasedRoute.jsx](src/routes/RoleBasedRoute.jsx), [loginDestination.js](src/routes/loginDestination.js) |
| Header, tìm kiếm, menu hãng và footer | [Storefront.jsx](src/layouts/storefront/Storefront.jsx), [PhoneSearch.jsx](src/features/catalog/PhoneSearch.jsx) |
| Trang chủ và danh sách sản phẩm | [HomePage.jsx](src/pages/HomePage/HomePage.jsx), [PhoneList.jsx](src/pages/PhoneList/PhoneList.jsx), [catalogFilters.js](src/features/catalog/catalogFilters.js) |
| Chi tiết máy, đánh giá và hỏi đáp | [ProductDetail](src/pages/ProductDetail) |
| Giỏ hàng và thanh toán | [CartContext.jsx](src/context/CartContext.jsx), [cart](src/features/cart), [CheckoutPage.jsx](src/pages/CheckoutPage/CheckoutPage.jsx) |
| Menu tài khoản và các trang cá nhân | [AccountLayout.jsx](src/layouts/account/AccountLayout.jsx), [Account](src/pages/Account) |
| Lịch sử mua hàng, bộ lọc và chi tiết đơn | [MyOrdersPage.jsx](src/pages/MyOrdersPage/MyOrdersPage.jsx), [orders](src/features/orders), [OrderDetailPage.jsx](src/pages/OrderDetailPage/OrderDetailPage.jsx) |
| Nghiệp vụ của nhân viên | [StaffLayout.jsx](src/layouts/staff/StaffLayout.jsx), [Staff](src/pages/Staff) |

## Cách phân chia trách nhiệm

- `routes/` khai báo URL, điều kiện truy cập và tải trang theo nhu cầu. Khi thêm đường dẫn cần đăng nhập, kiểm tra cả danh sách đích trong `loginDestination.js`.
- `layouts/` chứa bố cục dùng chung. Năm mục tài khoản hiển thị qua `Outlet` của `AccountLayout`. Trang chi tiết đơn dùng toàn chiều rộng nên nằm ngoài bố cục này.
- `pages/` ghép giao diện và điều phối từng màn hình. Đặt phần chỉ dùng cho một trang cạnh trang đó.
- `features/` chứa các phần theo nghiệp vụ như nhóm phụ kiện, lọc đơn, tìm kiếm, địa chỉ. Khi hai trang cần cùng một chức năng, dùng chung module tại đây thay vì import một trang từ trang khác.
- `context/` chia sẻ phiên và giỏ hàng. `services/` chứa hàm gọi API và cấu hình kết nối. Kiểm tra quyền và giá cuối cùng vẫn thuộc backend.
- `tests/` kiểm tra các hàm độc lập bằng `node:test`.

## Lần theo một lần mua hàng

1. Từ [ProductInformation.jsx](src/pages/ProductDetail/ProductDetailMain/ProductInformation/ProductInformation.jsx), tìm `addSelectionToCart` rồi mở `addToCart` trong `CartContext`. Mã phiên bản là `maPB`, còn `parentPB` trỏ đến máy đi kèm phụ kiện.
2. [cartGroups.js](src/features/cart/cartGroups.js) nhóm dòng để hiển thị. `selectedItems` mới là tập sản phẩm dùng khi đặt hàng. [useCartQuote.js](src/features/cart/useCartQuote.js) yêu cầu báo giá khi số lượng, lựa chọn hoặc mã giảm giá thay đổi.
3. [Summary.jsx](src/features/cart/Summary.jsx) dùng chung cho giỏ và checkout. Khách chưa đăng nhập được chuyển qua `/login` rồi quay lại `/checkout`.
4. [useAddressBook.js](src/features/addresses/useAddressBook.js) đồng bộ địa chỉ giữa tài khoản và checkout. [useRegions.js](src/features/addresses/useRegions.js) tải danh mục địa giới theo cách nhập trước hoặc sau sáp nhập.
5. Checkout gọi `createOrder` trong [orderApi.js](src/services/orderApi.js). Chỉ xóa dòng đã mua khi API tạo đơn thành công. COD chuyển sang trang xác nhận. Chuyển khoản mở [PaymentPage.jsx](src/pages/CheckoutPage/PaymentPage.jsx) và chờ kết quả đối soát.

## Kiểm tra trước khi bàn giao

| Lệnh | Phạm vi |
| --- | --- |
| `npm run lint` | Kiểm tra mã, bao gồm biến và component chưa khai báo |
| `npm test` | Kiểm tra nhóm phụ kiện, bộ lọc đơn, URL danh mục và đích sau đăng nhập |
| `npm run build` | Biên dịch bản phát hành vào `dist/` |
| `npm run preview` | Xem bản build vừa tạo trên máy cá nhân |

Với thay đổi liên quan tới tài khoản, thử cả khách chưa đăng nhập, khách đã đăng nhập và nhân viên. Kiểm tra F5 ở URL sâu, nút quay lại, đơn trống và lỗi mạng. Tài khoản thử cần có nhóm Cognito tương ứng. Dùng môi trường thử nghiệm cho đặt đơn, đối soát và thay đổi thông tin đăng nhập.

## Những phần nên làm tiếp

1. **Dữ liệu nội bộ** — `/staff/products` và `/admin/*` còn là khung giao diện. Dashboard nhân viên còn dùng số liệu mẫu. Cần nối API trước khi dùng để vận hành.
2. **Danh sách đơn hàng** — Frontend đang nhận toàn bộ đơn rồi lọc và phân trang. Trong backend, `DonHangService.orderItems` truy vấn chi tiết từng đơn và tìm ảnh từng phiên bản. Nên chuyển phân trang và bộ lọc sang API, tải ảnh theo nhóm, rồi đo số truy vấn với tài khoản có nhiều đơn.
3. **Tải dữ liệu cửa hàng** — `Storefront` tải cả danh mục và các nhóm bán chạy, hàng mới, ưu đãi ở các trang tài khoản để dựng liên kết chung. Nên đo số yêu cầu và tách dữ liệu cần riêng cho trang chủ.
4. **Kiểm thử tích hợp** — Bổ sung kiểm thử trình duyệt cho đăng nhập Cognito, đổi vai trò, giỏ có phụ kiện và luồng đối soát VietQR. Các kiểm thử Node hiện tại không gọi dịch vụ thật.
