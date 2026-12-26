import { AddressBook } from "./AddressBook";
import { Link, Navigate, useNavigate } from "react-router-dom";
import { useCart } from "../../context/CartContext";
import { useEffect, useState } from "react";
import Select from "react-select";
import { useAuth } from "../../context/AuthContext";
import { useRegions } from "../../features/addresses/useRegions";
import { useAddressBook } from "../../features/addresses/useAddressBook";
import { createOrder, getPayment } from "../../services/orderApi";

import "./CheckoutPage.scss";

import {
  FiCheck,
  FiArrowRight,
  FiChevronRight,
  FiTruck,
  FiCreditCard,
  FiShoppingBag,
} from "react-icons/fi";
import { BsQrCodeScan } from "react-icons/bs";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import { groupItems } from "../../features/cart/cartGroups";
import { Summary } from "../../features/cart/Summary";
const Checkout = () => {
  const {
    selectedItems: cartItems,

    removePurchased,
    quote,
    payable,
  } = useCart();

  // Lấy trạng thái đăng nhập và Access Token từ Cognito.

  const { user, accessToken, isAuthenticated, dangNhap } = useAuth();

  const [checkoutError, setCheckoutError] = useState("");

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [payment, setPayment] = useState("COD");
  const [qrState, setQrState] = useState("loading");
  const [methodsAttempt, retryMethods] = useState(0);
  useEffect(() => {
    if (!accessToken) return;
    const controller = new AbortController();
    setQrState("loading");
    getPayment("methods", accessToken, controller.signal)
      .then((methods) => {
        if (controller.signal.aborted) return;
        if (typeof methods?.VIETQR !== "boolean") throw new Error();
        setQrState(methods.VIETQR ? "ready" : "disabled");
      })
      .catch(() => {
        if (!controller.signal.aborted) setQrState("failed");
      });
    return () => controller.abort();
  }, [accessToken, methodsAttempt]);

  // Chế độ nhập địa chỉ giao hàng.
  // "new": Địa chỉ sau sáp nhập.
  // "old": Địa chỉ trước sáp nhập.
  const [addressMode, setAddressMode] = useState("new");

  const [selectedProvinceCode, setSelectedProvinceCode] = useState(null);
  const [selectedDistrictCode, setSelectedDistrictCode] = useState(null);
  const { cities, districts, wards } = useRegions(
    addressMode,
    selectedProvinceCode,
    selectedDistrictCode,
  );
  // Thông tin giao hàng do khách hàng nhập.
  const [shippingInfo, setShippingInfo] = useState({
    hoTenNguoiNhan:
      user?.hoTen && user.hoTen !== user.email &&
      !["Người dùng", "Khách hàng"].includes(user.hoTen.trim())
        ? user.hoTen
        : "",
    emailNhanHang: user?.email || "",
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

    if (!/^0[0-9]{9}$/.test(soDienThoaiNguoiNhan.replace(/\s/g, ""))) {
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
      soDienThoaiNguoiNhan: shippingInfo.soDienThoaiNguoiNhan.replace(
        /\s/g,
        "",
      ),

      loaiDiaChi: addressMode === "new" ? "NEW" : "OLD",
      tinhThanh: shippingInfo.tinhThanh.trim(),
      quanHuyen: addressMode === "old" ? shippingInfo.quanHuyen.trim() : null,
      phuongXa: shippingInfo.phuongXa.trim(),
      diaChiChiTiet: shippingInfo.diaChiChiTiet.trim(),

      emailNhanHang: shippingInfo.emailNhanHang.trim(),
      ghiChu: note.trim(),
      ...(invoice ? billing : {}),
      maUuDai: quote.code || null,
      phuongThucThanhToan: payment,
      tongDuKien: payable,
      danhSachSanPham: cartItems.map((item) => ({
        maPB: item.maPB,
        soLuong: item.quantity,
      })),
    };
  };

  const navigate = useNavigate();

  // Kiểm tra thông tin trước khi xác nhận đặt hàng.
  const handleCheckout = async () => {
    if (payment === "VIETQR" && qrState !== "ready") {
      setCheckoutError("Vui lòng kiểm tra lại VietQR hoặc chọn thanh toán khi nhận hàng.");
      return;
    }
    // Ngăn gửi nhiều yêu cầu cùng lúc.
    if (isSubmitting || !quote.ready || !cartItems.length) return;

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

      const result = await createOrder(orderData, accessToken);

      // Chỉ bỏ các dòng đã đặt. Sản phẩm chưa chọn vẫn ở lại giỏ hàng.
      // Đơn chuyển khoản đã tạo nhưng còn chờ đối soát nên chuyển sang trang QR.
      removePurchased(cartItems);
      if (payment !== "COD") {
        navigate("/thanh-toan/" + result.maDH, { replace: true });
        return;
      }

      // Chuyển đến trang xác nhận và truyền kết quả đơn hàng.
      navigate("/order-success/" + result.maDH, { replace: true });
    } catch (error) {
      console.error("Lỗi đặt hàng:", error);

      setCheckoutError(
        error.message || "Không thể đặt hàng. Vui lòng thử lại.",
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const [invoice, setInvoice] = useState(false);
  const [agreed, setAgreed] = useState(false);
  const [terms, setTerms] = useState(false);
  const [note, setNote] = useState("");
  const [billing, setBilling] = useState({
    tenHoaDon: "",
    maSoThue: "",
    diaChiHoaDon: "",
  });
  const book = useAddressBook(user, accessToken, (row) => {
    setAddressMode(row?.mode ?? "new");
    setSelectedProvinceCode(row?.province ?? null);
    setSelectedDistrictCode(row?.district ?? null);
    setCheckoutError("");
    setShippingInfo({
      hoTenNguoiNhan: "",
      soDienThoaiNguoiNhan: "",
      tinhThanh: "",
      quanHuyen: "",
      phuongXa: "",
      diaChiChiTiet: "",
      ...row?.info,
      emailNhanHang: row?.info?.emailNhanHang || user?.email || "",
    });
  });
  function saveAddress(asNew) {
    const error = validateShippingInfo();
    if (error) {
      book.warn(error);
      return;
    }
    if (
      !document
        .querySelector('#shipping [name="emailNhanHang"]')
        .reportValidity()
    )
      return;
    book.change("save", asNew ? null : book.selected, {
      info: shippingInfo,
      mode: addressMode,
      province: selectedProvinceCode,
      district: selectedDistrictCode,
    });
  }
  const old = addressMode === "old";
  const resetRegion = (patch = {}) => {
    setSelectedDistrictCode(null);
    setShippingInfo((prev) => ({
      ...prev,
      tinhThanh: "",
      quanHuyen: "",
      phuongXa: "",
      ...patch,
    }));
    setCheckoutError("");
  };
  const field = (key, label, attrs = {}) => (
    <label className="field">
      <span>
        {label} <em>*</em>
      </span>
      <input
        required
        name={key}
        value={shippingInfo[key]}
        onChange={handleShippingChange}
        {...attrs}
      />
    </label>
  );
  function region(key, label, options, loading, error, disabled, change) {
    return (
      <div className="field">
        <label htmlFor={key}>
          {label} <em>*</em>
        </label>
        {error ? (
          <>
            <input
              id={key}
              required
              name={key}
              value={shippingInfo[key]}
              onChange={handleShippingChange}
              placeholder="Nhập trực tiếp"
            />
            <span>{error}. Vui lòng nhập trực tiếp.</span>
          </>
        ) : (
          <Select
            inputId={key}
            classNamePrefix="area"
            options={options}
            value={
              options.find((x) => x.label === shippingInfo[key]) ||
              (shippingInfo[key]
                ? { label: shippingInfo[key], value: shippingInfo[key] }
                : null)
            }
            placeholder={"Chọn " + label.toLowerCase()}
            isLoading={loading}
            isDisabled={disabled || loading}
            loadingMessage={() => "Đang tải…"}
            noOptionsMessage={() => "Không tìm thấy kết quả"}
            onChange={change}
          />
        )}
      </div>
    );
  }
  const manual = !!cities.error;
  const chooseWard = (x) =>
    setShippingInfo((prev) => ({ ...prev, phuongXa: x.label }));
  const products = (
    <div className="order-products">
      <div className="co-heading">
        <h2>Đơn hàng của bạn</h2>
        <Link to="/cart">Sửa giỏ hàng</Link>
      </div>
      {groupItems(cartItems).map(({ item: p, extras }) => (
        <div className="order-group" key={p.maPB}>
          <div className="order-line">
            {p.anh ? <img src={p.anh} alt="" /> : <FiShoppingBag />}
            <div>
              <strong>{p.tenSP}</strong>
              {[
                p.rom && (p.rom >= 1024 ? p.rom / 1024 + " TB" : p.rom + " GB"),
                p.tenMau,
                "SL: " + p.quantity,
              ]
                .filter(Boolean)
                .join(" · ")}
            </div>
            <div className="line-price">
              <b>{money(p.gia * p.quantity)}</b>
              {p.giaGoc > p.gia && <del>{money(p.giaGoc * p.quantity)}</del>}
            </div>
          </div>
          {!!extras.length && (
            <div className="order-extras">
              Phụ kiện mua kèm:
              {extras.map((x) => (
                <div key={x.maPB} className="order-line">
                  {x.anh ? <img src={x.anh} alt="" /> : <FiShoppingBag />}
                  <span>
                    {x.tenSP} (×{x.quantity})
                  </span>
                  <strong>{money(x.gia * x.quantity)}</strong>
                </div>
              ))}
            </div>
          )}
        </div>
      ))}
    </div>
  );
  return (
    <div className="tv-wrap basket checkout">
      <div className="trail">
        <Link to="/">Trang chủ</Link>
        <FiChevronRight />
        <Link to="/cart">Giỏ hàng</Link>
        <FiChevronRight />
        Thanh toán
      </div>
      <div className="co-heading co-title">
        <h1>Thanh toán</h1>
        <div className="steps">
          <Link to="/cart">
            <i>
              <FiCheck />
            </i>{" "}
            Giỏ hàng
          </Link>
          <FiArrowRight />
          <span aria-current="step">
            <i>2</i> Thanh toán
          </span>
          <FiArrowRight />
          <span>
            <i>3</i> Hoàn tất
          </span>
        </div>
      </div>
      {!cartItems.length ? (
        <div className="cart-panel empty-cart">
          <p>
            {quote.loading
              ? "Đang kiểm tra tồn kho…"
              : "Không có sản phẩm đã chọn đủ hàng để thanh toán."}
          </p>
          <Link to="/cart">Quay lại giỏ hàng</Link>
        </div>
      ) : (
        <div className="cart-layout">
          <form
            id="shipping"
            onSubmit={(e) => {
              e.preventDefault();
              if (agreed) handleCheckout();
            }}
          >
            <fieldset disabled={isSubmitting}>
              <section className="cart-panel">
                <div className="co-heading">
                  <h2>A. Thông tin người nhận</h2>
                  <span>Các trường có dấu * là bắt buộc</span>
                </div>
                <AddressBook book={book} />
                <fieldset disabled={book.busy}>
                  <div className="co-pair">
                    {field("hoTenNguoiNhan", "Họ và tên", {
                      autoComplete: "name",
                      maxLength: 100,
                      placeholder: "Họ và tên người nhận",
                    })}
                    {field("soDienThoaiNguoiNhan", "Số điện thoại", {
                      type: "tel",
                      autoComplete: "tel",
                      placeholder: "Ví dụ 0908 456 789",
                    })}
                  </div>
                  {field("emailNhanHang", "Email", {
                    type: "email",
                    autoComplete: "email",
                    maxLength: 254,
                    placeholder: "Email nhận thông tin đơn hàng",
                  })}
                  <div className="co-divider">
                    Loại địa chỉ <em>*</em>
                  </div>
                  <div className="co-pair modes">
                    {["new", "old"].map((mode) => (
                      <label key={mode} className="choice">
                        <input
                          type="radio"
                          name="mode"
                          checked={addressMode === mode}
                          onChange={() => {
                            setAddressMode(mode);
                            setSelectedProvinceCode(null);
                            resetRegion();
                          }}
                        />
                        {mode === "new"
                          ? "Địa chỉ mới (sau sáp nhập)"
                          : "Địa chỉ cũ (trước sáp nhập)"}
                      </label>
                    ))}
                  </div>
                  <div className="co-pair">
                    {region(
                      "tinhThanh",
                      "Tỉnh / Thành phố",
                      cities.options,
                      cities.loading,
                      cities.error,
                      false,
                      (x) => {
                        setSelectedProvinceCode(x.value);
                        resetRegion({ tinhThanh: x.label });
                      },
                    )}
                    {old &&
                      region(
                        "quanHuyen",
                        "Quận / Huyện",
                        districts.options,
                        districts.loading,
                        manual ? cities.error : districts.error,
                        !selectedProvinceCode,
                        (x) => {
                          setSelectedDistrictCode(x.value);
                          setShippingInfo((prev) => ({
                            ...prev,
                            quanHuyen: x.label,
                            phuongXa: "",
                          }));
                        },
                      )}
                    {region(
                      "phuongXa",
                      "Phường / Xã / Đặc khu",
                      wards.options,
                      wards.loading,
                      cities.error ||
                        (old ? districts.error || wards.error : wards.error),
                      old ? !selectedDistrictCode : !selectedProvinceCode,
                      chooseWard,
                    )}
                  </div>
                  {field("diaChiChiTiet", "Địa chỉ cụ thể", {
                    maxLength: 255,
                    placeholder: "Số nhà, tên đường, tòa nhà…",
                  })}
                  <div className="address-save">
                    <button type="button" onClick={() => saveAddress(false)}>
                      {book.selected
                        ? "Cập nhật địa chỉ"
                        : "Lưu vào sổ địa chỉ"}
                    </button>
                    {book.selected && (
                      <button type="button" onClick={() => saveAddress(true)}>
                        Lưu thành địa chỉ mới
                      </button>
                    )}
                  </div>
                </fieldset>
              </section>
              <section className="cart-panel">
                <h2>B. Phương thức giao hàng</h2>
                <label className="choice delivery">
                  <input type="radio" checked readOnly />
                  <span>
                    <strong>
                      <FiTruck /> Giao hàng tận nơi
                    </strong>
                    Thời gian giao hàng sẽ được xác nhận sau khi đặt đơn.
                    <br />
                    Kiểm tra ngoại quan hộp trước khi thanh toán.
                  </span>
                  <span className="stock">Miễn phí</span>
                </label>
              </section>
              <section className="cart-panel">
                <h2>C. Phương thức thanh toán</h2>
                {[
                  [
                    FiCreditCard,
                    "Thanh toán khi nhận hàng (COD)",
                    "Thanh toán bằng tiền mặt khi nhận hàng",
                  ],
                  [
                    BsQrCodeScan,
                    "Chuyển khoản bằng VietQR",
                    {
                      loading: "Đang kiểm tra phương thức thanh toán…",
                      ready: "Đặt hàng để nhận mã QR có sẵn số tiền và nội dung chuyển khoản. Mã có hiệu lực 15 phút.",
                      disabled: "Tạm ngừng nhận chuyển khoản. Bạn có thể thanh toán khi nhận hàng.",
                      failed: "Chưa tải được thông tin chuyển khoản.",
                    }[qrState],
                  ],
                ].map(([Icon, title, description], i) => (
                  <label key={title} className="choice payment">
                    <input
                      type="radio"
                      name="payment"
                      value={i === 0 ? "COD" : "VIETQR"}
                      checked={payment === (i === 0 ? "COD" : "VIETQR")}
                      onChange={(e) => setPayment(e.target.value)}
                      disabled={i !== 0 && qrState !== "ready"}
                    />
                    <Icon />
                    <span>
                      <strong>{title}</strong>
                      {description}
                    </span>
                  </label>
                ))}
                {qrState === "failed" && (
                  <button type="button" className="btn btn-link" onClick={() => retryMethods(n => n + 1)}>
                    Thử tải lại VietQR
                  </button>
                )}
              </section>
              <section className="cart-panel">
                <h2>D. Ghi chú đơn hàng</h2>
                <textarea
                  aria-label="Ghi chú đơn hàng"
                  rows={2}
                  maxLength={500}
                  value={note}
                  onChange={(e) => setNote(e.target.value)}
                  placeholder="Ghi chú thêm cho nhân viên giao hàng (ví dụ: Gọi trước 15 phút…)"
                />
              </section>
              <section className="cart-panel">
                <h2>E. Thông tin xuất hóa đơn</h2>
                <label className="tick">
                  <input
                    type="checkbox"
                    checked={invoice}
                    onChange={(e) => setInvoice(e.target.checked)}
                  />
                  Yêu cầu xuất hóa đơn điện tử VAT (công ty / cá nhân)
                </label>
                {invoice &&
                  Object.entries({
                    tenHoaDon: "Tên công ty / cá nhân",
                    maSoThue: "Mã số thuế (nếu có)",
                    diaChiHoaDon: "Địa chỉ xuất hóa đơn",
                  }).map(([key, label]) => (
                    <label className="field" key={key}>
                      {label}
                      <input
                        required={key !== "maSoThue"}
                        maxLength={
                          { tenHoaDon: 150, maSoThue: 30, diaChiHoaDon: 255 }[
                            key
                          ]
                        }
                        value={billing[key]}
                        onChange={(e) =>
                          setBilling({ ...billing, [key]: e.target.value })
                        }
                      />
                    </label>
                  ))}
              </section>
            </fieldset>
          </form>
          <Summary products={products} busy={isSubmitting}>
            <div className="agreement">
              <input
                aria-label="Đồng ý điều khoản mua hàng"
                form="shipping"
                type="checkbox"
                required
                checked={agreed}
                disabled={isSubmitting}
                onChange={(e) => setAgreed(e.target.checked)}
              />
              <span>
                Tôi đồng ý với{" "}
                <button
                  type="button"
                  aria-expanded={terms}
                  onClick={() => setTerms(!terms)}
                >
                  điều khoản mua hàng và chính sách bảo mật
                </button>{" "}
                của TechVina
              </span>
            </div>
            {terms && (
              <div className="conditions">
                Bạn xác nhận thông tin nhận hàng và thanh toán theo phương thức
                đã chọn. TechVina sử dụng thông tin bạn cung cấp để xử lý đơn,
                giao hàng và hỗ trợ yêu cầu hóa đơn.
              </div>
            )}
            {checkoutError && (
              <div className="co-error" role="alert">
                {checkoutError}
              </div>
            )}
            <button
              className="pay"
              form="shipping"
              type="submit"
              disabled={isSubmitting || book.busy || !quote.ready || !agreed}
            >
              {isSubmitting
                ? "Đang đặt hàng…"
                : payment === "COD"
                  ? "Đặt hàng"
                  : "Đặt hàng và nhận mã QR"}
            </button>
          </Summary>
        </div>
      )}
    </div>
  );
};
export default function CheckoutPage() {
  const { user } = useAuth();
  // ProtectedRoute đã kiểm tra đăng nhập. Chỉ khách hàng được tải địa chỉ và phương thức thanh toán.
  if (user?.vaiTro !== "CUSTOMER") return <Navigate to="/cart" replace />;
  return <Storefront>{() => <Checkout key={user?.cognitoSub} />}</Storefront>;
}
