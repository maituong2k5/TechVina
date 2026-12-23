import { useEffect, useState } from "react";
import { Link, Navigate, useLocation, useParams } from "react-router-dom";
import {
  FiArrowRight,
  FiCheck,
  FiChevronRight,
  FiClock,
  FiCreditCard,
  FiHeadphones,
  FiTruck,
} from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import { getOrderDetail, getPayment } from "../../services/orderApi";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import { Item, Row } from "../../features/orders/ReceiptItems";

export function Receipt({ order, payment }) {
  const list = order.danhSachSanPham;
  const extras = list.filter((x) => x.danhMuc === "Phụ kiện");
  const products = list.filter((x) => x.danhMuc !== "Phụ kiện");
  const subtotal = list.reduce((sum, x) => sum + Number(x.thanhTien), 0);
  const count = (items) => items.reduce((sum, x) => sum + x.soLuong, 0);
  const address = [
    order.diaChiChiTiet,
    order.phuongXa,
    order.quanHuyen,
    order.tinhThanh,
  ]
    .filter(Boolean)
    .join(", ");
  const date = new Date(order.ngayDat);
  const track = "/my-orders/" + order.maDH;
  const paid = payment.status === "PAID";
  const cod = payment.method === "COD";
  return (
    <>
      <div className="receipt-nav">
        <div>
          <Link to="/">Trang chủ</Link>
          <FiChevronRight />
          <Link to="/cart">Giỏ hàng</Link>
          <FiChevronRight />
          Thanh toán
          <FiChevronRight />
          <b>Hoàn tất</b>
        </div>
        <div className="receipt-steps">
          <FiCheck />
          Giỏ hàng
          <FiArrowRight />
          <FiCheck />
          Thanh toán
          <FiArrowRight />
          <span aria-current="step">
            <FiCheck />
            Hoàn tất
          </span>
        </div>
      </div>
      <section className="receipt-top">
        <div className="receipt-head">
          <div className="success-mark">
            <FiCheck />
          </div>
          <div>
            <h1>Đặt hàng thành công!</h1>Cảm ơn bạn đã đặt hàng tại TechVina.{" "}
            {paid
              ? "TechVina đã nhận thanh toán của bạn."
              : "Đơn hàng đã được ghi nhận. Bạn sẽ thanh toán khi nhận hàng."}
          </div>
          <div className="receipt-actions">
            <Link to={track}>
              <FiTruck /> Theo dõi đơn hàng
            </Link>
            <Link to="/dien-thoai">Tiếp tục mua sắm</Link>
          </div>
        </div>
        <div className="receipt-meta">
          <div>
            Mã đơn hàng<Link to={track}>#{order.maDH}</Link>
          </div>
          <div>
            Ngày đặt hàng
            <strong>
              {date.toLocaleDateString("vi-VN", {
                day: "2-digit",
                month: "2-digit",
                year: "numeric",
              })}{" "}
              ·{" "}
              {date.toLocaleTimeString("vi-VN", {
                hour: "2-digit",
                minute: "2-digit",
              })}
            </strong>
          </div>
          <div>
            Trạng thái đơn hàng
            <div>
              <span className="receipt-tag">
                <FiClock /> {order.trangThaiDonHang}
              </span>
            </div>
          </div>
        </div>
      </section>
      <div className="receipt-cols">
        <div>
          <section>
            <h2>Thông tin nhận hàng</h2>
            <dl>
              <Row label="Người nhận">
                <b>{order.hoTenNguoiNhan}</b>
              </Row>
              <Row label="Số điện thoại">{order.soDienThoaiNguoiNhan}</Row>
              {order.emailNhanHang && (
                <Row label="Email">{order.emailNhanHang}</Row>
              )}
              <Row label="Hệ thống địa chỉ">
                <span className="receipt-tag">
                  {order.quanHuyen
                    ? "Địa chỉ cũ (trước sáp nhập)"
                    : "Địa chỉ mới (sau sáp nhập)"}
                </span>
              </Row>
              <Row label="Địa chỉ giao hàng">{address}</Row>
              <Row label="Phương thức giao hàng">
                Giao hàng tận nơi (Miễn phí)
              </Row>
              <Row label="Dự kiến nhận hàng">
                <Link to={track}>Theo dõi cập nhật giao hàng</Link>
              </Row>
            </dl>
          </section>
          <section>
            <h2>Thông tin thanh toán</h2>
            <dl>
              <Row label="Phương thức thanh toán">
                <b>
                  {cod
                    ? "Thanh toán khi nhận hàng (COD)"
                    : "Chuyển khoản VietQR"}
                </b>
              </Row>
              <Row label="Trạng thái thanh toán">
                <span className={paid ? "confirmed" : "cod-tag"}>
                  <FiCreditCard />{" "}
                  {paid
                    ? "Đã thanh toán"
                    : "Chưa thanh toán (Thanh toán khi nhận hàng)"}
                </span>
              </Row>
            </dl>
          </section>
          <section className="receipt-help">
            <strong>
              <FiHeadphones /> Hỗ trợ khách hàng
            </strong>
            Khi cần hỗ trợ về giao hàng hoặc thanh toán, vui lòng cung cấp mã
            đơn <Link to={track}>#{order.maDH}</Link> để TechVina kiểm tra.
          </section>
        </div>
        <section className="receipt-detail">
          <h2>
            Chi tiết đơn hàng
            <span>
              {count(products)} sản phẩm · {count(extras)} phụ kiện
            </span>
          </h2>
          {products.map((x) => (
            <Item key={x.maPB} item={x} />
          ))}
          {!!extras.length && (
            <div className="receipt-extras">
              {products.length ? "Phụ kiện mua kèm" : "Phụ kiện"}
              {extras.map((x) => (
                <Item key={x.maPB} item={x} extra />
              ))}
            </div>
          )}
          <dl>
            <Row label="Tạm tính">
              <b>{money(subtotal)}</b>
            </Row>
            <Row label="Giảm giá">
              <b>{money(Math.max(0, subtotal - order.tongTien))}</b>
            </Row>
            <Row label="Phí vận chuyển">
              <span className="confirmed">Miễn phí</span>
            </Row>
            <Row label="Tổng thanh toán">
              <strong>{money(order.tongTien)}</strong>Đã bao gồm thuế VAT (nếu
              có)
            </Row>
          </dl>
        </section>
      </div>
    </>
  );
}

