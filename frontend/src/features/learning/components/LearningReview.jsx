import { useEffect, useState } from "react";
import { Pencil, Star, Trash2 } from "lucide-react";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { validateContent } from "@/lib/validation.js";
import { request } from "@/services/liveApi.js";
import "./LearningActivity.css";

export default function LearningReview({ session, courseId }) {
  const [saved, setSaved] = useState(null);
  const [loaded, setLoaded] = useState(false);
  const [editing, setEditing] = useState(true);
  const [rating, setRating] = useState(0);
  const [content, setContent] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    request(`/me/courses/${courseId}/review`, { token: session?.token, signal: controller.signal })
      .then((review) => { if (!controller.signal.aborted) { setSaved(review); setRating(review.rating); setContent(review.content || ""); setEditing(false); } })
      .catch((loadError) => {
        if (controller.signal.aborted) return;
        if (loadError.status !== 404) setError(loadError.message);
      })
      .finally(() => { if (!controller.signal.aborted) setLoaded(true); });
    return () => controller.abort();
  }, [courseId, session?.token]);

  async function submit(event) {
    event.preventDefault();
    const message = !rating ? "Chọn từ 1 đến 5 sao trước nhé." : validateContent(content, 2000);
    setError(message);
    if (message) return;
    setBusy(true);
    try {
      const review = await request(`/me/courses/${courseId}/review`, { token: session?.token, method: "PUT", body: { rating, content: content.trim() } });
      setSaved(review); setRating(review.rating); setContent(review.content || ""); setEditing(false);
    } catch (saveError) { setError(saveError.message); }
    finally { setBusy(false); }
  }

  async function deleteReview() {
    setBusy(true);
    try { await request(`/me/courses/${courseId}/review`, { token: session?.token, method: "DELETE" }); setSaved(null); setRating(0); setContent(""); setEditing(true); }
    catch (deleteError) { setError(deleteError.message); }
    finally { setBusy(false); setDeleting(false); }
  }

  return (
    <section className="workspace-panel learning-review">
      <h2>Đánh giá khóa học</h2>
      <p className="workspace-muted">Chia sẻ cảm nhận của bạn về khóa học.</p>
      {!loaded ? <p role="status">Đang tải đánh giá…</p> : saved && !editing ? <>
        <div className="learning-stars" aria-label={`${saved.rating} trên 5 sao`}>{[1, 2, 3, 4, 5].map((n) => <Star key={n} size={20} fill={n <= saved.rating ? "currentColor" : "none"} />)}</div>
        {saved.content && <p className="workspace-user-text">{saved.content}</p>}
        <div className="workspace-inline-actions">
          <button type="button" onClick={() => { setRating(saved.rating); setContent(saved.content || ""); setError(""); setEditing(true); }}><Pencil size={13} />Sửa đánh giá</button>
          <button type="button" onClick={() => setDeleting(true)}><Trash2 size={13} />Xóa đánh giá</button>
        </div>
      </> : <form onSubmit={submit}>
        <fieldset className="learning-rating"><legend>Mức độ hài lòng</legend>{[1, 2, 3, 4, 5].map((n) => <label key={n}><input type="radio" name="rating" value={n} checked={rating === n} onChange={() => { setRating(n); setError(""); }} aria-label={`${n} sao`} /><Star size={24} fill={n <= rating ? "currentColor" : "none"} /></label>)}</fieldset>
        <label className="learning-note-label" htmlFor="learning-review-content">Nhận xét của bạn</label>
        <textarea id="learning-review-content" value={content} onChange={(event) => { setContent(event.target.value); setError(""); }} maxLength={2000} rows={4} aria-invalid={!!error} placeholder="Điều gì giúp bạn hiểu rõ hơn? Bạn muốn nội dung được cải thiện ra sao?" />
        {error && <p className="workspace-error" role="alert">{error}</p>}
        <div className="workspace-form-actions">{saved && <button type="button" className="home-button home-button-secondary" onClick={() => { setRating(saved.rating); setContent(saved.content || ""); setEditing(false); setError(""); }}>Hủy</button>}<button type="submit" className="home-button home-button-primary" disabled={busy}>{busy ? "Đang lưu…" : "Lưu đánh giá"}</button></div>
      </form>}
      {deleting && <ConfirmActionDialog title="Xóa đánh giá của bạn?" description="Đánh giá sẽ bị xóa khỏi tài khoản của bạn." onClose={() => setDeleting(false)} onConfirm={deleteReview} />}
    </section>
  );
}
