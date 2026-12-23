import { ReviewForm, ReviewImages } from "./ReviewPhotos";
import { useEffect, useState } from "react";
import { useAuth } from "../../context/AuthContext";

import service from "../../services/productService";
function Composer({ placeholder, label, onSend, busy }) {
  return (
    <form
      onSubmit={async (e) => {
        e.preventDefault();
        const form = e.currentTarget;
        const text = form.elements.message.value.trim();
        if (text) {
          const sent = await onSend(text);
          if (sent && form.isConnected) form.reset();
        }
      }}
    >
      <textarea
        required
        name="message"
        maxLength={2000}
        disabled={busy}
        placeholder={placeholder}
        aria-label={placeholder}
      />
      <button className="primary" disabled={busy}>
        {label}
      </button>
    </form>
  );
}
function Author({ name, date, children }) {
  return (
    <div className="author">
      <span>
        {name
          .split(" ")
          .slice(-2)
          .map((x) => x[0])}
      </span>
      <div>
        <b>{name}</b> {children}
      </div>
      <time>{date}</time>
    </div>
  );
}
function Review({ row, onVote }) {
  const { accessToken, user, isAuthenticated, isLoading, dangNhap } = useAuth();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  async function vote() {
    if (pending || isLoading) return;
    setPending(true);
    setError("");
    try {
      if (!isAuthenticated) {
        await dangNhap();
        return;
      }
      if (!accessToken || user?.vaiTro !== "CUSTOMER") {
        setError("Vui lòng dùng tài khoản khách hàng.");
        return;
      }
      const result = await service.vote(
        row.maDanhGia,
        accessToken,
        !row.huuIch.daChon,
      );
      onVote(result);
    } catch {
      setError("Không thể cập nhật lượt Hữu ích. Vui lòng thử lại.");
    } finally {
      setPending(false);
    }
  }
  return (
    <article>
      <Author
        name={row.hoTen}
        date={row.ngayTao.split("-").reverse().join("/")}
      >
        <div className="stars" aria-label={row.soSao + " sao"}>
          {"★".repeat(row.soSao)}
          {"☆".repeat(5 - row.soSao)}
        </div>
      </Author>
      <p>{row.noiDung}</p>
      <ReviewImages ids={row.anh} />
      <button
        disabled={pending || isLoading}
        aria-pressed={row.huuIch.daChon}
        onClick={vote}
        title={
          isAuthenticated
            ? "Đánh dấu hoặc bỏ đánh dấu"
            : "Đăng nhập để đánh dấu hữu ích"
        }
      >
        <i
          className={
            row.huuIch.daChon
              ? "bi bi-hand-thumbs-up-fill"
              : "bi bi-hand-thumbs-up"
          }
        />{" "}
        Hữu ích ({row.huuIch.soLuot})
      </button>
      {error && <p role="alert">{error}</p>}
    </article>
  );
}

