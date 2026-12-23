import { groupItems, available } from "../features/cart/cartGroups";
import { useCartQuote } from "../features/cart/useCartQuote";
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
                ...product,
                selected: true,
                parentPB: existingItem.parentPB ?? product.parentPB,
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

  const selectItems = (ids, selected) => {
    setCartItems((items) =>
      items.map((item) =>
        ids.includes(item.maPB) ? { ...item, selected } : item,
      ),
    );
  };

  const removePurchased = (purchased) => {
    setCartItems((items) =>
      items.flatMap((item) => {
        const bought = purchased.find((p) => p.maPB === item.maPB);
        if (!bought) return [item];
        const quantity = item.quantity - bought.quantity;
        return quantity > 0 ? [{ ...item, quantity }] : [];
      }),
    );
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

  const quote = useCartQuote(cartItems, setCartItems);
  const groups = groupItems(cartItems);
  const cartCount = groups.reduce((sum, group) => sum + group.item.quantity, 0);
  // Số trên biểu tượng giỏ tính theo nhóm. Tổng tiền tính từng dòng được chọn,
  // bao gồm phụ kiện và loại trừ dòng vượt tồn kho.
  const selectedItems = cartItems.filter(
    (item) => item.selected !== false && available(item),
  );
  const cartTotal = selectedItems.reduce(
    (total, item) => total + Number(item.gia ?? 0) * item.quantity,
    0,
  );

  return (
    <CartContext.Provider
      value={{
        cartItems,
        cartCount,
        groups,
        quote,
        payable: cartTotal - quote.discount,
        cartTotal,
        addToCart,
        removeFromCart,
        updateQuantity,
        selectedItems,
        selectItems,
        removePurchased,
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
