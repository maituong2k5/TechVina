import { FiArrowRight, FiLock, FiShield } from "react-icons/fi";
import { useNavigate } from "react-router-dom";
import { useCart } from "../../context/CartContext";
import { useAuth } from "../../context/AuthContext";
import { money } from "../catalog/catalog";
import "./Cart.scss";
// Giỏ hàng và thanh toán phải hiển thị cùng báo giá đã xác nhận bởi máy chủ.
export function Summary({ products, children, busy }) {
  const { cartTotal, selectedItems, quote, payable } = useCart();
  const navigate = useNavigate();
  const { user, isAuthenticated, logout } = useAuth();
  const needsCustomer = isAuthenticated && user?.vaiTro !== "CUSTOMER";
  return (
    <aside className="cart-panel cart-summary">
      {products || <h2>Tóm tắt đơn hàng</h2>}
      <section>
        <label htmlFor="voucher">Mã giảm giá</label>
        <form
          key={quote.code}
          className="voucher"
          onSubmit={(e) => {
            e.preventDefault();
            const code = e.currentTarget.elements.voucher.value
              .trim()
              .toUpperCase();
            if (code) quote.setCode(code);
          }}
        >
          <input
            id="voucher"
            disabled={busy}
            name="voucher"
            maxLength={32}
            required
            pattern=".*\S.*"
            readOnly={!!quote.code}
            defaultValue={quote.code}
            placeholder="Nhập mã giảm giá"
          />
          {quote.code ? (
            <button
              type="button"
              disabled={busy}
              onClick={() => quote.setCode("")}
            >
              Bỏ mã
            </button>
          ) : (
            <button disabled={busy || !selectedItems.length || quote.loading}>
              Áp dụng
            </button>
          )}
        </form>
        <div role="status" className="quote-status">
          {quote.loading ? (
            "Đang cập nhật giá và tồn kho…"
          ) : quote.failed ? (
            <>
              Không thể cập nhật giỏ hàng.{" "}
              <button onClick={quote.retry}>Thử lại</button>
            </>
          ) : (
            quote.error ||
            (quote.code && (
              <span className="stock">Đã áp dụng mã {quote.code}</span>
            ))
          )}
        </div>
      </section>
      <section>
        <div>
          Tạm tính <strong>{money(cartTotal)}</strong>
        </div>
        <div>
          Giảm giá <strong>{money(quote.discount)}</strong>
        </div>
        <div>
          Phí vận chuyển <span className="stock">Miễn phí</span>
        </div>
      </section>
      <section>
        <div className="grand" aria-live="polite">
          <strong>Tổng thanh toán</strong>
          <b>{quote.loading || quote.failed ? "—" : money(payable)}</b>
        </div>
        <p>Đã bao gồm thuế VAT (nếu có)</p>
        {needsCustomer ? (
          <>
            <div role="status">
              Chỉ tài khoản khách hàng mới có thể đặt hàng. Hãy đăng xuất rồi
              đăng nhập bằng tài khoản khách hàng để tiếp tục.
            </div>
            <button type="button" className="pay" onClick={logout}>
              Đăng xuất để đổi tài khoản
            </button>
          </>
        ) : children || (
          <button
            className="pay"
            disabled={!selectedItems.length || !quote.ready}
            onClick={() => navigate("/checkout")}
          >
            Tiến hành thanh toán <FiArrowRight />
          </button>
        )}
      </section>
      <div className="assurances">
        <div>
          <FiLock /> Thanh toán an toàn, bảo mật thông tin đơn hàng
        </div>
        <div>
          <FiShield /> Sản phẩm chính hãng, bảo hành theo chính sách hãng
        </div>
      </div>
    </aside>
  );
}
