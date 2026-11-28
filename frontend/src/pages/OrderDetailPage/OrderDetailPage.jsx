import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { getOrderDetail } from "../../services/orderApi";

import "./OrderDetailPage.scss";

const OrderDetailPage = () => {
  const { maDH } = useParams();
  const { accessToken, isAuthenticated, isLoading } = useAuth();

  const [order, setOrder] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    const loadOrderDetail = async () => {
      if (isLoading) return;

      if (!isAuthenticated || !accessToken) {
        setLoading(false);
        return;
      }

      setLoading(true);
      setError("");
      setOrder(null);

      try {
        const data = await getOrderDetail(maDH, accessToken);

        if (!cancelled) {
          setOrder(data);
        }
      } catch (err) {
        if (!cancelled) {
          const message = err.message || "";

          if (message.includes("403")) {
            setError("Bạn không có quyền xem đơn hàng này.");
          } else if (message.includes("404")) {
            setError("Không tìm thấy đơn hàng.");
          } else {
            setError("Không thể tải chi tiết đơn hàng. Vui lòng thử lại.");
          }
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadOrderDetail();

    return () => {
      cancelled = true;
    };
  }, [maDH, accessToken, isAuthenticated, isLoading]);

  const formatCurrency = (amount) =>
    Number(amount).toLocaleString("vi-VN") + " đ";

  if (isLoading || loading) {
    return <main className="order-detail-page">Đang tải đơn hàng...</main>;
  }

  if (!isAuthenticated) {
    return (
      <main className="order-detail-page">
        <p>Vui lòng đăng nhập để xem chi tiết đơn hàng.</p>
        <Link to="/login">Đăng nhập</Link>
      </main>
    );
  }

  if (error || !order) {
    return (
      <main className="order-detail-page">
        <p role="alert">{error || "Không tìm thấy đơn hàng."}</p>
        <Link to="/my-orders">Quay lại đơn hàng của tôi</Link>
      </main>
    );
  }

  return (
    <main className="order-detail-page">
      <div className="order-detail-container">
        <Link to="/my-orders">← Quay lại đơn hàng của tôi</Link>

        <h1>Chi tiết đơn hàng #{order.maDH}</h1>

        <section className="order-detail-section">
          <h2>Thông tin đơn hàng</h2>
          <p>
            <strong>Trạng thái:</strong> {order.trangThaiDonHang}
          </p>
          <p>
            <strong>Ngày đặt:</strong>{" "}
            {new Date(order.ngayDat).toLocaleString("vi-VN")}
          </p>
        </section>

        <section className="order-detail-section">
          <h2>Thông tin giao hàng</h2>
          <p>
            <strong>Người nhận:</strong> {order.hoTenNguoiNhan}
          </p>
          <p>
            <strong>Số điện thoại:</strong> {order.soDienThoaiNguoiNhan}
          </p>
          <p>
            <strong>Địa chỉ:</strong>{" "}
            {[
              order.diaChiChiTiet,
              order.phuongXa,
              order.quanHuyen,
              order.tinhThanh,
            ]
              .filter(Boolean)
              .join(", ")}
          </p>
        </section>

        <section className="order-detail-section">
          <h2>Sản phẩm đã đặt</h2>

          <div className="order-detail-products">
            {order.danhSachSanPham?.map((item) => (
              <div className="order-detail-product" key={item.maPB}>
                <h3>{item.tenSanPham}</h3>
                <p>Số lượng: {item.soLuong}</p>
                <p>Đơn giá: {formatCurrency(item.donGia)}</p>
                <p>Thành tiền: {formatCurrency(item.thanhTien)}</p>
              </div>
            ))}
          </div>
        </section>

        <section className="order-detail-section">
          <h2>Tổng thanh toán</h2>
          <strong>{formatCurrency(order.tongTien)}</strong>
        </section>
      </div>
    </main>
  );
};

export default OrderDetailPage;
