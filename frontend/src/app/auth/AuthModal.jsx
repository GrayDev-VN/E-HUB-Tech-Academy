import { lazy, Suspense } from "react";
import Dialog from "@/components/ui/Dialog.jsx";
import LoadingScreen from "@/components/ui/LoadingScreen.jsx";
const LoginPage = lazy(() => import("@/features/auth/pages/LoginPage.jsx"));
const RegisterPage = lazy(() => import("@/features/auth/pages/RegisterPage.jsx"));
const ForgotPasswordPage = lazy(() => import("@/features/auth/pages/ForgotPasswordPage.jsx"));
const ResetPasswordPage = lazy(() => import("@/features/auth/pages/ResetPasswordPage.jsx"));
export default function AuthModal({ controller }) {
  const { view, token, show, close } = controller;
  const login = () => show("login");
  const forgot = () => show("forgot-password");
  if (view === "reset-password")
    return (
      <Suspense fallback={<LoadingScreen />}>
        <ResetPasswordPage token={token} onLogin={login} onRequestNewLink={forgot} />
      </Suspense>
    );
  let panel;
  if (view === "login")
    panel = <LoginPage onRegister={() => show("register")} onForgotPassword={forgot} />;
  if (view === "register") panel = <RegisterPage onLogin={login} />;
  if (view === "forgot-password")
    panel = <ForgotPasswordPage onLogin={login} onPreviewReset={() => show("reset-preview")} />;
  if (view === "reset-preview")
    panel = <ResetPasswordPage isPreview onLogin={login} onRequestNewLink={forgot} />;
  return panel ? (
    <Dialog onClose={close}>
      <Suspense fallback={<LoadingScreen compact />}>{panel}</Suspense>
    </Dialog>
  ) : null;
}
