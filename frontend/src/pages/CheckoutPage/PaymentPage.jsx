import { useEffect, useState } from "react";
import { Link, Navigate, useParams } from "react-router-dom";
import { FiCheckCircle, FiClock, FiCopy, FiAlertCircle } from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import { getPayment } from "../../services/orderApi";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import { QRCodeSVG } from "qrcode.react";
import { QRPay } from "vietnam-qr-pay";
import "./PaymentPage.scss";

// Mã QR chỉ chứa chỉ dẫn chuyển tiền. Chỉ báo đã trả tiền khi API xác nhận PAID.
function Payment({ orderKey }) {
  const { accessToken } = useAuth();
  const [data, setData] = useState(null);
  const [attempt, retry] = useState(0);
  const [failed, setFailed] = useState(false);
  const [copied, setCopied] = useState("");
  const [now, setNow] = useState(Date.now);
  const expires = Date.parse(data?.expires);
  useEffect(() => {
    if (data?.status !== "PENDING" || !Number.isFinite(expires)) return;
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, [data?.status, expires]);
  useEffect(() => {
    const controller = new AbortController();
    let timer;
    async function load() {
      try {
        if (!orderKey) throw new Error();
        const next = await getPayment(
          "orders/" + encodeURIComponent(orderKey),
          accessToken,
          controller.signal,
        );
        if (controller.signal.aborted) return;
        setFailed(false);
        setNow(Date.now());
        setData(next);
        if (next.status !== "PENDING" || next.method === "COD") return;
        timer = setTimeout(load, 5000);
      } catch {
        if (!controller.signal.aborted) setFailed(true);
      }
    }
    load();
    return () => {
      controller.abort();
      clearTimeout(timer);
    };
  }, [accessToken, attempt, orderKey]);

  const refresh = (
    <button
      type="button"
      onClick={() => {
        setFailed(false);
        retry((n) => n + 1);
      }}
    >
      Kiểm tra lại
    </button>
  );
  if (failed)
    return (
      <>
        <h1>Chưa xác minh được thanh toán</h1>
        <p>Hãy kiểm tra đơn hàng trước khi thanh toán lại.</p>
        {refresh}
      </>
    );
  if (!data) return <p role="status">Đang kiểm tra giao dịch…</p>;
  if (data.method === "VIETQR" && data.status === "PAID")
    return <Navigate replace to={"/order-success/" + data.id} />;
  const pending = data.status === "PENDING" && data.method === "VIETQR";
  const seconds = Math.ceil((expires - now) / 1000);
  const paid = data.status === "PAID";
  const title = {
    PAID: "Đã thanh toán",
    CANCELLED: "Đơn hàng đã hủy",
    EXPIRED: "Đã hết thời gian thanh toán",
    UNAVAILABLE: "Kênh thanh toán tạm ngừng",
    PENDING:
      data.method === "COD"
        ? "Thanh toán khi nhận hàng"
        : "Chờ xác nhận thanh toán",
  };
  const Icon = paid ? FiCheckCircle : pending ? FiClock : FiAlertCircle;
  async function copy(value) {
    try {
      await navigator.clipboard.writeText(value);
      setCopied("Đã sao chép " + value);
    } catch {
      setCopied("Hãy chọn nội dung và sao chép thủ công.");
    }
  }
  return (
    <>
      <Icon className={paid ? "paid" : "status-icon"} />
      <h1 role="status">{title[data.status]}</h1>
      <p>
        Đơn hàng #{data.id} · {data.method}
      </p>
      <strong className="amount">{money(data.total)}</strong>
      {pending && (
        <>
          {seconds > 0 ? (
            <p>
              Thời gian chuyển khoản còn lại{" "}
              <strong role="timer">
                {Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, "0")}
              </strong>
            </p>
          ) : (
            <p>Vui lòng tạm dừng chuyển khoản. Đang kiểm tra thời hạn với hệ thống.</p>
          )}
          {seconds > 0 && data.account && (
            <>
              <div className="qr-code">
                <strong>{data.bank} · VietQR</strong>
                <QRCodeSVG
                  size={256}
                  marginSize={4}
                  level="M"
                  title={"VietQR đơn hàng " + data.id}
                  value={QRPay.initVietQR({
                    bankBin: data.bin,
                    bankNumber: data.account,
                    amount: String(data.total),
                    purpose: data.ref,
                  }).build()}
                />
              </div>
              <dl>
                {[
                  ["Ngân hàng", data.bank],
                  ["Chủ tài khoản", data.name],
                  ["Số tài khoản", data.account],
                  ["Số tiền", String(data.total)],
                  ["Nội dung", data.ref],
                ].map(([label, value], i) => (
                  <div key={label}>
                    <dt>{label}</dt>
                    <dd>
                      {label === "Số tiền" ? money(data.total) : value}
                      {i >= 2 && (
                        <button
                          aria-label={"Sao chép " + label}
                          onClick={() => copy(value)}
                        >
                          <FiCopy />
                        </button>
                      )}
                    </dd>
                  </div>
                ))}
              </dl>
              <span role="status">{copied}</span>
              <p>
                Kiểm tra người nhận, chuyển đúng số tiền và giữ nguyên nội dung.
                Trang tự cập nhật khi hệ thống xác nhận đã nhận tiền.
              </p>
            </>
          )}
          <p>Nếu đã bị trừ tiền, vui lòng không thanh toán lần nữa.</p>
        </>
      )}
      {["EXPIRED", "UNAVAILABLE"].includes(data.status) && (
        <p>
          Không chuyển thêm tiền. Nếu bạn đã thanh toán, hãy liên hệ TechVina
          kèm mã đơn hàng để đối soát.
        </p>
      )}
      {!paid && data.method !== "COD" && data.status !== "CANCELLED" && refresh}
      <Link className="go" to={"/my-orders/" + data.id}>
        Xem đơn hàng
      </Link>
    </>
  );
}
export default function PaymentPage() {
  const { id } = useParams();
  const key = id;
  return (
    <Storefront>
      {() => (
        <div className="payment-panel">
          <Payment key={key} orderKey={key} />
          <Link to="/my-orders">Đơn hàng của tôi</Link>
        </div>
      )}
    </Storefront>
  );
}
