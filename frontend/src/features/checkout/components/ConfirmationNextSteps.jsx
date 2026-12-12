import { ArrowUpRight, BookOpen, MessagesSquare, NotebookPen, Rocket } from "lucide-react";
import { courseDetailUrl } from "@/lib/routes.js";

export default function ConfirmationNextSteps({ course }) {
  const url = courseDetailUrl(course.id);
  const steps = [
    {
      title: "Chọn video để bắt đầu",
      description: "Xem tên nội dung từng video và chọn phần bạn muốn tìm hiểu trước.",
      action: "Xem danh sách video",
      href: `${url}#course-videos`,
      icon: BookOpen,
    },
    {
      title: "Ghi lại điều bạn vừa học",
      description:
        "Khi vào phòng học, bạn có thể lưu ghi chú cá nhân theo thời điểm video để xem lại.",
      action: "Xem nội dung khóa học",
      href: `${url}#course-outcomes`,
      icon: NotebookPen,
    },
    {
      title: "Trao đổi cùng người học",
      description: "Đọc câu hỏi và chia sẻ những phần chưa rõ trong mục hỏi đáp của khóa học.",
      action: "Đến phần hỏi đáp",
      href: `${url}#course-community`,
      icon: MessagesSquare,
    },
  ];
  return (
    <section
      className="confirmation-next-steps"
      id="confirmation-next-steps"
      aria-labelledby="confirmation-next-steps-title"
    >
      <h2 id="confirmation-next-steps-title">
        <Rocket size={22} aria-hidden="true" />
        Hướng dẫn các bước tiếp theo
      </h2>
      <p>Bắt đầu từ những thao tác nhỏ để việc học rõ ràng và dễ theo dõi hơn.</p>
      <ol>
        {steps.map(({ title, description, action, href, icon: Icon }, index) => (
          <li key={title}>
            <span className="confirmation-step-number">{index + 1}</span>
            <div>
              <h3>{title}</h3>
              <p>{description}</p>
              <a href={href}>
                {action}
                <ArrowUpRight size={13} aria-hidden="true" />
              </a>
            </div>
            <Icon size={17} aria-hidden="true" />
          </li>
        ))}
      </ol>
    </section>
  );
}
