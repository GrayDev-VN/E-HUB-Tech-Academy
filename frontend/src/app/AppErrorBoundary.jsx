import { Component } from "react";
export default class AppErrorBoundary extends Component {
  state = { failed: false };
  static getDerivedStateFromError() {
    return { failed: true };
  }
  render() {
    if (!this.state.failed) return this.props.children;
    return (
      <main className="app-error" role="alert">
        <span>E-HUB TECH ACADEMY</span>
        <h1>Chưa thể hiển thị nội dung.</h1>
        <p>Bạn thử tải lại trang nhé. Các thay đổi trong phiên dữ liệu mẫu sẽ được đặt lại.</p>
        <div>
          <button type="button" onClick={() => window.location.reload()}>
            Tải lại trang
          </button>
          <a href="/">Về trang chủ</a>
        </div>
      </main>
    );
  }
}
