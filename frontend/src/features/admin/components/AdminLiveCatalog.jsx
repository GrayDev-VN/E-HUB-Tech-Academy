import { useEffect, useRef, useState } from "react";
import { Empty, Field, Table } from "./AdminUI.jsx";
import { validateAdminFile } from "@/services/adminService.js";
import { request } from "@/services/liveApi.js";
import CourseCover from "@/components/course/CourseCover.jsx";

const courseUrl = (id) => `/admin/courses/${id}`;
const metadataFields = ["title", "slug", "categoryId", "description", "syllabusText"];

function uploadBody(file) {
  const body = new FormData();
  body.append("file", file);
  return body;
}

function useAction({ refresh, notify }) {
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const busy = useRef(false);

  async function run(action, message) {
    if (busy.current) return;
    busy.current = true;
    setPending(true);
    setError("");
    try {
      await action();
      refresh();
      notify(message);
    } catch (failure) {
      setError(failure.message);
    } finally {
      busy.current = false;
      setPending(false);
    }
  }

  return { pending, error, run };
}

function ErrorMessage({ error }) {
  return error ? (
    <p className="admin-error" role="alert">
      {error}
    </p>
  ) : null;
}

export function AdminCatalog(props) {
  const { data, api } = props;
  const action = useAction(props);
  const [query, setQuery] = useState("");
  const courses = data.courses.filter(({ title }) =>
    title.toLocaleLowerCase("vi").includes(query.toLocaleLowerCase("vi")),
  );
  return (
    <>
      <div className="admin-page-heading">
        <h1>Khóa học</h1>
        <a className="admin-button primary" href="/admin/courses/new">
          Tạo khóa học
        </a>
      </div>
      <section className="admin-panel">
        <input
          type="search"
          aria-label="Tìm khóa học"
          placeholder="Tìm theo tên khóa học…"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
        <ErrorMessage error={action.error} />
        {courses.length ? (
          <Table headings={["Khóa học", "Danh mục", "Học phí", "Thao tác"]}>
            {courses.map((course) => (
              <tr key={course.id}>
                <td>
                  <a href={courseUrl(course.id)}>{course.title}</a>
                  <small>{course.slug}</small>
                </td>
                <td>{course.categoryName}</td>
                <td>{formatCoursePrice(course)}</td>
                <td>
                  <button
                    className="danger"
                    disabled={action.pending}
                    onClick={() => {
                      if (window.confirm(`Xóa khóa học “${course.title}”?`)) {
                        void action.run(
                          () => api(courseUrl(course.id), { method: "DELETE" }),
                          "Đã xóa khóa học.",
                        );
                      }
                    }}
                  >
                    Xóa
                  </button>
                </td>
              </tr>
            ))}
          </Table>
        ) : (
          <Empty>Chưa có khóa học phù hợp.</Empty>
        )}
      </section>
    </>
  );
}

