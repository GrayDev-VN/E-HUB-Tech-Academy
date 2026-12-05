import { Star } from "lucide-react";
import { getHomeReviews } from "@/services/homeService.js";

const demoReviews = getHomeReviews();

export default function LearnerReviews() {
  return (
    <section className="home-reviews" id="cong-dong" aria-labelledby="reviews-heading">
      <div className="home-container">
        <div className="home-section-centered" data-reveal="">
          <span className="home-eyebrow">CÙNG HỌC, CÙNG CHIA SẺ</span>
          <h2 id="reviews-heading">Góc nhìn từ hành trình học tập</h2>
          <p>
            Video, tài liệu và những cuộc trao đổi giúp kiến thức trở nên gần hơn với việc thực
            hành.
          </p>
          <span className="home-preview-label">
            Đánh giá minh họa cho bản xem trước, chưa phải phản hồi học viên thực.
          </span>
        </div>
        <div className="home-review-grid">
          {demoReviews.map((review, index) => (
            <article
              className="home-review-card"
              key={review.id}
              data-reveal=""
              data-reveal-delay={index}
            >
              <div className="home-review-stars" aria-label="Đánh giá minh họa 5 trên 5 sao">
                {Array.from({ length: 5 }, (_, index) => (
                  <Star size={17} fill="currentColor" aria-hidden="true" key={index} />
                ))}
              </div>
              <blockquote>“{review.quote}”</blockquote>
              <div className="home-review-author">
                <span>{review.initials}</span>
                <div>
                  <strong>{review.author}</strong>
                  <small>{review.track}</small>
                </div>
              </div>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
