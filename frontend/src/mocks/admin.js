export function createAdminFixtures() {
  return {
    categories: [
      { id: "cat-java", name: "Lập trình Java", slug: "lap-trinh-java" },
      { id: "cat-web", name: "Web Development", slug: "web-development" },
    ],
    courses: [
      {
        id: "course-java",
        title: "Java Spring Boot căn bản",
        slug: "java-spring-boot",
        categoryId: "cat-java",
        description: "Xây dựng ứng dụng đầu tiên với Spring Boot.",
        syllabusText: "Java Core\nREST API\nSpring Data JPA",
        videos: [
          {
            id: "spring-boot-intro.mp4",
            title: "Bắt đầu với Spring Boot",
            name: "spring-boot-intro.mp4",
          },
        ],
        type: "FREE",
        price: 0,

        thumbnailName: "",
        attachments: [],
        enrolled: 24,
      },
      {
        id: "course-web",
        title: "HTML & CSS từ nền tảng",
        slug: "html-css",
        categoryId: "cat-web",
        description: "Tạo giao diện web rõ ràng và dễ sử dụng.",
        syllabusText: "HTML ngữ nghĩa\nCSS Grid\nResponsive",
        videos: [{ id: "html-intro.mp4", title: "Chào thế giới web", name: "html-intro.mp4" }],
        type: "FREE",
        price: 0,

        thumbnailName: "",
        attachments: [],
        enrolled: 0,
      },
    ],
    users: [
      {
        id: "user-admin",
        displayName: "Quản trị viên mẫu",
        email: "admin@example.test",
        role: "ADMIN",
        status: "ACTIVE",
        courseIds: [],
      },
      {
        id: "user-linh",
        displayName: "Nguyễn Khánh Linh",
        email: "linh@example.test",
        role: "LEARNER",
        status: "ACTIVE",
        courseIds: ["course-java"],
      },
      {
        id: "user-minh",
        displayName: "Trần Quang Minh",
        email: "minh@example.test",
        role: "LEARNER",
        status: "BLOCKED",
        courseIds: [],
      },
    ],
    topics: [{ id: "topic-java", name: "Hỏi đáp Java", slug: "hoi-dap-java" }],
    tags: [{ id: "tag-spring", name: "Spring Boot", slug: "spring-boot" }],
    orders: [
      {
        id: "order-001",
        userId: "user-linh",
        total: 250000,
        status: "PAID",
        paymentStatus: "SUCCESS",
        courseTitle: "Khóa học thương mại mẫu",
        paidAt: "2026-12-15T09:00:00Z",
      },
      {
        id: "order-002",
        userId: "user-minh",
        total: 350000,
        status: "PENDING",
        paymentStatus: "PENDING",
        courseTitle: "Khóa học thương mại mẫu",
        paidAt: null,
      },
    ],
    refunds: [
      {
        id: "refund-001",
        orderId: "order-001",
        userId: "user-linh",
        amount: 100000,
        reason: "Nội dung chưa phù hợp nhu cầu",
        status: "REQUESTED",
        reviewReason: "",
      },
    ],
    notifications: [
      {
        id: "notice-001",
        title: "Chào mừng đến E-Hub Admin",
        content: "Đây là thông báo mẫu của tài khoản quản trị đang xem trước.",
        readAt: null,
      },
    ],
    settings: { welcomeEmail: true, orderEmail: true, refundEmail: true },
  };
}
