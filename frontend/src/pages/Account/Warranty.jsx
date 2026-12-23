import { useState, useEffect, useRef } from "react";
import { Link } from "react-router-dom";
import {
  FiSearch,
  FiSmartphone,
  FiShield,
  FiRotateCcw,
  FiCheckCircle,
  FiClock,
  FiX,
} from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import api from "../../services/api";
import "./Warranty.scss";

const base = "/api/khach-hang/bao-hanh";
const tabs = ["Tất cả", "Còn bảo hành", "Hết bảo hành", "Yêu cầu bảo hành"];
const states = ["", "Chờ tiếp nhận", "Đang kiểm tra", "Hoàn tất"];
const date = (value) =>
  value ? value.slice(0, 10).split("-").reverse().join("/") : "Chưa cập nhật";
const clean = (s) =>
  String(s)
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .replace(/[\s#-]/g, "");
const same = (a, b) => a.line === b.line && a.unit === b.unit;
const code = (t) =>
  "#BH-" +
  t.created.slice(0, 10).replaceAll("-", "") +
  "-" +
  String(t.id).padStart(3, "0");
function Popup({ device: d, ticket, claim, close, send }) {
  const ref = useRef(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  useEffect(() => {
    const el = ref.current;
    el.showModal();
    return () => el.close();
  }, []);
  async function submit(e) {
    e.preventDefault();
    const description = e.currentTarget.elements.issue.value.trim();
    if (!description) return setError("Vui lòng mô tả tình trạng máy.");
    setBusy(true);
    try {
      await send(d, description);
      close();
    } catch (e) {
      setBusy(false);
      setError(
        e.message.includes("409")
          ? "Máy đã hết hạn hoặc có yêu cầu đang xử lý. Hãy tải lại trang."
          : "Chưa gửi được yêu cầu. Vui lòng thử lại.",
      );
    }
  }
  return (
    <dialog
      ref={ref}
      aria-labelledby="bh-title"
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
    >
      <div>
        <h2 id="bh-title">
          {claim
            ? "Yêu cầu bảo hành"
            : ticket
              ? code(ticket)
              : "Chi tiết bảo hành"}
        </h2>
        <button aria-label="Đóng" disabled={busy} onClick={close}>
          <FiX />
        </button>
      </div>
      <p>
        <strong>
          {d.name} · {d.color}
        </strong>
      </p>
      <p>
        IMEI: {d.imei || "Chưa cập nhật"} · Máy số {d.unit}
      </p>
      <p>Đơn vị bảo hành: {d.provider || "Chưa cập nhật"}</p>
      {d.end && (
        <p>
          Thời hạn: {date(d.start)} – {date(d.end)}
        </p>
      )}
      {ticket && (
        <>
          <p>
            {date(ticket.created)} · {states[ticket.status]}
          </p>
          <p>{ticket.description}</p>
        </>
      )}
      {claim ? (
        <form onSubmit={submit}>
          <label>
            Mô tả sự cố
            <textarea
              name="issue"
              maxLength={1000}
              required
              rows={4}
              placeholder="Mô tả lỗi và thời điểm xuất hiện…"
            />
          </label>
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={busy}>
            {busy ? "Đang gửi…" : "Gửi yêu cầu"}
          </button>
        </form>
      ) : (
        <Link to={"/my-orders/" + d.orderId}>Xem đơn hàng #{d.orderId}</Link>
      )}
    </dialog>
  );
}
export function WarrantyView({ data, send, reload }) {
  const [tab, setTab] = useState(0);
  const [query, setQuery] = useState("");
  const [popup, setPopup] = useState(null);
  const { devices, tickets, today } = data;
  const state = (d) => (!d.end ? 0 : d.end >= today ? 1 : 2);
  const term = clean(query);
  const matched = devices.filter((d) =>
    [d.name, d.imei || "", d.orderId].some((x) => clean(x).includes(term)),
  );
  const shown = matched.filter((d) => !tab || state(d) === tab);
  const requests = tickets.filter(
    (t) => matched.some((d) => same(t, d)) || clean(code(t)).includes(term),
  );
  return (
    <div className="warranty">
      <section className="mo-box">
        <h1>Bảo hành của tôi</h1>Quản lý bảo hành và hỗ trợ sau mua hàng
        <div className="bh-stats">
          {[FiSmartphone, FiShield, FiRotateCcw].map((Icon, i) => (
            <div key={i}>
              <Icon />
              {i ? tabs[i] : "Tổng sản phẩm"}
              <b>{devices.filter((d) => !i || state(d) === i).length}</b>
            </div>
          ))}
        </div>
        <div className="mo-tabs">
          {tabs.map((label, i) => (
            <button
              key={label}
              aria-pressed={tab === i}
              onClick={() => setTab(i)}
            >
              {label}
            </button>
          ))}
        </div>
        <div className="mo-filters">
          <label>
            <FiSearch />
            <input
              type="search"
              aria-label="Tìm bảo hành"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Tìm tên sản phẩm, IMEI hoặc mã đơn hàng..."
            />
          </label>
        </div>
      </section>
      {tab !== 3 && !shown.length && (
        <section className="mo-box">
          {devices.length
            ? "Không tìm thấy sản phẩm phù hợp."
            : "Điện thoại sẽ xuất hiện tại đây sau khi giao hàng thành công."}
        </section>
      )}
      {shown.map((d) => {
        const active = state(d) === 1;
        const days = active
          ? Math.round((Date.parse(d.end) - Date.parse(today)) / 86400000)
          : 0;
        const duration = (Date.parse(d.end) - Date.parse(d.start)) / 86400000;
        const open = tickets.find((t) => same(t, d) && t.status < 3);
        return (
          <article key={d.line + "-" + d.unit} className="mo-box">
            <div className="bh-product">
              {d.image ? <img src={d.image} alt="" /> : <FiSmartphone />}
              <div>
                <strong>{d.name}</strong>
                {[
                  d.rom >= 1024
                    ? d.rom / 1024 + " TB"
                    : d.rom
                      ? d.rom + " GB"
                      : null,
                  d.color,
                ]
                  .filter(Boolean)
                  .join(" · ")}
                <div>
                  Đơn hàng:{" "}
                  <Link to={"/my-orders/" + d.orderId}>#{d.orderId}</Link> <i />{" "}
                  IMEI:{" "}
                  <b>
                    {d.imei
                      ? d.imei.slice(0, 4) + "•••••••" + d.imei.slice(-4)
                      : "Chưa cập nhật · Máy " + d.unit}
                  </b>
                </div>
              </div>
              <span className={active ? "green" : ""}>
                {active ? <FiCheckCircle /> : <FiClock />}{" "}
                {tabs[state(d)] === "Tất cả" ? "Chờ cập nhật" : tabs[state(d)]}
              </span>
            </div>
            <div className="bh-spec">
              {[
                ["Đơn vị bảo hành", d.provider],
                ["Thời hạn bảo hành", d.months ? d.months + " tháng" : null],
                ["Ngày kích hoạt", date(d.start)],
                ["Ngày hết hạn", date(d.end)],
              ].map(([k, v]) => (
                <div key={k}>
                  {k}
                  <b>{v || "Chưa cập nhật"}</b>
                </div>
              ))}
            </div>
            {d.end && (
              <>
                <div className="bh-time">
                  Thời gian còn lại
                  <span className={active ? "active" : ""}>
                    {active
                      ? days
                        ? "Còn " + days + " ngày"
                        : "Hết hạn hôm nay"
                      : "Đã hết hạn bảo hành"}
                  </span>
                </div>
                <div className="bh-bar">
                  <div
                    style={{
                      width: active
                        ? Math.min(100, (100 * (days + 1)) / (duration + 1)) +
                          "%"
                        : "0%",
                    }}
                  />
                </div>
              </>
            )}
            <div className="mo-actions">
              <button onClick={() => setPopup({ device: d })}>
                Xem chi tiết
              </button>
              {open ? (
                <button
                  className="primary"
                  onClick={() => setPopup({ device: d, ticket: open })}
                >
                  Xem yêu cầu
                </button>
              ) : (
                active && (
                  <button
                    className="primary"
                    onClick={() => setPopup({ device: d, claim: true })}
                  >
                    Yêu cầu bảo hành
                  </button>
                )
              )}
            </div>
          </article>
        );
      })}
      <section className="mo-box bh-requests">
        <h2>Theo dõi yêu cầu bảo hành</h2>
        Các yêu cầu bảo hành được bộ phận kỹ thuật TechVina tiếp nhận và kiểm
        tra theo chính sách của hãng.
        <div className="bh-table">
          {requests.length ? (
            <table>
              <thead>
                <tr>
                  {[
                    "Mã yêu cầu",
                    "Sản phẩm",
                    "Ngày gửi",
                    "Trạng thái",
                    "Thao tác",
                  ].map((k) => (
                    <th key={k}>{k}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {requests.map((t) => (
                  <tr key={t.id}>
                    <td>
                      <strong>{code(t)}</strong>
                    </td>
                    <td>{t.name}</td>
                    <td>{date(t.created)}</td>
                    <td>
                      <span className={t.status === 3 ? "green" : "waiting"}>
                        {t.status === 3 ? <FiCheckCircle /> : <FiClock />}{" "}
                        {states[t.status]}
                      </span>
                    </td>
                    <td>
                      <button
                        onClick={() =>
                          setPopup({
                            device: devices.find((d) => same(t, d)),
                            ticket: t,
                          })
                        }
                      >
                        Xem chi tiết
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <p>
              {term
                ? "Không tìm thấy yêu cầu phù hợp."
                : "Bạn chưa gửi yêu cầu bảo hành."}
            </p>
          )}
        </div>
        {tab === 3 && <button onClick={reload}>Làm mới</button>}
      </section>
      {popup && <Popup {...popup} close={() => setPopup(null)} send={send} />}
    </div>
  );
}
export default function Warranty() {
  const { accessToken } = useAuth();
  const [data, setData] = useState(null);
  const [error, setError] = useState(false);
  const [attempt, retry] = useState(0);
  function reload() {
    setError(false);
    retry((n) => n + 1);
  }
  useEffect(() => {
    const controller = new AbortController();
    api(base, {
      headers: { Authorization: "Bearer " + accessToken },
      cache: "no-store",
      signal: controller.signal,
    })
      .then(setData)
      .catch(() => {
        if (!controller.signal.aborted) setError(true);
      });
    return () => controller.abort();
  }, [accessToken, attempt]);
  async function send(d, description) {
    const tickets = await api(base + "/" + d.line + "/" + d.unit, {
      method: "POST",
      headers: { Authorization: "Bearer " + accessToken },
      body: JSON.stringify({ description }),
    });
    setData((old) => ({ ...old, tickets }));
  }
  if (error)
    return (
      <section role="alert" className="mo-box">
        Không tải được bảo hành. <button onClick={reload}>Thử lại</button>
      </section>
    );
  return data ? (
    <WarrantyView {...{ data, send, reload }} />
  ) : (
    <section className="mo-box">Đang tải thông tin bảo hành…</section>
  );
}
