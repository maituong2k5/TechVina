import { useEffect, useState } from "react";
import {
  Link,
  useParams,
  useSearchParams,
  useNavigate,
} from "react-router-dom";
import Dropdown from "react-bootstrap/Dropdown";
import {
  FiChevronDown,
  FiChevronLeft,
  FiChevronRight,
  FiFilter,
  FiX,
} from "react-icons/fi";
import { Storefront } from "../../layouts/storefront/Storefront";
import { phonePath } from "../../features/catalog/catalog";
import service from "../../services/productService";
import {
  filterOptions,
  filterPhones,
  listingItem,
  optionCounts,
  sorts,
} from "../../features/catalog/catalogFilters";
import "./PhoneList.scss";

const pageSize = 20;
export default function PhoneList() {
  return (
    <Storefront>
      {({ brands, grid }) => <Results brands={brands} grid={grid} />}
    </Storefront>
  );
}

function Results({ brands, grid }) {
  const [openGroup, setOpenGroup] = useState(null);
  const { brand } = useParams();
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [items, setItems] = useState([]);
  const [status, setStatus] = useState("loading");
  const [attempt, retry] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setStatus("loading");
    service
      .phoneList(controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return;
        setItems(data.map(listingItem));
        setStatus("ready");
      })
      .catch(() => {
        if (!controller.signal.aborted) setStatus("error");
      });
    return () => controller.abort();
  }, [attempt]);
  const names = [...new Set([...brands, ...items.map((p) => p.brand)])];
  const groups = filterOptions(items, names);
  const selected = Object.fromEntries(
    groups.map(([key]) => [
      key,
      key === "hang" && brand ? [brand.toLowerCase()] : params.getAll(key),
    ]),
  );
  const q = params.get("q") || "";
  const sort = sorts.find(([key]) => key === params.get("sort")) || sorts[0];
  const phones = filterPhones(items, selected, q, sort);
  const counts = openGroup ? optionCounts(items, selected, q, openGroup) : null;
  const pages = Math.ceil(phones.length / pageSize);
  const page = Math.max(
    1,
    Math.min(pages, parseInt(params.get("page"), 10) || 1),
  );
  const start = (page - 1) * pageSize;
  const shown = phones.slice(start, start + pageSize);
  const current = names.find((b) => b.toLowerCase() === brand?.toLowerCase());
  const heading = q
    ? "Kết quả cho “" + q + "”"
    : brand?.toLowerCase() === "apple"
      ? "Điện thoại iPhone"
      : brand
        ? "Điện thoại " + (current || brand)
        : "Điện thoại chính hãng";
  useEffect(() => {
    const old = document.title;
    document.title = heading + " | TechVina";
    return () => {
      document.title = old;
    };
  }, [heading]);
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" });
  }, [brand, q, page]);
  function update(changes) {
    const next = { ...selected, q, sort: sort[0], page: 1, ...changes };
    const url = new URLSearchParams();
    for (const [key] of groups) {
      if (key === "hang" && next.hang.length === 1) continue;
      next[key].forEach((v) => url.append(key, v));
    }
    if (next.q) url.set("q", next.q);
    if (next.sort !== "popular") url.set("sort", next.sort);
    if (next.page > 1) url.set("page", next.page);
    navigate(
      phonePath({ hang: next.hang.length === 1 ? next.hang[0] : null }) +
        (url.size ? "?" + url : ""),
    );
  }
  function toggle(key, value) {
    const list = selected[key];
    update({
      [key]: list.includes(value)
        ? list.filter((v) => v !== value)
        : [...list, value],
    });
  }
  const chips = groups.flatMap(([key, , options]) =>
    selected[key].map((v) => [
      key,
      v,
      options.find(([value]) => value === v)?.[1] || v,
    ]),
  );
  if (q) chips.push(["q", q, q]);
  return (
    <div className="tv-wrap phone-list">
      <div className="crumbs">
        <Link to="/">Trang chủ</Link>
        <FiChevronRight />
        <Link to="/dien-thoai">Điện thoại</Link>
        {brand && (
          <>
            <FiChevronRight />
            <b>{current || brand}</b>
          </>
        )}
      </div>
      <h1>{heading}</h1>
      <p>
        {current
          ? "Khám phá các mẫu điện thoại " + current + "."
          : "Khám phá điện thoại từ các thương hiệu hàng đầu."}{" "}
        Lọc theo ngân sách và cấu hình để tìm chiếc máy phù hợp.
      </p>
      <div className="tv-brands">
        <strong>Thương hiệu</strong>
        {names.map((b) => (
          <Link
            key={b}
            data-brand={b.toLowerCase()}
            aria-current={current === b ? "page" : undefined}
            to={phonePath({ hang: b })}
          >
            {b}
          </Link>
        ))}
      </div>
      <div className="filters">
        <div className="filter-row">
          <b>
            <FiFilter /> Bộ lọc
          </b>
          {groups.map(([key, title, options], index) => (
            <Dropdown
              key={key}
              autoClose="outside"
              onToggle={(open) => setOpenGroup(open ? key : null)}
              align={index > 3 ? "end" : "start"}
            >
              <Dropdown.Toggle
                as="button"
                id={"filter-" + key}
                data-active={!!selected[key].length}
              >
                <span>
                  {title}
                  {selected[key].length > 0 &&
                    " (" + selected[key].length + ")"}
                </span>{" "}
                <FiChevronDown />
              </Dropdown.Toggle>
              <Dropdown.Menu aria-labelledby={"filter-" + key}>
                <div className="filter-heading">
                  <strong>{title}</strong>
                  <button
                    type="button"
                    disabled={!selected[key].length}
                    onClick={() => update({ [key]: [] })}
                  >
                    Bỏ chọn
                  </button>
                </div>
                {options.map(([v, label]) => (
                  <label key={v}>
                    <input
                      type="checkbox"
                      checked={selected[key].includes(v)}
                      onChange={() => toggle(key, v)}
                    />
                    <span>{label}</span>
                    <small>{counts?.get(v) ?? 0}</small>
                  </label>
                ))}
                {!options.length && <span>Chưa có dữ liệu</span>}
              </Dropdown.Menu>
            </Dropdown>
          ))}
        </div>
        {!!chips.length && (
          <div className="chips">
            <b>Đang lọc:</b>
            {chips.map(([key, v, label]) => (
              <button
                key={key + v}
                aria-label={"Bỏ lọc " + label}
                onClick={() =>
                  key === "q" ? update({ q: "" }) : toggle(key, v)
                }
              >
                {label} <FiX />
              </button>
            ))}
            <Link to="/dien-thoai">Xóa tất cả</Link>
          </div>
        )}
      </div>
      {status === "loading" ? (
        <p role="status">Đang tải điện thoại…</p>
      ) : status === "error" ? (
        <p role="alert">
          Không thể tải danh sách điện thoại.{" "}
          <button onClick={() => retry((n) => n + 1)}>Thử lại</button>
        </p>
      ) : (
        <>
          <div className="result-head">
            <div aria-live="polite">
              <h2>{phones.length} điện thoại</h2>
              {!!shown.length &&
                "Hiển thị " +
                  (start + 1) +
                  "–" +
                  (start + shown.length) +
                  " trong " +
                  phones.length +
                  " kết quả"}
            </div>
            <div className="sort">
              <b>Sắp xếp:</b>
              {sorts.map(([key, label]) => (
                <button
                  key={key}
                  aria-pressed={sort[0] === key}
                  onClick={() => update({ sort: key })}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>
          {shown.length ? (
            grid(shown)
          ) : (
            <div className="no-results">
              <h2>Chưa có điện thoại phù hợp</h2>Thử bỏ bớt bộ lọc hoặc{" "}
              <Link to="/dien-thoai">xem tất cả điện thoại</Link>.
            </div>
          )}
          {pages > 1 && (
            <nav className="pagination-list" aria-label="Phân trang">
              <button
                disabled={page === 1}
                onClick={() => update({ page: page - 1 })}
              >
                <FiChevronLeft /> Trước
              </button>
              {Array.from({ length: pages }, (_, i) => i + 1)
                .filter((n) => Math.abs(n - page) <= 2)
                .map((n) => (
                  <button
                    aria-current={page === n ? "page" : undefined}
                    key={n}
                    onClick={() => update({ page: n })}
                  >
                    {n}
                  </button>
                ))}
              <button
                disabled={page === pages}
                onClick={() => update({ page: page + 1 })}
              >
                Sau <FiChevronRight />
              </button>
            </nav>
          )}
        </>
      )}
      <div className="buy-guide">
        <div>
          <small>Cẩm nang TechVina</small>
          <h2>Chọn điện thoại phù hợp</h2>Ba điều nên cân nhắc trước khi mua.
        </div>
        <div>
          <b>01</b>
          <strong>Bắt đầu từ nhu cầu</strong>Ưu tiên pin và màn hình dễ đọc khi
          dùng hằng ngày. Nếu chơi game, hãy so sánh chipset và khả năng tản
          nhiệt.
        </div>
        <div>
          <b>02</b>
          <strong>Chọn đủ dung lượng</strong>128 GB thường đủ cho ứng dụng và
          ảnh cơ bản. Chọn 256 GB nếu quay video 4K hoặc tải nhiều trò chơi.
        </div>
        <div>
          <b>03</b>
          <strong>Kiểm tra trước khi mua</strong>So sánh giá theo cùng dung
          lượng. Xem thời hạn bảo hành và điều kiện đổi trả dành cho đúng mẫu
          máy.
        </div>
      </div>
    </div>
  );
}
