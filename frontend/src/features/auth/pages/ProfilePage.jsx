import { useEffect, useId, useRef, useState } from "react";
import { ArrowRight, BookOpen, Eye, EyeOff, LockKeyhole, UserRound } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import { request } from "@/services/liveApi.js";
import { learningUrl } from "@/lib/routes.js";
import "./ProfilePage.css";

function Overview({ user, token }) {
  const [result, setResult] = useState(null);
  const [attempt, retry] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      const courses = [];
      let page = 0;
      let batch;
      do {
        batch = await request(`/me/courses?page=${page}&size=48&sort=enrolledAt,desc`, {
          token,
          signal: controller.signal,
        });
        courses.push(...batch.content);
        page++;
      } while (page < (batch.totalPages ?? batch.page?.totalPages));
      if (!controller.signal.aborted) setResult({ courses });
    }
    load().catch((error) => {
      if (!controller.signal.aborted) setResult({ error: error.message });
    });
    return () => controller.abort();
  }, [token, attempt]);

  return (
    <>
      <p className="account-greeting">Chào {user.displayName},</p>
      <h2>Tổng quan học tập</h2>
      {result?.courses && (
        <dl className="account-stats">
          <div>
            <dt>Đã đăng ký</dt>
            <dd>{result.courses.length}</dd>
          </div>
          <div>
            <dt>Miễn phí</dt>
            <dd>{result.courses.filter((course) => course.courseType === "FREE").length}</dd>
          </div>
          <div>
            <dt>Trả phí</dt>
            <dd>{result.courses.filter((course) => course.courseType === "PAID").length}</dd>
          </div>
        </dl>
      )}
      <h3 className="account-section-title">Khóa học của tôi</h3>
      {!result ? (
        <p className="account-status-text" role="status">
          Đang tải khóa học…
        </p>
      ) : result.error ? (
        <div className="account-inline-error" role="alert">
          <span>{result.error}</span>
          <button
            type="button"
            className="ehub-btn-secondary"
            onClick={() => {
              setResult(null);
              retry((n) => n + 1);
            }}
          >
            Thử lại
          </button>
        </div>
      ) : result.courses.length ? (
        <div className="account-grid">
          {result.courses.map((course) => (
            <article className="account-course" key={course.courseId}>
              <div className="account-cover" aria-hidden="true">
                <BookOpen size={44} />
                {course.thumbnailUrl && (
                  <img
                    src={course.thumbnailUrl}
                    alt=""
                    onError={(event) => {
                      event.currentTarget.hidden = true;
                    }}
                  />
                )}
              </div>
              <div className="account-course-body">
                <small>{course.courseType === "FREE" ? "Miễn phí" : "Trả phí"}</small>
                <h3>{course.courseTitle}</h3>
                <a className="ehub-btn-primary" href={learningUrl(course.courseId)}>
                  Vào học <ArrowRight size={16} aria-hidden="true" />
                </a>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <div className="account-empty">
          <BookOpen size={32} aria-hidden="true" />
          <p>Bạn chưa đăng ký khóa học nào</p>
          <a href="/courses" className="ehub-btn-primary">
            Khám phá khóa học
          </a>
        </div>
      )}
    </>
  );
}

function PersonalInfo({ session, onOpenAuth }) {
  const { user, updateProfile, uploadAvatar } = session;
  const formId = useId();
  const picker = useRef(null);
  const [editing, setEditing] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [emailChangedDone, setEmailChangedDone] = useState(false);

  const [name, setName] = useState(user.displayName);
  const [fullName, setFullName] = useState(user.fullName || "");
  const [email, setEmail] = useState(user.email);
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);

  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  const address = email.trim().toLowerCase();
  const currentEmail = (user.email || "").trim().toLowerCase();
  const changeEmail = address !== currentEmail;
  const unchanged =
    !changeEmail &&
    name.trim() === user.displayName &&
    fullName.trim() === (user.fullName || "");
  const blankName = !name.trim();
  const blankEmail = !address;
  const missingPasswordForEmail = changeEmail && !confirmPassword;

  function resetForm() {
    setEditing(false);
    setName(user.displayName);
    setFullName(user.fullName || "");
    setEmail(user.email);
    setConfirmPassword("");
    setShowConfirmPassword(false);
    setError("");
    setMessage("");
  }

  async function submit(event) {
    event.preventDefault();
    if (!editing || saving || uploading || unchanged) return;
    if (blankName) {
      setError("Vui lòng nhập tên hiển thị.");
      return;
    }
    if (blankEmail) {
      setError("Vui lòng nhập email hợp lệ.");
      return;
    }
    if (missingPasswordForEmail) {
      setError("Vui lòng nhập mật khẩu hiện tại để xác nhận đổi email.");
      return;
    }

    setSaving(true);
    setError("");
    setMessage("");
    try {
      const payload = {
        displayName: name.trim(),
        fullName: fullName.trim(),
        email: address,
        ...(changeEmail ? { currentPassword: confirmPassword } : {}),
      };
      const saved = await updateProfile(payload, false);
      if (changeEmail) {
        setEmailChangedDone(true);
        return;
      }
      setName(saved.displayName);
      setFullName(saved.fullName || "");
      setEmail(saved.email);
      setConfirmPassword("");
      setEditing(false);
      setMessage("Đã cập nhật thông tin cá nhân.");
    } catch (failure) {
      setError(failure.message);
    } finally {
      setSaving(false);
    }
  }

  if (emailChangedDone) {
    return (
      <div className="account-form">
        <h2>Đã đổi địa chỉ email</h2>
        <p className="account-relogin-note">
          Email đăng nhập của bạn đã được cập nhật thành <strong>{address}</strong>. Vì lý do bảo
          mật, vui lòng đăng nhập lại bằng email mới.
        </p>
        <button
          type="button"
          className="ehub-btn-primary"
          onClick={() => {
            session.clear?.();
            onOpenAuth("login");
          }}
        >
          Đăng nhập lại
        </button>
      </div>
    );
  }

  return (
    <div className="account-form">
      <div className="account-identity">
        <button
          className="profile-avatar-edit"
          type="button"
          aria-label="Cập nhật ảnh đại diện"
          disabled={saving || uploading}
          onClick={() => picker.current?.click()}
        >
          {user.avatarUrl ? (
            <img className="profile-avatar-image" src={user.avatarUrl} alt="" />
          ) : (
            <UserRound size={32} aria-hidden="true" />
          )}
          <span>Cập nhật</span>
        </button>
        <div className="account-identity-text">
          <strong>{user.displayName}</strong>
          <p>{user.email}</p>
          <small>Ảnh JPG hoặc PNG, tối đa 7 MB.</small>
        </div>
      </div>

      <input
        ref={picker}
        hidden
        type="file"
        accept="image/png,image/jpeg"
        disabled={saving || uploading}
        onChange={async (event) => {
          const file = event.target.files?.[0];
          event.target.value = "";
          if (!file) return;
          setError("");
          setMessage("");
          if (file.size > 7 * 1024 * 1024) {
            setError("Ảnh đại diện vượt quá 7 MB.");
            return;
          }
          setUploading(true);
          try {
            await uploadAvatar(file);
            setMessage("Đã cập nhật ảnh đại diện.");
          } catch (failure) {
            setError(failure.message);
          } finally {
            setUploading(false);
          }
        }}
      />
      {uploading && (
        <p className="account-status-text" role="status">
          Đang cập nhật ảnh đại diện…
        </p>
      )}

      <form onSubmit={submit} noValidate aria-busy={saving}>
        <h2>Thông tin cá nhân</h2>

        {[
          ["fullName", "Họ và tên", fullName],
          ["displayName", "Tên hiển thị", name],
        ].map(([key, label, value]) => (
          <div key={key} className="profile-field-row">
            {editing ? (
              <>
                <label htmlFor={`${formId}-${key}`}>{label}</label>
                <input
                  id={`${formId}-${key}`}
                  autoFocus={key === "fullName"}
                  autoComplete={key === "fullName" ? "name" : "nickname"}
                  value={value}
                  maxLength={255}
                  disabled={saving}
                  aria-invalid={key === "displayName" && blankName}
                  aria-describedby={
                    key === "displayName" && blankName ? `${formId}-name-error` : undefined
                  }
                  onChange={(event) => {
                    if (key === "fullName") setFullName(event.target.value);
                    else setName(event.target.value);
                    setMessage("");
                    setError("");
                  }}
                />
                {key === "displayName" && blankName && (
                  <p className="account-field-error" role="alert" id={`${formId}-name-error`}>
                    Vui lòng nhập tên hiển thị.
                  </p>
                )}
              </>
            ) : (
              <>
                <span className="profile-field-label">{label}</span>
                <p className="profile-field-value">{value || "Chưa cập nhật"}</p>
              </>
            )}
          </div>
        ))}

        <div className="profile-field-row">
          {editing ? (
            <>
              <label htmlFor={`${formId}-email`}>Email</label>
              <input
                type="email"
                id={`${formId}-email`}
                autoComplete="email"
                required
                maxLength={320}
                value={email}
                disabled={saving}
                aria-invalid={blankEmail}
                onChange={(event) => {
                  setEmail(event.target.value);
                  setMessage("");
                  setError("");
                }}
              />
              {changeEmail && (
                <div className="profile-email-confirm">
                  <p className="profile-confirm-hint">
                    Đổi email yêu cầu xác nhận mật khẩu hiện tại. Sau khi lưu, bạn sẽ cần đăng nhập
                    lại bằng email mới.
                  </p>
                  <label htmlFor={`${formId}-current-password`}>Mật khẩu hiện tại</label>
                  <div className="account-password-input">
                    <LockKeyhole className="account-password-lead-icon" size={16} aria-hidden="true" />
                    <input
                      id={`${formId}-current-password`}
                      type={showConfirmPassword ? "text" : "password"}
                      value={confirmPassword}
                      maxLength={72}
                      autoComplete="current-password"
                      placeholder="Nhập mật khẩu hiện tại"
                      disabled={saving}
                      aria-invalid={missingPasswordForEmail}
                      onChange={(event) => {
                        setConfirmPassword(event.target.value);
                        setError("");
                      }}
                    />
                    <button
                      type="button"
                      className="account-password-toggle"
                      aria-label={
                        showConfirmPassword ? "Ẩn mật khẩu hiện tại" : "Hiện mật khẩu hiện tại"
                      }
                      aria-pressed={showConfirmPassword}
                      onClick={() => setShowConfirmPassword((previous) => !previous)}
                    >
                      {showConfirmPassword ? (
                        <EyeOff size={18} aria-hidden="true" />
                      ) : (
                        <Eye size={18} aria-hidden="true" />
                      )}
                    </button>
                  </div>
                </div>
              )}
            </>
          ) : (
            <>
              <span className="profile-field-label">Email</span>
              <p className="profile-field-value">{user.email}</p>
            </>
          )}
        </div>

        <dl className="profile-meta-grid">
          <div>
            <dt>Vai trò</dt>
            <dd>{user.role === "ADMIN" ? "Quản trị viên" : "Học viên"}</dd>
          </div>
          <div>
            <dt>Trạng thái tài khoản</dt>
            <dd>
              <span className={`profile-status-badge${user.status === "ACTIVE" ? " is-active" : ""}`}>
                {user.status === "ACTIVE" ? "Đang hoạt động" : "Đã khóa"}
              </span>
            </dd>
          </div>
        </dl>

        {error && (
          <p className="account-dialog-alert" role="alert">
            {error}
          </p>
        )}
        {message && (
          <p className="account-success-text" role="status">
            {message}
          </p>
        )}

        {editing ? (
          <div className="account-actions">
            <button
              type="submit"
              className="ehub-btn-primary"
              disabled={saving || uploading || blankName || blankEmail || unchanged}
            >
              {saving ? "Đang lưu…" : "Lưu thay đổi"}
            </button>
            <button type="button" className="ehub-btn-secondary" disabled={saving} onClick={resetForm}>
              Hủy
            </button>
          </div>
        ) : (
          <div className="account-actions">
            <button
              className="ehub-btn-primary"
              type="button"
              onClick={() => {
                setEditing(true);
                setError("");
                setMessage("");
              }}
            >
              Cập nhật thông tin
            </button>
          </div>
        )}
      </form>

    </div>
  );
}

export default function ProfilePage({ session, onOpenAuth, navigate }) {
  const { user } = session;
  return (
    <div className="home-page account-page">
      <Header session={session} onOpenAuth={onOpenAuth} isCatalog isDetail />
      <main className="account-main">
        <nav className="account-crumb" aria-label="Đường dẫn">
          <a href="/">Trang chủ</a>
          <span aria-hidden="true">/</span>
          <span aria-current="page">Tài khoản của tôi</span>
        </nav>
        <h1>Tài khoản của tôi</h1>
        {user ? (
          <div className="account-columns">
            <section className="account-content" aria-label="Thông tin cá nhân">
              <PersonalInfo session={session} onOpenAuth={onOpenAuth} />
            </section>
            <section className="account-content" aria-label="Tổng quan học tập">
              {user.role === "LEARNER" ? (
                <Overview user={user} token={session.token} />
              ) : (
                <div className="account-admin-overview">
                  <h2>Tổng quan quản trị</h2>
                  <p>Quản lý danh mục, khóa học, video và tài liệu từ bảng quản trị E-Hub.</p>
                  <a href="/admin" className="ehub-btn-primary">
                    Mở bảng quản trị <ArrowRight size={16} aria-hidden="true" />
                  </a>
                </div>
              )}
            </section>
          </div>
        ) : session.checking ? (
          <p className="account-status-text" role="status">
            Đang tải tài khoản…
          </p>
        ) : session.error ? (
          <div className="account-inline-error" role="alert">
            <span>{session.error}</span>
            <button type="button" className="ehub-btn-secondary" onClick={session.retry}>
              Thử lại
            </button>
          </div>
        ) : (
          <div className="account-content account-guest">
            <h2>Bạn chưa đăng nhập</h2>
            <p>Đăng nhập để cập nhật thông tin cá nhân, đổi mật khẩu và xem khóa học của bạn.</p>
            <button type="button" className="ehub-btn-primary" onClick={() => onOpenAuth("login")}>
              Đăng nhập để xem tài khoản
            </button>
          </div>
        )}
      </main>
      <Footer isCatalog onChooseCategory={(id) => navigate(`/courses?categoryId=${id}`)} />
    </div>
  );
}

