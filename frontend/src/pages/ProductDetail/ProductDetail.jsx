import { catalogCover } from "../../features/catalog/catalogFilters";
import { useState, useEffect } from "react";
import { useParams } from "react-router-dom";
import { Storefront } from "../../layouts/storefront/Storefront";
import { money } from "../../features/catalog/catalog";
import service from "../../services/productService";
import { useCart } from "../../context/CartContext";
import { getThongSoKyThuat } from "../../services/technicalSpecificationsService";
import { getDanhSachPhienBan } from "../../services/productVersionService";
import { getThongTinSanPham } from "../../services/productInformationService";
import { getDanhSachAnh } from "../../services/productImageService";
import Breadcrumb from "./Breadcrumb/Breadcrumb";
import ProductGallery from "./ProductDetailMain/ProductGallery/ProductGallery";
import ProductInformation from "./ProductDetailMain/ProductInformation/ProductInformation";
import TechnicalSpecifications from "./ProductDetailMain/TechnicalSpecifications/TechnicalSpecifications";
import Community from "./Community";
import { specificationRows, highlightsFor } from "./specifications";
import "./ProductDetail.scss";

const photoFolder = "/images/products/apple/iphone-17-prm/";
const orangeThumbnail =
  photoFolder +
  "iphone-17-pro-max-cosmic-orange-pdp-image-position-1-cosmic-orange-color-vn-vi.webp";
const overviewPhoto = photoFolder + "overview.png";

export default function ProductDetail() {
  const { maSP, maPB } = useParams();
  return (
    <Storefront>
      {(props) => (
        <Detail
          key={maSP + "-" + maPB}
          {...props}
          id={maSP}
          initial={Number(maPB)}
        />
      )}
    </Storefront>
  );
}

function Detail({ id, initial, all, grid, list, search }) {
  const { cartItems } = useCart();
  const [extras, setExtras] = useState([]);
  const [checked, setChecked] = useState([]);
  const [extraError, setExtraError] = useState(false);
  const [attempt, retryExtras] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    setExtraError(false);
    service
      .accessories(id, signal)
      .then((data) => {
        if (!signal.aborted) setExtras(data);
      })
      .catch(() => {
        if (!signal.aborted) setExtraError(true);
      });
    return () => controller.abort();
  }, [id, attempt]);
  const accessories = extras.map((item) => ({
    ...item,
    available:
      item.soLuongTon -
      (cartItems.find((line) => line.maPB === item.maPB)?.quantity ?? 0),
  }));
  const selectedExtras = accessories.filter(
    (item) => item.available > 0 && checked.includes(item.maPB),
  );
  const [product, setProduct] = useState(null);
  const [versions, setVersions] = useState([]);
  const [selected, select] = useState(initial);
  const [photos, setPhotos] = useState({});
  const [groups, setGroups] = useState(null);
  const [specAttempt, retrySpecs] = useState(0);
  const [specFailed, setSpecFailed] = useState(false);
  useEffect(() => {
    let active = true;
    setSpecFailed(false);
    setGroups(null);
    getThongSoKyThuat(id)
      .then((data) => {
        if (active) setGroups(data);
      })
      .catch(() => {
        if (active) {
          setGroups([]);
          setSpecFailed(true);
        }
      });
    return () => {
      active = false;
    };
  }, [id, specAttempt]);
  const [rating, setRating] = useState(null);
  const [error, setError] = useState(false);
  const [history] = useState(() => {
    try {
      const ids = JSON.parse(localStorage.getItem("tvViewed"));
      return Array.isArray(ids) ? ids.filter((x) => x !== id).slice(0, 5) : [];
    } catch {
      return [];
    }
  });
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" });
    let active = true;
    Promise.all([getThongTinSanPham(id), getDanhSachPhienBan(id)])
      .then(([info, rows]) => {
        if (!active) return;
        setProduct(info);
        setVersions(rows);
        if (!rows.some((v) => v.maPB === initial)) select(rows[0]?.maPB);
        try {
          localStorage.setItem("tvViewed", JSON.stringify([id, ...history]));
        } catch {
          /* Private browsing */
        }
      })
      .catch(() => active && setError(true));

    return () => {
      active = false;
    };
  }, [id, initial, history]);
  const v = versions.find((x) => x.maPB === selected);
  const images = photos[selected];
  useEffect(() => {
    if (!v || images) return;
    let active = true;
    getDanhSachAnh(v.maPB)
      .then((rows) =>
        rows.map(({ duongDanAnh }) =>
          duongDanAnh === orangeThumbnail
            ? photoFolder + "cosmic-orange.png"
            : duongDanAnh,
        ),
      )
      .catch(() => [])
      .then((urls) => {
        if (active) setPhotos((prev) => ({ ...prev, [v.maPB]: urls }));
      });
    return () => {
      active = false;
    };
  }, [v, images]);
  if (!product)
    return (
      <div className="pd" role="status">
        {error ? "Không thể tải sản phẩm." : "Đang tải sản phẩm…"}
      </div>
    );
  const { tenSP: name, tenHang: brand } = product;
  const flagship = /^iphone 17 pro max$/i.test(name.trim());
  const cover = flagship ? overviewPhoto : catalogCover(name);
  const gallery = cover && images?.length === 0 ? [cover] : images;
  const specs = specificationRows(groups ?? [], versions);
  const price = Number(v?.giaSauGiam ?? v?.gia);
  const discount = price < v?.gia ? Math.round(100 - (price * 100) / v.gia) : 0;
  const others = Array.from(
    new Map(
      all.filter((p) => String(p.id) !== id).map((p) => [String(p.id), p]),
    ).values(),
  );
  const related = others.sort(
    (a, b) => Math.abs(a.price - price) - Math.abs(b.price - price),
  );
  const viewed = history
    .map((x) => others.find((p) => String(p.id) === x))
    .filter(Boolean);
  return (
    <div className="pd">
      <Breadcrumb
        items={[
          { label: "Trang chủ", to: "/" },
          {
            label: product.tenDanhMuc || "Điện thoại",
            onClick: () => search(),
          },
          { label: brand, onClick: () => search({ hang: brand }) },
          { label: name },
        ]}
      />
      <div className="panel overview">
        <div className="media-col">
          <div className="gallery-frame">
            <ProductGallery
              key={selected}
              danhSachAnh={gallery}
              overviewPhoto={cover}
              loadingAnh={!!v && !images}
            />
            {discount > 0 && <span className="saving">-{discount}%</span>}
          </div>
          {extraError && (
            <div role="alert" className="extras">
              Không thể tải phụ kiện.{" "}
              <button onClick={() => retryExtras((n) => n + 1)}>Thử lại</button>
            </div>
          )}
          {accessories.length > 0 && (
            <Accessories
              items={accessories}
              checked={checked}
              setChecked={setChecked}
            />
          )}
        </div>
        {v ? (
          <ProductInformation
            key={selected}
            {...{
              product,
              v,
              versions,
              select,
              price,
              discount,
              rating,
              highlights: highlightsFor(specs),
            }}
            image={images?.[0] || cover}
            accessories={selectedExtras}
            clearExtras={() => setChecked([])}
          />
        ) : (
          <div>
            <h1>{name}</h1>Chưa có phiên bản bán hàng.
          </div>
        )}
      </div>
      <div className="details">
        <div className="panel description">
          <h2>Mô tả chi tiết sản phẩm</h2>
          <Description text={product.moTa} />
        </div>
        <div className="panel">
          <TechnicalSpecifications
            rows={specs}
            loading={groups === null}
            failed={specFailed}
            onRetry={() => retrySpecs((n) => n + 1)}
          />
        </div>
      </div>
      <Community {...{ name, id, setRating }} />
      {related.length > 0 && (
        <section>
          <div className="split">
            <div>
              <h2>Điện thoại liên quan</h2>Các mẫu máy cùng phân khúc để bạn so
              sánh cấu hình và mức giá.
            </div>
            <button onClick={() => list("Điện thoại liên quan", related)}>
              Xem tất cả →
            </button>
          </div>
          {grid(related.slice(0, 5))}
        </section>
      )}
      {viewed.length > 0 && (
        <section>
          <h2>Sản phẩm đã xem gần đây</h2>Tiếp tục xem lại những chiếc điện
          thoại bạn từng tham khảo.{grid(viewed)}
        </section>
      )}
    </div>
  );
}