function QuestionEditor({ id, parent, onSaved }) {
  const { accessToken, user, isAuthenticated, isLoading, dangNhap } = useAuth();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [open, setOpen] = useState(false);
  const label = parent ? "Trả lời" : "Gửi câu hỏi";
  async function login() {
    setBusy(true);
    try {
      await dangNhap();
    } catch {
      setError("Không thể mở trang đăng nhập. Vui lòng thử lại.");
      setBusy(false);
    }
  }
  async function send(text) {
    if (busy || !accessToken || !isAuthenticated) return false;
    setBusy(true);
    setError("");
    try {
      await service.sendQuestion(id, accessToken, text, parent);
      setOpen(false);
      onSaved();
      return true;
    } catch (e) {
      setError(
        e.message.includes("401")
          ? "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
          : e.message.includes("403")
            ? "Tài khoản chưa được liên kết hoặc không có quyền gửi."
            : e.message.includes("404")
              ? "Sản phẩm hoặc câu hỏi không còn hiển thị."
              : "Gửi không thành công. Vui lòng thử lại.",
      );
      return false;
    } finally {
      setBusy(false);
    }
  }
  if (isLoading) return null;
  if (!isAuthenticated)
    return (
      <div className="mt-2">
        <button disabled={busy} onClick={login}>
          {parent ? "Đăng nhập để trả lời" : "Đăng nhập để đặt câu hỏi"}
        </button>
        {error && <p role="alert">{error}</p>}
      </div>
    );
  if (!parent && user?.vaiTro !== "CUSTOMER") return null;
  return (
    <>
      {parent && (
        <button disabled={busy} onClick={() => setOpen(!open)}>
          {open ? "Hủy" : "↩ Trả lời"}
        </button>
      )}
      {(!parent || open) && (
        <Composer
          key={user?.cognitoSub}
          busy={busy || !accessToken}
          label={busy ? "Đang gửi…" : label}
          placeholder={
            parent
              ? "Nhập câu trả lời của bạn"
              : "Nhập câu hỏi của bạn về sản phẩm…"
          }
          onSend={send}
        />
      )}
      {error && <p role="alert">{error}</p>}
    </>
  );
}
function Message({ item, children }) {
  return (
    <Author
      name={item.hoTen}
      date={item.ngayTao.split("-").reverse().join("/")}
    >
      {item.staff && <span className="good">Nhân viên TechVina</span>}
      <p>{item.noiDung}</p>
      {children}
    </Author>
  );
}
function QuestionPage({ id, before }) {
  const [page, setPage] = useState(null);
  const [expanded, setExpanded] = useState(false);
  const [failed, setFailed] = useState(false);
  const [retry, refresh] = useState(0);
  const [notice, setNotice] = useState("");
  useEffect(() => {
    const controller = new AbortController();
    setFailed(false);
    service
      .questions(id, before, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setPage(data);
      })
      .catch(() => {
        if (!controller.signal.aborted) setFailed(true);
      });
    return () => controller.abort();
  }, [id, before, retry]);
  if (failed)
    return (
      <p role="alert">
        Không thể tải câu hỏi.{" "}
        <button onClick={() => refresh((x) => x + 1)}>Thử lại</button>
      </p>
    );
  if (!page) return <p role="status">Đang tải câu hỏi…</p>;
  return (
    <>
      {notice && <p role="status">{notice}</p>}
      {!before && !page.items.length && <p>Chưa có câu hỏi nào.</p>}
      {page.items.map(({ question, replies }) => (
        <article key={question.id}>
          <Message item={question}>
            <QuestionEditor
              id={id}
              parent={question.id}
              onSaved={() => {
                setNotice("Đã gửi câu trả lời.");
                refresh((x) => x + 1);
              }}
            />
          </Message>
          {replies.map((reply) => (
            <div key={reply.id} className="answer">
              <Message item={reply} />
            </div>
          ))}
        </article>
      ))}
      {page.hasMore &&
        (expanded ? (
          <QuestionPage id={id} before={page.items.at(-1).question.id} />
        ) : (
          <button className="more" onClick={() => setExpanded(true)}>
            Xem thêm bình luận ﹀
          </button>
        ))}
    </>
  );
}
function Questions({ id, name }) {
  const [revision, refresh] = useState(0);
  return (
    <section className="panel community" id="questions">
      <h2>Hỏi đáp về {name}</h2>
      Đặt câu hỏi về cấu hình, phụ kiện hoặc chính sách bảo hành. Nội dung sẽ
      hiển thị công khai, vui lòng không ghi thông tin liên hệ.
      <QuestionEditor id={id} onSaved={() => refresh((n) => n + 1)} />
      {revision > 0 && <p role="status">Đã gửi câu hỏi.</p>}
      <QuestionPage key={revision} id={id} />
    </section>
  );
}
export default function Community(props) {
  const { user } = useAuth();
  return <CommunityContent key={user?.cognitoSub ?? "guest"} {...props} />;
}

