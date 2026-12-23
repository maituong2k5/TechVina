import { lazy, Suspense } from "react";
import { Routes, Route } from "react-router-dom";
import ProtectedRoute from "./ProtectedRoute";
import App from "../App";
import HomePage from "../pages/HomePage/HomePage";

// Tải mã theo trang để khách xem danh mục không phải tải sẵn quản trị và thanh toán.
const LoginPage = lazy(() => import("../pages/LoginPage/LoginPage"));
const PhoneList = lazy(() => import("../pages/PhoneList/PhoneList"));
const ProductDetail = lazy(
  () => import("../pages/ProductDetail/ProductDetail"),
);
const CartPage = lazy(() => import("../pages/CartPage/CartPage"));
const CheckoutPage = lazy(() => import("../pages/CheckoutPage/CheckoutPage"));
const PaymentPage = lazy(() => import("../pages/CheckoutPage/PaymentPage"));
const OrderSuccessPage = lazy(
  () => import("../pages/OrderSuccessPage/OrderSuccessPage"),
);
const OrderDetailPage = lazy(
  () => import("../pages/OrderDetailPage/OrderDetailPage"),
);
const MyOrdersPage = lazy(() => import("../pages/MyOrdersPage/MyOrdersPage"));
const Addresses = lazy(() => import("../pages/Account/Addresses"));
const Warranty = lazy(() => import("../pages/Account/Warranty"));
const Security = lazy(() => import("../pages/Account/Security"));
const StaffDashboard = lazy(
  () => import("../pages/Staff/Dashboard/StaffDashboard"),
);
const Transfers = lazy(() => import("../pages/Staff/Transfers"));
const Shipments = lazy(() => import("../pages/Staff/Shipments"));
const WarrantyDesk = lazy(() => import("../pages/Staff/WarrantyDesk"));
const ProfilePage = lazy(() => import("../pages/Account/Profile"));
const AccountLayout = lazy(() => import("../layouts/account/AccountLayout"));
const StaffLayout = lazy(() => import("../layouts/staff/StaffLayout"));
const AdminLayout = lazy(() => import("../layouts/admin/AdminLayout"));

export default function AppRoutes() {
  return (
    <Suspense fallback={<p role="status">Đang tải trang…</p>}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<App />}>
          <Route index element={<HomePage />} />
          <Route path="dien-thoai/:brand?" element={<PhoneList />} />
          <Route path="san-pham/:maSP/:maPB" element={<ProductDetail />} />
          <Route path="cart" element={<CartPage />} />
          <Route element={<ProtectedRoute />}>
            <Route path="checkout" element={<CheckoutPage />} />
            <Route path="thanh-toan/:id" element={<PaymentPage />} />
            <Route path="order-success/:id?" element={<OrderSuccessPage />} />
            {/* Chi tiết đơn dùng toàn chiều rộng, không có menu tài khoản. */}
            <Route path="my-orders/:maDH" element={<OrderDetailPage />} />
            <Route element={<AccountLayout />}>
              <Route path="my-orders" element={<MyOrdersPage />} />
              <Route path="account" element={<ProfilePage />} />
              <Route path="account/addresses" element={<Addresses />} />
              <Route path="account/warranty" element={<Warranty />} />
              <Route path="account/security" element={<Security />} />
            </Route>
          </Route>
        </Route>
        <Route element={<ProtectedRoute roles={["STAFF", "ADMIN"]} />}>
          <Route path="/staff" element={<StaffLayout />}>
            <Route index element={<StaffDashboard />} />
            <Route path="products" element={<h2>Quản lý sản phẩm</h2>} />
            <Route path="chuyen-khoan" element={<Transfers />} />
            <Route path="orders" element={<Shipments />} />
            <Route path="warranty" element={<WarrantyDesk />} />
          </Route>
        </Route>
        <Route element={<ProtectedRoute roles={["ADMIN"]} />}>
          <Route element={<AdminLayout />}>
            <Route
              path="/admin/*"
              element={<div>Trang quản trị hệ thống TechVina</div>}
            />
          </Route>
        </Route>
      </Routes>
    </Suspense>
  );
}
