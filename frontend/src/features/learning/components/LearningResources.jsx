import { Download, FileText } from "lucide-react";
import { downloadTextFile } from "@/lib/download.js";
export default function LearningResources({ course }) {
  const content = [
    "E-HUB - TÀI LIỆU ÔN TẬP MẪU",
    course.title,
    "",
    course.description,
    "",
    "Nội dung chính:",
    ...course.syllabus.map((t) => `- ${t}`),
    "",
    "Gợi ý: ghi lại điều đã hiểu, câu hỏi còn lại và một ví dụ tự thực hành.",
    "Đây là tài liệu minh họa, không phải tài liệu chính thức của khóa học.",
  ].join("\n");
  return (
    <section className="workspace-panel">
      <h2>Tài liệu &amp; tài nguyên học tập</h2>
      <p className="workspace-muted">
        Tài liệu chính thức sẽ được lấy theo quyền truy cập của khóa học khi kết nối hệ thống.
      </p>
      <div className="learning-resource">
        <span>
          <FileText size={26} />
        </span>
        <div>
          <strong>Gợi ý ôn tập khóa học</strong>
          <p>Tệp văn bản .txt · nội dung minh họa</p>
        </div>
        <button
          className="home-button home-button-secondary"
          type="button"
          onClick={() => downloadTextFile(`on-tap-mau-${course.id}.txt`, content)}
        >
          <Download size={15} />
          Tải tệp mẫu
        </button>
      </div>
      <div className="learning-resource-note">
        <h3>Học chủ động hơn một chút</h3>
        <p>
          Đọc tên nội dung trước khi xem, ghi lại ý chính và thử giải thích lại bằng lời của bạn.
        </p>
      </div>
    </section>
  );
}
