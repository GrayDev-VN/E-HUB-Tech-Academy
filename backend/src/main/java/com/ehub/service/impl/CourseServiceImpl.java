package com.ehub.service.impl;                             // Lớp cài đặt nằm trong sub-package impl

import com.ehub.common.PageData;
import com.ehub.dto.AdminCourseResponse;
import com.ehub.dto.CreateCourseRequest;
import com.ehub.dto.UpdateCourseRequest;
import com.ehub.entity.Category;
import com.ehub.entity.Course;
import com.ehub.entity.CourseType;
import com.ehub.entity.CourseVideo;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.CourseMapper;
import com.ehub.repository.CategoryRepository;
import com.ehub.repository.CourseRepository;
import com.ehub.repository.CourseVideoRepository;
import com.ehub.repository.EnrollmentRepository;
import com.ehub.service.CourseService;
import com.ehub.service.MediaStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;        // Móc vào sự kiện "sau khi commit"
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;              // Mở transaction bằng code (Spring Boot tạo sẵn bean)
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import com.ehub.dto.CourseResponse;
import com.ehub.dto.CourseSearchRequest;
import com.ehub.repository.CourseSpecification;
import org.springframework.data.jpa.domain.Specification;
import com.ehub.entity.CourseAttachment;
import com.ehub.repository.CourseAttachmentRepository;
import com.ehub.service.MediaFileValidator;

@Service
@RequiredArgsConstructor
// KHÔNG đặt @Transactional ở mức class: hàm create() phải upload NGOÀI transaction
public class CourseServiceImpl implements CourseService { // Cài đặt interface CourseService

    private static final int MAIN_VIDEO_POSITION = 0;                            // 1 video chính/course → luôn position 0
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> SORTABLE_FIELDS = Set.of("title", "createdAt", "updatedAt");
    private static final int PUBLIC_MAX_PAGE_SIZE = 50;                          // Catalog public: tối đa 50/trang
    private static final Set<String> PUBLIC_SORTABLE_FIELDS = Set.of("createdAt", "price", "title");

    private final CourseRepository courseRepository;
    private final CourseVideoRepository courseVideoRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CategoryRepository categoryRepository;   // Category cũng thuộc Catalog (của bạn) nên dùng trực tiếp được
    private final CourseMapper courseMapper;
    private final MediaStorageService mediaStorageService;
    private final TransactionTemplate transactionTemplate;
    private final CourseAttachmentRepository courseAttachmentRepository;   // EH-018: xóa PDF khi xóa course
    private final MediaFileValidator mediaFileValidator;                   // EH-018: kiểm tra file dùng chung

    // ===================== TẠO =====================
    @Override                                                                    // Ghi đè hàm của interface
    public AdminCourseResponse create(CreateCourseRequest request, MultipartFile video) {
        String extension = mediaFileValidator.validateVideo(video);                                 // Bước 1: file sai → 400, chưa upload gì

        if (!categoryRepository.existsById(request.categoryId())) {              // Bước 2: kiểm TRƯỚC upload để không upload vô ích
            throw new BaseException(ErrorCode.CATEGORY_NOT_FOUND);               // 404
        }
        if (courseRepository.existsBySlug(request.slug())) {
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);               // 409
        }

        String objectKey = "courses/" + UUID.randomUUID()                        // Key ngẫu nhiên, không đoán được,
                + "/video/" + UUID.randomUUID() + extension;                     // không dùng tên file người dùng gửi

        mediaStorageService.upload(objectKey, video);                            // Bước 3: upload, lỗi → 502, DB chưa có gì

