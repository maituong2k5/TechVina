import { useEffect, useState } from "react";
import { useLocation } from "react-router-dom";
import api from "../../services/api";

export function useCartQuote(items, setItems) {
  const { pathname, key } = useLocation();
  const [code, setCode] = useState(
    () => sessionStorage.getItem("cart_coupon") || "",
  );
  const [revision, refresh] = useState(0);
  const [result, setResult] = useState(null);
  const active = /^\/(cart|checkout)\/?$/.test(pathname) && items.length > 0;
  const body = active
    ? JSON.stringify({
        code,
        items: items.map(({ maPB, quantity, selected }) => ({
          maPB,
          quantity,
          selected: selected !== false,
        })),
      })
    : "";
  // Báo giá chỉ dùng cho đúng lần điều hướng, mã giảm giá và danh sách phiên bản đã chọn.
  const request = key + ":" + revision + ":" + body;

  useEffect(() => {
    if (!items.length) setCode("");
    if (code && items.length) sessionStorage.setItem("cart_coupon", code);
    else sessionStorage.removeItem("cart_coupon");
  }, [code, items.length]);

  useEffect(() => {
    if (!active) return;
    const onFocus = () => refresh((n) => n + 1);
    window.addEventListener("focus", onFocus);
    return () => window.removeEventListener("focus", onFocus);
  }, [active]);

  useEffect(() => {
    if (!body) return;
    const controller = new AbortController();
    const { signal } = controller;
    // Gộp các lần bấm tăng giảm liên tiếp và hủy phản hồi cũ khi số lượng đổi.
    const timer = setTimeout(async () => {
      try {
        const quote = await api("/api/gio-hang/bao-gia", {
          method: "POST",
          body,
          signal,
        });
        if (signal.aborted) return;
        const prices = new Map(quote.items.map((p) => [p.maPB, p]));
        setItems((previous) =>
          previous.map((item) => ({
            ...item,
            ...prices.get(item.maPB),
          })),
        );
        setResult({ request, quote });
      } catch {
        if (!signal.aborted) setResult({ request, failed: true });
      }
    }, 150);
    return () => {
      clearTimeout(timer);
      controller.abort();
    };
  }, [body, request, setItems]);

  const current = result?.request === request ? result : null;
  return {
    code,
    setCode,
    retry: () => refresh((n) => n + 1),
    loading: active && !current,
    failed: current?.failed,
    discount: current?.quote?.discount.amount || 0,
    error: current?.quote?.discount.error,
    ready: !!current?.quote && !current.quote.discount.error,
  };
}
