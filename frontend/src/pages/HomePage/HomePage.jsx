import { Link } from "react-router-dom";
import { FiZap, FiArrowRight } from "react-icons/fi";
import { money, budgets, phonePath } from "../../features/catalog/catalog";
import { Countdown } from "../../features/catalog/HomeCatalog";
import { Storefront } from "../../layouts/storefront/Storefront";
import { benefits } from "../../layouts/storefront/benefits";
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
function HomeContent({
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
}) {
  const otherPhones = all.filter(
    (phone) => !best.some((item) => item.id === phone.id),
  );
  const showMore =
    !recent.length &&
    best.length > 0 &&
    best.length < 5 &&
    otherPhones.length > 0;
  const flagship = all
    .filter((p) => p.name.trim().toLowerCase() === "iphone 17 pro max")
    .sort((a, b) => a.price - b.price)[0];
  return (
    <>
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
                <button onClick={() => search()}>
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
              <Link
                data-brand={b.toLowerCase()}
                to={phonePath({ hang: b })}
                key={b}
              >
                {b}
              </Link>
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
                    ? search()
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
            {budgets.map(([label, title, min]) => (
              <button
                key={title}
                onClick={() => search({ minPrice: min * 1e6 })}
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
    </>
  );
}
export default function HomePage() {
  return <Storefront>{(data) => <HomeContent {...data} />}</Storefront>;
}
