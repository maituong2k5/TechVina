import "./App.css";
import { Outlet } from "react-router-dom";
import { CartProvider } from "./context/CartContext";

// Giữ giỏ hàng khi chuyển trang. Storefront đã dựng phần đầu và cuối trang.
export default function App() {
  return (
    <CartProvider>
      <main>
        <Outlet />
      </main>
    </CartProvider>
  );
}
