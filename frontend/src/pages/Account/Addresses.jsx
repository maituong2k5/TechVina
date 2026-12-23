import { useState, useEffect, useRef } from "react";
import { FiCheckCircle, FiX } from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import {
  addressLabels,
  useAddressBook,
} from "../../features/addresses/useAddressBook";
import {
  getProvinces,
  getDistricts,
  getWards,
  getOldWards,
} from "../../services/addressApi";
import "./Addresses.scss";

function Region({ title, value, load, parent, onChange }) {
  const [options, setOptions] = useState(null);
  const [manual, setManual] = useState(false);
  useEffect(() => {
    let active = true;
    if (parent != null)
      load(parent)
        .then((rows) => {
          if (active) setOptions(rows);
        })
        .catch(() => {
          if (active) setManual(true);
        });
    return () => {
      active = false;
    };
  }, [load, parent]);
  return (
    <label>
      {title}
      {manual || parent == null || options?.length === 0 ? (
        <input
          required
          maxLength={100}
          value={value}
          onChange={(e) => onChange(e.target.value, null)}
        />
      ) : (
        <select
          required
          value={value}
          onChange={(e) =>
            onChange(
              e.target.value,
              options?.find((o) => o.label === e.target.value)?.value ?? null,
            )
          }
        >
          <option value="">
            {options ? "Chọn " + title.toLowerCase() : "Đang tải…"}
          </option>
          {value && !options?.some((o) => o.label === value) && (
            <option>{value}</option>
          )}
          {options?.map((o) => (
            <option key={o.value}>{o.label}</option>
          ))}
        </select>
      )}
    </label>
  );
}
function Editor({ row, book, close }) {
  const dialog = useRef(null);
  const [mode, setMode] = useState(row.mode || "new");
  const [region, setRegion] = useState({
    city: row.info.tinhThanh || "",
    district: row.info.quanHuyen || "",
    ward: row.info.phuongXa || "",
    provinceCode: row.province,
    districtCode: row.district,
  });
  const old = mode === "old";
  useEffect(() => {
    const node = dialog.current;
    node.showModal();
    return () => node.close();
  }, []);
  async function submit(e) {
    e.preventDefault();
    const { label, ...fields } = Object.fromEntries(
      new FormData(e.currentTarget),
    );
    const info = {
      ...fields,
      tinhThanh: region.city,
      quanHuyen: old ? region.district : "",
      phuongXa: region.ward,
    };
    info.soDienThoaiNguoiNhan = info.soDienThoaiNguoiNhan
      .replace(/[ .-]/g, "")
      .replace(/^\+84/, "0");
    if (!/^0\d{9}$/.test(info.soDienThoaiNguoiNhan))
      return book.warn(
        "Vui lòng nhập số điện thoại gồm 10 chữ số, bắt đầu bằng 0.",
      );
    if (
      Object.entries(info).some(
        ([key, v]) => (old || key !== "quanHuyen") && !v.trim(),
      )
    )
      return book.warn("Vui lòng điền đầy đủ thông tin.");
    if (
      await book.change("save", row.id, {
        info,
        mode,
        province: region.provinceCode ?? null,
        district: old ? (region.districtCode ?? null) : null,
        label: label || null,
      })
    )
      close();
  }
  return (
    <dialog
      className="address-edit"
      ref={dialog}
      aria-labelledby="address-title"
      onCancel={(e) => {
        e.preventDefault();
        if (!book.busy) close();
      }}
    >
      <div>
        <h2 id="address-title">
          {row.id ? "Chỉnh sửa địa chỉ" : "Thêm địa chỉ mới"}
        </h2>
        <button disabled={book.busy} onClick={close} aria-label="Đóng">
          <FiX />
        </button>
      </div>
      <form onSubmit={submit}>
        <fieldset disabled={book.busy}>
          <label>
            Họ và tên người nhận
            <input
              name="hoTenNguoiNhan"
              defaultValue={row.info.hoTenNguoiNhan}
              required
              maxLength={100}
            />
          </label>
          <label>
            Số điện thoại
            <input
              name="soDienThoaiNguoiNhan"
              type="tel"
              defaultValue={row.info.soDienThoaiNguoiNhan}
              required
              maxLength={20}
            />
          </label>
          <label className="wide">
            Email nhận hàng
            <input
              name="emailNhanHang"
              type="email"
              required
              maxLength={254}
              defaultValue={row.info.emailNhanHang}
            />
          </label>
          <label>
            Nhãn địa chỉ
            <select name="label" defaultValue={row.label || ""}>
              <option value="" disabled={!!row.label}>
                Chưa phân loại
              </option>
              {Object.entries(addressLabels).map(([id, text]) => (
                <option key={id} value={id}>
                  {text}
                </option>
              ))}
            </select>
          </label>
          <label>
            Hệ thống địa chỉ
            <select
              value={mode}
              onChange={(e) => {
                setMode(e.target.value);
                setRegion({ city: "", district: "", ward: "" });
              }}
            >
              <option value="new">Sau sáp nhập</option>
              <option value="old">Trước sáp nhập</option>
            </select>
          </label>
          <Region
            key={mode}
            title="Tỉnh / Thành phố"
            value={region.city}
            load={getProvinces}
            parent={mode}
            onChange={(city, provinceCode) =>
              setRegion({ city, provinceCode, district: "", ward: "" })
            }
          />
          {old && (
            <Region
              key={"d" + region.provinceCode}
              title="Quận / Huyện"
              value={region.district}
              load={getDistricts}
              parent={region.provinceCode}
              onChange={(district, districtCode) =>
                setRegion({ ...region, district, districtCode, ward: "" })
              }
            />
          )}
          <Region
            key={mode + "w" + region.provinceCode + "-" + region.districtCode}
            title="Phường / Xã"
            value={region.ward}
            load={old ? getOldWards : getWards}
            parent={old ? region.districtCode : region.provinceCode}
            onChange={(ward) => setRegion({ ...region, ward })}
          />
          <label className="wide">
            Địa chỉ cụ thể
            <input
              name="diaChiChiTiet"
              required
              maxLength={255}
              defaultValue={row.info.diaChiChiTiet}
              placeholder="Số nhà, tên đường…"
            />
          </label>
          {book.error && (
            <div role="alert" className="wide">
              {book.error}
            </div>
          )}
          <div className="wide">
            <button type="button" onClick={close}>
              Hủy
            </button>
            <button className="address-primary">
              {book.busy ? "Đang lưu…" : "Lưu địa chỉ"}
            </button>
          </div>
        </fieldset>
      </form>
    </dialog>
  );
}
export function AddressList({ book, user, customer }) {
  const [edit, setEdit] = useState(null);
  function open(row) {
    book.warn("");
    setEdit(
      row
        ? {
            ...row,
            info: {
              ...row.info,
              emailNhanHang: row.info.emailNhanHang || user.email,
            },
          }
        : {
            info: {
              hoTenNguoiNhan: user.hoTen,
              soDienThoaiNguoiNhan: customer?.soDienThoai,
              emailNhanHang: user.email,
            },
          },
    );
  }
  return (
    <div className="address-list">
      <section className="mo-box address-head">
        <div>
          <h1>Địa chỉ của tôi</h1>Quản lý địa chỉ nhận hàng của bạn
        </div>
        <button
          className="address-primary"
          disabled={book.busy}
          onClick={() => open()}
        >
          + Thêm địa chỉ mới
        </button>
      </section>
      {edit && (
        <Editor
          row={edit}
          book={book}
          close={() => {
            book.warn("");
            setEdit(null);
          }}
        />
      )}
      {!edit &&
        (book.error ? (
          <div role="alert">
            {book.error} <button onClick={book.retry}>Tải lại</button>
          </div>
        ) : (
          book.message && <div role="status">{book.message}</div>
        ))}
      {!book.rows.length && !book.error && (
        <section className="mo-box">
          {book.busy
            ? "Đang tải địa chỉ…"
            : "Bạn chưa lưu địa chỉ nhận hàng nào."}
        </section>
      )}
      {book.rows.map((row) => {
        const { id, info, mode, label, macDinh } = row;
        return (
          <article className="mo-box" key={id}>
            <div className="address-top">
              <strong>{info.hoTenNguoiNhan}</strong>
              <span>
                {info.soDienThoaiNguoiNhan.replace(
                  /^(\d{4})(\d{3})(\d{3})$/,
                  "$1 $2 $3",
                )}
              </span>
              {macDinh && (
                <span className="address-default">
                  <FiCheckCircle /> Mặc định
                </span>
              )}
              <div>
                {addressLabels[label] && (
                  <span className={label}>{addressLabels[label]}</span>
                )}
                <span>Địa chỉ {mode === "old" ? "trước" : "sau"} sáp nhập</span>
              </div>
            </div>
            <p>
              {[
                info.diaChiChiTiet,
                info.phuongXa,
                info.quanHuyen,
                info.tinhThanh,
              ]
                .filter(Boolean)
                .join(", ")}
            </p>
            <div className="address-buttons">
              <button disabled={book.busy} onClick={() => open(row)}>
                Chỉnh sửa
              </button>
              <button
                disabled={book.busy}
                onClick={() => book.change("delete", id)}
              >
                Xóa
              </button>
              {!macDinh && (
                <button
                  disabled={book.busy}
                  onClick={() => book.change("default", id)}
                >
                  Đặt làm mặc định
                </button>
              )}
            </div>
          </article>
        );
      })}
    </div>
  );
}
export default function Addresses() {
  const { user, customer, accessToken } = useAuth();
  const book = useAddressBook(user, accessToken, () => {});
  return <AddressList {...{ book, user, customer }} />;
}