function CommunityContent({ name, id, setRating }) {
  const { isAuthenticated, isLoading, dangNhap, accessToken, user } = useAuth();
  const [redirecting, setRedirecting] = useState(false);
  const [loginError, setLoginError] = useState(false);
  const [rows, setRows] = useState([]);
  const [withImages, setWithImages] = useState(0);
  const [filter, choose] = useState(0);
  const [writing, toggle] = useState(() => window.location.hash === "#write-review" && isAuthenticated);
  useEffect(() => {
    if (window.location.hash !== "#write-review") return;
    const frame = requestAnimationFrame(() => document.getElementById("reviews")?.scrollIntoView());
    return () => cancelAnimationFrame(frame);
  }, [id]);
  async function handleWriteReview() {
    setLoginError(false);
    setNotice("");
    if (isAuthenticated) {
      toggle(!writing);
      return;
    }
    setRedirecting(true);
    try {
      await dangNhap();
    } catch {
      setLoginError(true);
      setRedirecting(false);
    }
  }

  const [offset, more] = useState(0);
  const [revision, refresh] = useState(0);
  const [counts, setCounts] = useState([0, 0, 0, 0, 0]);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState("");
  const total = counts.reduce((a, b) => a + b, 0);
  const average = total
    ? counts.reduce((a, b, i) => a + b * (5 - i), 0) / total
    : 0;
  useEffect(() => {
    setRating({ soLuotDanhGia: total, diemTrungBinh: average });
  }, [total, average, setRating]);
  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    setLoading(true);
    setFailed(false);
    service
      .reviews(id, filter, offset, signal, accessToken)
      .then(({ items, counts, withImages }) => {
        if (signal.aborted) return;
        setRows((old) =>
          offset
            ? [
                ...new Map(
                  [...old, ...items].map((r) => [r.maDanhGia, r]),
                ).values(),
              ]
            : items,
        );
        setCounts(counts);
        setWithImages(withImages);
      })
      .catch(() => {
        if (!signal.aborted) setFailed(true);
      })
      .finally(() => {
        if (!signal.aborted) setLoading(false);
      });
    return () => controller.abort();
  }, [id, filter, offset, revision, accessToken]);
  async function saveReview(text, stars, photos) {
    if (busy || isLoading || !isAuthenticated || !accessToken) return;
    setBusy(true);
    setNotice("");
    try {
      const result = await service.saveReview(
        id,
        accessToken,
        stars,
        text,
        photos,
      );
      setNotice(
        result.hienThi
          ? "Đã lưu đánh giá của bạn."
          : "Đã lưu đánh giá. Nội dung hiện đang được ẩn.",
      );
      toggle(false);
      choose(0);
      more(0);
      refresh((n) => n + 1);
    } catch (error) {
      setNotice(
        error.message.includes("401")
          ? "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
          : error.message.includes("403")
            ? "Bạn cần tài khoản khách hàng đang hoạt động để đánh giá."
            : /400|413|415/.test(error.message)
              ? "Kiểm tra nội dung và ảnh. Ảnh phải hợp lệ, không quá 5 MB, 12 triệu điểm ảnh và 6.000 px mỗi chiều."
              : "Không thể lưu đánh giá. Vui lòng thử lại.",
      );
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <section className="panel community" id="reviews">
        <div className="split">
          <h2>Đánh giá {name}</h2>
          <button
            className="primary"
            disabled={busy || isLoading || redirecting}
            onClick={handleWriteReview}
          >
            {redirecting
              ? "Đang chuyển đến trang đăng nhập…"
              : isAuthenticated || isLoading
                ? "✎ Viết đánh giá"
                : "Đăng nhập để viết đánh giá"}
          </button>
        </div>
        {loginError && (
          <p role="alert">Không thể mở trang đăng nhập. Vui lòng thử lại.</p>
        )}
        {notice && <p role="status">{notice}</p>}
        {writing &&
          isAuthenticated &&
          !isLoading &&
          (user?.vaiTro === "CUSTOMER" && accessToken ? (
            <>
              <p>
                Mỗi tài khoản có một đánh giá cho sản phẩm này. Gửi lại sẽ thay
                thế đánh giá trước đó.
              </p>
              <ReviewForm
                key={user.cognitoSub}
                busy={busy}
                onSend={saveReview}
              />
            </>
          ) : (
            <p>Vui lòng dùng tài khoản khách hàng để đánh giá.</p>
          ))}
        {!!total && (
          <>
            <div className="summary">
              <div>
                <b>{average.toFixed(1)}</b> / 5
                <div className="stars">
                  {"★".repeat(Math.round(average))}
                  {"☆".repeat(5 - Math.round(average))}
                </div>
                {total} đánh giá
              </div>
              <div>
                {counts.map((n, i) => (
                  <div key={i}>
                    {5 - i} sao <progress max={total} value={n} />
                    {n}
                  </div>
                ))}
              </div>
            </div>
            <div className="line">
              {[total, ...counts, withImages].map((n, i) => {
                const s = i === 6 ? "photos" : i ? 6 - i : 0;
                return (
                  <button
                    key={s}
                    aria-pressed={filter === s}
                    onClick={() => {
                      if (s !== filter) {
                        setRows([]);
                        choose(s);
                        more(0);
                      }
                    }}
                  >
                    {s === "photos" ? "Có hình ảnh" : s ? s + " sao" : "Tất cả"}{" "}
                    ({n})
                  </button>
                );
              })}
            </div>
          </>
        )}
        {rows.map((r) => (
          <Review
            key={r.maDanhGia}
            row={r}
            onVote={(huuIch) =>
              setRows((old) =>
                old.map((item) =>
                  item.maDanhGia === r.maDanhGia ? { ...item, huuIch } : item,
                ),
              )
            }
          />
        ))}
        {loading ? (
          <p role="status">Đang tải đánh giá…</p>
        ) : failed ? (
          <p role="alert">
            Không thể tải đánh giá.{" "}
            <button onClick={() => refresh((n) => n + 1)}>Thử lại</button>
          </p>
        ) : !rows.length ? (
          <p>
            {filter === "photos"
              ? "Chưa có đánh giá kèm hình ảnh."
              : "Chưa có đánh giá."}
          </p>
        ) : (
          rows.length <
            (filter === "photos"
              ? withImages
              : filter
                ? counts[5 - filter]
                : total) && (
            <button className="more" onClick={() => more(offset + 3)}>
              Xem thêm đánh giá ﹀
            </button>
          )
        )}
      </section>
      <Questions id={id} name={name} />
    </>
  );
}
