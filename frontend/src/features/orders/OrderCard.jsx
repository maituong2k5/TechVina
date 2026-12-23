import { useState } from "react";
import { Link } from "react-router-dom";
import {
  FiTruck,
  FiClock,
  FiShoppingBag,
  FiCheckCircle,
  FiXCircle,
} from "react-icons/fi";
import { money } from "../catalog/catalog";
import { group } from "./orderFilters";
function Product({ item: x }) {
  return (
    <div className="mo-line">
      {x.anh ? <img src={x.anh} alt="" /> : <FiShoppingBag />}
      <div>
        <strong>{x.tenSanPham}</strong>
        {[
          x.rom ? (x.rom >= 1024 ? x.rom / 1024 + " TB" : x.rom + " GB") : null,
          x.tenMau,
        ]
          .filter(Boolean)
          .join(" · ")}
        <span>Số lượng: {x.soLuong}</span>
      </div>
      <b>{money(x.thanhTien)}</b>
    </div>
  );
}
export default function OrderCard({ order: o, cancel, busy }) {
  const [choose, setChoose] = useState("");
  const url = "/my-orders/" + o.maDH;
  const state = group(o.trangThaiDonHang);
  const Icon =
    [FiClock, FiClock, FiClock, FiTruck, FiCheckCircle, FiXCircle][state] ||
    FiClock;
  const phones = o.danhSachSanPham.filter((x) => x.danhMuc !== "Phụ kiện");
  const extras = o.danhSachSanPham.filter((x) => x.danhMuc === "Phụ kiện");
  const productUrl = (x, review) =>
    "/san-pham/" + x.maSP + "/" + x.maPB + (review ? "#write-review" : "");
  return (
    <article className="mo-box">
      <div className="mo-meta">
        <strong>Đơn hàng #{o.maDH}</strong>
        <span>
          Ngày đặt:{" "}
          {new Date(o.ngayDat).toLocaleDateString("vi-VN", {
            day: "2-digit",
            month: "2-digit",
            year: "numeric",
          })}
        </span>
        <em className={"s" + state}>
          <Icon />{" "}
          {state === 3
            ? "Đang giao hàng"
            : state === 4
              ? "Đã giao hàng"
              : o.trangThaiDonHang}
        </em>
      </div>
      {phones.map((x) => (
        <Product key={x.maPB} item={x} />
      ))}
      {!!extras.length && (
        <div className="mo-extra">
          Phụ kiện mua kèm
          {extras.map((x) => (
            <Product key={x.maPB} item={x} />
          ))}
        </div>
      )}
      <div className="mo-bottom">
        {state === 3 && <span>Miễn phí vận chuyển</span>}
        <div>
          Tổng thanh toán: <b>{money(o.tongTien)}</b>
        </div>
        <div className="mo-actions">
          <Link to={url}>Xem chi tiết</Link>
          {[2, 3].includes(state) && (
            <Link className="primary" to={url + "#history"}>
              Theo dõi đơn hàng
            </Link>
          )}
          {state === 1 && (
            <button
              className="danger"
              disabled={busy}
              onClick={() => cancel(o.maDH)}
            >
              Hủy đơn hàng
            </button>
          )}
          {[4, 5].includes(state) &&
            phones.length > 0 &&
            (state === 4 ? ["Mua lại", "Viết đánh giá"] : ["Mua lại"]).map(
              (label) =>
                phones.length === 1 ? (
                  <Link
                    key={label}
                    className={label === "Mua lại" ? "outline" : "primary"}
                    to={productUrl(phones[0], label === "Viết đánh giá")}
                  >
                    {label}
                  </Link>
                ) : (
                  <button
                    key={label}
                    className={label === "Mua lại" ? "outline" : "primary"}
                    onClick={() => setChoose(choose === label ? "" : label)}
                  >
                    {label}
                  </button>
                ),
            )}
        </div>
      </div>
      {choose && (
        <div className="mo-choose">
          {choose}
          {phones.map((x) => (
            <Link key={x.maPB} to={productUrl(x, choose === "Viết đánh giá")}>
              {x.tenSanPham} · {x.tenMau}
            </Link>
          ))}
        </div>
      )}
    </article>
  );
}
