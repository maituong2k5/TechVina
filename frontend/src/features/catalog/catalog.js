export const budgets = [
  ["Tiết kiệm", "Dưới 5 triệu", 0, 5],
  ["Phổ thông", "5 – dưới 10 triệu", 5, 10],
  ["Tầm trung", "10 – dưới 15 triệu", 10, 15],
  ["Cận cao cấp", "15 – dưới 25 triệu", 15, 25],
  ["Cao cấp", "Từ 25 triệu", 25, Infinity],
];
export const money = (value) => value.toLocaleString("vi-VN") + " ₫";
export function phonePath({ hang, keyword, minPrice } = {}) {
  if (hang) return "/dien-thoai/" + encodeURIComponent(hang.toLowerCase());
  const params = new URLSearchParams();
  if (keyword) params.set("q", keyword);
  if (minPrice != null) params.set("gia", minPrice / 1e6);
  return "/dien-thoai" + (params.size ? "?" + params : "");
}
export function fromApi(row) {
  return {
    id: row.maSP,
    discount: Number(row.phanTramGiam),
    name: row.tenSP,
    brand: row.tenHang,
    rom: row.rom,
    ram: row.ram,
    price: Number(row.giaSauGiam ?? row.giaGoc),
    original: Number(row.giaGoc),
    image: row.anhDaiDien,
    stock: row.soLuongTon,
    url: "/san-pham/" + row.maSP + "/" + row.maPB,
  };
}
export function cardSpecs(groups) {
  const values = new Map(
    groups.flatMap((group) =>
      group.danhSachThongSo.map((spec) => [
        spec.tenThongSo.trim(),
        String(spec.giaTri ?? "").trim(),
      ]),
    ),
  );
  const size = values.get("Kích thước màn hình")?.replace(/\s*inch$/i, "″");
  const rate = values.get("Tần số quét");
  return {
    screen: [
      size,
      values.get("Công nghệ màn hình"),
      rate && /^\d+$/.test(rate) ? rate + " Hz" : rate,
    ]
      .filter(Boolean)
      .join(" · "),
    chip: values.get("Chip xử lý (CPU)"),
  };
}
