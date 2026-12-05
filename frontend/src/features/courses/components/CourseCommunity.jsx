import { MessageCircle, Star } from "lucide-react";

export default function CourseCommunity({ onSignIn }) {
  return (
    <section
      className="course-community"
      id="course-community"
      aria-labelledby="course-community-title"
      data-reveal=""
    >
      <span className="home-eyebrow">CÙNG HỌC, CÙNG CHIA SẺ</span>
      <h2 id="course-community-title">Đánh giá &amp; hỏi đáp</h2>
      <div className="course-community-grid">
        <div className="course-community-card">
          <span className="course-community-icon">
            <Star size={22} aria-hidden="true" />
          </span>
          <h3>Góc nhìn từ người học</h3>
          <p>
            Bản xem trước chưa có dữ liệu đánh giá. Các phản hồi sẽ được hiển thị tại đây khi kết
            nối hệ thống.
          </p>
          <span className="course-community-caption">
            Học viên đã đăng ký có thể gửi đánh giá khóa học.
          </span>
        </div>
        <div className="course-community-card">
          <span className="course-community-icon">
            <MessageCircle size={22} aria-hidden="true" />
          </span>
          <h3>Hỏi để hiểu sâu hơn</h3>
          <p>Trao đổi về những phần chưa rõ và đọc phản hồi từ cộng đồng ngay trong khóa học.</p>
          <button className="home-text-button" type="button" onClick={onSignIn}>
            Đăng nhập để tiếp tục
          </button>
          <span className="course-community-caption">Cần quyền học để gửi câu hỏi và trả lời.</span>
        </div>
      </div>
    </section>
  );
}