export function AdminCategories(props) {
  const { data, api } = props;
  const [editing, setEditing] = useState(null);
  const action = useAction(props);
  const [version, setVersion] = useState(0);
  function save(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    void action.run(async () => {
      await api(editing ? `/admin/categories/${editing.id}` : "/admin/categories", {
        method: editing ? "PATCH" : "POST",
        body,
      });
      setEditing(null);
      setVersion((value) => value + 1);
    }, "Đã lưu danh mục.");
  }
  return (
    <>
      <h1>Danh mục</h1>
      <ErrorMessage error={action.error} />
      <div className="admin-editor-grid">
        <section className="admin-panel">
          {data.categories.length ? (
            <Table headings={["Tên", "Slug", "Thao tác"]}>
              {data.categories.map((category) => (
                <tr key={category.id}>
                  <td>{category.name}</td>
                  <td>{category.slug}</td>
                  <td>
                    <div className="admin-actions">
                      <button disabled={action.pending} onClick={() => setEditing(category)}>
                        Sửa
                      </button>
                      <button
                        className="danger"
                        disabled={action.pending}
                        onClick={() => {
                          if (window.confirm(`Xóa danh mục “${category.name}”?`)) {
                            void action.run(async () => {
                              await api(`/admin/categories/${category.id}`, { method: "DELETE" });
                              if (editing?.id === category.id) setEditing(null);
                            }, "Đã xóa danh mục.");
                          }
                        }}
                      >
                        Xóa
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </Table>
          ) : (
            <Empty>Chưa có danh mục.</Empty>
          )}
        </section>
        <section className="admin-panel">
          <h2>{editing ? "Sửa danh mục" : "Tạo danh mục"}</h2>
          <form key={editing?.id || version} onSubmit={save}>
            <Field label="Tên">
              <input name="name" defaultValue={editing?.name} required maxLength={255} />
            </Field>
            <Field label="Slug">
              <input
                name="slug"
                defaultValue={editing?.slug}
                required
                maxLength={255}
                pattern="[a-z0-9]+(-[a-z0-9]+)*"
              />
            </Field>
            <button className="primary" disabled={action.pending} type="submit">
              Lưu danh mục
            </button>
            {editing && (
              <button type="button" disabled={action.pending} onClick={() => setEditing(null)}>
                Hủy
              </button>
            )}
          </form>
        </section>
      </div>
    </>
  );
}

export function AdminCourseEditor(props) {
  const { course, data, api, navigate, setCreatedCourse } = props;
  const action = useAction(props);
  function save(event) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const metadata = Object.fromEntries(metadataFields.map((key) => [key, fields.get(key).trim()]));
    metadata.price = Number(fields.get("price"));
    metadata.type = metadata.price > 0 ? "PAID" : "FREE";
    void action.run(
      async () => {
        if (metadataFields.some((key) => !metadata[key])) {
          throw new Error("Vui lòng điền đầy đủ thông tin khóa học (không chỉ chứa khoảng trắng).");
        }
        if (course) {
          await api(courseUrl(course.id), { method: "PATCH", body: metadata });
          return;
        }
        const video = fields.get("video");
        const thumbnail = fields.get("thumbnail");
        validateAdminFile(video, "video");
        validateAdminFile(thumbnail, "thumbnail");
        metadata.videoTitle = fields.get("videoTitle").trim();
        if (!metadata.videoTitle) throw new Error("Vui lòng nhập tên video đầu tiên.");
        const body = new FormData();
        body.append("metadata", new Blob([JSON.stringify(metadata)], { type: "application/json" }));
        body.append("video", video);
        body.append("thumbnail", thumbnail);
        const created = await api("/admin/courses", { method: "POST", body });
        setCreatedCourse(created);
        navigate(courseUrl(created.id));
      },
      course ? "Đã lưu thông tin khóa học." : "Đã tạo khóa học, ảnh bìa và video đầu tiên.",
    );
  }
  return (
    <>
      <a href="/admin/courses">← Danh sách khóa học</a>
      <h1>{course ? "Chỉnh sửa khóa học" : "Tạo khóa học"}</h1>
      <p className="admin-lead">
        Học phí: <strong>{formatCoursePrice(course)}</strong>
      </p>
      {!data.categories.length && (
        <p>
          Hãy <a href="/admin/categories">tạo danh mục</a> trước khi tạo khóa học.
        </p>
      )}
      <div className="admin-editor-grid">
        <form onSubmit={save} className="admin-panel">
          <Field label="Tiêu đề">
            <input name="title" defaultValue={course?.title} maxLength={255} required />
          </Field>
          <Field label="Slug">
            <input
              name="slug"
              defaultValue={course?.slug}
              maxLength={255}
              pattern="[a-z0-9]+(-[a-z0-9]+)*"
              required
            />
          </Field>
          <Field label="Danh mục">
            <select name="categoryId" defaultValue={course?.categoryId || ""} required>
              <option value="">Chọn danh mục</option>
              {data.categories.map(({ id, name }) => (
                <option key={id} value={id}>
                  {name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Mô tả">
            <textarea rows={4} name="description" defaultValue={course?.description} required />
          </Field>
          <Field label="Nội dung khóa học">
            <textarea rows={4} name="syllabusText" defaultValue={course?.syllabusText} required />
          </Field>
          <Field label="Học phí (VND, 0 nếu miễn phí)">
            <input
              name="price"
              type="number"
              min="0"
              max="2147483647"
              step="1"
              defaultValue={course?.price ?? 0}
              required
            />
          </Field>
          {course?.coverUrl && <CourseCover course={course} />}
          {course && !course.coverUrl && (
            <p role="status">Khóa này chưa có ảnh bìa. Dùng mục Cập nhật ảnh bìa để bổ sung.</p>
          )}
          {!course && (
            <>
              <Field label="Ảnh bìa" hint="JPG, PNG hoặc WebP. Tối đa 7 MB.">
                <input
                  name="thumbnail"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  required
                />
              </Field>
              <Field label="Tên video">
                <input name="videoTitle" maxLength={255} required />
              </Field>
              <Field
                label="Video đầu tiên"
                hint="Chọn MP4 hoặc WebM. Sau khi tạo khóa, bạn có thể thêm nhiều video trong trang chỉnh sửa."
              >
                <input name="video" type="file" accept="video/mp4,video/webm" required />
              </Field>
            </>
          )}
          <ErrorMessage error={action.error} />
          <button
            type="submit"
            className="primary"
            disabled={action.pending || !data.categories.length}
          >
            {action.pending ? "Đang lưu…" : course ? "Lưu thay đổi" : "Tạo khóa học"}
          </button>
        </form>
        {course && <UploadPanel {...props} />}
      </div>
    </>
  );
}

const mediaKinds = [
  ["video", "video", "Thay video chính", "video/mp4,video/webm"],
  ["thumbnail", "thumbnail", "Cập nhật ảnh bìa", "image/jpeg,image/png,image/webp"],
  ["attachment", "attachments", "Thêm tài liệu PDF", "application/pdf"],
];

function formatCoursePrice(course) {
  if (!course || course.type === "FREE") return "Miễn phí · 0 ₫";
  return new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" }).format(
    course.price,
  );
}

function VideoLessons({ course, token, revision, locked, onBusyChange }) {
  const path = `${courseUrl(course.id)}/videos`;
  const [videos, setVideos] = useState(null);
  const [files, setFiles] = useState([]);
  const [uploading, setUploading] = useState(false);
  const [status, setStatus] = useState("");
  const [error, setError] = useState("");
  const [listError, setListError] = useState("");
  const [reload, setReload] = useState(0);
  const busy = useRef(false);

  useEffect(() => {
    const abort = new AbortController();
    request(path, { token, signal: abort.signal })
      .then((items) => {
        if (abort.signal.aborted) return;
        setVideos(items);
        setListError("");
      })
      .catch((failure) => {
        if (!abort.signal.aborted) setListError(failure.message);
      });
    return () => abort.abort();
  }, [path, token, reload, revision]);

  async function upload(event) {
    event.preventDefault();
    if (busy.current || locked || files.length === 0) return;
    busy.current = true;
    setUploading(true);
    onBusyChange(true);
    setError("");
    setStatus("");
    let completed = 0;
    try {
      for (const file of files) validateAdminFile(file, "video");
      for (const file of files) {
        await request(path, { token, method: "POST", body: uploadBody(file) });
        completed += 1;
        setFiles(files.slice(completed));
        setStatus(`Đã thêm ${completed}/${files.length} video.`);
      }
    } catch (failure) {
      setError(failure.message);
    } finally {
      busy.current = false;
      setUploading(false);
      onBusyChange(false);
      setReload((value) => value + 1);
    }
  }

  return (
    <div>
      <h3>Danh sách bài học</h3>
      {listError && <ErrorMessage error={listError} />}
      {listError && (
        <button
          type="button"
          onClick={() => {
            setListError("");
            setVideos(null);
            setReload((value) => value + 1);
          }}
        >
          Tải lại danh sách
        </button>
      )}
      {!videos && !listError && <p role="status">Đang tải danh sách bài học…</p>}
      {videos &&
        (videos.length ? (
          <ol>
            {videos.map((video, index) => (
              <li key={video.id}>
                {video.title}
                {index === 0 ? " · Video chính" : ""}
              </li>
            ))}
          </ol>
        ) : (
          <p>Khóa học chưa có video bài học nào.</p>
        ))}
      <form onSubmit={upload}>
        <Field label="Thêm video bài học" hint="Chọn một hoặc nhiều tệp MP4 hoặc WebM.">
          <input
            type="file"
            accept="video/mp4,video/webm"
            multiple
            disabled={uploading || locked}
            onChange={(event) => {
              setFiles(Array.from(event.currentTarget.files));
              setError("");
              setStatus("");
              event.currentTarget.value = "";
            }}
          />
        </Field>
        {files.length > 0 && (
          <ul>
            {files.map((file, index) => (
              <li key={index}>{file.name}</li>
            ))}
          </ul>
        )}
        {status && <p role="status">{status}</p>}
        <ErrorMessage error={error} />
        <button
          type="submit"
          className="primary"
          disabled={uploading || locked || files.length === 0}
        >
          {uploading ? "Đang thêm video…" : "Thêm vào khóa học"}
        </button>
      </form>
    </div>
  );
}

function AttachmentList({ courseId, token, revision, onRemove, locked }) {
  const [result, setResult] = useState(null);
  const path = `${courseUrl(courseId)}/attachments`;

  useEffect(() => {
    const controller = new AbortController();
    request(path, { token, signal: controller.signal })
      .then((items) => {
        if (!controller.signal.aborted) setResult({ revision, items });
      })
      .catch((failure) => {
        if (!controller.signal.aborted) setResult({ revision, error: failure.message });
      });
    return () => controller.abort();
  }, [path, token, revision]);

  if (result?.revision !== revision) return <p role="status">Đang tải tài liệu…</p>;
  if (result.error) return <ErrorMessage error={result.error} />;
  if (!result.items.length) return <p>Khóa học chưa có tài liệu PDF.</p>;
  return (
    <ul>
      {result.items.map((file) => (
        <li key={file.id}>
          {file.originalName}{" "}
          <button
            type="button"
            className="danger"
            disabled={locked}
            onClick={() => {
              if (window.confirm(`Xóa tài liệu “${file.originalName}” khỏi khóa học?`))
                onRemove(file.id);
            }}
          >
            Xóa PDF
          </button>
        </li>
      ))}
    </ul>
  );
}

function UploadPanel(props) {
  const { course, api, token } = props;
  const [videoRevision, setVideoRevision] = useState(0);
  const [attachmentRevision, setAttachmentRevision] = useState(0);
  const [lessonsBusy, setLessonsBusy] = useState(false);
  const action = useAction(props);
  const mediaBusy = action.pending || lessonsBusy;
  return (
    <section className="admin-panel">
      <h2>Video, ảnh & tài liệu</h2>
      <VideoLessons
        course={course}
        token={token}
        revision={videoRevision}
        locked={action.pending}
        onBusyChange={setLessonsBusy}
      />
      {mediaKinds.map(([kind, endpoint, label, accept]) => (
        <form
          key={kind}
          onSubmit={(event) => {
            event.preventDefault();
            if (mediaBusy) return;
            const form = event.currentTarget;
            const file = new FormData(form).get("file");
            void action.run(async () => {
              validateAdminFile(file, kind);
              await api(`${courseUrl(course.id)}/${endpoint}`, {
                method: "POST",
                body: uploadBody(file),
              });
              form.reset();
              if (kind === "video") setVideoRevision((value) => value + 1);
              if (kind === "attachment") setAttachmentRevision((value) => value + 1);
            }, "Đã upload vào MinIO.");
          }}
        >
          <Field label={label}>
            <input type="file" name="file" accept={accept} disabled={mediaBusy} required />
          </Field>
          <button type="submit" disabled={mediaBusy}>
            {action.pending ? "Đang xử lý…" : lessonsBusy ? "Đang thêm bài học…" : "Upload"}
          </button>
        </form>
      ))}
      <AttachmentList
        key={course.id}
        courseId={course.id}
        token={token}
        revision={attachmentRevision}
        locked={mediaBusy}
        onRemove={(id) => {
          void action.run(async () => {
            await api(`${courseUrl(course.id)}/attachments/${id}`, { method: "DELETE" });
            setAttachmentRevision((value) => value + 1);
          }, "Đã xóa tài liệu PDF.");
        }}
      />
      <ErrorMessage error={action.error} />
    </section>
  );
}

export function AdminCourseMedia({ data }) {
  return (
    <>
      <h1>Media khóa học</h1>
      <section className="admin-panel">
        {data.courses.length ? (
          <Table headings={["Khóa học", "Video chính", "Thao tác"]}>
            {data.courses.map((course) => (
              <tr key={course.id}>
                <td>{course.title}</td>
                <td>{course.video?.originalName || "Chưa có video"}</td>
                <td>
                  <a href={courseUrl(course.id)}>Quản lý tệp</a>
                </td>
              </tr>
            ))}
          </Table>
        ) : (
          <Empty>Chưa có khóa học để upload.</Empty>
        )}
      </section>
    </>
  );
}
