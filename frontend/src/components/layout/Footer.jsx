import "./Footer.css";
import { SquareTerminal } from "lucide-react";

const currentYear = new Date().getFullYear();

export default function Footer({ onOpenAuth, onChooseCategory, isCatalog = false }) {
  return (
    <footer className="home-footer">
      <div className="home-container">
        <div className="home-footer-grid">
          <div>
            <a className="home-logo" href={isCatalog ? "/" : "#trang-chu"}>
              <span className="home-logo-mark">
                <SquareTerminal size={20} aria-hidden="true" />
              </span>
              <strong>E-HUB</strong>
            </a>
            <p>Nền tảng học công nghệ qua video, tài liệu và cộng đồng chia sẻ kiến thức.</p>
          </div>
          <div>
            <h3>CHƯƠNG TRÌNH ĐÀO TẠO</h3>
            <button type="button" onClick={() => onChooseCategory("backend")}>
              Backend &amp; Microservices
            </button>
            <button type="button" onClick={() => onChooseCategory("cloud")}>
              Cloud &amp; DevOps
            </button>
            <button type="button" onClick={() => onChooseCategory("ai")}>
              AI &amp; Dữ liệu
            </button>
            <a href="/courses">Khám phá khóa học mẫu</a>
          </div>
          <div>
            <h3>HỆ SINH THÁI TRI THỨC</h3>
            <a href={isCatalog ? "/#triet-ly" : "#triet-ly"}>Triết lý học tập</a>
            <a href={isCatalog ? "/#goi-y" : "#goi-y"}>Tìm điểm bắt đầu</a>
            <a href="/forum">Diễn đàn tri thức</a>
          </div>
          <div>
            <h3>TÀI KHOẢN &amp; HỖ TRỢ</h3>
            <button type="button" onClick={() => onOpenAuth("login")}>
              Đăng nhập
            </button>
            <button type="button" onClick={() => onOpenAuth("register")}>
              Tạo tài khoản
            </button>
            <button type="button" onClick={() => onOpenAuth("forgot-password")}>
              Quên mật khẩu
            </button>
          </div>
        </div>
        <div className="home-footer-bottom">
          <span>© {currentYear} E-Hub Tech Academy.</span>
          <span>Học công nghệ. Xây nền tảng. Cùng tiến xa.</span>
        </div>
      </div>
    </footer>
  );
}
