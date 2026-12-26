import "./Footer.css";
import EHubLogoMark from "./EHubLogoMark.jsx";

const currentYear = new Date().getFullYear();

export default function Footer({ onChooseCategory, isCatalog = false }) {
  const home = isCatalog ? "/" : "";

  return (
    <footer className="home-footer">
      <div className="home-container">
        <div className="home-footer-grid">
          <div>
            <a className="home-logo" href={home || "#trang-chu"}>
              <EHubLogoMark />
              <strong>E-HUB Tech Academy</strong>
            </a>
            <p className="footer-tagline">Learn. Build. Grow.</p>
            <p>
              Nền tảng học công nghệ thực chiến, kết nối kiến thức với thực tiễn, giúp bạn phát
              triển kỹ năng và tự tin xây dựng sự nghiệp trong lĩnh vực công nghệ.
            </p>
          </div>
          <div>
            <h3>Khám phá</h3>
            <button type="button" onClick={() => onChooseCategory("backend")}>
              Backend &amp; Microservices
            </button>
            <button type="button" onClick={() => onChooseCategory("cloud")}>
              Cloud &amp; DevOps
            </button>
            <button type="button" onClick={() => onChooseCategory("ai")}>
              AI &amp; Data Engineering
            </button>
            <a href="/courses">Tất cả khóa học</a>
          </div>
          <div>
            <h3>Cộng đồng</h3>
            <a href="/forum">Diễn đàn thảo luận</a>
            <a href="/forum/new">Chia sẻ kiến thức</a>
            <a href="/forum?topicId=qa">Hỏi đáp cùng cộng đồng</a>
          </div>
          <div>
            <h3>Về E-HUB</h3>
            <a href={home + "#home-heading"}>Giới thiệu</a>
            <a href={home + "#triet-ly"}>Triết lý đào tạo</a>
            <a href={home + "#goi-y"}>Lộ trình học tập</a>
          </div>
        </div>
        <div className="home-footer-bottom">
          <span>© {currentYear} E-HUB Tech Academy. All rights reserved.</span>
          <span className="footer-legal">Điều khoản sử dụng · Chính sách bảo mật</span>
        </div>
      </div>
    </footer>
  );
}
