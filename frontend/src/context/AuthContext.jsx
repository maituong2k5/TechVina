import { cognitoAuthConfig } from "../services/authConfig";
import { createContext, useContext, useEffect, useState } from "react";
import api from "../services/api";

// Hook lấy thông tin xác thực từ Amazon Cognito.
import { useAuth as useCognitoAuth } from "react-oidc-context";

import { createCustomerIfMissing } from "../services/cognitoAccountApi";

// Tạo Context quản lý trạng thái đăng nhập của TechVina.
const AuthContext = createContext(null);

/**
 * AuthProvider đồng bộ thông tin Cognito
 * với các component hiện tại của TechVina.
 */
export const AuthProvider = ({ children }) => {
  // Lấy trạng thái đăng nhập từ Cognito.
  const cognito = useCognitoAuth();

  // Lấy Access Token do Cognito cấp.
  const accessToken = cognito.isAuthenticated
    ? (cognito.user?.access_token ?? null)
    : null;

  // Lấy thông tin người dùng từ ID Token.
  const profile = cognito.user?.profile;
  const [saved, setSaved] = useState(null);
  const [attempt, retry] = useState(0);
  const customer =
    accessToken && saved?.token === accessToken ? saved.data : null;

  // Lấy danh sách nhóm người dùng.
  const tokenGroups = profile?.["cognito:groups"];

  const groups = Array.isArray(tokenGroups) ? tokenGroups : [];

  // Xác định vai trò trong hệ thống TechVina.
  // Ưu tiên ADMIN, tiếp theo STAFF rồi CUSTOMER.
  // Chỉ dùng để hiển thị giao diện.
  const vaiTro =
    ["ADMIN", "STAFF", "CUSTOMER"].find((role) => groups.includes(role)) ??
    null;

  // Đồng bộ trạng thái xác thực từ Cognito.
  const isAuthenticated = cognito.isAuthenticated;

  useEffect(() => {
    if (
      !isAuthenticated ||
      !accessToken ||
      vaiTro !== "CUSTOMER" ||
      groups.includes("ADMIN") ||
      groups.includes("STAFF")
    ) {
      return;
    }

    let active = true;
    const dongBoKhachHang = async () => {
      try {
        // Lần đăng nhập đầu có thể chưa có bản ghi MySQL. Phải liên kết
        // CognitoSub trước khi đọc hồ sơ, kể cả khi đã lấy được email từ token.
        await createCustomerIfMissing(accessToken);
        if (!active) return;
        const data = await api("/api/khach-hang/ho-so", {
          headers: { Authorization: "Bearer " + accessToken },
          cache: "no-store",
        });
        if (active) setSaved({ token: accessToken, data });
      } catch {
        if (active) setSaved({ token: accessToken, error: true });
      }
    };

    dongBoKhachHang();
    return () => {
      active = false;
    };
  }, [isAuthenticated, accessToken, vaiTro, attempt]);

  // MySQL gán tên tạm "Khách hàng" khi liên kết Cognito lần đầu.
  const displayName = [
    customer?.hoTen,
    profile?.name,
    [profile?.family_name, profile?.given_name].filter(Boolean).join(" "),
  ].map((name) => name?.trim()).find((name) => name && name !== "Khách hàng");

  // Tạo thông tin người dùng cho TechVina.
  const user =
    isAuthenticated && profile
      ? {
          // Cognito User ID, chưa phải mã tài khoản MySQL.
          cognitoSub: profile.sub,

          // Thông tin hiển thị.
          displayName: displayName || profile.email?.split("@")[0] || "Tài khoản",
          hoTen:
            customer?.hoTen || profile.name || profile.email || "Người dùng",
          emailVerified:
            profile.email_verified === true ||
            profile.email_verified === "true",
          identities: profile.identities,
          username: profile["cognito:username"],

          email: profile.email || "",

          // Vai trò Cognito.
          vaiTro: vaiTro,
        }
      : null;

  /**
   * Đăng nhập bằng Amazon Cognito.
   * Chuyển trình duyệt đến trang đăng nhập Cognito.
   */

  const dangNhap = () => {
    return cognito.signinRedirect({
      state: {
        returnTo: window.location.pathname,
      },
    });
  };

  /**
   * Xóa thông tin đăng nhập Cognito ở ReactJS.
   *
   * Hàm này chỉ xóa phiên cục bộ.
   * Đăng xuất hoàn toàn cần kết thúc phiên Cognito
   * như hàm handleLogout trong main.jsx.
   */
  const dangXuatLocal = () => {
    return cognito.removeUser();
  };

  // Xóa phiên trên trình duyệt trước khi rời ứng dụng để kết thúc phiên Cognito.
  async function logout() {
    const url = new URL("/logout", import.meta.env.VITE_COGNITO_DOMAIN);
    url.searchParams.set("client_id", cognitoAuthConfig.client_id);
    url.searchParams.set(
      "logout_uri",
      cognitoAuthConfig.post_logout_redirect_uri,
    );
    await dangXuatLocal();
    localStorage.removeItem("accessToken");
    window.location.assign(url.toString());
  }
  // Cung cấp trạng thái xác thực cho toàn ứng dụng.
  return (
    <AuthContext.Provider
      value={{
        accessToken,
        user,
        isAuthenticated,
        isLoading: cognito.isLoading,
        dangNhap,
        logout,
        customer,
        profileError: saved?.token === accessToken && saved.error,
        retryProfile: () => {
          setSaved(null);
          retry((n) => n + 1);
        },
        saveProfile: async (body) => {
          const data = await api("/api/khach-hang/ho-so", {
            method: "PUT",
            headers: { Authorization: "Bearer " + accessToken },
            body: JSON.stringify(body),
          });
          setSaved((previous) =>
            previous?.token === accessToken
              ? { token: accessToken, data }
              : previous,
          );
          return data;
        },
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

/**
 * Custom Hook để các component TechVina
 * có thể sử dụng thông tin đăng nhập.
 */
export const useAuth = () => {
  // Lấy dữ liệu từ AuthContext.
  const context = useContext(AuthContext);

  // Kiểm tra component có nằm trong AuthProvider không.
  if (!context) {
    throw new Error("useAuth phải được sử dụng bên trong AuthProvider.");
  }

  return context;
};
