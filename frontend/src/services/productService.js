import api from "./api";

/**
 * Service xử lý các API liên quan đến sản phẩm.
 */
const sanPhamService = {
  phoneList: (signal) => api("/api/san-pham/danh-sach", { signal }),
  catalog: (filters = {}, signal) =>
    api("/api/san-pham?" + new URLSearchParams(filters), { signal }),
  brands: (signal) => api("/api/hang/active", { signal }),
  bestsellers: (signal) => api("/api/san-pham/ban-chay?limit=100", { signal }),
  arrivals: (signal) => api("/api/san-pham/moi?limit=100", { signal }),
  flash: (signal) => api("/api/san-pham/flash-sale?limit=100", { signal }),
  rating: (id) => api("/api/danh-gia/" + id + "/thong-ke"),
  accessories: (id, signal) => api(`/api/san-pham/${id}/phu-kien`, { signal }),
  questions: (id, before, signal) =>
    api(`/api/hoi-dap/${id}` + (before ? "?before=" + before : ""), { signal }),
  sendQuestion: (id, token, noiDung, parent) =>
    api(`/api/hoi-dap/${id}` + (parent ? `/${parent}/tra-loi` : ""), {
      method: "POST",
      headers: { Authorization: "Bearer " + token },
      body: JSON.stringify({ noiDung }),
    }),
  reviews: (id, filter, offset, signal, token) => {
    const query = new URLSearchParams({
      stars: filter === "photos" ? 0 : filter,
      photos: filter === "photos",
      offset,
    });
    return api(`/api/danh-gia/${id}?${query}`, {
      signal,
      headers: token ? { Authorization: "Bearer " + token } : {},
    });
  },
  vote: (id, token, helpful) =>
    api(`/api/danh-gia/${id}/huu-ich?helpful=${helpful}`, {
      method: "PUT",
      headers: { Authorization: "Bearer " + token },
    }),
  saveReview: (id, token, soSao, noiDung, photos) => {
    const json = JSON.stringify({ soSao, noiDung });
    let body = json;
    if (photos) {
      body = new FormData();
      body.append("review", new Blob([json], { type: "application/json" }));
      photos.forEach((file) => body.append("photos", file));
    }
    return api(`/api/danh-gia/${id}`, {
      method: "PUT",
      headers: { Authorization: "Bearer " + token },
      body,
    });
  },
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
