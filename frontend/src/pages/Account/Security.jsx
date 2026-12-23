import { useEffect, useRef, useState } from "react";
import { useAuth as useCognito } from "react-oidc-context";
import { FiCheckCircle, FiX } from "react-icons/fi";
import { useAuth } from "../../context/AuthContext";
import { cognitoAuthConfig } from "../../services/authConfig";
import "./Security.scss";

const permission = "aws.cognito.signin.user.admin";
async function cognitoRequest(operation, payload) {
  const response = await fetch(new URL("/", cognitoAuthConfig.authority), {
    method: "POST",
    redirect: "error",
    credentials: "omit",
    cache: "no-store",
    headers: {
      "Content-Type": "application/x-amz-json-1.1",
      "X-Amz-Target": "AWSCognitoIdentityProviderService." + operation,
    },
    body: JSON.stringify(payload),
  });
  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    throw new Error(error.__type?.split("#").pop() || "RequestFailed");
  }
}

function SecurityDialog({ action, close, run, authorized }) {
  const ref = useRef(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const password = action === "password";
  useEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    return () => dialog.close();
  }, []);
  async function submit(event) {
    event.preventDefault();
    const form = event.currentTarget;
    let values;
    if (password && authorized) {
      const { previous, next, confirm } = form.elements;
      if (next.value !== confirm.value)
        return setError("Mật khẩu xác nhận không khớp.");
      if (next.value === previous.value)
        return setError("Hãy chọn mật khẩu khác mật khẩu hiện tại.");
      values = {
        PreviousPassword: previous.value,
        ProposedPassword: next.value,
      };
    }
    setBusy(true);
    setError("");
    try {
      await run(action, values);
    } catch (e) {
      const messages = {
        InvalidPasswordException:
          "Mật khẩu mới chưa đáp ứng yêu cầu của hệ thống.",
        PasswordHistoryPolicyViolationException:
          "Bạn đã sử dụng mật khẩu này. Vui lòng chọn mật khẩu khác.",
        NotAuthorizedException: password
          ? "Kiểm tra mật khẩu hiện tại hoặc đăng nhập lại."
          : "Phiên đã hết hạn hoặc chưa đủ quyền. Vui lòng đăng nhập lại.",
        TooManyRequestsException: "Bạn đã thử nhiều lần. Vui lòng thử lại sau.",
        LimitExceededException:
          "Đã vượt giới hạn thao tác. Vui lòng thử lại sau.",
      };
      setError(
        messages[e.message] ||
          "Không thể thực hiện thao tác. Vui lòng thử lại sau.",
      );
      setBusy(false);
    }
  }
  return (
    <dialog
      ref={ref}
      aria-labelledby="security-title"
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
    >
      <div>
        <h2 id="security-title">
          {password ? "Đổi mật khẩu" : "Đăng xuất khỏi tất cả thiết bị"}
        </h2>
        <button disabled={busy} aria-label="Đóng" onClick={close}>
          <FiX />
        </button>
      </div>
      <form onSubmit={submit}>
        {!authorized ? (
          <p>
            Vui lòng xác thực lại với Amazon Cognito để cấp quyền quản lý tài
            khoản. Sau khi quay lại, hãy chọn lại thao tác này.
          </p>
        ) : password ? (
          <>
            {[
              ["previous", "Mật khẩu hiện tại"],
              ["next", "Mật khẩu mới"],
              ["confirm", "Xác nhận mật khẩu mới"],
            ].map(([name, label]) => (
              <label key={name}>
                {label}
                <input
                  name={name}
                  type="password"
                  required
                  maxLength={256}
                  autoComplete={
                    name === "previous" ? "current-password" : "new-password"
                  }
                />
              </label>
            ))}
          </>
        ) : (
          <p>
            Bạn muốn đăng xuất trên tất cả thiết bị, bao gồm thiết bị này? Một
            số phiên có thể tiếp tục hoạt động cho đến khi mã truy cập hết hạn.
          </p>
        )}
        {error && <p role="alert">{error}</p>}
        <div>
          <button type="button" disabled={busy} onClick={close}>
            Hủy
          </button>
          <button
            className={authorized && !password ? "danger" : "primary"}
            disabled={busy}
          >
            {busy
              ? "Đang xử lý…"
              : !authorized
                ? "Xác thực lại"
                : password
                  ? "Lưu mật khẩu"
                  : "Đăng xuất tất cả"}
          </button>
        </div>
      </form>
    </dialog>
  );
}