        try {
            return transactionTemplate.execute(status ->                         // Bước 4: mở transaction, chạy đoạn lưu DB, tự commit khi xong
                    saveCourseWithVideo(request, video, objectKey));
        } catch (DataIntegrityViolationException e) {                            // DB từ chối (thường là slug trùng do 2 request cùng lúc)
            mediaStorageService.deleteQuietly(objectKey);                        // XÓA BÙ file vừa upload
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);               // 409
        } catch (RuntimeException e) {                                           // Mọi lỗi khác khi lưu DB
            mediaStorageService.deleteQuietly(objectKey);                        // Cũng xóa bù
            throw e;                                                             // Ném lại lỗi gốc cho GlobalExceptionHandler
        }
    }

    private AdminCourseResponse saveCourseWithVideo(CreateCourseRequest request,
                                                    MultipartFile video,
                                                    String objectKey) {          // Chạy BÊN TRONG transaction của TransactionTemplate
        Category category = categoryRepository.getReferenceById(request.categoryId()); // Lấy "tham chiếu" (proxy) để gán FK, chưa cần SELECT

        Course course = courseMapper.toEntity(request);                          // DTO → Entity (title, slug, description, syllabusText)
        course.setCategory(category);
        course.setType(CourseType.FREE);                                         // Quy tắc hiện tại: chỉ FREE
        course.setPrice(BigDecimal.ZERO);
        Course savedCourse = courseRepository.saveAndFlush(course);

        CourseVideo courseVideo = CourseVideo.builder()                          // Dữ liệu video lấy từ FILE, không từ DTO, nên tạo bằng builder
                .course(savedCourse)
                .title(request.videoTitle() != null && !request.videoTitle().isEmpty()
                        ? request.videoTitle()                                   // Có videoTitle thì dùng
                        : request.title())                                       // Không có thì lấy tiêu đề course (cột NOT NULL)
                .objectKey(objectKey)
                .originalName(video.getOriginalFilename() != null
                        ? video.getOriginalFilename() : "video")                 // Cột NOT NULL
                .contentType(video.getContentType())
                .sizeBytes(video.getSize())
                .position(MAIN_VIDEO_POSITION)
                .build();
        CourseVideo savedVideo = courseVideoRepository.saveAndFlush(courseVideo); // INSERT course_videos

        return courseMapper.toAdminResponse(savedCourse, savedVideo);            // Map khi còn trong transaction (để load được category.name)
    }

    // ===================== ĐỌC =====================
    @Transactional(readOnly = true)
    @Override                                                                    // Ghi đè hàm của interface
    public AdminCourseResponse getById(UUID id) {
        Course course = findCourse(id);                                          // 404 nếu không có
        CourseVideo video = courseVideoRepository
                .findByCourseIdAndPosition(id, MAIN_VIDEO_POSITION)
                .orElse(null);                                                   // Lý thuyết luôn có; null thì response video = null
        return courseMapper.toAdminResponse(course, video);
    }

    @Transactional(readOnly = true)
    @Override                                                                    // Ghi đè hàm của interface
    public PageData<AdminCourseResponse> getPage(String keyword, Pageable pageable) {
        Pageable safePageable = sanitize(pageable);
        Page<Course> page = (keyword == null || keyword.isBlank())
                ? courseRepository.findAll(safePageable)                         // Không tìm kiếm
                : courseRepository.findByTitleContainingIgnoreCase(keyword.trim(), safePageable); // Tìm theo tiêu đề

        List<UUID> courseIds = page.getContent().stream().map(Course::getId).toList(); // id các course trong trang
        Map<UUID, CourseVideo> videoByCourseId = courseIds.isEmpty()
                ? Map.of()                                                       // Trang rỗng: khỏi truy vấn
                : courseVideoRepository.findByCourseIdInAndPosition(courseIds, MAIN_VIDEO_POSITION)
                  .stream()
                  .collect(Collectors.toMap(
                          v -> v.getCourse().getId(),                      // key: id course
                          Function.identity()));                           // value: chính video đó

        return PageData.from(page.map(course ->
                courseMapper.toAdminResponse(course, videoByCourseId.get(course.getId()))));
    }

    // CATALOG PUBLIC (EH-017)
    @Transactional(readOnly = true)
    @Override
    public PageData<CourseResponse> search(CourseSearchRequest criteria, Pageable pageable) {
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw new BaseException(ErrorCode.VALIDATION_FAILED);               // 400: minPrice > maxPrice
        }
        Pageable safePageable = sanitize(pageable, PUBLIC_SORTABLE_FIELDS, PUBLIC_MAX_PAGE_SIZE);
        Page<Course> page = courseRepository.findAll(buildSpecification(criteria), safePageable);
        Map<UUID, CourseVideo> videoByCourseId = findMainVideos(page.getContent());
        return PageData.from(page.map(course ->
                courseMapper.toPublicResponse(course, videoByCourseId.get(course.getId()))));
    }

    @Transactional(readOnly = true)
    @Override
    public CourseResponse getPublicById(UUID id) {
        Course course = findCourse(id);                                          // 404 nếu không có
        CourseVideo video = courseVideoRepository
                .findByCourseIdAndPosition(id, MAIN_VIDEO_POSITION)
                .orElse(null);
        return courseMapper.toPublicResponse(course, video);
    }

    private Specification<Course> buildSpecification(CourseSearchRequest criteria) {
        List<Specification<Course>> specs = new ArrayList<>();                   // Chỉ thêm điều kiện có giá trị
        if (criteria.q() != null) {
            specs.add(CourseSpecification.titleContains(criteria.q()));
        }
        if (criteria.categoryId() != null) {
            specs.add(CourseSpecification.inCategory(criteria.categoryId()));
        }
        if (criteria.priceType() != null) {
            specs.add(CourseSpecification.priceType(criteria.priceType()));
        }
        if (criteria.minPrice() != null) {
            specs.add(CourseSpecification.priceFrom(criteria.minPrice()));
        }
        if (criteria.maxPrice() != null) {
            specs.add(CourseSpecification.priceTo(criteria.maxPrice()));
        }
        return Specification.allOf(specs);                                       // List rỗng = không lọc
    }

    private Map<UUID, CourseVideo> findMainVideos(List<Course> courses) {       // 1 câu SQL cho cả trang, tránh N+1
        if (courses.isEmpty()) {
            return Map.of();
        }
        List<UUID> courseIds = courses.stream().map(Course::getId).toList();
        return courseVideoRepository.findByCourseIdInAndPosition(courseIds, MAIN_VIDEO_POSITION)
                .stream()
                .collect(Collectors.toMap(v -> v.getCourse().getId(), Function.identity()));
    }

    // ===================== SỬA =====================
    @Transactional
    @Override                                                                    // Ghi đè hàm của interface
    public AdminCourseResponse update(UUID id, UpdateCourseRequest request) {
        Course course = findCourse(id);                                          // 404
        if (request.slug() != null && courseRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);               // 409
        }
        if (request.categoryId() != null) {                                      // Có đổi danh mục
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new BaseException(ErrorCode.CATEGORY_NOT_FOUND)); // 404
            course.setCategory(category);
        }
        courseMapper.updateEntity(request, course);                              // Chép field khác null; type/price/video không đổi
        try {
            courseRepository.flush();                                            // UPDATE ngay; @UpdateTimestamp cập nhật updatedAt
        } catch (DataIntegrityViolationException e) {
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);
        }
        CourseVideo video = courseVideoRepository
                .findByCourseIdAndPosition(id, MAIN_VIDEO_POSITION).orElse(null);
        return courseMapper.toAdminResponse(course, video);
    }

    // ===================== XÓA =====================
    @Transactional
    @Override
    public void delete(UUID id) {
        Course course = findCourse(id);
        // Enrollment dùng UUID, nên DB tạo từ entity có thể chưa có FK tới course.
        if (enrollmentRepository.existsByCourseId(id)) {
            throw new BaseException(ErrorCode.COURSE_IN_USE);
        }
        List<CourseVideo> videos = courseVideoRepository.findByCourseId(id);
        List<CourseAttachment> attachments = courseAttachmentRepository.findByCourseId(id); // EH-018
        List<String> objectKeys = new ArrayList<>(
                videos.stream().map(CourseVideo::getObjectKey).toList());
        attachments.forEach(a -> objectKeys.add(a.getObjectKey()));
        if (course.getThumbnailObjectKey() != null) {
            objectKeys.add(course.getThumbnailObjectKey());
        }
        try {
            courseVideoRepository.deleteAll(videos);                             // Xóa video trước (FK course_videos → courses)
            courseAttachmentRepository.deleteAll(attachments);                   // EH-018: xóa PDF trước (FK → courses)
            courseRepository.delete(course);
            courseRepository.flush();
        } catch (DataIntegrityViolationException e) {                            // Còn enrollment/order/cart/review/comment/note trỏ tới → DB chặn
            throw new BaseException(ErrorCode.COURSE_IN_USE);                    // 409, transaction rollback, không mất gì
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {                                          // Chỉ chạy khi DB đã commit thành công
                objectKeys.forEach(mediaStorageService::deleteQuietly);          // Lúc này mới xóa file trên MinIO
            }
        });
    }

    // ===================== HÀM PHỤ =====================
    private Course findCourse(UUID id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
    }

    private Pageable sanitize(Pageable pageable) {                               // Admin: giữ nguyên hành vi cũ
        return sanitize(pageable, SORTABLE_FIELDS, MAX_PAGE_SIZE);
    }

    private Pageable sanitize(Pageable pageable, Set<String> sortableFields, int maxPageSize) {
        List<Sort.Order> orders = pageable.getSort()
                .filter(order -> sortableFields.contains(order.getProperty()))  // Bỏ field không nằm trong whitelist
                .toList();
        Sort sort = orders.isEmpty() ? Sort.by(Sort.Direction.DESC, "createdAt") : Sort.by(orders);
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), maxPageSize), sort);
    }
}
