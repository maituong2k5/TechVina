import { budgets, fromApi } from "./catalog.js";

// Ảnh minh họa cho các mẫu chưa có ảnh phiên bản trong danh mục.
const covers = {
  "Samsung Galaxy S26 Ultra": "samsung-galaxy-s26-ultra.jpg",
  "Samsung Galaxy A57 5G": "samsung-galaxy-a57.jpg",
  "Xiaomi 17 5G": "xiaomi-17.jpg",
  "Xiaomi 17T 5G": "xiaomi-17t.png",
  "OPPO Reno16 Pro 5G": "oppo-reno16-pro.jpg",
  "OPPO Reno16 5G": "oppo-reno16.png",
  "vivo X300 Pro 5G": "vivo-x300-pro.jpg",
  "vivo V70 FE 5G": "vivo-v70-fe.jpg",
  "OnePlus 12": "oneplus-12.png",
  "OnePlus 11": "oneplus-11.jpg",
  "realme 16T 5G": "realme-16t.webp",
  "realme 16 5G": "realme-16.jpg",
  "Google Pixel 8": "google-pixel-8.jpg",
  "Google Pixel 8 Pro": "google-pixel-8-pro.jpg",
  "Sony Xperia 1": "sony-xperia-1.jpg",
  "Sony Xperia 1 V": "sony-xperia-1-v.jpg",
  "ASUS Zenfone 9": "asus-zenfone-9.jpg",
  "ASUS ROG Phone": "asus-rog-phone.jpg",
};
// Ảnh có sẵn trong bộ ảnh Apple; dùng làm ảnh bìa khi API chưa có ảnh đại diện.
const productImagePaths = {
  "iPhone 17 Pro Max":
    "/images/products/apple/iphone-17-prm/iphone-17-pro-max-cosmic-orange-pdp-image-position-1-cosmic-orange-color-vn-vi.webp",
  "iPhone 17 Pro":
    "/images/products/apple/iphone-17-pr/iphone-17-pro-cosmic-orange-pdp-image-position-1-cosmic-orange-color-vn-vi.webp",
};
// Thông số dự phòng cho danh mục mẫu khi dữ liệu kỹ thuật chưa được nhập trên API.
const catalogSpecs = {
  "iPhone 17 Pro Max": {
    size: '6.9″',
    display: "Super Retina XDR OLED",
    refreshRate: "120 Hz",
    chip: "Apple A19 Pro",
  },
  "iPhone 17 Pro": {
    size: '6.3″',
    display: "Super Retina XDR OLED",
    refreshRate: "120 Hz",
    chip: "Apple A19 Pro",
  },
  "Samsung Galaxy S26 Ultra": {
    size: '6.9″',
    display: "Dynamic AMOLED 2X",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Elite Gen 5 for Galaxy",
  },
  "Samsung Galaxy A57 5G": {
    size: '6.7″',
    display: "Super AMOLED",
    refreshRate: "120 Hz",
    chip: "Exynos 1680",
  },
  "Xiaomi 17 5G": {
    size: '6.3″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Elite Gen 5",
  },
  "Xiaomi 17T 5G": {
    size: '6.59″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Dimensity 8500-Ultra",
  },
  "OPPO Reno16 Pro 5G": {
    size: '6.32″',
    display: "AMOLED",
    refreshRate: "144 Hz",
    chip: "Dimensity 8550 SUPER",
  },
  "OPPO Reno16 5G": {
    size: '6.32″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 7 Gen 4",
  },
  "vivo X300 Pro 5G": {
    size: '6.78″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Dimensity 9500",
  },
  "vivo V70 FE 5G": {
    size: '6.83″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Dimensity 7360-Turbo",
  },
  "OnePlus 12": {
    size: '6.82″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Gen 3",
  },
  "OnePlus 11": {
    size: '6.7″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Gen 2",
  },
  "realme 16T 5G": {
    size: '6.8″',
    display: "LCD",
    refreshRate: "144 Hz",
    chip: "Dimensity 6300",
  },
  "realme 16 5G": {
    size: '6.57″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Dimensity 6400 Turbo",
  },
  "Google Pixel 8": {
    size: '6.2″',
    display: "OLED",
    refreshRate: "120 Hz",
    chip: "Google Tensor G3",
  },
  "Google Pixel 8 Pro": {
    size: '6.7″',
    display: "OLED",
    refreshRate: "120 Hz",
    chip: "Google Tensor G3",
  },
  "Sony Xperia 1": {
    size: '6.5″',
    display: "OLED",
    refreshRate: "60 Hz",
    chip: "Snapdragon 855",
  },
  "Sony Xperia 1 V": {
    size: '6.5″',
    display: "OLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Gen 2",
  },
  "ASUS Zenfone 9": {
    size: '5.9″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8+ Gen 1",
  },
  "ASUS ROG Phone": {
    size: '6.0″',
    display: "AMOLED",
    refreshRate: "90 Hz",
    chip: "Snapdragon 845",
  },
  "Xiaomi 15": {
    size: '6.36″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Elite",
  },
  "Xiaomi 15 Ultra": {
    size: '6.73″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Snapdragon 8 Elite",
  },
  "Xiaomi 15T": {
    size: '6.83″',
    display: "AMOLED",
    refreshRate: "120 Hz",
    chip: "Dimensity 8400-Ultra",
  },
  "iPhone Duo": {
    size: '7.6″',
    display: "OLED",
    refreshRate: "120 Hz",
    chip: "Apple A20 Pro",
  },
};
export const catalogCover = (name) =>
  productImagePaths[name] ||
  (Object.hasOwn(covers, name)
    ? "/images/products/catalog/" + covers[name]
    : null);