function VerifiedReceipt({ id }) {
  const { accessToken } = useAuth();
  const [result, setResult] = useState(null);
  const [attempt, retry] = useState(0);
  useEffect(() => {
    let active = true;
    setResult(null);
    Promise.all([
      getOrderDetail(id, accessToken),
      getPayment("orders/" + id, accessToken),
    ])
      .then(([order, payment]) => {
        if (active) setResult({ order, payment });
      })
      .catch(() => {
        if (active) setResult({ error: true });
      });
    return () => {
      active = false;
    };
  }, [id, accessToken, attempt]);
  if (!result) return <section role="status">Đang kiểm tra đơn hàng…</section>;
  if (result.error)
    return (
      <section role="alert">
        Không tải được đơn hàng.{" "}
        <button onClick={() => retry((n) => n + 1)}>Thử lại</button> ·{" "}
        <Link to="/my-orders">Đơn hàng của tôi</Link>
      </section>
    );
  const { payment } = result;
  if (payment.status === "CANCELLED")
    return <Navigate replace to={"/my-orders/" + id} />;
  if (payment.method !== "COD" && payment.status !== "PAID")
    return <Navigate replace to={"/thanh-toan/" + id} />;
  return <Receipt {...result} />;
}

export default function OrderSuccessPage() {
  const params = useParams();
  const location = useLocation();
  const id = params.id || location.state?.order?.maDH;
  if (!/^\d+$/.test(id)) return <Navigate to="/my-orders" replace />;
  return (
    <Storefront>
      {() => (
        <div className="tv-wrap receipt">
          <VerifiedReceipt key={id} id={id} />
        </div>
      )}
    </Storefront>
  );
}
