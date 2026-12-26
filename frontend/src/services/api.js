// Lấy địa chỉ Backend từ biến môi trường.
const BASE_URL = import.meta.env.VITE_API_BASE_URL || "";

export class ApiError extends Error {
  constructor(endpoint, status, statusText) {
    const statusLabel = [status, statusText].filter(Boolean).join(" ");
    super(`API Error: ${statusLabel}`);
    this.name = "ApiError";
    this.endpoint = endpoint;
    this.status = status;
  }
}

/**
 * Hàm gọi API dùng chung cho toàn bộ ứng dụng.
 *
 * @param {string} endpoint - Đường dẫn API
 * @param {object} options - Cấu hình request
 * @returns {Promise<any>} Dữ liệu JSON từ Backend
 */
const api = async (endpoint, options = {}) => {
  // Gửi HTTP Request đến Backend
  const response = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,

    // Cho phép gửi và nhận cookie từ Backend
    credentials: "include",

    headers: {
      ...(options.body == null || options.body instanceof FormData
        ? {}
        : { "Content-Type": "application/json" }),
      ...options.headers,
    },
  });

  // Kiểm tra trạng thái HTTP
  if (!response.ok) {
    if (endpoint === "/api/don-hang" && response.status === 400) {
      const detail = await response.json().catch(() => null);
      if (detail?.message) throw new Error(detail.message);
    }
    throw new ApiError(endpoint, response.status, response.statusText);
  }

  // Xử lý trường hợp API không trả về nội dung
  if (response.status === 204) {
    return null;
  }

  // Chuyển JSON Response thành JavaScript Object
  return response.json();
};

export default api;
