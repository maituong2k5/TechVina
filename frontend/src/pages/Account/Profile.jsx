import { useNavigate } from "react-router-dom";
import { useState } from "react";
import { FiMail, FiShield, FiCheckCircle } from "react-icons/fi";
import { FcGoogle } from "react-icons/fc";
import { useAuth } from "../../context/AuthContext";
import "./Profile.scss";

function googleStatus(user) {
  if (/^google_/i.test(user.username || "")) return true;
  try {
    const identities =
      typeof user.identities === "string"
        ? JSON.parse(user.identities)
        : user.identities;
    return Array.isArray(identities)
      ? identities.some((x) => x.providerName === "Google")
      : null;
  } catch {
    return null;
  }
}
function Methods({ user, security }) {
  const google = googleStatus(user);
  const native =
    user.username && !/^google_/i.test(user.username) && user.emailVerified;
  return (
    <div className="profile-methods">
      <div>
        <h2>Phương thức đăng nhập & bảo mật</h2>
        <button onClick={security}>
          <FiShield /> Quản lý bảo mật tài khoản
        </button>
      </div>
      <div className="profile-pair">
        <div>
          <FiMail />
          <div>
            <strong>Đăng nhập bằng Email</strong>
            {user.email}
          </div>
          <span className={native ? "verified" : ""}>
            {native ? "Đã xác thực" : "Chưa rõ"}
          </span>
        </div>
        <div>
          <FcGoogle />
          <div>
            <strong>Tài khoản Google</strong>
            {google && user.email}
          </div>
          <span className={google ? "linked" : ""}>
            {google
              ? "Đã liên kết"
              : google === false
                ? "Chưa liên kết"
                : "Chưa rõ"}
          </span>
        </div>
      </div>
    </div>
  );
}
export function ProfileForm({ user, customer, saveProfile, security }) {
  const [gender, setGender] = useState(customer.gioiTinh || "");
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const today = new Date().toLocaleDateString("sv-SE", {
    timeZone: "Asia/Ho_Chi_Minh",
  });
  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const values = Object.fromEntries(new FormData(form));
    const hoTen = values.hoTen.trim();
    const soDienThoai = values.soDienThoai
      .replace(/[ .-]/g, "")
      .replace(/^\+84/, "0");
    setError("");
    setNotice("");
    if (!hoTen) return setError("Vui lòng nhập họ và tên.");
    if (!/^0[35789]\d{8}$/.test(soDienThoai))
      return setError("Vui lòng nhập số di động Việt Nam hợp lệ.");
    setBusy(true);
    try {
      const result = await saveProfile({
        hoTen,
        soDienThoai,
        ngaySinh: values.ngaySinh || null,
        gioiTinh: gender || null,
      });
      form.elements.hoTen.value = result.hoTen;
      form.elements.soDienThoai.value = result.soDienThoai;
      setNotice("Đã lưu thay đổi.");
    } catch (e) {
      setError(
        e.message.includes("409")
          ? "Số điện thoại đã được sử dụng. Vui lòng kiểm tra lại."
          : "Không thể lưu thông tin. Vui lòng thử lại.",
      );
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="tv-profile">
      Quản lý và cập nhật thông tin cá nhân của bạn
      <form
        onSubmit={submit}
        onChange={() => {
          setNotice("");
          setError("");
        }}
      >
        <fieldset disabled={busy}>
          <label>
            Họ và tên <i>*</i>
            <input
              name="hoTen"
              required
              autoComplete="name"
              maxLength={30}
              placeholder="Họ và tên người nhận"
              defaultValue={customer.hoTen?.trim() === "Khách hàng" ? "" : customer.hoTen}
            />
          </label>
          <label>
            <span className="email-label">
              Địa chỉ email{" "}
              {user.emailVerified && (
                <span className="verified">
                  <FiCheckCircle /> Đã xác thực
                </span>
              )}
            </span>
            <input type="email" readOnly value={user.email} />
            <span className="hint">
              Email đăng nhập không thể chỉnh sửa trực tiếp tại đây. Để quản lý
              bảo mật tài khoản, vui lòng truy cập mục Bảo mật tài khoản.
            </span>
          </label>
          <div className="profile-pair">
            <label>
              Số điện thoại <i>*</i>
              <input
                name="soDienThoai"
                type="tel"
                autoComplete="tel"
                required
                maxLength={18}
                defaultValue={customer.soDienThoai || ""}
              />
            </label>
            <label>
              Ngày sinh <span>(không bắt buộc)</span>
              <input
                type="date"
                name="ngaySinh"
                autoComplete="bday"
                min="1000-01-01"
                max={today}
                defaultValue={customer.ngaySinh || ""}
              />
            </label>
          </div>
          <fieldset className="gender">
            <legend>
              Giới tính <span>(không bắt buộc)</span>
            </legend>
            {Object.entries({ Nam: "Nam", Nu: "Nữ", Khac: "Khác" }).map(
              ([value, label]) => (
                <label key={value}>
                  <input
                    type="radio"
                    name="gioiTinh"
                    value={value}
                    checked={gender === value}
                    onChange={() => setGender(value)}
                  />
                  {label}
                </label>
              ),
            )}
            {gender && (
              <button
                type="button"
                onClick={() => {
                  setGender("");
                  setNotice("");
                }}
              >
                Bỏ chọn
              </button>
            )}
          </fieldset>
          <div>
            <button className="profile-save" disabled={busy}>
              {busy ? "Đang lưu…" : "Lưu thay đổi"}
            </button>{" "}
            {notice && <span role="status">{notice}</span>}
            {error && <span role="alert">{error}</span>}
          </div>
        </fieldset>
      </form>
      <Methods user={user} security={security} />
    </div>
  );
}
function Profile() {
  const navigate = useNavigate();
  const security = () => navigate("/account/security");
  const { user, customer, profileError, retryProfile, saveProfile } = useAuth();
  if (user?.vaiTro !== "CUSTOMER")
    return (
      <p>
        {user?.hoTen} · {user?.email}
      </p>
    );
  if (profileError)
    return (
      <p role="alert">
        Không tải được hồ sơ. <button onClick={retryProfile}>Thử lại</button>
      </p>
    );
  if (!customer) return <p role="status">Đang tải thông tin tài khoản…</p>;
  return <ProfileForm {...{ user, customer, saveProfile, security }} />;
}

export default function ProfilePage() {
  return (
    <section className="mo-box">
      <h1>Thông tin tài khoản</h1>
      <Profile />
    </section>
  );
}