export function SecurityView({
  user,
  authorized,
  authorize,
  changePassword,
  signOut,
}) {
  const [action, setAction] = useState("");
  const [notice, setNotice] = useState("");
  const google = /^google_/i.test(user.username || "");
  function open(value) {
    setNotice("");
    setAction(value);
  }
  async function run(value, values) {
    if (!authorized) {
      if ((await authorize()) === null) throw new Error("RedirectFailed");
      return;
    }
    if (value === "logout") return signOut();
    await changePassword(values);
    setAction("");
    setNotice("Đã đổi mật khẩu thành công.");
  }
  return (
    <div className="account-security">
      <section className="mo-box">
        <h1>Bảo mật tài khoản</h1>Quản lý thông tin đăng nhập và bảo vệ tài
        khoản của bạn
      </section>
      <section className="mo-box">
        <h2>Thông tin đăng nhập</h2>
        <div className="security-row">
          <div>
            <strong>Email đăng nhập</strong>
            {user.email || "Chưa có thông tin"}
          </div>
          <span className={user.emailVerified ? "verified" : ""}>
            {user.emailVerified ? (
              <>
                <FiCheckCircle /> Đã xác thực email
              </>
            ) : (
              "Chưa xác minh email"
            )}
          </span>
        </div>
        <div className="security-row">
          <div>
            <strong>Mật khẩu</strong>
            {google ? (
              "Đăng nhập bằng Google"
            ) : (
              <span aria-label="Mật khẩu được ẩn">••••••••••••</span>
            )}
          </div>
          {google ? (
            <a
              href="https://myaccount.google.com/security"
              target="_blank"
              rel="noreferrer"
            >
              Quản lý trên Google
            </a>
          ) : (
            <button onClick={() => open("password")}>Đổi mật khẩu</button>
          )}
        </div>
        {notice && <p role="status">{notice}</p>}
      </section>
      <section className="mo-box">
        <h2>Bảo vệ tài khoản</h2>
        <div className="security-row">
          <div>
            <strong>Xác thực hai yếu tố (2FA)</strong>Bổ sung thêm một lớp xác
            minh khi đăng nhập để tăng cường an toàn và hạn chế rủi ro truy cập
            trái phép vào tài khoản của bạn.
          </div>
          <span>Chưa hỗ trợ</span>
        </div>
      </section>
      <section className="mo-box">
        <h2>Phiên đăng nhập</h2>
        <div className="security-row">
          <div>
            <strong>Đăng xuất khỏi tất cả thiết bị</strong>Đăng xuất khỏi
            TechVina trên các trình duyệt và thiết bị khác nếu bạn nghi ngờ có
            người truy cập tài khoản của mình.
          </div>
          <button className="danger" onClick={() => open("logout")}>
            Đăng xuất tất cả
          </button>
        </div>
      </section>
      {action && (
        <SecurityDialog
          {...{ action, authorized, run }}
          close={() => setAction("")}
        />
      )}
    </div>
  );
}

export default function Security() {
  const { user, accessToken, logout } = useAuth();
  const cognito = useCognito();
  return (
    <SecurityView
      user={user}
      authorized={cognito.user?.scopes.includes(permission)}
      authorize={() =>
        cognito.signinRedirect({
          scope: cognitoAuthConfig.scope + " " + permission,
          prompt: "login",
          state: { returnTo: "/account/security" },
        })
      }
      changePassword={(values) =>
        cognitoRequest("ChangePassword", {
          AccessToken: accessToken,
          ...values,
        })
      }
      signOut={async () => {
        await cognitoRequest("GlobalSignOut", { AccessToken: accessToken });
        await logout();
      }}
    />
  );
}
