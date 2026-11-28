import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { getMyOrders } from "../../services/orderApi";

import "./MyOrdersPage.scss";

const MyOrdersPage = () => {
  const { accessToken, isAuthenticated, isLoading, dangNhap } = useAuth();

  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    const loadOrders = async () => {
      if (isLoading) return;

      if (!isAuthenticated || !accessToken) {
        setLoading(false);
        return;
      }

      setLoading(true);
      setError("");

      try {
        const data = await getMyOrders(accessToken);

        if (!cancelled) {
          setOrders(data);
        }
      } catch (err) {
        if (!cancelled) {
          setError("Không thể tải danh sách đơn hàng.");
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    };

    loadOrders();

    return () => {
      cancelled = true;
    };
  }, [accessToken, isAuthenticated, isLoading]);

  const formatCurrency = (amount) =>
    Number(amount).toLocaleString("vi-VN") + " đ";

  return (
    <main className="my-orders-page">
      <div className="my-orders-container">
        <h1>Đơn hàng của tôi</h1>

        {isLoading || loading ? (
          <p>Đang tải danh sách đơn hàng...</p>
        ) : !isAuthenticated ? (
          <div>
            <p>Vui lòng đăng nhập để xem đơn hàng.</p>
            <button type="button" onClick={dangNhap}>
              Đăng nhập
            </button>
          </div>
        ) : error ? (
          <p role="alert">{error}</p>
        ) : orders.length === 0 ? (
          <div>
            <p>Bạn chưa có đơn hàng nào.</p>
            <Link to="/">Tiếp tục mua sắm</Link>
          </div>
        ) : (
          <div className="my-orders-list">
            {orders.map((order) => (
              <article key={order.maDH} className="my-orders-item">
                <h2>Đơn hàng #{order.maDH}</h2>

                <p>
                  <strong>Ngày đặt:</strong>{" "}
                  {new Date(order.ngayDat).toLocaleString("vi-VN")}
                </p>

                <p>
                  <strong>Trạng thái:</strong> {order.trangThaiDonHang}
                </p>

                <p>
                  <strong>Tổng tiền:</strong> {formatCurrency(order.tongTien)}
                </p>

                <Link to={`/my-orders/${order.maDH}`}>Xem chi tiết</Link>
              </article>
            ))}
          </div>
        )}
      </div>
    </main>
  );
};

export default MyOrdersPage;