function Accessories({ items, checked, setChecked }) {
  return (
    <div className="extras">
      <div className="split">
        <b>Phụ kiện mua kèm</b>Chọn để thêm
      </div>
      {items.map((item) => {
        const { maPB, tenSP, anh, gia, giaSauGiam, available, soLuongTon } =
          item;
        return (
          <label key={maPB}>
            <input
              type="checkbox"
              disabled={available <= 0}
              checked={available > 0 && checked.includes(maPB)}
              onChange={(e) => {
                const on = e.target.checked;
                setChecked((old) =>
                  on ? [...old, maPB] : old.filter((id) => id !== maPB),
                );
              }}
            />
            {anh && <img src={anh} alt="" />}
            <span>
              <b>{tenSP}</b>
              <br />
              <em>{money(Number(giaSauGiam))}</em>{" "}
              {Number(gia) > Number(giaSauGiam) && (
                <del>{money(Number(gia))}</del>
              )}
              {available <= 0 && (
                <span>
                  {" "}
                  · {soLuongTon > 0 ? "Đã đủ số lượng trong giỏ" : "Hết hàng"}
                </span>
              )}
            </span>
          </label>
        );
      })}
      {checked.length > 0 && <div>Mỗi phụ kiện đã chọn được thêm 1 lần.</div>}
    </div>
  );
}

function Description({ text }) {
  if (!text?.trim()) return <p>Đang cập nhật mô tả sản phẩm.</p>;
  return text
    .trim()
    .split(/\r?\n/)
    .map((line, index) => {
      const value = line.trim();
      if (!value) return null;
      return value.startsWith("## ") ? (
        <h3 key={index}>{value.slice(3)}</h3>
      ) : (
        <p key={index}>{value}</p>
      );
    });
}
