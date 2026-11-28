import { Link, useNavigate } from "react-router-dom";
import { useCart } from "../../context/CartContext";
import { useEffect, useState } from "react";
import Select from "react-select";
import { useAuth } from "../../context/AuthContext";
import {
  getProvinces,
  getWards,
  getDistricts,
  getOldWards,
} from "../../services/addressApi";

import { createCodOrder } from "../../services/orderApi";

import "./CheckoutPage.scss";

const CheckoutPage = () => {
  const { cartItems, cartCount, cartTotal, clearCart } = useCart();
  // Lấy trạng thái đăng nhập và Access Token từ Cognito.

  const { accessToken, isAuthenticated, dangNhap } = useAuth();

  const [checkoutError, setCheckoutError] = useState("");

  const [isSubmitting, setIsSubmitting] = useState(false);

  // Chế độ nhập địa chỉ giao hàng.
  // "new": Địa chỉ sau sáp nhập.
  // "old": Địa chỉ trước sáp nhập.
  const [addressMode, setAddressMode] = useState("new");

  // Danh sách tỉnh/thành phố lấy từ API.
  const [provinceOptions, setProvinceOptions] = useState([]);
  const [provinceLoading, setProvinceLoading] = useState(false);
  const [provinceError, setProvinceError] = useState("");

  // Danh sách quận/huyện trước sáp nhập.
  const [districtOptions, setDistrictOptions] = useState([]);
  const [districtLoading, setDistrictLoading] = useState(false);
  const [districtError, setDistrictError] = useState("");

  // Mã quận/huyện trước sáp nhập được chọn.
  const [selectedDistrictCode, setSelectedDistrictCode] = useState(null);

  // Danh sách phường/xã trước sáp nhập.
  const [oldWardOptions, setOldWardOptions] = useState([]);
  const [oldWardLoading, setOldWardLoading] = useState(false);
  const [oldWardError, setOldWardError] = useState("");

  // Danh sách phường/xã sau sáp nhập.
  const [wardOptions, setWardOptions] = useState([]);
  const [wardLoading, setWardLoading] = useState(false);
  const [wardError, setWardError] = useState("");

  // Mã tỉnh/thành phố được chọn.
  const [selectedProvinceCode, setSelectedProvinceCode] = useState(null);

  // Tải lại danh sách khi thay đổi chế độ địa chỉ.
  useEffect(() => {
    let cancelled = false;

    const loadProvinces = async () => {
      setProvinceLoading(true);
      setProvinceError("");
      setProvinceOptions([]);

      try {
        const provinces = await getProvinces(addressMode);

        if (!cancelled) {
          setProvinceOptions(provinces);
        }
      } catch (error) {
        if (!cancelled) {
          setProvinceError(error.message);
        }
      } finally {
        if (!cancelled) {
          setProvinceLoading(false);
        }
      }
    };

    loadProvinces();

    return () => {
      cancelled = true;
    };
  }, [addressMode]);

  //Tải phường xã sau khi sát nhập
  useEffect(() => {
    let cancelled = false;

    const loadWards = async () => {
      setWardOptions([]);
      setWardError("");

      // Chỉ tải phường/xã theo địa giới sau sáp nhập.
      if (addressMode !== "new" || selectedProvinceCode === null) {
        setWardLoading(false);
        return;
      }

      setWardLoading(true);

      try {
        const wards = await getWards(selectedProvinceCode);

        if (!cancelled) {
          setWardOptions(wards);
        }
      } catch (error) {
        if (!cancelled) {
          setWardError(error.message);
        }
      } finally {
        if (!cancelled) {
          setWardLoading(false);
        }
      }
    };

    loadWards();

    return () => {
      cancelled = true;
    };
  }, [addressMode, selectedProvinceCode]);

  //Tải quận huyện trước khi sát nhập
  useEffect(() => {
    let cancelled = false;

    const loadDistricts = async () => {
      setDistrictOptions([]);
      setDistrictError("");

      // Chỉ tải quận/huyện khi dùng địa chỉ trước sáp nhập.
      if (addressMode !== "old" || selectedProvinceCode == null) {
        setDistrictLoading(false);
        return;
      }

      setDistrictLoading(true);

      try {
        const districts = await getDistricts(selectedProvinceCode);

        if (!cancelled) {
          setDistrictOptions(districts);
        }
      } catch (error) {
        if (!cancelled) {
          setDistrictError(error.message);
        }
      } finally {
        if (!cancelled) {
          setDistrictLoading(false);
        }
      }
    };

    loadDistricts();

    return () => {
      cancelled = true;
    };
  }, [addressMode, selectedProvinceCode]);

  //Tải phường xã cũ
  useEffect(() => {
    let cancelled = false;

    const loadOldWards = async () => {
      setOldWardOptions([]);
      setOldWardError("");

      // Chỉ tải phường/xã ở chế độ địa chỉ cũ.
      if (addressMode !== "old" || selectedDistrictCode == null) {
        setOldWardLoading(false);
        return;
      }

      setOldWardLoading(true);

      try {
        const wards = await getOldWards(selectedDistrictCode);

        if (!cancelled) {
          setOldWardOptions(wards);
        }
      } catch (error) {
        if (!cancelled) {
          setOldWardError(error.message);
        }
      } finally {
        if (!cancelled) {
          setOldWardLoading(false);
        }
      }
    };

    loadOldWards();

    return () => {
      cancelled = true;
    };
  }, [addressMode, selectedDistrictCode]);

  // Thông tin giao hàng do khách hàng nhập.
  const [shippingInfo, setShippingInfo] = useState({
    hoTenNguoiNhan: "",
    soDienThoaiNguoiNhan: "",
    tinhThanh: "",
    quanHuyen: "",
    phuongXa: "",
    diaChiChiTiet: "",
  });

  // Cập nhật dữ liệu khi khách hàng nhập thông tin.
  const handleShippingChange = (event) => {
    const { name, value } = event.target;

    setShippingInfo((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  // Kiểm tra thông tin giao hàng trước khi đặt hàng.
  const validateShippingInfo = () => {
    const {
      hoTenNguoiNhan,
      soDienThoaiNguoiNhan,
      tinhThanh,
      quanHuyen,
      phuongXa,
      diaChiChiTiet,
    } = shippingInfo;

    if (
      !hoTenNguoiNhan.trim() ||
      !tinhThanh.trim() ||
      !phuongXa.trim() ||
      !diaChiChiTiet.trim() ||
      (addressMode === "old" && !quanHuyen.trim())
    ) {
      return "Vui lòng nhập đầy đủ thông tin giao hàng.";
    }

    if (!/^0[0-9]{9}$/.test(soDienThoaiNguoiNhan.trim())) {
      return "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0.";
    }

    if (cartItems.length === 0) {
      return "Giỏ hàng đang trống.";
    }

    return null;
  };

  const buildOrderData = () => {
    return {
      hoTenNguoiNhan: shippingInfo.hoTenNguoiNhan.trim(),
      soDienThoaiNguoiNhan: shippingInfo.soDienThoaiNguoiNhan.trim(),

      loaiDiaChi: addressMode === "new" ? "NEW" : "OLD",
      tinhThanh: shippingInfo.tinhThanh.trim(),
      quanHuyen: addressMode === "old" ? shippingInfo.quanHuyen.trim() : null,
      phuongXa: shippingInfo.phuongXa.trim(),
      diaChiChiTiet: shippingInfo.diaChiChiTiet.trim(),

      danhSachSanPham: cartItems.map((item) => ({
        maPB: item.maPB,
        soLuong: item.quantity,
      })),
    };
  };

  const navigate = useNavigate();

  // Kiểm tra thông tin trước khi xác nhận đặt hàng.
  const handleCheckout = async () => {
    // Ngăn gửi nhiều yêu cầu cùng lúc.
    if (isSubmitting) return;

    // Kiểm tra trạng thái đăng nhập Cognito.

    if (!isAuthenticated || !accessToken) {
      setCheckoutError("Vui lòng đăng nhập để tiếp tục đặt hàng.");

      try {
        await dangNhap();
      } catch (error) {
        console.error("Không thể chuyển đến trang đăng nhập:", error);
        setCheckoutError("Không thể mở trang đăng nhập. Vui lòng thử lại.");
      }

      return;
    }

    const validationError = validateShippingInfo();

    if (validationError) {
      setCheckoutError(validationError);
      return;
    }

    setCheckoutError("");
    setIsSubmitting(true);

    try {
      // Chuẩn bị dữ liệu đơn hàng.
      const orderData = buildOrderData();

      // Gửi yêu cầu đặt hàng COD đến Backend.
      const result = await createCodOrder(orderData, accessToken);

      // Xóa giỏ hàng sau khi Backend xác nhận thành công.
      clearCart();

      // Chuyển đến trang xác nhận và truyền kết quả đơn hàng.
      navigate("/order-success", {
        replace: true,
        state: {
          order: result,
        },
      });
    } catch (error) {
      console.error("Lỗi đặt hàng COD:", error);

      setCheckoutError(
        error.message || "Không thể đặt hàng. Vui lòng thử lại.",
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const formatCurrency = (price) =>
    new Intl.NumberFormat("vi-VN", {
      style: "currency",
      currency: "VND",
    }).format(price);

  return (
    <div className="checkout-page">
      <h1>Thanh toán đơn hàng</h1>

      {cartItems.length === 0 ? (
        <div>
          <p>Giỏ hàng của bạn đang trống.</p>
          <Link to="/cart">Quay lại giỏ hàng</Link>
        </div>
      ) : (
        <div className="checkout-page__content">
          <section>
            <h2>Thông tin giao hàng</h2>

            <div className="checkout-page__form">
              {/* Lựa chọn loại địa chỉ giao hàng */}
              <div className="checkout-page__address-mode">
                <p>Chọn loại địa chỉ giao hàng</p>

                <div className="checkout-page__address-options">
                  <label>
                    <input
                      type="radio"
                      name="addressMode"
                      value="new"
                      checked={addressMode === "new"}
                      onChange={() => {
                        setAddressMode("new");

                        setShippingInfo((prev) => ({
                          ...prev,
                          tinhThanh: "",
                          quanHuyen: "",
                          phuongXa: "",
                        }));

                        setSelectedProvinceCode(null);
                        setSelectedDistrictCode(null);
                        setCheckoutError("");
                      }}
                    />
                    Địa chỉ sau sáp nhập
                  </label>

                  <label>
                    <input
                      type="radio"
                      name="addressMode"
                      value="old"
                      checked={addressMode === "old"}
                      onChange={() => {
                        setAddressMode("old");

                        setShippingInfo((prev) => ({
                          ...prev,
                          tinhThanh: "",
                          quanHuyen: "",
                          phuongXa: "",
                        }));

                        setSelectedProvinceCode(null);
                        setSelectedDistrictCode(null);
                        setCheckoutError("");
                      }}
                    />
                    Địa chỉ trước sáp nhập
                  </label>
                </div>
              </div>

              <div>
                <label htmlFor="hoTenNguoiNhan">Họ và tên người nhận</label>
                <input
                  id="hoTenNguoiNhan"
                  type="text"
                  name="hoTenNguoiNhan"
                  value={shippingInfo.hoTenNguoiNhan}
                  onChange={handleShippingChange}
                  placeholder="Nhập họ và tên người nhận"
                  maxLength={100}
                  required
                />
              </div>

              <div>
                <label htmlFor="soDienThoaiNguoiNhan">Số điện thoại</label>
                <input
                  id="soDienThoaiNguoiNhan"
                  type="tel"
                  name="soDienThoaiNguoiNhan"
                  value={shippingInfo.soDienThoaiNguoiNhan}
                  onChange={handleShippingChange}
                  placeholder="Nhập số điện thoại"
                  maxLength={10}
                  pattern="0[0-9]{9}"
                  required
                />
              </div>

              <div>
                <label htmlFor="tinhThanh">Tỉnh / Thành phố</label>

                <Select
                  inputId="tinhThanh"
                  options={provinceOptions}
                  value={
                    provinceOptions.find(
                      (province) => province.label === shippingInfo.tinhThanh,
                    ) || null
                  }
                  onChange={(selectedOption) => {
                    // Lưu mã tỉnh/thành phố mới.
                    setSelectedProvinceCode(selectedOption?.value ?? null);

                    // Xóa mã quận/huyện thuộc tỉnh trước đó.
                    setSelectedDistrictCode(null);

                    // Xóa các thông tin địa chỉ phụ thuộc.
                    setShippingInfo((prev) => ({
                      ...prev,
                      tinhThanh: selectedOption?.label || "",
                      quanHuyen: "",
                      phuongXa: "",
                    }));

                    // Xóa các danh sách địa chỉ đã tải trước đó.
                    setDistrictOptions([]);
                    setDistrictError("");

                    setWardOptions([]);
                    setWardError("");

                    setOldWardOptions([]);
                    setOldWardError("");

                    setCheckoutError("");
                  }}
                  isLoading={provinceLoading}
                  isDisabled={provinceLoading || !!provinceError}
                  isClearable
                  isSearchable
                  placeholder="Tìm kiếm tỉnh/thành phố..."
                  noOptionsMessage={() => "Không tìm thấy tỉnh/thành phố"}
                  loadingMessage={() => "Đang tải danh sách..."}
                  classNamePrefix="checkout-select"
                  styles={{
                    control: (base) => ({
                      ...base,
                      minHeight: 62,
                      borderRadius: 8,
                      borderColor: "#d7deea",
                    }),
                    menu: (base) => ({
                      ...base,
                      zIndex: 20,
                    }),
                  }}
                />

                {provinceError && (
                  <p role="alert" style={{ color: "#ef233c" }}>
                    {provinceError}
                  </p>
                )}
              </div>

              {addressMode === "old" && (
                <div>
                  <label htmlFor="quanHuyen">Quận / Huyện (cũ)</label>

                  <Select
                    inputId="quanHuyen"
                    options={districtOptions}
                    value={
                      districtOptions.find(
                        (district) => district.label === shippingInfo.quanHuyen,
                      ) || null
                    }
                    onChange={(selectedOption) => {
                      // Lưu mã Quận/Huyện để tải danh sách Phường/Xã cũ.
                      setSelectedDistrictCode(selectedOption?.value ?? null);

                      // Cập nhật Quận/Huyện và xóa Phường/Xã đã chọn trước đó.
                      setShippingInfo((prev) => ({
                        ...prev,
                        quanHuyen: selectedOption?.label || "",
                        phuongXa: "",
                      }));

                      // Xóa dữ liệu Phường/Xã cũ khi thay đổi Quận/Huyện.
                      setOldWardOptions([]);
                      setOldWardError("");

                      setCheckoutError("");
                    }}
                    isLoading={districtLoading}
                    isDisabled={
                      selectedProvinceCode == null ||
                      districtLoading ||
                      !!districtError
                    }
                    isClearable
                    isSearchable
                    placeholder={
                      selectedProvinceCode == null
                        ? "Vui lòng chọn tỉnh/thành phố trước"
                        : "Tìm kiếm quận/huyện..."
                    }
                    noOptionsMessage={() => "Không tìm thấy quận/huyện"}
                    loadingMessage={() => "Đang tải danh sách..."}
                    classNamePrefix="checkout-select"
                    styles={{
                      control: (base) => ({
                        ...base,
                        minHeight: 62,
                        borderRadius: 8,
                        borderColor: "#d7deea",
                      }),
                      menu: (base) => ({
                        ...base,
                        zIndex: 20,
                      }),
                    }}
                  />

                  {districtError && (
                    <p role="alert" style={{ color: "#ef233c" }}>
                      {districtError}
                    </p>
                  )}
                </div>
              )}

              <div>
                <label htmlFor="phuongXa">Phường / Xã</label>

                {addressMode === "new" ? (
                  <>
                    <Select
                      inputId="phuongXa"
                      options={wardOptions}
                      value={
                        wardOptions.find(
                          (ward) => ward.label === shippingInfo.phuongXa,
                        ) || null
                      }
                      onChange={(selectedOption) => {
                        setShippingInfo((prev) => ({
                          ...prev,
                          phuongXa: selectedOption?.label || "",
                        }));

                        setCheckoutError("");
                      }}
                      isLoading={wardLoading}
                      isDisabled={
                        selectedProvinceCode == null ||
                        wardLoading ||
                        !!wardError
                      }
                      isClearable
                      isSearchable
                      placeholder={
                        selectedProvinceCode == null
                          ? "Vui lòng chọn tỉnh/thành phố trước"
                          : "Tìm kiếm phường/xã..."
                      }
                      noOptionsMessage={() => "Không tìm thấy phường/xã"}
                      loadingMessage={() => "Đang tải danh sách..."}
                      classNamePrefix="checkout-select"
                      styles={{
                        control: (base) => ({
                          ...base,
                          minHeight: 62,
                          borderRadius: 8,
                          borderColor: "#d7deea",
                        }),
                        menu: (base) => ({
                          ...base,
                          zIndex: 20,
                        }),
                      }}
                    />

                    {wardError && (
                      <p role="alert" style={{ color: "#ef233c" }}>
                        {wardError}
                      </p>
                    )}
                  </>
                ) : (
                  <>
                    <Select
                      inputId="phuongXa"
                      options={oldWardOptions}
                      value={
                        oldWardOptions.find(
                          (ward) => ward.label === shippingInfo.phuongXa,
                        ) || null
                      }
                      onChange={(selectedOption) => {
                        setShippingInfo((prev) => ({
                          ...prev,
                          phuongXa: selectedOption?.label || "",
                        }));

                        setCheckoutError("");
                      }}
                      isLoading={oldWardLoading}
                      isDisabled={
                        selectedDistrictCode == null ||
                        oldWardLoading ||
                        !!oldWardError
                      }
                      isClearable
                      isSearchable
                      placeholder={
                        selectedDistrictCode == null
                          ? "Vui lòng chọn quận/huyện trước"
                          : "Tìm kiếm phường/xã cũ..."
                      }
                      noOptionsMessage={() => "Không tìm thấy phường/xã"}
                      loadingMessage={() => "Đang tải danh sách..."}
                      classNamePrefix="checkout-select"
                      styles={{
                        control: (base) => ({
                          ...base,
                          minHeight: 62,
                          borderRadius: 8,
                          borderColor: "#d7deea",
                        }),
                        menu: (base) => ({
                          ...base,
                          zIndex: 20,
                        }),
                      }}
                    />

                    {oldWardError && (
                      <p role="alert" style={{ color: "#ef233c" }}>
                        {oldWardError}
                      </p>
                    )}
                  </>
                )}
              </div>

              <div>
                <label htmlFor="diaChiChiTiet">Địa chỉ chi tiết</label>
                <textarea
                  id="diaChiChiTiet"
                  name="diaChiChiTiet"
                  value={shippingInfo.diaChiChiTiet}
                  onChange={handleShippingChange}
                  placeholder="Số nhà, tên đường, tòa nhà..."
                  maxLength={255}
                  rows={3}
                  required
                />
              </div>
            </div>

            <h2>Phương thức thanh toán</h2>
            <p>Thanh toán khi nhận hàng (COD)</p>
          </section>

          <aside>
            <h2>Đơn hàng của bạn</h2>

            {cartItems.map((item) => (
              <div key={item.maPB}>
                <span>
                  {item.tenSP} × {item.quantity}
                </span>
                <strong>{formatCurrency(item.gia * item.quantity)}</strong>
              </div>
            ))}

            <p>Số lượng sản phẩm: {cartCount}</p>

            <h3>Tạm tính: {formatCurrency(cartTotal)}</h3>

            {checkoutError && (
              <p role="alert" style={{ color: "#ef233c" }}>
                {checkoutError}
              </p>
            )}

            <button
              type="button"
              onClick={handleCheckout}
              disabled={isSubmitting || cartItems.length === 0}
            >
              {isSubmitting
                ? "Đang xử lý đơn hàng..."
                : "Xác nhận đặt hàng COD"}
            </button>

            <Link to="/cart">Quay lại giỏ hàng</Link>
          </aside>
        </div>
      )}
    </div>
  );
};

export default CheckoutPage;
