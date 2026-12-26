import { addressLabels } from "../../features/addresses/useAddressBook";
import { FiTrash2 } from "react-icons/fi";
export function AddressBook({ book }) {
  const { rows, local, selected, choose, change, busy } = book;
  return (
    <div className="address-book">
      <div className="co-heading">
        <strong>Địa chỉ nhận hàng</strong>
        <button type="button" disabled={busy} onClick={() => choose(null)}>
          + Thêm địa chỉ
        </button>
      </div>
      {!!rows.length && (
        <div className="co-pair saved">
          {rows.map((row) => {
            const { id, info } = row;
            return (
              <div key={id} className="address-card">
                <label className="choice">
                  <input
                    type="radio"
                    name="saved"
                    checked={selected === id}
                    disabled={busy}
                    onChange={() => choose(row)}
                  />
                  <span>
                    <strong>
                      {info.hoTenNguoiNhan}{" "}
                      {addressLabels[row.label] && (
                        <span>· {addressLabels[row.label]} </span>
                      )}
                      {row.macDinh && (
                        <span className="default-badge">Mặc định</span>
                      )}
                    </strong>
                    {info.soDienThoaiNguoiNhan}
                    <br />
                    {[
                      info.diaChiChiTiet,
                      info.phuongXa,
                      info.quanHuyen,
                      info.tinhThanh,
                    ]
                      .filter(Boolean)
                      .join(", ")}
                  </span>
                </label>
                <div className="address-buttons">
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => {
                      choose(row);
                      document
                        .querySelector('#shipping [name="hoTenNguoiNhan"]')
                        ?.focus();
                    }}
                  >
                    Sửa
                  </button>
                  {!row.macDinh && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => change("default", id)}
                    >
                      Đặt mặc định
                    </button>
                  )}
                  <button
                    type="button"
                    disabled={busy}
                    aria-label={`Xóa địa chỉ của ${info.hoTenNguoiNhan}`}
                    title="Xóa địa chỉ"
                    onClick={() => change("delete", id)}
                  >
                    <FiTrash2 aria-hidden="true" /> Xóa
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
      {!!local.length && (
        <details>
          <summary>Địa chỉ trên thiết bị này</summary>
          {local.map((row, i) => (
            <button
              key={i}
              type="button"
              disabled={busy}
              onClick={() => choose(row)}
            >
              {row.info.hoTenNguoiNhan} · {row.info.diaChiChiTiet},{" "}
              {row.info.tinhThanh}
            </button>
          ))}
        </details>
      )}
      {busy && <div role="status">Đang cập nhật sổ địa chỉ…</div>}
      {book.error && (
        <div role="alert">
          {book.error}{" "}
          <button type="button" onClick={book.retry}>
            Tải lại
          </button>
        </div>
      )}
      {book.message && (
        <div className="stock" role="status">
          {book.message}
        </div>
      )}
    </div>
  );
}
