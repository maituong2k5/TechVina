function formatValue({ giaTri, donVi }) {
  const value = String(giaTri ?? "").trim();
  return donVi && /^\d+([.,]\d+)?$/.test(value) ? value + " " + donVi : value;
}

export function specificationRows(groups, versions) {
  const entries = groups
    .flatMap((g) =>
      g.danhSachThongSo.map((s) => ({
        group: g.tenNhom,
        name: s.tenThongSo,
        value: formatValue(s),
      })),
    )
    .filter((s) => s.value);
  const remaining = new Set(entries);
  function take(group, name) {
    const entry = entries.find((e) => e.group === group && e.name === name);
    if (entry) remaining.delete(entry);
    return entry?.value;
  }
  const rows = [];
  function add(label, ...values) {
    const value = values.filter(Boolean).join(", ");
    if (value) rows.push({ label, value });
  }
  const screen = (name) => take("Màn hình", name);
  const cpu = (name) => take("Hệ điều hành & CPU", name);
  const network = (name) => take("Kết nối", name);
  const capacities = (field) =>
    [...new Set(versions.map((v) => Number(v[field])).filter((n) => n > 0))]
      .sort((a, b) => a - b)
      .map((n) => (n >= 1024 && n % 1024 === 0 ? n / 1024 + " TB" : n + " GB"))
      .join(" / ");
  add(
    "Màn hình",
    screen("Kích thước màn hình"),
    screen("Công nghệ màn hình"),
    screen("Tần số quét"),
  );
  add("Độ phân giải", screen("Độ phân giải"));
  add("Chip xử lý", cpu("Chip xử lý (CPU)"));
  add(
    "Bộ nhớ trong",
    take("Bộ nhớ & Lưu trữ", "Bộ nhớ trong") || capacities("rom"),
  );
  add("Camera sau", take("Camera sau", "Độ phân giải"));
  add("Camera trước", take("Camera trước", "Độ phân giải"));
  add(
    "Pin & Sạc",
    take("Pin & Sạc", "Dung lượng pin"),
    take("Pin & Sạc", "Hỗ trợ sạc tối đa"),
    take("Pin & Sạc", "Sạc không dây"),
  );
  add(
    "Kết nối",
    network("Mạng di động"),
    network("Wi-Fi"),
    network("Bluetooth"),
    network("Cổng kết nối/sạc"),
  );
  add("Kháng nước, bụi", take("Tiện ích", "Kháng nước, bụi"));
  add("Hệ điều hành", cpu("Hệ điều hành"));
  add("RAM", take("Bộ nhớ & Lưu trữ", "RAM") || capacities("ram"));
  for (const { group, name, value } of remaining) {
    add(group.startsWith("Camera") ? group + " · " + name : name, value);
  }
  return rows;
}

export function highlightsFor(rows) {
  return [
    "Màn hình",
    "Chip xử lý",
    "Camera sau",
    "Pin & Sạc",
    "Bộ nhớ trong",
    "RAM",
  ]
    .map((label) => rows.find((row) => row.label === label))
    .filter(Boolean)
    .slice(0, 4)
    .map(({ label, value }) => label + ": " + value);
}
