// Flat video fixtures: titles describe content; no chapters or nested sections.
const videoTitles = {
  "demo-microservices": [
    "Khi nào nên tách monolith thành microservices?",
    "Producer, consumer và luồng sự kiện trong Kafka",
    "Tính nhất quán dữ liệu giữa các dịch vụ",
    "Retry, idempotency và xử lý sự kiện lỗi",
  ],
  "demo-devops": [
    "Image, container và cách đóng gói ứng dụng",
    "Pod, Deployment và Service trong Kubernetes",
    "Luồng CI/CD từ mã nguồn đến triển khai",
    "Đồng bộ cấu hình triển khai với GitOps",
  ],
  "demo-ai": [
    "LLM hoạt động thế nào trong một ứng dụng?",
    "Luồng truy xuất và tạo câu trả lời với RAG",
    "Embedding và tìm kiếm trong vector database",
    "Kết nối các thành phần của ứng dụng AI",
  ],
  "demo-aws": [
    "Vai trò các nhóm dịch vụ chính trên AWS",
    "VPC và cách tổ chức mạng cho ứng dụng",
    "Lựa chọn lưu trữ và mở rộng hệ thống",
    "Cân nhắc chi phí khi thiết kế kiến trúc cloud",
  ],
  "demo-java": [
    "Class, object và cách tổ chức mã Java",
    "HTTP request đi qua một REST API như thế nào?",
    "Controller, service và repository trong Spring Boot",
    "Kiểm tra dữ liệu đầu vào và trả thông báo lỗi",
  ],
  "demo-docker": [
    "Phân biệt image và container",
    "Viết Dockerfile cho một ứng dụng nhỏ",
    "Chạy nhiều dịch vụ với Docker Compose",
  ],
  "demo-python": [
    "Biến, vòng lặp và cấu trúc dữ liệu Python",
    "Chia nhỏ chương trình bằng hàm và module",
    "Đọc và làm sạch dữ liệu cơ bản",
    "Kết hợp kiến thức trong một bài thực hành nhỏ",
  ],
  "demo-system": [
    "Phân tích yêu cầu trước khi thiết kế",
    "Cache và cân bằng tải giải quyết vấn đề gì?",
    "Lựa chọn cơ sở dữ liệu theo yêu cầu",
    "Đánh đổi khi mở rộng hệ thống",
  ],
};

export function getCourseVideos(courseId) {
  return (videoTitles[courseId] ?? []).map((title, index) => ({
    id: `${courseId}-video-${index + 1}`,
    title,
  }));
}
