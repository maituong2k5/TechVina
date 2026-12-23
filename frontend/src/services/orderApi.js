import api from "./api";

/**
 * Gửi yêu cầu đặt hàng đến Backend.
 *
 * @param {object} orderData - Thông tin người nhận và sản phẩm.
 * @param {string} accessToken - Cognito Access Token.
 */
export const createOrder = async (orderData, accessToken) => {
  if (!accessToken) {
    throw new Error("Vui lòng đăng nhập trước khi đặt hàng.");
  }

  return api("/api/don-hang", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
    body: JSON.stringify(orderData),
  });
};

export const getPayment = (path, token, signal) =>
  api("/api/thanh-toan/" + path, {
    signal,
    cache: "no-store",
    headers: { Authorization: "Bearer " + token },
  });

/**
 * Lấy danh sách đơn hàng của khách hàng đang đăng nhập.
 */
export const getMyOrders = async (accessToken) => {
  if (!accessToken) {
    throw new Error("Vui lòng đăng nhập để xem đơn hàng.");
  }

  return api("/api/don-hang", {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });
};

/**
 * Lấy chi tiết một đơn hàng của khách hàng đang đăng nhập.
 */
export const getOrderDetail = async (maDH, accessToken) => {
  if (!accessToken) {
    throw new Error("Vui lòng đăng nhập để xem đơn hàng.");
  }

  if (!Number.isInteger(Number(maDH)) || Number(maDH) <= 0) {
    throw new Error("Mã đơn hàng không hợp lệ.");
  }

  return api(`/api/don-hang/${maDH}`, {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });
};

// Server kiểm tra chủ đơn, thanh toán và hoàn kho trước khi trả về 204.
export const cancelOrder = (id, token) =>
  api("/api/don-hang/" + id + "/huy", {
    method: "POST",
    headers: { Authorization: "Bearer " + token },
  });
