import { Check, GraduationCap, LockKeyhole } from "lucide-react";

export default function CheckoutSteps({ isSuccess = false }) {
  const steps = [
    { label: "Chọn khóa học", detail: "Đã chọn", icon: Check, complete: true },
    {
      label: "Thanh toán",
      detail: isSuccess ? "Hoàn tất mẫu" : "Xem trước",
      icon: LockKeyhole,
      current: !isSuccess,
      complete: isSuccess,
    },
    {
      label: "Bắt đầu học",
      detail: isSuccess ? "Chờ kết nối hệ thống" : "Sau khi được xác nhận",
      icon: GraduationCap,
      current: isSuccess,
    },
  ];
  return (
    <ol className="checkout-steps" aria-label="Các bước đăng ký khóa học">
      {steps.map(({ label, detail, icon: Icon, current, complete }) => (
        <li
          key={label}
          className={complete ? "is-complete" : current ? "is-current" : ""}
          aria-current={current ? "step" : undefined}
        >
          <span className="checkout-step-icon">
            <Icon size={19} aria-hidden="true" />
          </span>
          <strong>{label}</strong>
          <small>{detail}</small>
        </li>
      ))}
    </ol>
  );
}
