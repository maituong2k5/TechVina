import { useEffect, useState } from "react";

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
