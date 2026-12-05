export default function LoadingScreen({ compact = false }) {
  return (
    <div className={`app-loading${compact ? " is-compact" : ""}`} role="status" aria-live="polite">
      <span aria-hidden="true" />
      <p>Đang chuẩn bị nội dung…</p>
    </div>
  );
}
