import { useEffect } from "react";
import {
  Outlet,
  Link,
  Navigate,
  useNavigate,
  useLocation,
  useSearchParams,
} from "react-router-dom";
import {
  FiUser,
  FiFileText,
  FiMapPin,
  FiShield,
  FiLogOut,
  FiChevronRight,
  FiLock,
} from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import { Storefront } from "../../layouts/storefront/Storefront";
import "./AccountLayout.scss";
const menu = [
  { title: "Thông tin tài khoản", path: "/account", icon: FiUser },
  { title: "Đơn hàng của tôi", path: "/my-orders", icon: FiFileText },
  { title: "Địa chỉ của tôi", path: "/account/addresses", icon: FiMapPin },
  { title: "Bảo hành của tôi", path: "/account/warranty", icon: FiShield },
  { title: "Bảo mật tài khoản", path: "/account/security", icon: FiLock },
];
export default function AccountLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [params] = useSearchParams();
  const current =
    menu.find(
      (item) => item.path === pathname.toLowerCase().replace(/\/$/, ""),
    ) || menu[0];
  useEffect(() => {
    window.scrollTo(0, 0);
  }, [pathname]);
  // Chuyển liên kết cũ sang URL riêng. Chỉ chấp nhận đích có trong menu.
  if (params.has("view")) {
    const view = params.get("view");
    const old = menu.find(
      (item) =>
        item.title === (view === "Sổ địa chỉ" ? "Địa chỉ của tôi" : view),
    );
    const next = new URLSearchParams(params);
    next.delete("view");
    return (
      <Navigate
        replace
        to={{ pathname: old?.path || current.path, search: next.toString() }}
      />
    );
  }
  const name = user?.hoTen || "Khách hàng";
  return (
    <Storefront>
      {() => (
        <div className="tv-wrap my-orders">
          <nav>
            <Link to="/">Trang chủ</Link>
            <FiChevronRight />
            {current.path === "/account" ? (
              <strong>Tài khoản của tôi</strong>
            ) : (
              <>
                <button onClick={() => navigate("/account")}>
                  Tài khoản của tôi
                </button>
                <FiChevronRight />
                <strong>{current.title}</strong>
              </>
            )}
          </nav>
          <div className="mo-layout">
            <aside>
              <div>
                <b>
                  {name
                    .trim()
                    .split(/\s+/)
                    .slice(-2)
                    .map((x) => x[0])
                    .join("")
                    .toUpperCase()}
                </b>
                <div>
                  <strong>{name}</strong>
                  <span>Khách hàng TechVina</span>
                </div>
              </div>
              {menu.map(({ title: label, icon: Icon, path }) => (
                <button
                  key={label}
                  aria-current={path === current.path ? "page" : undefined}
                  onClick={() => navigate(path)}
                >
                  <Icon />
                  {label}
                </button>
              ))}
              <button onClick={logout}>
                <FiLogOut />
                Đăng xuất
              </button>
            </aside>
          {/* Đổi người dùng thì xóa trạng thái trang cũ. Gia hạn token vẫn giữ biểu mẫu đang nhập. */}
          <div className="mo-content" key={user?.cognitoSub}>
              <Outlet />
            </div>
          </div>
        </div>
      )}
    </Storefront>
  );
}
