import api from "./api";

/**
 * Tạo hoặc lấy tài khoản khách hàng trong MySQL
 * dựa trên Cognito Access Token đã xác thực.
 */
export const createCustomerIfMissing = async (accessToken) => {
  if (!accessToken) {
    throw new Error("Vui lòng đăng nhập bằng Cognito.");
  }

  return api("/api/account-link/customer", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });
};
