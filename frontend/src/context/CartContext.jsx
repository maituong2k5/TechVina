import React, { createContext, useContext, useEffect, useState } from "react";

// Tạo Context để chia sẻ dữ liệu giỏ hàng giữa các component.
const CartContext = createContext(null);

/**
 * Quản lý trạng thái giỏ hàng cho toàn bộ ứng dụng.
 */
export const CartProvider = ({ children }) => {
  // Danh sách sản phẩm trong giỏ hàng.
  // Khôi phục giỏ hàng đã lưu khi người dùng mở lại website.
  const [cartItems, setCartItems] = useState(() => {
    try {
      const savedCart = localStorage.getItem("techvina_cart");

      if (!savedCart) return [];

      const parsedCart = JSON.parse(savedCart);

      // Chỉ nhận dữ liệu giỏ hàng có dạng mảng.
      return Array.isArray(parsedCart) ? parsedCart : [];
    } catch (error) {
      console.error("Không thể khôi phục giỏ hàng:", error);
      return [];
    }
  });

  // Tự động lưu giỏ hàng khi danh sách sản phẩm thay đổi.
  useEffect(() => {
    try {
      localStorage.setItem("techvina_cart", JSON.stringify(cartItems));
    } catch (error) {
      console.error("Không thể lưu giỏ hàng:", error);
    }
  }, [cartItems]);

  // Thêm sản phẩm vào giỏ hàng, không vượt quá tồn kho.
  const addToCart = (product, quantity = 1) => {
    const soLuongTon = Number(product.soLuongTon);

    // Kiểm tra số lượng mua và tồn kho hợp lệ.
    if (
      !Number.isInteger(quantity) ||
      quantity < 1 ||
      !Number.isInteger(soLuongTon) ||
      soLuongTon < 1
    ) {
      return;
    }

    setCartItems((prevItems) => {
      const existingItem = prevItems.find((item) => item.maPB === product.maPB);

      // Nếu đã có phiên bản trong giỏ, cộng dồn số lượng.
      if (existingItem) {
        return prevItems.map((item) =>
          item.maPB === product.maPB
            ? {
                ...item,
                gia: product.gia,
                soLuongTon,
                quantity: Math.min(item.quantity + quantity, soLuongTon),
              }
            : item,
        );
      }

      // Nếu chưa có, thêm phiên bản mới.
      return [
        ...prevItems,
        {
          ...product,
          soLuongTon,
          quantity: Math.min(quantity, soLuongTon),
        },
      ];
    });
  };

  // Xóa một phiên bản sản phẩm khỏi giỏ hàng.
  const removeFromCart = (maPB) => {
    setCartItems((prevItems) => prevItems.filter((item) => item.maPB !== maPB));
  };

  // Xóa toàn bộ giỏ hàng sau khi đặt hàng thành công.
  const clearCart = () => {
    setCartItems([]);
  };

  // Cập nhật số lượng nhưng không vượt quá tồn kho.
  const updateQuantity = (maPB, quantity) => {
    if (!Number.isInteger(quantity) || quantity < 1) return;

    setCartItems((prevItems) =>
      prevItems.map((item) => {
        if (item.maPB !== maPB) return item;

        const soLuongTon = Number(item.soLuongTon);

        // Chỉ cập nhật khi có dữ liệu tồn kho hợp lệ.
        if (!Number.isInteger(soLuongTon) || soLuongTon < 1) {
          return item;
        }

        return {
          ...item,
          quantity: Math.min(quantity, soLuongTon),
        };
      }),
    );
  };

  // Tổng số sản phẩm trong giỏ hàng, tính cả số lượng từng sản phẩm.
  const cartCount = cartItems.reduce((total, item) => total + item.quantity, 0);
  // Tính tổng tiền giỏ hàng theo giá bán sau giảm.
  const cartTotal = cartItems.reduce(
    (total, item) => total + Number(item.gia ?? 0) * item.quantity,
    0,
  );

  return (
    <CartContext.Provider
      value={{
        cartItems,
        cartCount,
        cartTotal,
        addToCart,
        removeFromCart,
        updateQuantity,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};

/**
 * Hook dùng để truy cập dữ liệu giỏ hàng.
 */
export const useCart = () => {
  const context = useContext(CartContext);

  if (!context) {
    throw new Error("useCart phải được sử dụng bên trong CartProvider");
  }

  return context;
};
