import { Link } from "react-router-dom";
import { useCart } from "../../context/CartContext";
import "./CartPage.scss";

const CartPage = () => {
  const { cartItems, cartCount, cartTotal, removeFromCart, updateQuantity } =
    useCart();

  const formatCurrency = (price) =>
    new Intl.NumberFormat("vi-VN", {
      style: "currency",
      currency: "VND",
    }).format(price);

  return (
    <div className="cart-page">
      <div className="cart-page__container">
        <h1>Giỏ hàng của bạn</h1>

        {cartItems.length === 0 ? (
          <div className="cart-page__empty">
            <p>Giỏ hàng của bạn đang trống.</p>
            <Link to="/">Tiếp tục mua sắm</Link>
          </div>
        ) : (
          <div className="cart-page__content">
            <div className="cart-page__items">
              {cartItems.map((item) => (
                <div className="cart-item" key={item.maPB}>
                  <img
                    src={item.anh || "/placeholder.png"}
                    alt={item.tenSP}
                    className="cart-item__image"
                  />

                  <div className="cart-item__details">
                    <h3>{item.tenSP}</h3>

                    <p>
                      {item.ram}GB / {item.rom}GB
                      {" - "}
                      {item.tenMau}
                    </p>

                    <strong>{formatCurrency(item.gia)}</strong>

                    <div className="cart-item__actions">
                      <button
                        type="button"
                        disabled={item.quantity <= 1}
                        onClick={() =>
                          updateQuantity(item.maPB, item.quantity - 1)
                        }
                      >
                        -
                      </button>

                      <span>{item.quantity}</span>

                      <button
                        type="button"
                        disabled={item.quantity >= Number(item.soLuongTon ?? 0)}
                        onClick={() =>
                          updateQuantity(item.maPB, item.quantity + 1)
                        }
                        title={
                          item.quantity >= Number(item.soLuongTon ?? 0)
                            ? "Đã đạt số lượng tồn kho tối đa"
                            : "Tăng số lượng"
                        }
                      >
                        +
                      </button>
                      <button
                        type="button"
                        onClick={() => removeFromCart(item.maPB)}
                      >
                        Xóa
                      </button>
                    </div>
                  </div>

                  <div className="cart-item__total">
                    {formatCurrency(item.gia * item.quantity)}
                  </div>
                </div>
              ))}
            </div>

            <aside className="cart-page__summary">
              <h2>Thông tin đơn hàng</h2>

              <div>
                <span>Số lượng sản phẩm</span>
                <strong>{cartCount}</strong>
              </div>

              <div>
                <span>Tạm tính</span>
                <strong>{formatCurrency(cartTotal)}</strong>
              </div>

              <div className="cart-page__grand-total">
                <span>Tổng cộng</span>
                <strong>{formatCurrency(cartTotal)}</strong>
              </div>

              <Link to="/checkout" className="cart-page__checkout-btn">
                Tiến hành thanh toán
              </Link>

              <Link to="/">Tiếp tục mua sắm</Link>
            </aside>
          </div>
        )}
      </div>
    </div>
  );
};

export default CartPage;
