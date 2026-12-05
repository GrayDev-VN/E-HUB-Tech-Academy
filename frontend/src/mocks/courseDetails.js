// Display copy for local fixtures only. The course syllabus remains text, not lessons.
const presentations = {
  "demo-microservices": {
    outcomes: [
      "Hiểu cách phân tách trách nhiệm giữa các dịch vụ.",
      "Phân biệt giao tiếp đồng bộ và giao tiếp qua sự kiện.",
      "Nhận diện vấn đề nhất quán dữ liệu trong hệ thống phân tán.",
      "Lựa chọn cách xử lý lỗi và thử lại phù hợp.",
    ],
    syllabusNotes: [
      "Phân tích lý do tách dịch vụ, ranh giới nghiệp vụ và những đánh đổi khi chuyển từ một ứng dụng nguyên khối.",
      "Làm quen với producer, consumer và cách tổ chức luồng sự kiện giữa các dịch vụ.",
      "Tìm hiểu dữ liệu phân tán, tính nhất quán và các hướng tiếp cận khi giao dịch đi qua nhiều dịch vụ.",
      "Thảo luận cơ chế retry, idempotency và cách theo dõi lỗi trong luồng bất đồng bộ.",
    ],
    requirements: [
      "Đã làm quen một ngôn ngữ lập trình Backend.",
      "Hiểu HTTP, REST API và cơ sở dữ liệu ở mức cơ bản.",
      "Có thể chạy ứng dụng cục bộ để tự thực hành.",
    ],
  },
  "demo-devops": {
    outcomes: [
      "Hiểu vai trò của image và container.",
      "Nhận biết các thành phần cơ bản của Kubernetes.",
      "Hình dung một quy trình tích hợp và triển khai liên tục.",
      "Hiểu cách quản lý cấu hình ứng dụng qua Git.",
    ],
    syllabusNotes: [
      "Tìm hiểu cách đóng gói ứng dụng, xây dựng image và quản lý vòng đời container.",
      "Làm quen workload, service và cách các thành phần phối hợp trong cụm Kubernetes.",
      "Phân tích các bước kiểm tra, xây dựng và triển khai trong một pipeline.",
      "Tổ chức cấu hình trong Git và tìm hiểu cách đồng bộ trạng thái triển khai.",
    ],
    requirements: [
      "Biết cách chạy một ứng dụng web cục bộ.",
      "Có kiến thức Git và dòng lệnh cơ bản.",
      "Chuẩn bị môi trường phù hợp để thực hành Docker.",
    ],
  },
  "demo-ai": {
    outcomes: [
      "Hiểu các thành phần của một ứng dụng sử dụng LLM.",
      "Hình dung quy trình truy xuất thông tin với RAG.",
      "Nhận biết vai trò của embedding và vector database.",
      "Biết các điểm cần đánh giá khi xây dựng ứng dụng AI.",
    ],
    syllabusNotes: [
      "Làm quen khái niệm mô hình ngôn ngữ, ngữ cảnh và cách ứng dụng giao tiếp với mô hình.",
      "Phân tích luồng chuẩn bị dữ liệu, truy xuất ngữ cảnh và tổng hợp câu trả lời.",
      "Tìm hiểu embedding và cách tìm kiếm dữ liệu theo độ tương đồng.",
      "Kết hợp các thành phần thành luồng xử lý và thảo luận giới hạn của hệ thống.",
    ],
    requirements: [
      "Đã làm quen Python hoặc một ngôn ngữ lập trình.",
      "Hiểu cách gọi API và xử lý dữ liệu cơ bản.",
      "Sẵn sàng kiểm tra, đối chiếu kết quả do mô hình tạo ra.",
    ],
  },
  "demo-aws": {
    outcomes: [
      "Nhận biết nhóm dịch vụ chính trong một hệ thống cloud.",
      "Hiểu vai trò của mạng và phân vùng tài nguyên.",
      "Hình dung các hướng tăng tính sẵn sàng của hệ thống.",
      "Cân nhắc chi phí khi lựa chọn kiến trúc.",
    ],
    syllabusNotes: [
      "Tìm hiểu vai trò của compute, storage, networking và các nhóm dịch vụ thường gặp.",
      "Phân tích kết nối mạng và cách tổ chức tài nguyên trong hệ thống.",
      "Thảo luận khả năng mở rộng, lưu trữ và tính sẵn sàng khi thiết kế ứng dụng.",
      "So sánh các lựa chọn triển khai dựa trên yêu cầu, vận hành và chi phí.",
    ],
    requirements: [
      "Hiểu cơ bản về ứng dụng web và cơ sở dữ liệu.",
      "Làm quen khái niệm mạng máy tính.",
      "Theo dõi chi phí nếu tự thực hành với dịch vụ cloud.",
    ],
  },
  "demo-java": {
    outcomes: [
      "Nắm luồng xử lý một HTTP request.",
      "Phân biệt vai trò controller, service và repository.",
      "Biết cách kiểm tra dữ liệu đầu vào.",
      "Hình dung cấu trúc một REST API nhỏ.",
    ],
    syllabusNotes: [
      "Ôn tập kiểu dữ liệu, class, object và cách tổ chức mã Java.",
      "Tìm hiểu request, response, HTTP method và status code.",
      "Theo dõi dữ liệu đi qua các lớp của ứng dụng Spring Boot.",
      "Làm quen kiểm tra dữ liệu và cách trả thông báo lỗi rõ ràng.",
    ],
    requirements: [
      "Biết một số thao tác cơ bản trên máy tính.",
      "Chuẩn bị JDK và IDE để thực hành Java.",
      "Có thể bắt đầu từ kiến thức lập trình nền tảng.",
    ],
  },
  "demo-docker": {
    outcomes: [
      "Phân biệt image với container.",
      "Đọc được một Dockerfile đơn giản.",
      "Hiểu vai trò của port và volume.",
      "Biết cách chạy nhiều dịch vụ bằng Docker Compose.",
    ],
    syllabusNotes: [
      "Làm quen cách image được dùng để khởi tạo container và quản lý ứng dụng.",
      "Tìm hiểu các chỉ thị cơ bản để đóng gói một ứng dụng.",
      "Tổ chức các dịch vụ, cấu hình kết nối và lưu trữ dữ liệu với Compose.",
    ],
    requirements: [
      "Đã thử chạy một ứng dụng cục bộ.",
      "Làm quen vài thao tác dòng lệnh cơ bản.",
      "Cài môi trường Docker phù hợp với thiết bị của bạn.",
    ],
  },
  "demo-python": {
    outcomes: [
      "Làm quen cú pháp và cấu trúc dữ liệu Python.",
      "Tách chương trình thành các hàm nhỏ.",
      "Đọc và xử lý một tập dữ liệu đơn giản.",
      "Tổ chức mã nguồn dễ đọc và kiểm tra.",
    ],
    syllabusNotes: [
      "Làm quen biến, điều kiện, vòng lặp và các cấu trúc dữ liệu thường gặp.",
      "Sử dụng hàm và module để chia nhỏ trách nhiệm xử lý.",
      "Đọc dữ liệu, kiểm tra giá trị thiếu và thực hiện một số biến đổi cơ bản.",
      "Kết hợp các kiến thức để xử lý một tình huống dữ liệu nhỏ.",
    ],
    requirements: [
      "Có thể bắt đầu từ kiến thức lập trình nền tảng.",
      "Chuẩn bị Python và trình soạn thảo mã.",
      "Sẵn sàng thử lại với các tập dữ liệu nhỏ.",
    ],
  },
  "demo-system": {
    outcomes: [
      "Phân tích yêu cầu trước khi chọn công nghệ.",
      "Hiểu vai trò của cache và cân bằng tải.",
      "So sánh cách tổ chức lưu trữ dữ liệu.",
      "Nhận diện các đánh đổi khi hệ thống mở rộng.",
    ],
    syllabusNotes: [
      "Phân biệt yêu cầu chức năng và phi chức năng, xác định giới hạn của bài toán.",
      "Tìm hiểu các cách giảm tải và phân phối lưu lượng đến ứng dụng.",
      "Thảo luận lựa chọn lưu trữ, mô hình dữ liệu và tính nhất quán.",
      "Kết nối các thành phần kiến trúc và đánh giá những đánh đổi.",
    ],
    requirements: [
      "Đã làm việc với một ứng dụng Backend nhỏ.",
      "Hiểu cơ bản về HTTP và cơ sở dữ liệu.",
      "Muốn luyện cách giải thích các quyết định kỹ thuật.",
    ],
  },
};

export function getCoursePresentation(course) {
  return (
    presentations[course.id] ?? {
      outcomes: course.syllabus,
      syllabusNotes: [],
      requirements: ["Đọc trước đề cương và đối tượng phù hợp để chọn nội dung học."],
    }
  );
}
