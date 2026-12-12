import { useState } from "react";
import { Pencil, Star, Trash2 } from "lucide-react";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { validateContent } from "@/lib/validation.js";
export default function LearningReview({ workspace, courseId }) {
  const saved = workspace.reviews.find((r) => r.courseId === courseId);
  const [editing, setEditing] = useState(!saved);
  const [rating, setRating] = useState(saved?.rating || 0);
  const [content, setContent] = useState(saved?.content || "");
  const [error, setError] = useState("");
  const [deleting, setDeleting] = useState(false);
  function submit(e) {
    e.preventDefault();
    const message = !rating ? "Chọn từ 1 đến 5 sao trước nhé." : validateContent(content, 2000);
    setError(message);
    if (message) return;
    workspace.saveReview(courseId, rating, content);
    setEditing(false);
  }
  return (
    <section className="workspace-panel learning-review">
      <h2>Đánh giá khóa học</h2>
      <p className="workspace-muted">Chia sẻ cảm nhận của bạn · dữ liệu mẫu trong phiên.</p>
      {saved && !editing ? (
        <>
          <div className="learning-stars" aria-label={`${saved.rating} trên 5 sao`}>
            {[1, 2, 3, 4, 5].map((n) => (
              <Star key={n} size={20} fill={n <= saved.rating ? "currentColor" : "none"} />
            ))}
          </div>
          <p className="workspace-user-text">{saved.content}</p>
          <div className="workspace-inline-actions">
            <button
              type="button"
              onClick={() => {
                setRating(saved.rating);
                setContent(saved.content);
                setError("");
                setEditing(true);
              }}
            >
              <Pencil size={13} />
              Sửa đánh giá
            </button>
            <button type="button" onClick={() => setDeleting(true)}>
              <Trash2 size={13} />
              Xóa đánh giá
            </button>
          </div>
        </>
      ) : (
        <form onSubmit={submit}>
          <fieldset className="learning-rating">
            <legend>Mức độ hài lòng</legend>
            {[1, 2, 3, 4, 5].map((n) => (
              <label key={n}>
                <input
                  type="radio"
                  name="rating"
                  value={n}
                  checked={rating === n}
                  onChange={() => {
                    setRating(n);
                    setError("");
                  }}
                  aria-label={`${n} sao`}
                />
                <Star size={24} fill={n <= rating ? "currentColor" : "none"} />
              </label>
            ))}
          </fieldset>
          <label className="learning-note-label" htmlFor="learning-review-content">
            Nhận xét của bạn
          </label>
          <textarea
            id="learning-review-content"
            value={content}
            onChange={(e) => {
              setContent(e.target.value);
              setError("");
            }}
            maxLength={2000}
            rows={4}
            aria-invalid={!!error}
            aria-describedby={error ? "learning-review-error" : undefined}
            placeholder="Điều gì giúp bạn hiểu rõ hơn? Bạn muốn nội dung được cải thiện ra sao?"
          />
          {error && (
            <p className="workspace-error" id="learning-review-error" role="alert">
              {error}
            </p>
          )}
          <div className="workspace-form-actions">
            {saved && (
              <button
                type="button"
                className="home-button home-button-secondary"
                onClick={() => setEditing(false)}
              >
                Hủy
              </button>
            )}
            <button type="submit" className="home-button home-button-primary">
              Lưu đánh giá mẫu
            </button>
          </div>
        </form>
      )}
      {deleting && (
        <ConfirmActionDialog
          title="Xóa đánh giá của bạn?"
          description="Đánh giá sẽ bị xóa trong dữ liệu mẫu của phiên này."
          onClose={() => setDeleting(false)}
          onConfirm={() => {
            workspace.deleteReview(courseId);
            setRating(0);
            setContent("");
            setEditing(true);
            setDeleting(false);
          }}
        />
      )}
    </section>
  );
}
