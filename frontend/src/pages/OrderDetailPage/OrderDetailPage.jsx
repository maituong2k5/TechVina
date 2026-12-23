import { useEffect, useState, useRef } from "react";
import { Link, useParams, Navigate } from "react-router-dom";
import {
  FiCheck,
  FiChevronRight,
  FiTruck,
  FiPackage,
  FiArchive,
  FiShoppingBag,
  FiHeadphones,
  FiCheckCircle,
  FiX,
} from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import api from "../../services/api";
import { getOrderDetail, getPayment } from "../../services/orderApi";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import { Item, Row } from "../../features/orders/ReceiptItems";
import "./OrderDetailPage.scss";

const stages = [
  ["Đã đặt hàng", FiShoppingBag, "TechVina đã tiếp nhận đơn hàng của bạn."],
  ["Đã xác nhận", FiCheck, "TechVina đã xác nhận đơn hàng."],
  [
    "Đang đóng gói",
    FiPackage,
    "Sản phẩm đang được chuẩn bị để bàn giao cho đơn vị vận chuyển.",
  ],
  [
    "Đang vận chuyển",
    FiTruck,
    "Đơn hàng đang trên đường đến địa chỉ nhận hàng.",
  ],
  ["Giao hàng thành công", FiArchive, "Đơn hàng đã được giao thành công."],
  ["Đã hủy", FiX, "Đơn hàng đã dừng xử lý."],
  [
    "Bạn đã xác nhận nhận hàng",
    FiCheckCircle,
    "TechVina đã ghi nhận xác nhận của bạn.",
  ],
];
function date(value, short = false) {
  if (!value) return "Chưa có thời gian";
  const d = new Date(value);
  return (
    d.toLocaleDateString("vi-VN", {
      day: "2-digit",
      month: "2-digit",
      year: short ? undefined : "numeric",
    }) +
    (value.length > 10
      ? " · " +
        d.toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit" })
      : "")
  );
}
function Journey({ order, tracking, eta }) {
  useEffect(() => {
    if (window.location.hash === "#history")
      document.getElementById("history")?.scrollIntoView();
  }, []);
  const { status, events, shipment, received } = tracking;
  const cancelled = status === 6;
  const history = [
    ...events.filter((e) => e.status !== 1),
    { status: 1, at: order.ngayDat },
  ];
  if (received) history.push({ status: 7, at: received });
  history.sort((a, b) => new Date(b.at) - new Date(a.at));
  if (!history.some((e) => e.status === status))
    history.unshift({ status, at: null });
  const [title, Icon] = stages[status - 1];
  return (
    <>
      <section className={"journey" + (cancelled ? " cancelled" : "")}>
        <div className="journey-head">
          <div>
            <h1>
              Chi tiết đơn hàng{" "}
              <span className="receipt-tag">
                <Icon /> {title}
              </span>
            </h1>
            Mã đơn hàng: <b>#{order.maDH}</b> <i /> Ngày đặt:{" "}
            <b>{date(order.ngayDat)}</b>
          </div>
          {status < 5 && (
            <div className="estimate">
              Dự kiến giao hàng<strong>{eta}</strong>
            </div>
          )}
        </div>
        <div className="milestones">
          {(cancelled ? [1, 6] : [1, 2, 3, 4, 5]).map((n) => {
            const [label, StageIcon] = stages[n - 1];
            const at = history.find((e) => e.status === n)?.at;
            const done = n < status || (n === 5 && status === 5);
            return (
              <div
                key={n}
                aria-current={n === status ? "step" : undefined}
                className={done ? "done" : status === n ? "current" : ""}
              >
                <span>{done ? <FiCheck /> : <StageIcon />}</span>
                <b>{label}</b>
                <small>
                  {at
                    ? date(at, true)
                    : n <= status
                      ? "Chưa có thời gian"
                      : n === 5 && shipment.end
                        ? "Dự kiến " + date(shipment.end, true)
                        : "Chờ cập nhật"}
                </small>
              </div>
            );
          })}
        </div>
      </section>
      <section className="history" id="history">
        <h2>
          Lịch sử vận chuyển{" "}
          {shipment.code && <span>Mã vận đơn: {shipment.code}</span>}
        </h2>
        {history.map((e) => (
          <div className="event" key={e.status}>
            <div>
              <b>{stages[e.status - 1][0]}</b>
              <time>{date(e.at)}</time>
            </div>
            {stages[e.status - 1][2]}
          </div>
        ))}
      </section>
    </>
  );
}
export function TrackingView({ order, payment, tracking, onAction, busy }) {
  const { shipment: s, status, received, support } = tracking;
  const eta =
    status === 6
      ? "Đã hủy"
      : s.start
        ? date(s.start) + " – " + date(s.end)
        : "Chưa có lịch giao";
  const list = order.danhSachSanPham;
  const extras = list.filter((x) => x.danhMuc === "Phụ kiện");
  const products = list.filter((x) => x.danhMuc !== "Phụ kiện");
  const subtotal = list.reduce((sum, x) => sum + Number(x.thanhTien), 0);
  const address = [
    order.diaChiChiTiet,
    order.phuongXa,
    order.quanHuyen,
    order.tinhThanh,
  ]
    .filter(Boolean)
    .join(", ");
  const payLabel =
    {
      PAID: "Đã thanh toán",
      PENDING: "Chưa thanh toán",
      CANCELLED: "Đã hủy",
      EXPIRED: "Đã hết hạn",
    }[payment.status] || "Chưa có thông tin";
  return (
    <div className="track-grid">
      <Journey order={order} tracking={tracking} eta={eta} />
      <section className="products">
        <h2>
          Sản phẩm trong đơn hàng
          <span>
            {products.length} sản phẩm · {extras.length} phụ kiện
          </span>
        </h2>
        {products.map((x) => (
          <Item key={x.maPB} item={x} />
        ))}
        {!!extras.length && (
          <div className="receipt-extras">
            Phụ kiện mua kèm:
            {extras.map((x) => (
              <Item key={x.maPB} item={x} extra />
            ))}
          </div>
        )}
      </section>
      <div className="track-side">
        <section>
          <h2>Thông tin giao hàng</h2>
          <dl>
            <Row label="Người nhận">{order.hoTenNguoiNhan}</Row>
            <Row label="Số điện thoại">{order.soDienThoaiNguoiNhan}</Row>
            <Row label="Hệ thống địa chỉ">
              <span className="receipt-tag">
                {order.quanHuyen
                  ? "Địa chỉ cũ (trước sáp nhập)"
                  : "Địa chỉ mới (sau sáp nhập)"}
              </span>
            </Row>
            <Row label="Địa chỉ nhận hàng">{address}</Row>
            <Row label="Đơn vị vận chuyển">{s.carrier || "Chưa cập nhật"}</Row>
            <Row label="Mã vận đơn">{s.code || "Chưa cập nhật"}</Row>
            <Row label="Dự kiến giao">{eta}</Row>
          </dl>
        </section>
        <section className="bill">
          <h2>Thông tin thanh toán</h2>
          <dl>
            <Row label="Phương thức">
              {payment.method === "COD"
                ? "Thanh toán khi nhận hàng (COD)"
                : payment.method === "VIETQR"
                  ? "Chuyển khoản VietQR"
                  : "Chưa có thông tin"}
            </Row>
            <Row label="Trạng thái">
              <span
                className={payment.status === "PAID" ? "confirmed" : "cod-tag"}
              >
                {payLabel}
              </span>
            </Row>
            <Row label="Tạm tính">{money(subtotal)}</Row>
            <Row label="Giảm giá">{money(subtotal - order.tongTien)}</Row>
            <Row label="Phí vận chuyển">
              <span>Miễn phí</span>
            </Row>
            <Row label="Tổng thanh toán">{money(order.tongTien)}</Row>
          </dl>
          {payment.method === "VIETQR" &&
            payment.status === "PENDING" &&
            status < 6 && (
              <Link to={"/thanh-toan/" + order.maDH}>Xem mã VietQR</Link>
            )}
        </section>
        <section className="track-actions">
          <h3>Thao tác đơn hàng</h3>
          {[4, 5].includes(status) && (
            <button
              disabled={busy || !!received}
              onClick={() => onAction("da-nhan")}
            >
              <FiCheckCircle />{" "}
              {received ? "Đã xác nhận nhận hàng" : "Đã nhận hàng"}
            </button>
          )}
          <button
            disabled={busy || !!support}
            onClick={() => onAction("ho-tro")}
          >
            <FiHeadphones /> {support ? "Đã gửi yêu cầu" : "Liên hệ hỗ trợ"}
          </button>
          <Link to="/dien-thoai">Tiếp tục mua sắm</Link>
          {support && (
            <small role="status">
              Đã gửi yêu cầu hỗ trợ lúc {date(support)}. Nhân viên sẽ liên hệ
              qua số điện thoại nhận hàng.
            </small>
          )}
          {status === 4 && (
            <small>
              {received
                ? "Đang chờ TechVina cập nhật trạng thái giao hàng."
                : "Đơn đang vận chuyển không thể hủy trực tiếp. Chỉ xác nhận sau khi bạn đã nhận hàng."}
            </small>
          )}
        </section>
      </div>
    </div>
  );
}

