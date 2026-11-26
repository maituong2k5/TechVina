const ADDRESS_API_BASE_URL = "https://provinces.open-api.vn/api";

// Lấy danh sách tỉnh/thành phố theo chế độ địa chỉ.
export const getProvinces = async (addressMode = "new") => {
  const version = addressMode === "old" ? "v1" : "v2";

  const response = await fetch(`${ADDRESS_API_BASE_URL}/${version}/`);

  if (!response.ok) {
    throw new Error("Không thể tải danh sách tỉnh/thành phố");
  }

  const provinces = await response.json();

  if (!Array.isArray(provinces)) {
    throw new Error("Dữ liệu tỉnh/thành phố không hợp lệ");
  }

  return provinces.map((province) => ({
    value: province.code,
    label: province.name,
  }));
};

/**
 * Lấy danh sách phường/xã sau sáp nhập
 * theo mã tỉnh/thành phố.
 */
export const getWards = async (provinceCode) => {
  if (provinceCode === null || provinceCode === undefined) {
    return [];
  }

  const response = await fetch(
    `${ADDRESS_API_BASE_URL}/v2/p/${provinceCode}?depth=2`,
  );

  if (!response.ok) {
    throw new Error("Không thể tải danh sách phường/xã");
  }

  const province = await response.json();

  if (!Array.isArray(province.wards)) {
    throw new Error("Dữ liệu phường/xã không hợp lệ");
  }

  return province.wards.map((ward) => ({
    value: ward.code,
    label: ward.name,
  }));
};

/**
 * Lấy danh sách Quận/Huyện trước sáp nhập
 * theo mã Tỉnh/Thành phố.
 */
export const getDistricts = async (provinceCode) => {
  if (provinceCode === null || provinceCode === undefined) {
    return [];
  }

  const response = await fetch(
    `${ADDRESS_API_BASE_URL}/v1/p/${provinceCode}?depth=2`,
  );

  if (!response.ok) {
    throw new Error("Không thể tải danh sách quận/huyện");
  }

  const province = await response.json();

  if (!Array.isArray(province.districts)) {
    throw new Error("Dữ liệu quận/huyện không hợp lệ");
  }

  return province.districts.map((district) => ({
    value: district.code,
    label: district.name,
  }));
};

/**
 * Lấy danh sách Phường/Xã trước sáp nhập
 * theo mã Quận/Huyện.
 */
export const getOldWards = async (districtCode) => {
  if (districtCode === null || districtCode === undefined) {
    return [];
  }

  const response = await fetch(
    `${ADDRESS_API_BASE_URL}/v1/d/${districtCode}?depth=2`,
  );

  if (!response.ok) {
    throw new Error("Không thể tải danh sách phường/xã cũ");
  }

  const district = await response.json();

  if (!Array.isArray(district.wards)) {
    throw new Error("Dữ liệu phường/xã cũ không hợp lệ");
  }

  return district.wards.map((ward) => ({
    value: ward.code,
    label: ward.name,
  }));
};
