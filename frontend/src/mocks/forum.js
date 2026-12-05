export const forumTopics = [
  { id: "qa", name: "Hỏi đáp kỹ thuật", description: "Công nghệ, cấu hình và cách tiếp cận" },
  { id: "architecture", name: "Kiến trúc hệ thống", description: "Thiết kế và những đánh đổi" },
  { id: "debug", name: "Gỡ lỗi & Stack trace", description: "Tái hiện và phân tích lỗi" },
  { id: "review", name: "Review mã nguồn", description: "Cấu trúc mã và khả năng bảo trì" },
];
export const forumTags = [
  "Kafka",
  "SpringBoot",
  "Kubernetes",
  "Docker",
  "PostgreSQL",
  "Redis",
  "Java",
  "SystemDesign",
].map((name) => ({ id: name.toLowerCase(), name }));
const author = (id, name, initials) => ({ id, name, initials });
export const forumDemoPosts = [
  {
    id: "demo-kafka",
    title: "Consumer Kafka bị rebalance khi xử lý dữ liệu lâu: bắt đầu kiểm tra từ đâu?",
    topicId: "debug",
    tagIds: ["kafka", "springboot"],
    author: author("demo-linh", "Linh · học viên mẫu", "LI"),
    createdAt: "2026-12-04T08:30:00Z",
    content:
      "## Bối cảnh\nMình dùng Spring Boot và Kafka để xử lý dữ liệu theo batch. Khi tác vụ xử lý lâu, consumer có lúc bị rebalance.\n\n## Mình đã thử\nĐọc log của consumer và kiểm tra thời gian xử lý từng batch. Mình muốn hiểu cách so sánh thời gian xử lý với cấu hình poll trước khi thay đổi tham số.\n\n```properties\nmax.poll.records=500\nmax.poll.interval.ms=300000\n```\n\nMình nên thu thập thêm chỉ số nào để xác định nguyên nhân?",
    courseId: "demo-microservices",
  },
  {
    id: "demo-webhook",
    title: "Thiết kế webhook idempotent: nên đặt unique constraint ở đâu?",
    topicId: "architecture",
    tagIds: ["postgresql", "systemdesign"],
    author: author("demo-nam", "Nam · học viên mẫu", "NA"),
    createdAt: "2026-12-04T07:00:00Z",
    content:
      "## Bài toán\nHệ thống của mình có thể nhận nhiều callback cho cùng một giao dịch. Mình muốn dữ liệu chỉ được cập nhật một lần.\n\nMình đang cân nhắc unique constraint theo mã giao dịch của provider và xử lý trong cùng một transaction.\n\n```sql\nCREATE UNIQUE INDEX payment_provider_transaction\nON payment(provider, provider_transaction_id);\n```\n\nNhững trường hợp chạy đồng thời nào cần kiểm tra thêm?",
    courseId: "demo-system",
  },
  {
    id: "demo-docker-network",
    title: "Docker Compose: vì sao ứng dụng không kết nối được PostgreSQL?",
    topicId: "qa",
    tagIds: ["docker", "postgresql"],
    author: author("demo-current-user", "Bạn · tài khoản mẫu", "BA"),
    createdAt: "2026-12-03T15:00:00Z",
    content:
      "## Môi trường\nMình chạy ứng dụng và PostgreSQL trong cùng một file Docker Compose.\n\nỨng dụng đang dùng localhost:5432 nên không kết nối được cơ sở dữ liệu. Mình đã kiểm tra container PostgreSQL đang chạy.\n\n```yaml\nservices:\n  database:\n    image: postgres:16\n  app:\n    environment:\n      DB_HOST: localhost\n```\n\nTrong mạng Compose mình nên dùng hostname nào?",
    courseId: "demo-docker",
  },
  {
    id: "demo-controller",
    title: "Tách validation và xử lý lỗi trong REST API Spring Boot như thế nào?",
    topicId: "review",
    tagIds: ["java", "springboot"],
    author: author("demo-minh", "Minh · học viên mẫu", "MI"),
    createdAt: "2026-12-03T09:00:00Z",
    content:
      "Mình đang xây REST API nhỏ và muốn controller dễ đọc hơn. Hiện tại mình đang kiểm tra dữ liệu ngay trong controller.\n\n## Mục tiêu\nĐưa validation đầu vào về DTO và gom phản hồi lỗi tại một nơi để các endpoint thống nhất.\n\nMọi người thường tách trách nhiệm giữa DTO, service và exception handler thế nào?",
    courseId: "demo-java",
  },
  {
    id: "demo-k8s",
    title: "Đọc readiness probe và liveness probe trong Kubernetes",
    topicId: "qa",
    tagIds: ["kubernetes", "docker"],
    author: author("demo-linh", "Linh · học viên mẫu", "LI"),
    createdAt: "2026-12-02T10:00:00Z",
    content:
      "Mình muốn phân biệt hai loại probe để tránh khởi động lại container không cần thiết.\n\n## Câu hỏi\nKhi database tạm thời không kết nối được, điều kiện đó nên nằm trong readiness hay liveness? Mình nên đánh giá tác động đến traffic như thế nào?",
    courseId: "demo-devops",
  },
];
export const forumDemoReplies = [
  {
    id: "reply-kafka-1",
    targetId: "demo-kafka",
    scope: "forum",
    parentId: null,
    author: author("demo-huy", "Huy · người học mẫu", "HU"),
    createdAt: "2026-12-04T09:00:00Z",
    content:
      "## Bắt đầu từ thời gian xử lý\nBạn có thể đo thời gian xử lý batch và so sánh với khoảng thời gian giữa hai lần poll. Đồng thời kiểm tra log consumer, GC và lỗi kết nối.\n\nKhông nên tăng timeout ngay khi chưa biết nguyên nhân. Thử giảm kích thước batch và quan sát lại trước.\n\n```properties\n# Ví dụ để thử trong môi trường kiểm tra\nmax.poll.records=100\n```",
  },
  {
    id: "reply-kafka-2",
    targetId: "demo-kafka",
    scope: "forum",
    parentId: "reply-kafka-1",
    author: author("demo-linh", "Linh · học viên mẫu", "LI"),
    createdAt: "2026-12-04T09:15:00Z",
    content: "Cảm ơn bạn. Mình sẽ đo thời gian xử lý batch trước và gửi thêm log đã rút gọn.",
  },
  {
    id: "reply-docker-1",
    targetId: "demo-docker-network",
    scope: "forum",
    parentId: null,
    author: author("demo-huy", "Huy · người học mẫu", "HU"),
    createdAt: "2026-12-03T16:00:00Z",
    content:
      "Trong container ứng dụng, localhost trỏ về chính container đó. Với service có tên database, thử dùng hostname **database** và cổng nội bộ **5432**. Hãy kiểm tra thêm biến môi trường và trạng thái sẵn sàng của PostgreSQL.",
  },
];
