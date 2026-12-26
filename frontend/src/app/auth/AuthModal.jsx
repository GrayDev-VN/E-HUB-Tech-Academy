import { lazy, Suspense, useEffect, useRef, useState } from "react";
import { request } from "@/services/liveApi.js";
import Dialog from "@/components/ui/Dialog.jsx";
import LoadingScreen from "@/components/ui/LoadingScreen.jsx";
import AuthLayout from "@/features/auth/components/AuthLayout.jsx";
const LoginPage = lazy(() => import("@/features/auth/pages/LoginPage.jsx"));
const RegisterPage = lazy(() => import("@/features/auth/pages/RegisterPage.jsx"));
const ForgotPasswordPage = lazy(() => import("@/features/auth/pages/ForgotPasswordPage.jsx"));
const ResetPasswordPage = lazy(() => import("@/features/auth/pages/ResetPasswordPage.jsx"));
export default function AuthModal({ controller, session, navigate }) {
  const { view, token, verificationToken, verification, show, close, completeVerification } = controller;
  const [registeredEmail, setRegisteredEmail] = useState("");
  const inFlightVerification = useRef(null);
  const login = () => show("login");
  const forgot = () => show("forgot-password");

  useEffect(() => {
    if (!verificationToken) return;
    if (!/^[A-Za-z0-9_-]{43}$/.test(verificationToken)) {
      completeVerification({ error: "Nút xác nhận email không còn hợp lệ." });
      return;
    }
    if (inFlightVerification.current?.token !== verificationToken) {
      inFlightVerification.current = {
        token: verificationToken,
        promise: request("/auth/verify-email", { method: "POST", body: { token: verificationToken } }),
      };
    }
    let active = true;
    inFlightVerification.current.promise.then(
      () => { if (active) completeVerification({ verified: true }); },
      (failure) => {
        if (active) completeVerification({ error: failure.message || "Chưa xác thực được email." });
      },
    );
    return () => { active = false; };
  }, [completeVerification, verificationToken]);

  if (view === "reset-password")
    return (
      <Suspense fallback={<LoadingScreen />}>
        <ResetPasswordPage token={token} onLogin={login} onRequestNewLink={forgot}
          onResetPassword={async (body) => {
            await request("/auth/reset-password", { method: "POST", body });
            session.clear();
          }}
        />
      </Suspense>
    );
  let panel;
  if (view === "login")
    panel = (
      <LoginPage
        emailVerified={verification?.verified}
        verificationPending={Boolean(verificationToken)}
        verificationError={verification?.error}
        onRegister={() => show("register")}
        onForgotPassword={forgot}
        onLogin={async (body) => {
          const user = await session.login(body);
          if (user.role === "ADMIN") navigate("/admin", { replace: true });
          else if (controller.background.pathname.startsWith("/admin")) navigate("/", { replace: true });
          else close();
        }}
      />
    );
  if (view === "register")
    panel = (
      <RegisterPage
        onLogin={login}
        onRegister={async (body) => {
          await request("/auth/register", { method: "POST", body });
          setRegisteredEmail(body.email);
          show("check-email");
        }}
      />
    );
  if (view === "check-email")
    panel = (
      <AuthLayout title="Kiểm tra hộp thư"
        description={registeredEmail
          ? `Mở email gửi tới ${registeredEmail} và bấm “Xác nhận email” để hoàn tất đăng ký.`
          : "Bấm “Xác nhận email” trong thư từ E-HUB để hoàn tất đăng ký."}>
        <p>Thử kiểm tra thư rác. Nếu cần thư mới, gửi lại form đăng ký với cùng email và mật khẩu.</p>
        <button className="login-button" type="button" onClick={() => show("register")}>Về form đăng ký</button>
      </AuthLayout>
    );
  if (view === "forgot-password")
    panel = <ForgotPasswordPage onLogin={login} onRequestReset={(body) =>
      request("/auth/forgot-password", { method: "POST", body })} />;
  return panel ? (
    <Dialog onClose={close}>
      <Suspense fallback={<LoadingScreen compact />}>{panel}</Suspense>
    </Dialog>
  ) : null;
}
