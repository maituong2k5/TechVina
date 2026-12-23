import { useState, useEffect } from "react";
import { useAuth } from "../../context/AuthContext";
import { money } from "../../features/catalog/catalog";
import api from "../../services/api";

const endpoint = "/api/nhan-vien/chuyen-khoan";
export default function Transfers() {
  const { accessToken, user } = useAuth();
  const allowed = ["STAFF", "ADMIN"].includes(user?.vaiTro);
  const [rows, setRows] = useState(null);
  const [refresh, setRefresh] = useState(0);
  const [active, setActive] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  useEffect(() => {
    if (!allowed || !accessToken) return;
    const controller = new AbortController();
    api(endpoint, {
      headers: { Authorization: "Bearer " + accessToken },
      signal: controller.signal,
      cache: "no-store",
    })
      .then(setRows)
      .catch(() => {
        if (!controller.signal.aborted)
          setMessage("Không tải được giao dịch. Vui lòng tải lại.");
      });
    return () => controller.abort();
  }, [allowed, accessToken, refresh]);
  async function confirmPayment(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const amount = Number(form.get("amount"));
    const transaction = form.get("transaction").trim();
    if (amount !== active.total || transaction.length < 3) {
      setMessage("Kiểm tra lại mã giao dịch và số tiền trên sao kê.");
      return;
    }
    if (
      !window.confirm(
        "Xác nhận tài khoản đã nhận " +
          money(amount) +
          " cho đơn #" +
          active.id +
          " với nội dung " +
          active.ref +
          "?",
      )
    )
      return;
    setBusy(true);
    try {
      await api(endpoint + "/" + active.id, {
        method: "POST",
        headers: { Authorization: "Bearer " + accessToken },
        body: JSON.stringify({ amount, transaction, ref: active.ref }),
      });
      setMessage("Đã xác nhận thanh toán đơn #" + active.id);
      setRows((list) => list.filter((row) => row.id !== active.id));
      setActive(null);
      setRefresh((n) => n + 1);
    } catch {
      setMessage(
        "Không thể xác nhận. Kiểm tra mã giao dịch trùng, số tiền hoặc trạng thái đơn rồi tải lại.",
      );
    } finally {
      setBusy(false);
    }
  }
  if (!allowed) return <p>Tài khoản không có quyền đối soát chuyển khoản.</p>;
  return (
    <section className="container py-4">
      <div className="d-flex justify-content-between gap-2 align-items-center">
        <h2>Đối soát VietQR</h2>
        <button
          disabled={busy}
          className="btn btn-outline-primary"
          onClick={() => {
            setMessage("");
            setActive(null);
            setRefresh((n) => n + 1);
          }}
        >
          Tải lại
        </button>
      </div>
      <p>
        Chỉ xác nhận khi sao kê VietinBank có giao dịch tiền vào khớp tài khoản,
        nội dung và số tiền.
      </p>
      {message && (
        <div role="status" className="alert alert-info">
          {message}
        </div>
      )}
      {!rows && !message && <p>Đang tải…</p>}
      {rows?.length === 0 && <p>Không có đơn chuyển khoản chờ xác nhận.</p>}
      {rows?.map((row) => (
        <article className="card p-3 mb-3" key={row.id}>
          <div className="d-flex align-items-center flex-wrap gap-3 justify-content-between">
            <div>
              <b>
                Đơn #{row.id} · {money(row.total)}
              </b>
              <div>
                {new Date(row.created).toLocaleString("vi-VN")} · TK{" "}
                {row.account}
              </div>
            </div>
            <strong>{row.ref}</strong>
            <button
              className="btn btn-outline-primary"
              disabled={busy}
              onClick={() => {
                setActive(active === row ? null : row);
                setMessage("");
              }}
            >
              {active === row ? "Đóng" : "Đối chiếu"}
            </button>
          </div>
          {active === row && (
            <form
              onSubmit={confirmPayment}
              className="d-flex flex-wrap gap-3 align-items-end mt-3"
            >
              <label>
                Mã giao dịch ngân hàng
                <input
                  className="form-control"
                  required
                  name="transaction"
                  minLength={3}
                  maxLength={80}
                />
              </label>
              <label>
                Số tiền thực nhận (₫)
                <input
                  className="form-control"
                  name="amount"
                  type="number"
                  min="1"
                  required
                />
              </label>
              <button className="btn btn-primary" disabled={busy}>
                Xác nhận đã nhận tiền
              </button>
            </form>
          )}
        </article>
      ))}
    </section>
  );
}
