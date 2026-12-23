import { Link } from "react-router-dom";
import { Container, Dropdown } from "react-bootstrap";

// Context quản lý giỏ hàng và tài khoản TechVina.
import { useCart } from "../../../../context/CartContext";
import { useAuth } from "../../../../context/AuthContext";

import {
  FaSearch,
  FaUser,
  FaShoppingCart,
  FaChevronDown,
  FaMapMarkerAlt,
  FaSignOutAlt,
} from "react-icons/fa";

import "./HeaderMain.scss";
import { FiUser, FiShoppingBag } from "react-icons/fi";

export function CustomerActions({ home = false }) {
  // Lấy số lượng sản phẩm trong giỏ hàng.
  const { cartCount } = useCart();

  // Lấy thông tin tài khoản đã đồng bộ từ Cognito.
  const { user, isAuthenticated, logout } = useAuth();

  return (
    <>
      {/* Kiểm tra trạng thái đăng nhập Cognito */}
      {isAuthenticated && user ? (
        // Hiển thị menu khi người dùng đã đăng nhập.
        <Dropdown align="end">
          {/* Nút mở menu tài khoản */}
          <Dropdown.Toggle
            as="button"
            type="button"
            className="header-main__action"
            style={{
              background: "transparent",
              border: "none",
              display: "flex",
              alignItems: "center",
              gap: "8px",
              cursor: "pointer",
            }}
          >
            {home ? <FiUser /> : <FaUser />}
            <span className="header-main__name" title={user.displayName}>
              {user.displayName}
            </span>
          </Dropdown.Toggle>

          {/* Nội dung menu tài khoản */}
          <Dropdown.Menu>
            {/* Email tài khoản Cognito */}
            <Dropdown.Header>
              <strong>{user.email}</strong>
            </Dropdown.Header>

            <Dropdown.Divider />

            {/* Chuyển đến trang tài khoản */}
            <Dropdown.Item as={Link} to="/account">
              Trang cá nhân
            </Dropdown.Item>

            {/* Chỉ khách hàng mới có quyền xem đơn hàng cá nhân. */}
            {user.vaiTro === "CUSTOMER" && (
              <Dropdown.Item as={Link} to="/my-orders">
                Đơn hàng của tôi
              </Dropdown.Item>
            )}

            <Dropdown.Divider />

            {/* Đăng xuất Amazon Cognito */}
            <Dropdown.Item as="button" onClick={logout} className="text-danger">
              <FaSignOutAlt style={{ marginRight: "8px" }} />
              Đăng xuất
            </Dropdown.Item>
          </Dropdown.Menu>
        </Dropdown>
      ) : (
        // Chưa đăng nhập: hiển thị nút tài khoản.
        <Link to="/login" className="header-main__action">
          {home ? <FiUser /> : <FaUser />}
          <span>Tài khoản</span>
        </Link>
      )}

      {/* Giỏ hàng */}
      <Link to="/cart" className="header-main__action">
        <span className="header-main__cart-icon">
          {home ? <FiShoppingBag /> : <FaShoppingCart />}

          {/* Chỉ hiển thị số lượng khi có sản phẩm */}
          {(home || cartCount > 0) && (
            <span className="header-main__cart-count">
              {cartCount > 99 ? "99+" : cartCount}
            </span>
          )}
        </span>

        <span>Giỏ hàng</span>
      </Link>
    </>
  );
}
const HeaderMain = () => {
  return (
    <div className="header-main">
      <Container>
        <div className="header-main__content">
          {/* Logo thương hiệu TechVina */}
          <Link to="/" className="header-main__logo">
            Tech<span>Vina</span>
          </Link>

          {/* Nút danh mục sản phẩm */}
          <button type="button" className="header-main__btn">
            Danh mục
            <FaChevronDown className="category-button__icon" />
          </button>

          {/* Thanh tìm kiếm sản phẩm */}
          <form className="header-main__search">
            <input
              type="text"
              placeholder="Bạn muốn tìm sản phẩm nào?"
              aria-label="Tìm kiếm sản phẩm"
            />

            <button type="submit" aria-label="Tìm kiếm">
              <FaSearch />
            </button>
          </form>

          {/* Các chức năng người dùng */}
          <div className="header-main__actions">
            {/* Vị trí cửa hàng */}
            <button type="button" className="header-main__location">
              <FaMapMarkerAlt className="ic-map" />
              <span>Hà Nội</span>
              <FaChevronDown className="ic-down" />
            </button>

            <CustomerActions />
          </div>
        </div>
      </Container>
    </div>
  );
};

export default HeaderMain;
