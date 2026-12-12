import { useState } from "react";
import AuthLayout from "../components/AuthLayout.jsx";
import RegisterForm from "../components/RegisterForm.jsx";
import useFeedback from "@/hooks/useFeedback.js";

export default function RegisterPage({ onRegister, onLogin }) {
  const { notification, notify, dismiss } = useFeedback();
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleRegister(request) {
    if (onRegister) {
      await onRegister(request);
      return;
    }
    notify({
      type: "info",
      title: "Thông tin hợp lệ",
      message: "Giao diện chưa kết nối API đăng ký. Tài khoản chưa được tạo.",
    });
  }

  return (
    <AuthLayout
      variant="register"
      title="Bắt đầu cùng E-Hub"
      description="Tạo tài khoản để khám phá khóa học và bắt đầu hành trình của bạn."
      notification={notification}
      onDismiss={dismiss}
    >
      <RegisterForm
        onSubmit={handleRegister}
        onFeedback={notify}
        onPendingChange={setIsSubmitting}
      />
      <p className="register-link">
        Đã có tài khoản?{" "}
        <button
          type="button"
          className="auth-text-button"
          onClick={onLogin}
          disabled={isSubmitting}
        >
          Đăng nhập
        </button>
      </p>
    </AuthLayout>
  );
}
