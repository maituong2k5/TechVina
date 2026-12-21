import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Modal } from "react-bootstrap";
import {
  FiArrowRight,
  FiTruck,
  FiShield,
  FiRefreshCw,
  FiCreditCard,
  FiSearch,
  FiSmartphone,
  FiTag,
  FiZap,
  FiCpu,
} from "react-icons/fi";
import { CustomerActions } from "../../features/header/components/HeaderMain/HeaderMain";
import service from "../../services/productService";
import { getThongSoKyThuat } from "../../services/technicalSpecificationsService";
import { cardSpecs, budgets, money, fromApi } from "./catalog";
import { SearchResults, Countdown, saleDeadline } from "./HomeCatalog";
import "./HomePage.scss";

const benefits = [
  [FiShield, "Hàng chính hãng", "Bảo hành theo chính sách hãng"],
  [FiRefreshCw, "Đổi mới 30 ngày", "Áp dụng với lỗi từ nhà sản xuất"],
  [FiTruck, "Giao hàng miễn phí", "Giao tận nơi trên toàn quốc"],
  [FiCreditCard, "Trả góp linh hoạt", "Hỗ trợ kỳ hạn phù hợp"],
];
const stories = [
  [
    "Trải nghiệm",
    "iPhone 17 Pro Max: Có đáng nâng cấp?",
    "Những thay đổi về camera, hiệu năng và thời lượng pin bạn nên cân nhắc.",
    "Nếu thường xuyên quay video, hãy so sánh chất lượng cảnh thiếu sáng và dung lượng lưu trữ còn trống trên máy hiện tại. Nếu nhu cầu chủ yếu là gọi điện và nhắn tin, hãy kiểm tra tình trạng pin trước khi quyết định đổi máy.",
  ],
  [
    "So sánh",
    "Galaxy S26 Ultra hay Galaxy S25 Ultra?",
    "So sánh hai thế hệ Galaxy Ultra theo màn hình, camera và giá bán.",
    "Hãy thử cả hai máy với cùng một cảnh chụp, độ sáng và mức thu phóng. So sánh giá ở cùng dung lượng bộ nhớ và cân nhắc liệu những khác biệt bạn nhận thấy có xứng đáng với phần tiền chênh lệch.",
  ],
  [
    "Tư vấn mua",
    "Chọn điện thoại dưới 10 triệu đồng",
    "Ưu tiên gì khi mua: màn hình, pin, camera hay thời gian cập nhật?",
    "Nếu di chuyển nhiều, hãy ưu tiên pin và tốc độ sạc. Nếu thường chụp ảnh, thử chụp chủ thể chuyển động trong nhà. Hãy tính cả chi phí phụ kiện và kiểm tra thời gian hỗ trợ phần mềm trước khi mua.",
  ],
];
function Logo() {
  return (
    <a className="tv-logo" href="/">
      <i>Τ</i>Tech<span>Vina</span>
    </a>
  );
}
function Phone({ phone: p, cache }) {
  const card = useRef(null);
  const [specs, setSpecs] = useState(null);
  const [failedImage, setFailedImage] = useState(null);
  useEffect(() => {
    let active = true;
    // Chia sẻ yêu cầu giữa các phiên bản và các khu vực trên cùng trang.
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (!entry.isIntersecting || !active) return;
        observer.disconnect();
        if (!cache.has(p.id)) {
          cache.set(
            p.id,
            Promise.all([
              getThongSoKyThuat(p.id)
                .then(cardSpecs)
                .catch(() => ({})),
              service.rating(p.id).catch(() => null),
            ]).then(([details, rating]) => ({ ...details, rating })),
          );
        }
        cache.get(p.id).then((data) => {
          if (active) setSpecs(data);
        });
      },
      { rootMargin: "200px" },
    );
    observer.observe(card.current);
    return () => {
      active = false;
      observer.disconnect();
    };
  }, [cache, p.id]);
  const sale = p.original > p.price;
  return (
    <Link ref={card} className="tv-card" to={p.url}>
      {sale && (
        <small>{p.discount > 0 ? "-" + p.discount + "%" : "Ưu đãi"}</small>
      )}
      {p.image && failedImage !== p.image ? (
        <img
          src={p.image}
          alt=""
          loading="lazy"
          onError={() => setFailedImage(p.image)}
        />
      ) : (
        <FiSmartphone className="tv-empty" />
      )}
      <div className="tv-card-info">
        <strong>{p.name}</strong>
        <span>{[p.ram, p.rom].filter(Boolean).join(" · ")}</span>
        <div className="tv-price">
          {money(p.price)} {sale && <del>{money(p.original)}</del>}
        </div>
        {(!p.stock || !specs?.rating?.soLuotDanhGia) && (
          <div>
            {p.brand} · {p.stock > 0 ? "Còn hàng" : "Hết hàng"}
          </div>
        )}
        {specs?.rating?.soLuotDanhGia > 0 && (
          <div className="tv-stars">
            <span>★</span> {Number(specs.rating.diemTrungBinh).toFixed(1)} (
            {specs.rating.soLuotDanhGia} đánh giá)
          </div>
        )}
        {specs?.screen && (
          <div className="tv-spec">
            <FiSmartphone /> {specs.screen}
          </div>
        )}
        {specs?.chip && (
          <div className="tv-spec">
            <FiCpu /> {specs.chip}
          </div>
        )}
      </div>
    </Link>
  );
}
function Heading({ title, sub, action, label = "Xem tất cả" }) {
  return (
    <div className="tv-heading">
      <div>
        <h2>{title}</h2>
        {sub}
      </div>
      <button onClick={action}>
        {label} <FiArrowRight />
      </button>
    </div>
  );
}
export default function HomePage() {
  const [cache] = useState(() => new Map());
  const [attempt, retry] = useState(0);
  const [failed, setFailed] = useState(false);
  const [all, setAll] = useState([]);
  const [status, setStatus] = useState("Đang tải sản phẩm…");
  const [dialog, show] = useState(null);
  const [brands, setBrands] = useState([]);
  const [best, setBest] = useState([]);
  const [recent, setRecent] = useState([]);
  const [sale, setSale] = useState(null);
  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    let timer;
    const load = (request, save) =>
      request
        .then((value) => {
          if (!signal.aborted) save(value);
        })
        .catch(() => {});
    load(service.brands(signal), (rows) =>
      setBrands(rows.map((b) => b.tenHang)),
    );
    load(service.bestsellers(signal), (rows) => setBest(rows.map(fromApi)));
    load(service.arrivals(signal), (rows) => setRecent(rows.map(fromApi)));
    const refreshSale = async () => {
      let next = null;
      try {
        const data = await service.flash(signal);
        const end = saleDeadline(data);
        if (data.sanPham.length && end)
          next = { end, phones: data.sanPham.map(fromApi) };
      } catch {
        // Các mục khác vẫn dùng được khi API Flash sale chưa sẵn sàng.
      }
      if (signal.aborted) return;
      setSale(next);
      timer = setTimeout(
        refreshSale,
        next
          ? Math.min(2147483647, Math.max(1000, next.end - Date.now() + 100))
          : 60000,
      );
    };
    refreshSale();
    service
      .catalog({ size: 100 }, signal)
      .then((data) => {
        if (signal.aborted) return;
        setAll(data.content.map(fromApi));
        setStatus("Chưa có sản phẩm phù hợp.");
      })
      .catch(async () => {
        if (signal.aborted) return;
        try {
          const rows = await service.getSanPhamNoiBat();
          if (signal.aborted) return;
          setAll(
            rows
              .filter((r) => r.tenDanhMuc?.toLowerCase() === "điện thoại")
              .map(fromApi),
          );
          setStatus("Chưa có sản phẩm phù hợp.");
        } catch {
          if (!signal.aborted) {
            setFailed(true);
            setStatus("Không thể tải sản phẩm.");
          }
        }
      });
    return () => {
      controller.abort();
      clearTimeout(timer);
    };
  }, [attempt]);
  useEffect(() => {
    if (!sale) return;
    const id = setTimeout(
      () => {
        if (Date.now() < sale.end) return;
        setSale(null);
        show((old) => (old?.[0] === "flash" ? null : old));
        setAll([]);
        setRecent([]);
        setBest([]);
        setStatus("Đang tải sản phẩm…");
        retry((n) => n + 1);
      },
      Math.min(2147483647, Math.max(0, sale.end - Date.now())),
    );
    return () => clearTimeout(id);
  }, [sale]);
  const deals = sale?.phones ?? all.filter((p) => p.price < p.original);
  const otherPhones = all.filter(
    (phone) => !best.some((item) => item.id === phone.id),
  );
  const showMore =
    !recent.length &&
    best.length > 0 &&
    best.length < 5 &&
    otherPhones.length > 0;
  const list = (title, phones) => show([null, title, phones]);
  const search = (title, filters = {}) => show(["catalog", title, filters]);
  const brandFilter = (hang) => search(hang, { hang });
  const grid = (phones) =>
    phones.length ? (
      <div className="tv-grid" data-count={phones.length}>
        {phones.map((p) => (
          <Phone cache={cache} phone={p} key={p.url} />
        ))}
      </div>
    ) : (
      <p role="status">
        {status}{" "}
        {failed && (
          <button
            className="text-primary"
            onClick={() => {
              show(null);
              setFailed(false);
              setStatus("Đang tải sản phẩm…");
              retry((n) => n + 1);
            }}
          >
            Thử lại
          </button>
        )}
      </p>
    );
  const flagship = all
    .filter((p) => p.name.trim().toLowerCase() === "iphone 17 pro max")
    .sort((a, b) => a.price - b.price)[0];
  const help = () =>
    show([
      "Hỗ trợ khách hàng",
      "Hướng dẫn mua hàng",
      "Tìm điện thoại theo tên, thương hiệu hoặc tầm giá.",
      "Mở sản phẩm để chọn phiên bản, thêm vào giỏ hàng và kiểm tra thông tin giao hàng trước khi đặt đơn. Bạn có thể theo dõi đơn hàng trong menu tài khoản.",
    ]);
  return (
    <div className="tv">
      <header>
        <div className="tv-strip">
          <div className="tv-wrap">
            <span>
              <FiTruck /> Miễn phí giao hàng toàn quốc cho đơn điện thoại
            </span>
            <button onClick={help}>Hỗ trợ mua hàng trực tuyến</button>
          </div>
        </div>
        <div className="tv-wrap tv-main">
          <Logo />
          <form
            onSubmit={(e) => {
              e.preventDefault();
              const q = e.target.elements.query.value.trim().toLowerCase();
              search(q ? "Kết quả cho “" + q + "”" : "Tất cả điện thoại", {
                keyword: q,
              });
            }}
          >
            <FiSearch />
            <input
              name="query"
              type="search"
              aria-label="Tìm điện thoại"
              placeholder="Tìm theo tên điện thoại, ví dụ: iPhone 17"
            />
            <button>Tìm kiếm</button>
          </form>
          <CustomerActions home />
        </div>
        <nav className="tv-wrap">
          <button onClick={() => search("Tất cả điện thoại")}>
            <FiSmartphone /> Tất cả điện thoại
          </button>
          {brands.map((b) => (
            <button key={b} onClick={() => brandFilter(b)}>
              {b}
            </button>
          ))}
          {deals.length > 0 && (
            <a href="#sale">
              <FiTag /> Ưu đãi
            </a>
          )}
        </nav>
      </header>
      <div className="tv-wrap tv-intro">
        <section className="tv-banner">
          <div>
            <small>APPLE /  THẾ HỆ PRO</small>
            <h1>
              iPhone 17
              <br />
              Pro Max
            </h1>
            Chip A19 Pro. Camera Pro Fusion 48 MP.
            <br />
            Sức mạnh Pro trong sắc cam vũ trụ.
            <div className="tv-cta">
              {flagship?.url ? (
                <Link to={flagship.url}>
                  Khám phá ngay <FiArrowRight />
                </Link>
              ) : (
                <button onClick={() => search("Tất cả điện thoại")}>
                  Xem tất cả điện thoại <FiArrowRight />
                </button>
              )}
              {flagship && (
                <span>
                  Giá từ<strong>{money(flagship.price)}</strong>
                </span>
              )}
            </div>
          </div>
          <div
            className="tv-photo"
            role="img"
            aria-label="iPhone 17 Pro Max màu cam vũ trụ"
          >
            <div />
            <span>
              <small>01 /  COSMIC ORANGE</small>Cam vũ trụ
            </span>
          </div>
        </section>
        <div className="tv-benefits">
          {benefits.map(([Icon, title, sub]) => (
            <div key={title}>
              <Icon />
              <span>
                <strong>{title}</strong>
                {sub}
              </span>
            </div>
          ))}
        </div>
        {brands.length > 0 && (
          <div className="tv-brands">
            <strong>Thương hiệu nổi bật</strong>
            {brands.map((b) => (
              <button
                data-brand={b.toLowerCase()}
                onClick={() => brandFilter(b)}
                key={b}
              >
                {b}
              </button>
            ))}
          </div>
        )}
      </div>
      {deals.length > 0 && (
        <section id="sale">
          <div className="tv-wrap">
            <div className="tv-sale">
              <FiZap />
              <h2>{sale ? "Flash sale" : "Ưu đãi"}</h2>
              {sale && <Countdown key={sale.end} end={sale.end} />}
              <button
                onClick={() =>
                  sale
                    ? show(["flash", "Flash sale", deals])
                    : list("Ưu đãi", deals)
                }
              >
                Xem tất cả ưu đãi <FiArrowRight />
              </button>
            </div>
            {grid(deals.slice(0, 5))}
          </div>
        </section>
      )}
      {[
        [
          "featured",
          best.length ? "Điện thoại bán chạy" : "Tất cả điện thoại",
          best.length
            ? "Những mẫu điện thoại được chọn mua nhiều tại TechVina."
            : "Khám phá điện thoại tại TechVina.",
          best.length ? best : all,
        ],
        showMore
          ? [
              "more",
              "Khám phá thêm",
              "Các mẫu điện thoại khác tại TechVina.",
              otherPhones,
            ]
          : [
              "new",
              "Điện thoại mới",
              "Những mẫu mới nhất vừa lên kệ tại TechVina.",
              recent,
            ],
      ].map(([id, title, sub, phones]) =>
        id === "new" && !phones.length ? null : (
          <section
            id={id}
            className={id === "featured" ? "tv-white" : ""}
            key={id}
          >
            <div className="tv-wrap">
              <Heading
                title={title}
                sub={sub}
                action={() =>
                  phones === all || id === "more"
                    ? search("Tất cả điện thoại")
                    : list(title, phones)
                }
              />
              {grid(phones.slice(0, 5))}
            </div>
          </section>
        ),
      )}
      <section className="tv-budget">
        <div className="tv-wrap">
          <h2>Điện thoại theo tầm giá</h2>Khoanh vùng lựa chọn theo ngân sách
          của bạn.
          <div className="tv-grid">
            {budgets.map(([label, title, min, max]) => (
              <button
                key={title}
                onClick={() =>
                  search(title, {
                    minPrice: min * 1e6,
                    ...(Number.isFinite(max)
                      ? { maxPrice: (max * 1e6 - 0.01).toFixed(2) }
                      : {}),
                  })
                }
              >
                <FiArrowRight />
                <small>{label}</small>
                {title}
              </button>
            ))}
          </div>
        </div>
      </section>
      <section id="news" className="tv-white">
        <div className="tv-wrap">
          <Heading
            title="Tin công nghệ & tư vấn"
            sub="Thông tin mới và hướng dẫn chọn điện thoại phù hợp."
            label="Xem tất cả bài viết"
            action={() =>
              show([
                "Tin công nghệ & tư vấn",
                "Tất cả bài viết",
                null,
                stories.map((s) => (
                  <button
                    className="d-block mb-3"
                    key={s[1]}
                    onClick={() => show(s)}
                  >
                    {s[1]}
                  </button>
                )),
              ])
            }
          />
          <div className="tv-news">
            {stories.map((s) => (
              <button key={s[1]} onClick={() => show(s)}>
                <div />
                <span>
                  <small>{s[0]}</small>
                  <strong>{s[1]}</strong>
                  {s[2]}
                </span>
              </button>
            ))}
          </div>
        </div>
      </section>
      <footer>
        <div className="tv-wrap">
          <div>
            <Logo />
            Điện thoại chính hãng. Tư vấn rõ ràng để bạn chọn đúng chiếc máy
            mình cần.
            <br />
            <FiShield /> Nguồn gốc và bảo hành rõ ràng
          </div>
          <div>
            <strong>Mua sắm</strong>
            <button onClick={() => search("Tất cả điện thoại")}>
              Tất cả điện thoại
            </button>
            {best.length > 0 && <a href="#featured">Điện thoại bán chạy</a>}
            {recent.length > 0 && <a href="#new">Điện thoại mới</a>}
            {deals.length > 0 && <a href="#sale">Ưu đãi</a>}
          </div>
          <div>
            <strong>Hỗ trợ khách hàng</strong>
            <button onClick={help}>Hướng dẫn mua hàng</button>
            {[2, 0].map((i) => (
              <button
                key={i}
                onClick={() =>
                  show([
                    "Hỗ trợ",
                    benefits[i][1],
                    benefits[i][2],
                    benefits[i === 2 ? 3 : 1].slice(1).join(" · "),
                  ])
                }
              >
                {i === 2 ? "Giao hàng và thanh toán" : "Bảo hành và đổi trả"}
              </button>
            ))}
            <Link to="/my-orders">Tra cứu đơn hàng</Link>
          </div>
          <div>
            <strong>Về TechVina</strong>
            <button
              onClick={() =>
                show([
                  "TechVina",
                  "Giới thiệu TechVina",
                  "Điện thoại chính hãng, tư vấn rõ ràng.",
                  "Tìm kiếm sản phẩm theo thương hiệu, cấu hình và ngân sách của bạn.",
                ])
              }
            >
              Giới thiệu TechVina
            </button>
            <a href="#news">Tin công nghệ & tư vấn</a>
            <button onClick={help}>Hỗ trợ mua hàng</button>
          </div>
          <aside>
            © 2026 TechVina<span>Tiếng Việt /  VND (₫)</span>
          </aside>
        </div>
      </footer>
      <Modal
        show={!!dialog}
        onHide={() => show(null)}
        size={[null, "catalog", "flash"].includes(dialog?.[0]) ? "xl" : "lg"}
        scrollable
        contentClassName="tv"
      >
        <Modal.Header closeButton>
          <Modal.Title>{dialog?.[1]}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          {dialog &&
            (dialog[0] === "catalog" ? (
              <SearchResults filters={dialog[2]} grid={grid} />
            ) : dialog[0] === null || dialog[0] === "flash" ? (
              grid(dialog[2])
            ) : (
              <>
                <p>{dialog[2]}</p>
                {dialog[3]}
              </>
            ))}
        </Modal.Body>
      </Modal>
    </div>
  );
}
