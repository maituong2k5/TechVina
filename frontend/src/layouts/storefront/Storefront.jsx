import { benefits } from "./benefits";
import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { Modal } from "react-bootstrap";
import { FiTruck, FiShield, FiSmartphone, FiTag } from "react-icons/fi";
import { CustomerActions } from "../../features/header/components/HeaderMain/HeaderMain";
import service from "../../services/productService";
import { fromApi, phonePath } from "../../features/catalog/catalog";
import { saleDeadline } from "../../features/catalog/HomeCatalog";
import PhoneSearch from "../../features/catalog/PhoneSearch";
import PhoneCard from "../../features/catalog/PhoneCard";
import "./Storefront.scss";
function Logo() {
  return (
    <a className="tv-logo" href="/">
      <i>Τ</i>Tech<span>Vina</span>
    </a>
  );
}
// Mỗi trang cung cấp phần nội dung, còn thanh tìm kiếm, menu hãng và chân trang dùng chung.
export function Storefront({ children }) {
  const navigate = useNavigate();
  const [cache] = useState(() => new Map());
  const [attempt, retry] = useState(0);
  const [failed, setFailed] = useState(false);
  const [all, setAll] = useState([]);
  const [status, setStatus] = useState("Đang tải sản phẩm…");
  const [dialog, show] = useState(null);
  const { pathname, search: queryString } = useLocation();
  const keyword = new URLSearchParams(queryString).get("q") || "";
  useEffect(() => show(null), [pathname]);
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
    // Tải lại khi đợt ưu đãi kết thúc để giá hiển thị khớp với danh mục mới.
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
  const list = (title, phones) => show([null, title, phones]);
  const search = (filters = {}) => navigate(phonePath(filters));
  const grid = (phones) =>
    phones.length ? (
      <div className="tv-grid" data-count={phones.length}>
        {phones.map((p) => (
          <PhoneCard cache={cache} phone={p} key={p.url} />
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
          <PhoneSearch key={pathname + queryString} initial={keyword} />
          <CustomerActions home />
        </div>
        <nav className="tv-wrap">
          <Link to="/dien-thoai">
            <FiSmartphone /> Tất cả điện thoại
          </Link>
          {brands.map((b) => (
            <Link
              key={b}
              to={phonePath({ hang: b })}
              aria-current={
                pathname === phonePath({ hang: b }) ? "page" : undefined
              }
            >
              {b}
            </Link>
          ))}
          {deals.length > 0 && (
            <a href="/#sale">
              <FiTag /> Ưu đãi
            </a>
          )}
        </nav>
      </header>
      {children({
        all,
        grid,
        search,
        list,
        brands,
        best,
        recent,
        deals,
        sale,
        show,
      })}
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
            <button onClick={() => search()}>Tất cả điện thoại</button>
            {best.length > 0 && <a href="/#featured">Điện thoại bán chạy</a>}
            {recent.length > 0 && <a href="/#new">Điện thoại mới</a>}
            {deals.length > 0 && <a href="/#sale">Ưu đãi</a>}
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
            <a href="/#news">Tin công nghệ & tư vấn</a>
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
        size={[null, "flash"].includes(dialog?.[0]) ? "xl" : "lg"}
        scrollable
        contentClassName="tv"
      >
        <Modal.Header closeButton>
          <Modal.Title>{dialog?.[1]}</Modal.Title>
        </Modal.Header>
        <Modal.Body>
          {dialog &&
            (dialog[0] === null || dialog[0] === "flash" ? (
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
