import { useState, useEffect } from "react";
import { useAuth } from "../../context/AuthContext";
import api from "../../services/api";
const base = "/api/nhan-vien/bao-hanh";
export default function WarrantyDesk() {
  const { user, accessToken } = useAuth();
  const allowed = ["STAFF", "ADMIN"].includes(user?.vaiTro);
  const [devices, setDevices] = useState([]);
  const [tickets, setTickets] = useState([]);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [refresh, setRefresh] = useState(0);
  useEffect(() => {
    if (!allowed) return;
    const controller = new AbortController();
    api(base, {
      headers: { Authorization: "Bearer " + accessToken },
      signal: controller.signal,
      cache: "no-store",
    })
      .then(setTickets)
      .catch(() => {
        if (!controller.signal.aborted) setMessage("Không tải được yêu cầu.");
      });
    return () => controller.abort();
  }, [allowed, accessToken, refresh]);
  if (!allowed) return <p>Bạn không có quyền quản lý bảo hành.</p>;
  async function run(id, device, data) {
    const headers = { Authorization: "Bearer " + accessToken };
    setBusy(true);
    setMessage("");
    try {
      if (device?.status) {
        setTickets(
          await api(
            base + "/yeu-cau/" + device.id + "/" + (device.status + 1),
            { method: "PUT", headers },
          ),
        );
        setMessage("Đã cập nhật yêu cầu.");
        return;
      }
      if (data)
        await api(base + "/" + device.line + "/" + device.unit, {
          method: "POST",
          headers,
          body: JSON.stringify(data),
        });
      setDevices([]);
      const rows = await api(base + "/don/" + id, {
        headers,
        cache: "no-store",
      });
      setDevices(rows);
      setMessage(
        !rows.length
          ? "Không tìm thấy điện thoại đã giao trong đơn này."
          : data
            ? "Đã kích hoạt bảo hành."
            : "",
      );
    } catch {
      setMessage(
        "Không thể cập nhật. Kiểm tra mã đơn, IMEI trùng, ngày kích hoạt và trạng thái hiện tại.",
      );
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="container py-4">
      <h2>Quản lý bảo hành</h2>
      <fieldset disabled={busy}>
        <form
          className="d-flex gap-2 my-3"
          onSubmit={(e) => {
            e.preventDefault();
            run(e.currentTarget.elements.order.value);
          }}
        >
          <input
            name="order"
            className="form-control"
            required
            pattern="[1-9][0-9]*"
            placeholder="Mã đơn đã giao"
            aria-label="Mã đơn đã giao"
          />
          <button className="btn btn-primary text-nowrap">Tra cứu</button>
        </form>
        <p role="status">{busy ? "Đang xử lý…" : message}</p>
        {devices.map((d) => (
          <div className="card p-3 mb-3" key={d.line + "-" + d.unit}>
            <strong>
              #{d.orderId} · {d.name} · {d.rom} GB · {d.color} · Máy {d.unit}
            </strong>
            {d.imei ? (
              <span>
                {d.imei} · {d.provider} · {d.start} – {d.end}
              </span>
            ) : (
              <form
                className="row g-2 mt-1"
                onSubmit={(e) => {
                  e.preventDefault();
                  const data = Object.fromEntries(
                    new FormData(e.currentTarget),
                  );
                  data.months = Number(data.months);
                  if (
                    window.confirm(
                      "Kích hoạt bảo hành cho IMEI " +
                        data.imei +
                        "? Hãy kiểm tra kỹ trước khi lưu.",
                    )
                  )
                    run(d.orderId, d, data);
                }}
              >
                <label className="col-md-3">
                  IMEI
                  <input
                    required
                    className="form-control"
                    name="imei"
                    pattern="[0-9]{15}"
                    maxLength={15}
                    placeholder="15 chữ số"
                  />
                </label>
                <label className="col-md-3">
                  Đơn vị bảo hành
                  <input
                    required
                    className="form-control"
                    name="provider"
                    maxLength={120}
                  />
                </label>
                <label className="col-md-3">
                  Ngày kích hoạt
                  <input
                    required
                    type="date"
                    name="start"
                    className="form-control"
                    max={new Date().toLocaleDateString("sv-SE", {
                      timeZone: "Asia/Ho_Chi_Minh",
                    })}
                  />
                </label>
                <label className="col-md-3">
                  Số tháng
                  <input
                    name="months"
                    required
                    type="number"
                    className="form-control"
                    min="1"
                    max="120"
                  />
                </label>
                <div>
                  <button className="btn btn-primary">Kích hoạt</button>
                </div>
              </form>
            )}
          </div>
        ))}
        <h3>Yêu cầu bảo hành</h3>
        <button
          className="btn btn-outline-primary mb-2"
          onClick={() => setRefresh((n) => n + 1)}
        >
          Làm mới
        </button>
        {tickets.map((t) => (
          <div key={t.id} className="card p-3 my-2 text-break">
            <strong>
              #BH-{t.created.slice(0, 10).replaceAll("-", "")}-
              {String(t.id).padStart(3, "0")} · {t.name} · Máy {t.unit}
            </strong>
            <p>{t.description}</p>
            <div>
              <button className="btn btn-link" onClick={() => run(t.orderId)}>
                Tra cứu đơn #{t.orderId}
              </button>
              {t.status === 3 ? (
                "Hoàn tất"
              ) : (
                <button
                  className="btn btn-primary"
                  onClick={() => run(null, t)}
                >
                  {t.status === 1 ? "Tiếp nhận" : "Đánh dấu hoàn tất"}
                </button>
              )}
            </div>
          </div>
        ))}
      </fieldset>
    </div>
  );
}
