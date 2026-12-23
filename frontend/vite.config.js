import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";
import { setTimeout as delay } from "node:timers/promises";

const backend = "http://127.0.0.1:8080";

// Các GET đầu tiên dùng chung một lần chờ Spring Boot. Không gửi lại thao tác ghi.
async function waitForBackend() {
  const deadline = Date.now() + 45000;
  do {
    try {
      await fetch(backend + "/actuator/health", {
        method: "HEAD",
        signal: AbortSignal.timeout(1500),
      });
      return true;
    } catch {
      await delay(1000);
    }
  } while (Date.now() < deadline);
  return false;
}

function backendStartup() {
  return {
    name: "techvina-backend-startup",
    configureServer(server) {
      let ready = false;
      let pending;
      server.middlewares.use("/api", async (req, res, next) => {
        if (ready || req.method !== "GET") return next();
        pending ??= waitForBackend();
        ready = await pending;
        pending = undefined;
        if (res.destroyed) return;
        if (ready) return next();
        server.config.logger.warn("Chưa kết nối được Spring Boot tại " + backend);
        res.writeHead(503, { "Content-Type": "text/plain; charset=utf-8" });
        res.end("Hãy khởi động backend trên cổng 8080 rồi tải lại trang.");
      });
    },
  };
}

// Cấu hình Vite cho Frontend TechVina
export default defineConfig({
  plugins: [react(), backendStartup()],

  server: {
    // Tự động mở trình duyệt khi chạy Frontend
    open: true,

    // Trình duyệt gọi /api cùng nguồn, Vite chuyển tiếp đến Spring Boot.
    proxy: {
      "/api": {
        target: backend,
        // Giữ Host của trình duyệt để Spring nhận đúng nguồn khi gửi POST.
        changeOrigin: false,
      },
    },
  },
});
