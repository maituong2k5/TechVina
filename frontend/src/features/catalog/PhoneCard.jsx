import service from "../../services/productService";
import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { FiSmartphone, FiCpu } from "react-icons/fi";
import { getThongSoKyThuat } from "../../services/technicalSpecificationsService";
import { cardSpecs, money } from "./catalog";
// Chỉ lấy thông số khi thẻ sắp vào vùng nhìn. Các thẻ cùng sản phẩm dùng chung bộ nhớ đệm.
export default function PhoneCard({ phone: p, cache }) {
  const card = useRef(null);
  const [details, setSpecs] = useState(null);
  const specs = p.specs ?? details;
  const [failedImage, setFailedImage] = useState(null);
  useEffect(() => {
    if (p.specs) return;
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
  }, [cache, p.id, p.specs]);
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
        <span>
          {[
            p.ram ? `${p.ram} RAM` : null,
            p.rom ? `${p.rom} ROM` : null,
          ]
            .filter(Boolean)
            .join(" · ")}
        </span>
        <div className="tv-price">
          {money(p.price)} {sale && <del>{money(p.original)}</del>}
        </div>
        <div className="tv-card-meta">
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
        </div>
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