function Details({ id, token }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [busy, setBusy] = useState(false);
  const [attempt, retry] = useState(0);
  const active = useRef(false);
  const url = "/api/don-hang/" + id + "/";
  useEffect(() => {
    let disposed = false,
      loading = false;
    async function refresh() {
      if (loading || active.current || document.hidden) return;
      loading = true;
      try {
        const [order, payment, tracking] = await Promise.all([
          getOrderDetail(id, token),
          getPayment("orders/" + id, token).catch(() => ({})),
          api(url + "theo-doi", {
            headers: { Authorization: "Bearer " + token },
            cache: "no-store",
          }),
        ]);
        if (!disposed && !active.current) {
          setData({ order, payment, tracking });
          setError("");
        }
      } catch {
        if (!disposed)
          setError(
            "Không tải được thông tin mới nhất. Vui lòng kiểm tra quyền truy cập và kết nối.",
          );
      } finally {
        loading = false;
      }
    }
    refresh();
    // Khi khách quay lại tab, lấy trạng thái ngay thay vì chờ hết chu kỳ 30 giây.
    const timer = setInterval(refresh, 30000);
    document.addEventListener("visibilitychange", refresh);
    return () => {
      disposed = true;
      clearInterval(timer);
      document.removeEventListener("visibilitychange", refresh);
    };
  }, [id, token, url, attempt, busy]);
  async function action(path) {
    if (
      active.current ||
      !window.confirm(
        path === "da-nhan"
          ? "Bạn đã nhận đủ sản phẩm trong đơn hàng này?"
          : "Gửi yêu cầu để TechVina liên hệ qua số điện thoại nhận hàng?",
      )
    )
      return;
    setActionError("");
    active.current = true;
    setBusy(true);
    try {
      const tracking = await api(url + path, {
        method: "POST",
        headers: { Authorization: "Bearer " + token },
      });
      setData((old) => ({ ...old, tracking }));
      setError("");
    } catch {
      setActionError(
        "Chưa thể xác nhận thao tác. Vui lòng tải lại thông tin đơn hàng.",
      );
    } finally {
      active.current = false;
      setBusy(false);
    }
  }
  return (
    <div className="tv-wrap receipt tracking">
      <nav className="receipt-nav">
        <div>
          <Link to="/">Trang chủ</Link>
          <FiChevronRight />
          <Link to="/my-orders">Theo dõi đơn hàng</Link>
          <FiChevronRight />
          <b>Chi tiết đơn hàng</b>
        </div>
      </nav>
      {error && (
        <p role="alert">
          {error} <button onClick={() => retry(attempt + 1)}>Tải lại</button>
        </p>
      )}
      {actionError && <p role="alert">{actionError}</p>}
      {data ? (
        <TrackingView {...data} busy={busy} onAction={action} />
      ) : (
        !error && <p>Đang tải đơn hàng…</p>
      )}
    </div>
  );
}
export default function OrderDetailPage() {
  const { maDH } = useParams();
  const { accessToken } = useAuth();
  if (!/^[1-9]\d*$/.test(maDH)) return <Navigate replace to="/my-orders" />;
  return (
    <Storefront>
      {() => <Details key={maDH + accessToken} id={maDH} token={accessToken} />}
    </Storefront>
  );
}
