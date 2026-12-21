import { useEffect, useState } from "react";
import service from "../../services/productService";
import { fromApi } from "./catalog";

export function SearchResults({ filters, grid }) {
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState("default");
  const [result, setResult] = useState(null);
  const [attempt, setAttempt] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setResult(null);
    service
      .catalog({ ...filters, page, size: 10, sort }, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted)
          setResult({ ...data, phones: data.content.map(fromApi) });
      })
      .catch(() => {
        if (!controller.signal.aborted) setResult({ error: true });
      });
    return () => controller.abort();
  }, [filters, page, sort, attempt]);
  return (
    <>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <span>
          {result?.totalElements != null &&
            result.totalElements + " điện thoại"}
        </span>
        <select
          className="form-select form-select-sm w-auto"
          aria-label="Sắp xếp giá"
          value={sort}
          onChange={(e) => {
            setSort(e.target.value);
            setPage(0);
          }}
        >
          <option value="default">Mặc định</option>
          <option value="price_asc">Giá tăng dần</option>
          <option value="price_desc">Giá giảm dần</option>
        </select>
      </div>
      {!result ? (
        <p role="status">Đang tìm điện thoại…</p>
      ) : result.error ? (
        <p role="alert">
          Không thể tải sản phẩm.{" "}
          <button
            className="text-primary"
            onClick={() => setAttempt((n) => n + 1)}
          >
            Thử lại
          </button>
        </p>
      ) : result.phones.length ? (
        grid(result.phones)
      ) : (
        <p>Chưa có sản phẩm phù hợp.</p>
      )}
      {result?.totalPages > 1 && (
        <div className="d-flex gap-3 mt-3 justify-content-center">
          <button disabled={!page} onClick={() => setPage(page - 1)}>
            Trang trước
          </button>
          <span>
            {page + 1} / {result.totalPages}
          </span>
          <button
            disabled={page + 1 >= result.totalPages}
            onClick={() => setPage(page + 1)}
          >
            Trang sau
          </button>
        </div>
      )}
    </>
  );
}

// Tính thời lượng từ hai mốc của máy chủ, không phụ thuộc đồng hồ máy khách.
export function saleDeadline(data) {
  const duration =
    Date.parse(data.ngayKetThuc + "Z") - Date.parse(data.thoiGianMayChu + "Z");
  return duration > 0 ? Date.now() + duration : 0;
}
export function Countdown({ end }) {
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(id);
  }, []);
  const seconds = Math.max(0, Math.ceil((end - now) / 1000));
  return (
    <span className="tv-clock" role="timer">
      <span>Kết thúc sau</span>
      {[
        Math.floor(seconds / 3600),
        Math.floor(seconds / 60) % 60,
        seconds % 60,
      ].map((n, i) => (
        <b key={i}>{String(n).padStart(2, "0")}</b>
      ))}
    </span>
  );
}
