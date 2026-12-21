import api from "./api";

/**
 * Service xử lý các API liên quan đến sản phẩm.
 */
const sanPhamService = {
  catalog: (filters = {}, signal) =>
    api("/api/san-pham?" + new URLSearchParams(filters), { signal }),
  brands: (signal) => api("/api/hang/active", { signal }),
  bestsellers: (signal) => api("/api/san-pham/ban-chay?limit=100", { signal }),
  arrivals: (signal) => api("/api/san-pham/moi?limit=100", { signal }),
  flash: (signal) => api("/api/san-pham/flash-sale?limit=100", { signal }),
  rating: (id) => api("/api/danh-gia/" + id + "/thong-ke"),
  /**
   * Lấy danh sách sản phẩm nổi bật đang hoạt động.
   *
   * @returns {Promise<Array>} Danh sách sản phẩm nổi bật
   */
  getSanPhamNoiBat: async () => {
    return await api("/api/san-pham/noi-bat");
  },
};

export default sanPhamService;
