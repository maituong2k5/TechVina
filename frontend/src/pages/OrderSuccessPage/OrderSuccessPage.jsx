import { Link, Navigate, useLocation } from "react-router-dom";

import "./OrderSuccessPage.scss";

const OrderSuccessPage = () => {
  const location = useLocation();

  // Nhận thông tin đơn hàng từ trang Checkout.
  const order = location.state?.order;

  // Không hiển thị thông báo thành công nếu thiếu dữ liệu đơn hàng.
  if (!order || !order.maDH) {
    return <Navigate to="/" replace />;
  }

  return (
    <main className="order-success-page">
      <div className="order-success-container">
        <h1>Đặt hàng thành công!</h1>

        <p>
          Cảm ơn bạn đã mua sắm tại TechVina. Đơn hàng của bạn đã được ghi nhận.
        </p>

        {order && (
          <div className="order-success-info">
            <p>
              <strong>Mã đơn hàng:</strong> #{order.maDH}
            </p>

            <p>
              <strong>Trạng thái:</strong> {order.trangThaiDonHang}
            </p>

            <p>
              <strong>Phương thức thanh toán:</strong>{" "}
              {order.phuongThucThanhToan}
            </p>

            <p>
              <strong>Tổng tiền:</strong>{" "}
              {Number(order.tongTien).toLocaleString("vi-VN")} đ
            </p>
          </div>
        )}

        <Link to="/">Tiếp tục mua sắm</Link>
      </div>
    </main>
  );
};

export default OrderSuccessPage;
