import { useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FiSearch } from "react-icons/fi";
import service from "../../services/productService";
import { listingItem, suggestions } from "./catalogFilters";
import { money, phonePath } from "../../features/catalog/catalog";
import "./PhoneSearch.scss";

export default function PhoneSearch({ initial }) {
  const navigate = useNavigate();
  const input = useRef(null);
  const [value, setValue] = useState(initial);
  const [active, setActive] = useState(false);
  const [items, setItems] = useState(null);
  const [error, setError] = useState(false);
  const query = value.trim();
  const open = active && !!query;

  useEffect(() => {
    if (!open || items) return;
    const controller = new AbortController();
    setError(false);
    service
      .phoneList(controller.signal)
      .then((rows) => {
        if (!controller.signal.aborted) setItems(rows.map(listingItem));
      })
      .catch(() => {
        if (!controller.signal.aborted) setError(true);
      });
    return () => controller.abort();
  }, [open, items]);

  const { terms, products } = open && items ? suggestions(items, query) : {};
  function onKeyDown(event) {
    if (event.nativeEvent.isComposing) return;
    if (event.key === "Escape" && open) {
      event.preventDefault();
      input.current.focus();
      setActive(false);
    }
    if (!query || !["ArrowUp", "ArrowDown"].includes(event.key)) return;
    event.preventDefault();
    setActive(true);
    const options = [
      input.current,
      ...event.currentTarget.querySelectorAll("a"),
    ];
    const next =
      options.indexOf(event.target) + (event.key === "ArrowDown" ? 1 : -1);
    options[(next + options.length) % options.length].focus();
  }
  return (
    <form
      className="phone-search"
      role="search"
      onKeyDown={onKeyDown}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setActive(false);
      }}
      onSubmit={(e) => {
        e.preventDefault();
        setActive(false);
        navigate(phonePath({ keyword: query }));
      }}
    >
      <FiSearch />
      <input
        ref={input}
        value={value}
        name="query"
        type="search"
        autoComplete="off"
        aria-label="Tìm điện thoại"
        aria-controls={open ? "phone-suggestions" : undefined}
        onFocus={() => setActive(true)}
        onClick={() => setActive(true)}
        onChange={(e) => {
          setValue(e.target.value);
          setActive(true);
        }}
        placeholder="Bạn muốn mua gì hôm nay?"
      />
      <button type="submit">Tìm kiếm</button>
      {open && (
        <div
          id="phone-suggestions"
          className="phone-suggestions"
          onClick={() => setActive(false)}
        >
          {error ? (
            <p role="status">Chưa tải được gợi ý. Nhấn Enter để tìm kiếm.</p>
          ) : !items ? (
            <p role="status">Đang tìm điện thoại…</p>
          ) : !products.length ? (
            <p role="status">Không tìm thấy điện thoại phù hợp.</p>
          ) : (
            <>
              <p>Gợi ý tìm kiếm</p>
              {terms.map((term) => (
                <Link key={term} to={phonePath({ keyword: term })}>
                  <FiSearch />
                  {term}
                </Link>
              ))}
              <p className="product-label">Sản phẩm gợi ý</p>
              {products.map((p) => (
                <Link className="suggestion" key={p.url} to={p.url}>
                  {p.image && <img src={p.image} alt="" />}
                  <div>
                    <strong>
                      {p.name} {p.rom}
                    </strong>
                    <b>{money(p.price)}</b>{" "}
                    {p.original > p.price && <del>{money(p.original)}</del>}
                    {!p.stock && <small>Hết hàng</small>}
                  </div>
                </Link>
              ))}
            </>
          )}
          <Link className="all-matches" to={phonePath({ keyword: query })}>
            Xem tất cả kết quả cho “{query}”
          </Link>
        </div>
      )}
    </form>
  );
}
