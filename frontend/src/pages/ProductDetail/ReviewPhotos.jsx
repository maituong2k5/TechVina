import { useEffect, useState } from "react";
import Lightbox from "yet-another-react-lightbox";
import "yet-another-react-lightbox/styles.css";

function Preview({ file }) {
  const [url, setUrl] = useState();
  useEffect(() => {
    const src = URL.createObjectURL(file);
    setUrl(src);
    return () => URL.revokeObjectURL(src);
  }, [file]);
  return <img src={url} alt={file.name} />;
}

export function ReviewForm({ busy, onSend }) {
  const [files, setFiles] = useState([]);
  const [removeOld, setRemoveOld] = useState(false);
  const [error, setError] = useState("");
  function select(e) {
    const added = Array.from(e.target.files);
    e.target.value = "";
    if (!added.length) return;
    if (added.length + files.length > 4)
      return setError("Mỗi đánh giá được đính kèm tối đa 4 ảnh.");
    if (
      added.some(
        (f) =>
          !["image/png", "image/jpeg", "image/webp"].includes(f.type) ||
          !f.size ||
          f.size > 5 * 1024 * 1024,
      )
    )
      return setError(
        "Chọn ảnh JPG, PNG hoặc WebP hợp lệ, tối đa 5 MB mỗi ảnh.",
      );
    setError("");
    setRemoveOld(false);
    setFiles([...files, ...added]);
  }
  return (
    <form
      className="review-form"
      onSubmit={(e) => {
        e.preventDefault();
        const fields = e.currentTarget.elements;
        const text = fields.message.value.trim();
        if (!text) return setError("Vui lòng nhập nội dung đánh giá.");
        if (error) return;
        onSend(
          text,
          Number(fields.stars.value),
          files.length || removeOld ? files : null,
        );
      }}
    >
      <select aria-label="Số sao" name="stars" disabled={busy}>
        {[5, 4, 3, 2, 1].map((n) => (
          <option key={n} value={n}>
            {n} sao
          </option>
        ))}
      </select>
      <textarea
        name="message"
        required
        maxLength={2000}
        disabled={busy}
        placeholder="Chia sẻ trải nghiệm của bạn"
        aria-label="Nội dung đánh giá"
        onChange={() => setError("")}
      />
      <button className="primary" disabled={busy || !!error}>
        {busy ? "Đang lưu…" : "Gửi đánh giá"}
      </button>
      <div className="attachments">
        <label>
          Đính kèm ảnh{" "}
          <input
            type="file"
            multiple
            accept="image/jpeg,image/png,image/webp"
            disabled={busy || files.length >= 4}
            onChange={select}
          />
        </label>
        <div>
          Chọn tối đa 4 ảnh JPG, PNG hoặc WebP, mỗi ảnh tối đa 5 MB. Ảnh sẽ hiển
          thị công khai.
        </div>
        {error && (
          <div role="alert">
            {error}{" "}
            <button type="button" onClick={() => setError("")}>
              Đóng
            </button>
          </div>
        )}
        {files.length > 0 ? (
          <>
            <div className="review-images">
              {files.map((file, i) => (
                <button
                  type="button"
                  key={i}
                  disabled={busy}
                  aria-label={"Bỏ ảnh " + (i + 1)}
                  onClick={() => {
                    setFiles(files.filter((_, index) => index !== i));
                    setError("");
                  }}
                >
                  <Preview file={file} />
                  <span>×</span>
                </button>
              ))}
            </div>
            Ảnh mới sẽ thay thế toàn bộ ảnh cũ.
          </>
        ) : (
          <label>
            <input
              type="checkbox"
              checked={removeOld}
              disabled={busy}
              onChange={(e) => setRemoveOld(e.target.checked)}
            />{" "}
            Xóa ảnh đã đăng trước đó (nếu có)
          </label>
        )}
      </div>
    </form>
  );
}

export function ReviewImages({ ids }) {
  const [index, setIndex] = useState(-1);
  if (!ids?.length) return null;
  const slides = ids.map((id) => ({
    src: (import.meta.env.VITE_API_BASE_URL || "") + "/api/danh-gia/anh/" + id,
  }));
  return (
    <div className="review-images">
      {slides.map(({ src }, i) => (
        <button
          key={src}
          onClick={() => setIndex(i)}
          aria-label={"Phóng to ảnh đánh giá " + (i + 1)}
        >
          <img loading="lazy" alt={"Ảnh đánh giá " + (i + 1)} src={src} />
        </button>
      ))}
      <Lightbox
        slides={slides}
        index={Math.max(index, 0)}
        open={index >= 0}
        close={() => setIndex(-1)}
        carousel={{ finite: true }}
      />
    </div>
  );
}
