import test from "node:test";
import assert from "node:assert/strict";
import { groupItems, available } from "../src/features/cart/cartGroups.js";
import { filterOrders, group } from "../src/features/orders/orderFilters.js";
import { loginDestination } from "../src/routes/loginDestination.js";
import { phonePath } from "../src/features/catalog/catalog.js";

test("Đăng nhập xong trở về đúng trang và giữ bộ lọc", () => {
  for (const path of [
    "/staff",
    "/staff/products",
    "/admin",
    "/account/security",
    "/checkout",
    "/order-success/8",
  ]) {
    assert.equal(loginDestination({ pathname: path }), path);
  }
  assert.equal(
    loginDestination({ pathname: "/my-orders", search: "?status=4" }),
    "/my-orders?status=4",
  );
  assert.equal(
    loginDestination({ pathname: "/my-orders/12", hash: "#history" }),
    "/my-orders/12#history",
  );
});

test("Đích không hợp lệ trở về trang chủ", () => {
  for (const pathname of [
    null,
    "//example.com",
    "https://example.com",
    "/login",
    "/my-orders/abc",
  ]) {
    assert.equal(loginDestination({ pathname }), "/");
  }
});

test("Gom phụ kiện đúng máy và giữ phụ kiện lẻ", () => {
  const a = { maPB: 1 },
    b = { maPB: 2 },
    cable = { maPB: 3, parentPB: 2 };
  const charger = { maPB: 4, sku: "TV-PK-4" };
  assert.deepEqual(groupItems([a, b, cable, charger]), [
    { item: a, extras: [] },
    { item: b, extras: [cable] },
    { item: charger, extras: [] },
  ]);
  assert.deepEqual(groupItems([a, charger])[0].extras, [charger]);
  assert.equal(available({ quantity: 2, soLuongTon: 1 }), false);
});

test("Lọc đơn theo tên không dấu, trạng thái, ngày và mã đơn", () => {
  const order = {
    maDH: 17,
    trangThaiDonHang: "Đang chuẩn bị",
    ngayDat: "2026-12-20",
    danhSachSanPham: [{ tenSanPham: "Điện thoại A" }],
  };
  const now = Date.parse("2026-12-23");
  const find = (search, days = 7, tab = 2) =>
    filterOrders([order], { search, days, tab }, now);
  assert.equal(group("Đã xác nhận"), group("Đang chuẩn bị"));
  assert.deepEqual(find("dien thoai"), [order]);
  assert.deepEqual(find("#17"), [order]);
  assert.deepEqual(find("", 1), []);
  assert.deepEqual(find("", 7, 4), []);
});

test("Đường dẫn danh mục theo hãng hoặc từ khóa", () => {
  assert.equal(phonePath({ hang: "Apple" }), "/dien-thoai/apple");
  assert.equal(phonePath({ keyword: "iPhone 17" }), "/dien-thoai?q=iPhone+17");
});
