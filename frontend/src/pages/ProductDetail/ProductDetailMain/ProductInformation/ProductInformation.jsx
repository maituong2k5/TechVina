import { useState } from "react";
import { useCart } from "../../../../context/CartContext";
import { money } from "../../../../features/catalog/catalog";
import "bootstrap-icons/font/bootstrap-icons.css";
import "./ProductInformation.scss";

const colors = {
  cam: "#ed7624",
  titan: "#b7b4ac",
  đen: "#202631",
  bạc: "#e4e7ec",
  trắng: "white",
  xanh: "#5082bc",
  "xanh đậm": "#343c57",
  vàng: "gold",
  tím: "#bd97df",
  hồng: "pink",
  đỏ: "red",
  xám: "gray",
};
const config = (v) => v.ram + "-" + v.rom;
const storage = (n) => (Number(n) === 1024 ? "1 TB" : n + " GB");
export default function ProductInformation({
  product,
  v,
  versions,
  select,
  price,
  discount,
  image,
  rating,
  highlights,
  accessories,
  clearExtras,
}) {
  const [qty, setQty] = useState(1);
  const [added, setAdded] = useState(false);
  const { cartItems, addToCart } = useCart();
  const remaining =
    v.soLuongTon - (cartItems.find((i) => i.maPB === v.maPB)?.quantity ?? 0);
  const quantity = Math.min(Math.max(1, Number(qty)), Math.max(1, remaining));
  const extrasTotal = accessories.reduce(
    (sum, item) => sum + Number(item.giaSauGiam),
    0,
  );
  function addSelectionToCart() {
    addToCart(
      {
        ...v,
        maSP: product.maSP,
        tenSP: product.tenSP,
        giaGoc: Number(v.gia),
        gia: price,
        anh: image,
      },
      quantity,
    );
    for (const item of accessories) {
      const { maPB, maSP, sku, tenSP, tenMau, giaSauGiam, anh, soLuongTon } =
        item;
      addToCart(
        {
          maPB,
          maSP,
          sku,
          parentPB: v.maPB,
          giaGoc: Number(item.gia),
          tenSP,
          tenMau,
          gia: Number(giaSauGiam),
          anh,
          soLuongTon,
        },
        1,
      );
    }
    clearExtras();
    setAdded(
      accessories.length
        ? "Đã thêm điện thoại và " + accessories.length + " phụ kiện vào giỏ →"
        : "Đã thêm vào giỏ hàng →",
    );
  }
  const options = [...new Set(versions.map(config))]
    .map(
      (key) =>
        versions.find((x) => config(x) === key && x.tenMau === v.tenMau) ??
        versions.find((x) => config(x) === key),
    )
    .sort((a, b) => a.rom - b.rom || a.ram - b.ram);
  const benefits = [
    [
      "shield-check",
      "Hàng chính hãng " + product.tenHang,
      "Bảo hành 12 tháng tại trung tâm ủy quyền",
    ],
    [
      "arrow-repeat",
      "Đổi mới trong 30 ngày",
      "Áp dụng cho lỗi kỹ thuật từ nhà sản xuất",
    ],
    [
      "truck",
      "Giao hàng miễn phí toàn quốc",
      "Giao tận nơi, kiểm tra ngoại quan khi nhận hàng",
    ],
    [
      "credit-card",
      "Thanh toán linh hoạt",
      "Chuyển khoản, thẻ và trả góp kỳ hạn phù hợp",
    ],
  ];
  return (
    <div className="purchase">
      <div className="split">
        {product.tenHang} · Chính hãng · Mã: {v.sku}
        <span className={v.soLuongTon > 0 ? "good" : "saving"}>
          {v.soLuongTon > 0 ? "✓ Còn hàng" : "Hết hàng"}
        </span>
      </div>
      <h1>{product.tenSP}</h1>
      <div className="line">
        {rating?.soLuotDanhGia > 0 && (
          <>
            <span className="stars">
              {"★".repeat(Math.round(rating.diemTrungBinh))}
            </span>
            <b>{Number(rating.diemTrungBinh).toFixed(1)}/5</b>
          </>
        )}
        <a href="#reviews">{rating?.soLuotDanhGia || ""} đánh giá</a> |{" "}
        <a href="#questions">Hỏi đáp</a>
      </div>
      <div className="price line">
        <em>{money(price)}</em>
        {price < Number(v.gia) && (
          <>
            <del>{money(Number(v.gia))}</del>
            <span className="saving">
              {discount > 0 ? "Giảm " + discount + "%" : "Ưu đãi"}
            </span>
          </>
        )}
        <span>Đã bao gồm thuế VAT</span>
      </div>
      <b>Dung lượng bộ nhớ</b>
      <div className="capacities">
        {options.map((x) => (
          <button
            key={x.maPB}
            aria-pressed={config(x) === config(v)}
            onClick={() => select(x.maPB)}
          >
            {options.some((y) => y.rom === x.rom && y.ram !== x.ram) &&
              x.ram + " GB / "}
            {storage(x.rom)}
            <div>{money(Number(x.giaSauGiam ?? x.gia))}</div>
          </button>
        ))}
      </div>
      <b>Màu sắc: {v.tenMau}</b>
      <div className="line">
        {versions
          .filter((x) => config(x) === config(v))
          .map((x) => (
            <button
              key={x.maPB}
              aria-pressed={x.maPB === v.maPB}
              onClick={() => select(x.maPB)}
            >
              <i
                style={{
                  background:
                    colors[x.tenMau?.toLowerCase()] ??
                    colors[x.tenMau?.toLowerCase().split(" ")[0]],
                }}
              />
              {x.tenMau}
            </button>
          ))}
      </div>
      {accessories.length > 0 && (
        <div className="split mt-3" aria-live="polite">
          <span>
            {quantity} điện thoại + {accessories.length} phụ kiện
          </span>
          <b>Tạm tính {money(quantity * price + extrasTotal)}</b>
        </div>
      )}
      <div className="actions">
        <div>
          <button
            aria-label="Giảm số lượng"
            disabled={quantity <= 1}
            onClick={() => setQty(quantity - 1)}
          >
            −
          </button>
          <input
            type="text"
            inputMode="numeric"
            aria-label="Số lượng sản phẩm"
            disabled={!(remaining > 0)}
            value={qty === "" ? "" : quantity}
            onFocus={(event) => event.target.select()}
            onChange={(event) => {
              const value = event.target.value;
              if (/^\d*$/.test(value)) setQty(value);
            }}
            onBlur={() => setQty(quantity)}
            onKeyDown={(event) => {
              if (event.key === "Enter") event.currentTarget.blur();
              if (event.key === "ArrowUp" || event.key === "ArrowDown") {
                event.preventDefault();
                setQty(quantity + (event.key === "ArrowUp" ? 1 : -1));
              }
            }}
          />
          <button
            aria-label="Tăng số lượng"
            disabled={quantity >= remaining}
            onClick={() => setQty(quantity + 1)}
          >
            +
          </button>
        </div>
        <button
          className="primary"
          disabled={!(remaining > 0)}
          onClick={addSelectionToCart}
        >
          <i className="bi bi-cart-plus" /> Thêm vào giỏ hàng
        </button>
      </div>
      {(added || remaining <= 0) && (
        <a role="status" href="/cart">
          {added ||
            (v.soLuongTon > 0 ? "Đã đạt số lượng tối đa trong giỏ" : "")}
        </a>
      )}
      {!!highlights.length && (
        <>
          <b>Điểm nổi bật</b>
          <div className="pairs">
            {highlights.map((t, i) => (
              <div key={i}>
                <i className="bi bi-check-lg" />
                {t}
              </div>
            ))}
          </div>
        </>
      )}
      <div className="pairs services">
        {benefits.map(([icon, title, text]) => (
          <div key={title}>
            <i className={"bi bi-" + icon} />
            <span>
              <b>{title}</b>
              <br />
              {text}
            </span>
          </div>
        ))}
      </div>
    </div>
  );
}
