import { useEffect, useRef, useState } from "react";
import api, { ApiError } from "../../services/api";

const endpoint = "/api/dia-chi";
export const addressLabels = {
  home: "Nhà riêng",
  office: "Văn phòng",
  other: "Khác",
};
function request(token, path = "", method = "GET", data, signal) {
  return api(endpoint + path, {
    method,
    signal,
    cache: "no-store",
    headers: { Authorization: "Bearer " + token },
    body: data && JSON.stringify(data),
  });
}

// Chọn mặc định một lần sau khi tải. Không ghi đè địa chỉ khách đang nhập khi danh sách đổi.
export function useAddressBook(user, token, fill) {
  const [rows, setRows] = useState([]);
  const [selected, setSelected] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [attempt, setAttempt] = useState(0);
  const initialized = useRef(false);
  const fillRef = useRef(fill);
  useEffect(() => {
    fillRef.current = fill;
  });
  const [local] = useState(() => {
    try {
      const saved = JSON.parse(
        localStorage.getItem("techvina_shipping_" + user?.cognitoSub),
      );
      return Array.isArray(saved)
        ? saved.filter((x) => x?.info?.diaChiChiTiet)
        : [];
    } catch {
      return [];
    }
  });
  function choose(row) {
    initialized.current = true;
    setSelected(row?.id ?? null);
    fillRef.current(row);
    setMessage("");
    setError("");
  }
  useEffect(() => {
    if (!token) return;
    const controller = new AbortController();
    setBusy(true);
    setError("");
    request(token, "", "GET", undefined, controller.signal)
      .then((list) => {
        if (controller.signal.aborted) return;
        setRows(list);
        if (!initialized.current && list.length)
          choose(list.find((x) => x.macDinh) || list[0]);
        initialized.current = true;
      })
      .catch(() => {
        if (!controller.signal.aborted)
          setError(
            "Không tải được sổ địa chỉ. Bạn vẫn có thể nhập thông tin nhận hàng.",
          );
      })
      .finally(() => {
        if (!controller.signal.aborted) setBusy(false);
      });
    return () => controller.abort();
  }, [token, attempt]);

  async function change(action, id, data) {
    if (busy || !token) return;
    if (
      action === "delete" &&
      !window.confirm("Xóa địa chỉ này khỏi tài khoản?")
    )
      return;
    setBusy(true);
    setMessage("");
    setError("");
    try {
      const path =
        id == null ? "" : "/" + id + (action === "default" ? "/mac-dinh" : "");
      const method =
        action === "delete" ? "DELETE" : id == null ? "POST" : "PUT";
      const list = await request(token, path, method, data);
      setRows(list);
      if (action === "save")
        choose(
          list.find((x) => x.id === id) ||
            list.reduce((a, b) => (a.id > b.id ? a : b)),
        );
      if (action === "delete" && selected === id) choose(list[0]);
      if (action === "default") choose(list.find((x) => x.id === id));
      setMessage(
        action === "save"
          ? "Đã lưu địa chỉ."
          : action === "default"
            ? "Đã đặt địa chỉ mặc định."
            : "Đã xóa địa chỉ.",
      );
      return true;
    } catch (error) {
      console.error("Address book update failed:", error);
      setError(
        error instanceof ApiError
          ? `Không thể cập nhật sổ địa chỉ (HTTP ${error.status}). Hãy kiểm tra API phía server.`
          : "Không thể kết nối tới API sổ địa chỉ. Hãy kiểm tra kết nối và thử lại.",
      );
    } finally {
      setBusy(false);
    }
  }
  return {
    rows,
    local,
    selected,
    choose,
    busy,
    error,
    message,
    change,
    retry: () => setAttempt((n) => n + 1),
    warn: setError,
  };
}
