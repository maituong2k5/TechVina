import {
  getProvinces,
  getWards,
  getDistricts,
  getOldWards,
} from "../../services/addressApi";

import { useState, useEffect } from "react";
// Chỉ nhận kết quả của lựa chọn hiện tại. Phản hồi từ tỉnh cũ có thể về sau tỉnh mới.
function useOptions(load, key) {
  const [result, set] = useState(null);
  useEffect(() => {
    if (key == null) return;
    let active = true;
    load(key)
      .then((options) => {
        if (active) set({ key, options });
      })
      .catch((error) => {
        if (active) set({ key, error: error.message });
      });
    return () => {
      active = false;
    };
  }, [load, key]);
  const current = key != null && result?.key === key ? result : null;
  return {
    options: current?.options ?? [],
    loading: key != null && !current,
    error: current?.error || "",
  };
}
// Địa chỉ mới tra phường từ tỉnh. Địa chỉ cũ phải chọn quận trước khi tra phường.
export function useRegions(mode, province, district) {
  const old = mode === "old";
  const cities = useOptions(getProvinces, mode);
  const districts = useOptions(getDistricts, old ? province : null);
  const wards = useOptions(getWards, old ? null : province);
  const oldWards = useOptions(getOldWards, old ? district : null);
  return { cities, districts, wards: old ? oldWards : wards };
}
