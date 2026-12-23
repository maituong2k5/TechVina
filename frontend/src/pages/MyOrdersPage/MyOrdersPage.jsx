import { useState, useEffect } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { FiSearch } from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import { getMyOrders, cancelOrder } from "../../services/orderApi";
import OrderCard from "../../features/orders/OrderCard";
import {
  tabs,
  filterOrders,
  PAGE_SIZE,
} from "../../features/orders/orderFilters";
export default function MyOrdersPage() {
  const { accessToken } = useAuth();
  const [params, update] = useSearchParams();
  const [orders, setOrders] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    let active = true;
    setError("");
    getMyOrders(accessToken)
      .then((rows) => {
        if (active) setOrders(rows);
      })
      .catch(() => {
        if (active) setError("Không thể tải đơn hàng.");
      });
    return () => {
      active = false;
    };
  }, [accessToken, attempt]);
  async function cancel(id) {
    if (
      busy ||
      !window.confirm(
        "Hủy đơn #" + id + "? Chỉ tiếp tục nếu bạn chưa chuyển khoản.",
      )
    )
      return;
    setBusy(true);
    setError("");
    try {
      await cancelOrder(id, accessToken);
      setOrders((rows) =>
        rows.map((o) =>
          o.maDH === id ? { ...o, trangThaiDonHang: "Đã hủy" } : o,
        ),
      );
    } catch {
      setError(
        "Không thể hủy đơn #" +
          id +
          ". Hãy kiểm tra lại trạng thái đơn và thanh toán.",
      );
    } finally {
      setBusy(false);
    }
  }

  const reload = () => setAttempt((n) => n + 1);
  // Giữ bộ lọc trên URL để nút Quay lại khôi phục đúng trang danh sách.
  const requestedTab = Number(params.get("status"));
  const tab = tabs[requestedTab] ? requestedTab : 0;
  const search = params.get("q") || "";
  const days = [7, 30, 90, 365].includes(Number(params.get("days")))
    ? Number(params.get("days"))
    : 0;
  function change(key, value) {
    const next = new URLSearchParams(params);
    next.delete("page");
    if (value) next.set(key, value);
    else next.delete(key);
    update(next, { replace: key === "q" });
  }
  const found = filterOrders(orders || [], { tab, days, search });
  const pages = Math.ceil(found.length / PAGE_SIZE);
  const page = Math.max(1, Math.min(pages, parseInt(params.get("page")) || 1));
  const start = (page - 1) * PAGE_SIZE;
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" });
  }, [page]);

  return (
    <>
      <section className="mo-box">
        <h1>Đơn hàng của tôi</h1>Quản lý và theo dõi các đơn hàng đã đặt
        <div className="mo-tabs">
          {tabs.map((t, i) => (
            <button
              key={t}
              aria-pressed={tab === i}
              onClick={() => change("status", i)}
            >
              {t}
            </button>
          ))}
        </div>
        <div className="mo-filters">
          <label>
            <FiSearch />
            <input
              type="search"
              aria-label="Tìm đơn hàng"
              placeholder="Tìm theo mã đơn hàng hoặc tên sản phẩm..."
              value={search}
              onChange={(e) => change("q", e.target.value)}
            />
          </label>
          <select
            aria-label="Thời gian đặt hàng"
            value={days}
            onChange={(e) => change("days", Number(e.target.value))}
          >
            <option value={0}>Tất cả thời gian</option>
            {[7, 30, 90, 365].map((n) => (
              <option key={n} value={n}>
                {n} ngày qua
              </option>
            ))}
          </select>
        </div>
      </section>
      {error && (
        <div className="mo-box" role="alert">
          {error} <button onClick={reload}>Tải lại</button>
        </div>
      )}
      {!orders ? (
        !error && <div role="status">Đang tải đơn hàng…</div>
      ) : !found.length ? (
        <div className="mo-box">
          {orders.length ? (
            <button onClick={() => update({})}>
              Không tìm thấy đơn hàng. Xóa bộ lọc
            </button>
          ) : (
            <Link to="/dien-thoai">
              Bạn chưa có đơn hàng nào. Tiếp tục mua sắm
            </Link>
          )}
        </div>
      ) : (
        <>
          {found.slice(start, start + PAGE_SIZE).map((o) => (
            <OrderCard key={o.maDH} order={o} cancel={cancel} busy={busy} />
          ))}
          <div className="mo-box mo-pages">
            Hiển thị {start + 1}–{Math.min(start + PAGE_SIZE, found.length)}{" "}
            trên tổng số {found.length} đơn hàng
            <div className="mo-actions">
              <button
                disabled={page === 1}
                onClick={() => change("page", page - 1)}
              >
                Trước
              </button>
              <b>{page}</b>
              <button
                disabled={page >= pages}
                onClick={() => change("page", page + 1)}
              >
                Sau
              </button>
            </div>
          </div>
        </>
      )}
    </>
  );
}
