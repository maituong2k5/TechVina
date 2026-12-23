import { FiShoppingBag } from "react-icons/fi";
import { money } from "../catalog/catalog";
import "./Receipt.scss";
export function Row({ label, children }) {
  return (
    <div className="receipt-row">
      <dt>{label}</dt>
      <dd>{children}</dd>
    </div>
  );
}

export function Item({ item, extra = false }) {
  const capacity =
    item.rom >= 1024 ? item.rom / 1024 + " TB" : item.rom + " GB";
  return (
    <div className={extra ? "receipt-item extra" : "receipt-item"}>
      {item.anh ? <img src={item.anh} alt="" /> : <FiShoppingBag />}
      <div>
        <strong>{item.tenSanPham}</strong>
        {[
          !extra && item.rom ? capacity : null,
          !extra && item.tenMau,
          "Số lượng: " + item.soLuong,
        ]
          .filter(Boolean)
          .join(" · ")}
      </div>
      <b>{money(item.thanhTien)}</b>
    </div>
  );
}
