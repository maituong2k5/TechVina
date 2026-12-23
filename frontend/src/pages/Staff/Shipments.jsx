import { useEffect, useState } from "react";
import { useAuth } from "../../context/AuthContext";
import api from "../../services/api";

const base = "/api/nhan-vien/van-chuyen/";
export default function Shipments() {
  const { accessToken, user } = useAuth();
  const [requests, setRequests] = useState([]);
  const [record, setRecord] = useState(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const allowed = ["STAFF", "ADMIN"].includes(user?.vaiTro);
  useEffect(() => {
    if (!allowed) return;
    const controller = new AbortController();
    api(base + "ho-tro", {
      headers: { Authorization: "Bearer " + accessToken },
      signal: controller.signal,
    })
      .then(setRequests)
      .catch(() => {
        if (!controller.signal.aborted)
          setMessage("Không tải được yêu cầu hỗ trợ.");
      });
    return () => controller.abort();
  }, [accessToken, allowed]);
  if (!allowed) return <p>Bạn không có quyền quản lý vận chuyển.</p>;
  async function submit(id, action = "", body) {
    setBusy(true);
    setMessage("");
    const headers = { Authorization: "Bearer " + accessToken };
    try {
      if (!action) {
        setRecord(null);
        const [data, order] = await Promise.all([
          api(base + id, { headers }),
          api("/api/nhan-vien/don-hang/" + id, { headers }),
        ]);
        setRecord({ id, data, order });
      } else {
        const data = await api(base + id + (body ? "" : "/da-ho-tro"), {
          method: body ? "PUT" : "POST",
          headers,
          body: body && JSON.stringify(body),
        });
        setRecord({ ...record, data });
        if (!body) setRequests(requests.filter((x) => x.id !== Number(id)));
        setMessage(body ? "Đã lưu thông tin vận chuyển." : "Đã xử lý yêu cầu.");
      }
    } catch {
      setMessage(
        "Không thể thực hiện. Kiểm tra mã đơn, trạng thái và ngày giao hàng.",
      );
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="container py-4">
      <h2>Vận chuyển và hỗ trợ</h2>
      <fieldset disabled={busy}>
        <form
          className="d-flex gap-2 my-3"
          onSubmit={(e) => {
            e.preventDefault();
            submit(e.currentTarget.elements.orderId.value);
          }}
        >
          <input
            className="form-control"
            required
            name="orderId"
            placeholder="Mã đơn hàng"
            aria-label="Mã đơn hàng"
            pattern="[1-9][0-9]*"
          />
          <button className="btn btn-primary text-nowrap">Tra cứu</button>
        </form>
        <p>
          Yêu cầu hỗ trợ ({requests.length}){" "}
          {requests.map((x) => (
            <button
              key={x.id}
              className="btn btn-outline-primary m-1"
              onClick={() => submit(x.id)}
            >
              #{x.id} · {new Date(x.requested).toLocaleString("vi-VN")}
            </button>
          ))}
        </p>
        <div role="status">{busy ? "Đang xử lý…" : message}</div>
        {record && (
          <div className="card p-3 mt-3">
            <h4>Đơn #{record.id}</h4>
            <p>
              {record.order.hoTenNguoiNhan} ·{" "}
              {record.order.soDienThoaiNguoiNhan}
            </p>
            {record.data.received && (
              <p>
                Khách đã xác nhận nhận hàng lúc{" "}
                {new Date(record.data.received).toLocaleString("vi-VN")}
              </p>
            )}
            {record.data.support && (
              <button
                className="btn btn-outline-success"
                onClick={() => submit(record.id, "resolve")}
              >
                Đánh dấu đã hỗ trợ
              </button>
            )}
            <form
              key={record.id}
              onSubmit={(e) => {
                e.preventDefault();
                submit(
                  record.id,
                  "save",
                  Object.fromEntries(new FormData(e.currentTarget)),
                );
              }}
            >
              <fieldset disabled={record.data.status >= 5}>
                {Object.entries({
                  carrier: "Đơn vị vận chuyển",
                  code: "Mã vận đơn",
                  start: "Dự kiến giao từ",
                  end: "Đến ngày",
                }).map(([name, label]) => (
                  <label key={name} className="d-block my-3">
                    {label}
                    <input
                      required
                      className="form-control"
                      name={name}
                      maxLength={name === "code" ? 80 : 100}
                      type={["start", "end"].includes(name) ? "date" : "text"}
                      defaultValue={record.data.shipment[name] || ""}
                    />
                  </label>
                ))}
                <button className="btn btn-primary">
                  Lưu thông tin vận chuyển
                </button>
              </fieldset>
            </form>
          </div>
        )}
      </fieldset>
    </div>
  );
}