const gb = (value) => {
  const parsed = parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
};
const capacity = (value) =>
  value == null
    ? null
    : value >= 1024
      ? value / 1024 + " TB"
      : value + " GB";
const asGB = (label) => parseFloat(label) * (label.endsWith("TB") ? 1024 : 1);
export function listingItem(row) {
  const p = fromApi(row.phone);
  const fallback = catalogSpecs[p.name] || {};
  const size = row.screenSize?.replace(/\s*inch$/i, "″") || fallback.size;
  const display = row.display || fallback.display;
  const refreshRate = row.refreshRate || fallback.refreshRate;
  const chip = row.chip || fallback.chip;
  const priceBand = budgets.find(
    ([, , min, max]) => p.price >= min * 1e6 && p.price < max * 1e6,
  );
  return {
    ...p,
    image: p.image || catalogCover(p.name),
    ram: capacity(gb(p.ram)),
    rom: capacity(gb(p.rom)),
    hang: p.brand.toLowerCase(),
    gia: String(priceBand?.[2]),
    man: size,
    chip,
    released: row.released || "",
    sold: row.sold,
    specs: {
      screen: [size, display, refreshRate].filter(Boolean).join(" · "),
      chip,
      rating: { soLuotDanhGia: row.reviews, diemTrungBinh: row.score },
    },
  };
}
export const sorts = [
  [
    "popular",
    "Phổ biến",
    (a, b) =>
      b.sold - a.sold ||
      b.specs.rating.soLuotDanhGia - a.specs.rating.soLuotDanhGia,
  ],
  [
    "new",
    "Mới nhất",
    (a, b) => b.released.localeCompare(a.released) || b.id - a.id,
  ],
  ["asc", "Giá thấp đến cao", (a, b) => a.price - b.price],
  ["desc", "Giá cao đến thấp", (a, b) => b.price - a.price],
];
export function filterOptions(items, brands) {
  const options = (key) =>
    [...new Set(items.map((p) => p[key]).filter(Boolean))]
      .sort((a, b) =>
        key === "rom" || key === "ram"
          ? asGB(a) - asGB(b)
          : a.localeCompare(b, "vi", { numeric: true }),
      )
      .map((v) => [v, v]);
  return [
    ["hang", "Hãng", brands.map((b) => [b.toLowerCase(), b])],
    ["gia", "Mức giá", budgets.map(([, label, min]) => [String(min), label])],
    ["ram", "RAM", options("ram")],
    ["rom", "Dung lượng", options("rom")],
    ["man", "Kích thước màn hình", options("man")],
    ["chip", "Chipset", options("chip")],
  ];
}
const normalizeSearch = (text) =>
  text
    .toLowerCase()
    .replace(/(\d)\s+(gb|tb)\b/g, "$1$2")
    .trim();

function* matchingVariants(items, filters, query) {
  const words = normalizeSearch(query).split(/\s+/);
  const active = Object.entries(filters).filter(([, values]) => values.length);
  for (const item of items) {
    const name = normalizeSearch(item.brand + " " + item.name);
    const storage = normalizeSearch(item.rom);
    if (
      !words.every(
        (word) =>
          name.includes(word) || storage === word || storage === word + "gb",
      )
    )
      continue;
    if (active.every(([key, values]) => values.includes(item[key]))) yield item;
  }
}

export function suggestions(items, query) {
  const variants = new Map();
  const models = new Map();
  for (const phone of matchingVariants(items, {}, query)) {
    const key = phone.id + "/" + phone.rom;
    if (!variants.has(key)) variants.set(key, phone);
    if (!models.has(phone.id)) models.set(phone.id, phone);
  }
  const first = [...models.values()].sort(
    (a, b) => a.name.length - b.name.length,
  );
  const products = [...new Set([...first, ...variants.values()])].slice(0, 4);
  const terms = new Map();
  for (const label of [
    query,
    ...first.map((p) => p.name),
    ...products.map((p) => p.name + " " + p.rom),
  ]) {
    const key = normalizeSearch(label);
    if (!terms.has(key)) terms.set(key, label);
  }
  return { products, terms: [...terms.values()].slice(0, 4) };
}

// Mỗi mẫu chỉ được tính một lần cho mỗi lựa chọn, kể cả khi có nhiều màu.
export function optionCounts(items, filters, query, key) {
  const counts = new Map();
  for (const item of matchingVariants(
    items,
    { ...filters, [key]: [] },
    query,
  )) {
    const value = item[key];
    if (!counts.has(value)) counts.set(value, new Set());
    counts.get(value).add(item.id);
  }
  return new Map([...counts].map(([value, ids]) => [value, ids.size]));
}

export function filterPhones(items, filters, query, sort) {
  const models = new Map();
  for (const item of matchingVariants(items, filters, query)) {
    if (models.has(item.id)) continue;
    // API sắp xếp theo tồn kho, ảnh và giá trong cùng một mẫu máy.
    models.set(item.id, item);
  }
  return [...models.values()].sort(sort[2]);
}
