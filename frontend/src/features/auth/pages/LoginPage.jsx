import AuthLayout from "../components/AuthLayout.jsx";
import LoginForm from "../components/LoginForm.jsx";
import useFeedback from "@/hooks/useFeedback.js";

export default function LoginPage({ onLogin, onRegister, onForgotPassword }) {
  const { notification, notify, dismiss } = useFeedback();

  async function handleLogin(credentials) {
    if (onLogin) {
      await onLogin(credentials);
      return;
    }
    notify({
      type: "info",
      title: "Thông tin hợp lệ",
      message: "Giao diện chưa kết nối API đăng nhập. Bạn chưa được đăng nhập.",
    });
  }

  return (
    <AuthLayout
      title="Chào mừng trở lại!"
      description="Đăng nhập để khám phá khóa học và tiếp tục hành trình của bạn."
      notification={notification}
      onDismiss={dismiss}
    >
      <LoginForm
        onSubmit={handleLogin}
        onFeedback={notify}
        onForgotPassword={
          onForgotPassword ??
          (() =>
            notify({
              type: "info",
              title: "Quên mật khẩu",
              message: "Màn hình khôi phục mật khẩu chưa được triển khai.",
            }))
        }
      />
      <p className="register-link">
        Chưa có tài khoản E-Hub?{" "}
        <button type="button" className="auth-text-button" onClick={onRegister}>
          Đăng ký ngay
        </button>
      </p>
    </AuthLayout>
  );
}
