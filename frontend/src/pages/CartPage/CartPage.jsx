import { Link } from "react-router-dom";
import {
  FiArrowLeft,
  FiArrowRight,
  FiCheckCircle,
  FiChevronRight,
  FiTrash2,
  FiShoppingBag,
  FiPlus,
  FiMinus,
} from "react-icons/fi";
import { useCart } from "../../context/CartContext";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import { Summary } from "../../features/cart/Summary";

import { accessory, available } from "../../features/cart/cartGroups";
const subtotal = (item) => item.gia * item.quantity;

function Choice({ item }) {
  const { selectedItems, selectItems } = useCart();
  return (
    <input
      type="checkbox"
      aria-label={"Chọn " + item.tenSP}
      checked={selectedItems.includes(item)}
      disabled={!available(item)}
      onChange={(e) => selectItems([item.maPB], e.target.checked)}
    />
  );
}

function Remove({ item, compact }) {
  const { removeFromCart } = useCart();
  return (
    <button
      className="remove"
      aria-label={"Xóa " + item.tenSP}
      onClick={() => removeFromCart(item.maPB)}
    >
      <FiTrash2 /> {!compact && "Xóa"}
    </button>
  );
}

function CartRow({ item, extras }) {
  const { updateQuantity, selectedItems } = useCart();
  const { maPB, tenSP, rom, quantity, soLuongTon } = item;
  const extrasTotal = extras
    .filter((x) => selectedItems.includes(x))
    .reduce((total, x) => total + subtotal(x), 0);
  const total =
    extrasTotal + (selectedItems.includes(item) ? subtotal(item) : 0);
  const discount = Math.round((1 - item.gia / item.giaGoc) * 100);
  const capacity =
    rom && (Number(rom) >= 1024 ? Number(rom) / 1024 + " TB" : rom + " GB");
  const image = item.anh ? <img src={item.anh} alt="" /> : <FiShoppingBag />;
  const path = "/san-pham/" + item.maSP + "/" + maPB;
  return (
    <article className="cart-row">
      <Choice item={item} />
      {accessory(item) ? (
        <div className="photo">{image}</div>
      ) : (
        <Link className="photo" aria-label={tenSP} to={path}>
          {image}
        </Link>
      )}
      <div className="item-info">
        <div>
          <h2>{accessory(item) ? tenSP : <Link to={path}>{tenSP}</Link>}</h2>
          Phân loại: {[capacity, item.tenMau].filter(Boolean).join(" · ")}
          <div className={available(item) ? "stock" : "unavailable"}>
            {available(item) ? (
              <>
                <FiCheckCircle /> Còn {soLuongTon} sản phẩm · Giao miễn phí toàn
                quốc
              </>
            ) : soLuongTon > 0 ? (
              "Chỉ còn " + soLuongTon + " sản phẩm"
            ) : (
              "Hết hàng"
            )}
          </div>
        </div>
        <div className="unit">
          <b>{item.gia > 0 ? money(Number(item.gia)) : "Tạm ngừng bán"}</b>
          {item.gia > 0 && item.giaGoc > item.gia && (
            <div>
              <del>{money(Number(item.giaGoc))}</del> <span>-{discount}%</span>
            </div>
          )}
        </div>
      </div>
      {!!extras.length && (
        <div className="extras">
          <div className="extras-title">
            <strong>Phụ kiện mua kèm</strong>
            <span>
              Tổng phụ kiện: <b>{money(extrasTotal)}</b>
            </span>
          </div>
          {extras.map((x) => (
            <div className="extra" key={x.maPB}>
              <Choice item={x} />
              <img src={x.anh} alt="" />
              <div>
                <strong>{x.tenSP}</strong>Số lượng: {x.quantity}
                {!available(x) &&
                  (x.soLuongTon > 0 ? (
                    <button
                      onClick={() => updateQuantity(x.maPB, x.soLuongTon)}
                    >
                      Giảm còn {x.soLuongTon}
                    </button>
                  ) : (
                    " · Hết hàng"
                  ))}
              </div>
              <b>{money(subtotal(x))}</b>
              <Remove item={x} compact />
            </div>
          ))}
        </div>
      )}
      <div className="item-actions">
        <div className="stepper">
          <button
            aria-label={"Giảm số lượng " + tenSP}
            disabled={quantity <= 1}
            onClick={() => updateQuantity(maPB, quantity - 1)}
          >
            <FiMinus />
          </button>
          <span>{quantity}</span>
          <button
            aria-label={"Tăng số lượng " + tenSP}
            disabled={quantity >= soLuongTon}
            onClick={() => updateQuantity(maPB, quantity + 1)}
          >
            <FiPlus />
          </button>
        </div>
        <div>
          Thành tiền{extras.length ? " (máy & phụ kiện)" : ""}:{" "}
          <b>{money(total)}</b>
        </div>
        <Remove item={item} />
      </div>
    </article>
  );
}

function Cart({ all, grid }) {
  const {
    cartItems,
    selectedItems,
    selectItems,
    groups,
    cartCount: count,
  } = useCart();
  const eligible = cartItems.filter(available);
  const checked =
    selectedItems.length > 0 && selectedItems.length === eligible.length;
  const picks = all
    .filter((p) => !cartItems.some((x) => x.maSP === p.id) && p.stock > 0)
    .slice(0, 5);
  return (
    <div className="tv-wrap basket">
      <div className="trail">
        <Link to="/">Trang chủ</Link> <FiChevronRight /> Giỏ hàng
      </div>
      <h1>Giỏ hàng của bạn ({count} sản phẩm)</h1>
      {groups.length ? (
        <div className="cart-layout">
          <div>
            <div className="cart-panel select-all">
              <label>
                <input
                  type="checkbox"
                  checked={checked}
                  disabled={!eligible.length}
                  ref={(node) => {
                    if (node)
                      node.indeterminate = !checked && !!selectedItems.length;
                  }}
                  onChange={(e) =>
                    selectItems(
                      eligible.map((x) => x.maPB),
                      e.target.checked,
                    )
                  }
                />{" "}
                Chọn tất cả ({count} sản phẩm)
              </label>
              <span>Đơn giá & thành tiền (VND)</span>
            </div>
            <div className="cart-panel">
              {groups.map((g) => (
                <CartRow key={g.item.maPB} {...g} />
              ))}
            </div>
            <Link className="continue" to="/dien-thoai">
              <FiArrowLeft /> Tiếp tục mua sắm
            </Link>
          </div>
          <Summary />
        </div>
      ) : (
        <div className="cart-panel empty-cart">
          <FiShoppingBag />
          <h2>Giỏ hàng của bạn đang trống</h2>
          <Link to="/dien-thoai">
            Tiếp tục mua sắm <FiArrowRight />
          </Link>
        </div>
      )}
      {!!picks.length && (
        <>
          <div className="cart-heading">
            <h2>Có thể bạn quan tâm</h2>
            <Link to="/dien-thoai">
              Xem tất cả <FiChevronRight />
            </Link>
          </div>
          {grid(picks)}
        </>
      )}
    </div>
  );
}
export default function CartPage() {
  return <Storefront>{(props) => <Cart {...props} />}</Storefront>;
}
