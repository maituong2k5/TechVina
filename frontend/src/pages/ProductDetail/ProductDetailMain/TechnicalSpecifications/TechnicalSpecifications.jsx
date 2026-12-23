import { useState } from "react";
import "./TechnicalSpecifications.scss";

export default function TechnicalSpecifications({
  rows,
  loading,
  failed,
  onRetry,
}) {
  const [expanded, setExpanded] = useState(false);
  return (
    <section className="technical-specifications">
      <h2>Thông số kỹ thuật</h2>
      {loading && <p role="status">Đang tải thông số…</p>}
      {failed && (
        <p role="alert">
          Không thể tải đầy đủ thông số.{" "}
          <button onClick={onRetry}>Thử lại</button>
        </p>
      )}
      {!loading && !failed && !rows.length && <p>Chưa có thông số kỹ thuật.</p>}
      {!!rows.length && (
        <div className="spec-frame">
          <table id="spec-table" aria-label="Thông số kỹ thuật">
            <thead>
              <tr>
                <th scope="col">Thông số</th>
                <th scope="col">Chi tiết</th>
              </tr>
            </thead>
            <tbody>
              {rows
                .slice(0, expanded ? rows.length : 10)
                .map(({ label, value }, i) => (
                  <tr key={label + i}>
                    <th scope="row">{label}</th>
                    <td>{value}</td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
      )}
      {rows.length > 10 && (
        <button
          className="mt-3 w-100"
          aria-controls="spec-table"
          aria-expanded={expanded}
          onClick={() => setExpanded(!expanded)}
        >
          {expanded ? "Thu gọn" : "Xem đầy đủ thông số (" + rows.length + ")"}
        </button>
      )}
    </section>
  );
}
