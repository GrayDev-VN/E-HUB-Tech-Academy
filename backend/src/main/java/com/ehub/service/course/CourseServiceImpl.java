package com.ehub.service.course;                             // Lớp cài đặt nằm trong sub-package impl

import com.ehub.common.PageData;
import com.ehub.dto.course.AdminCourseResponse;
import com.ehub.dto.course.CreateCourseRequest;
import com.ehub.dto.course.UpdateCourseRequest;
import com.ehub.entity.category.Category;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseType;
import com.ehub.entity.course.CourseVideo;
import com.ehub.exception.BaseException;
import com.ehub.exception.ErrorCode;
import com.ehub.mapper.course.CourseMapper;
import com.ehub.repository.category.CategoryRepository;
import com.ehub.repository.course.CourseRepository;
import com.ehub.repository.course.CourseVideoRepository;
import com.ehub.repository.enrollment.EnrollmentRepository;
import com.ehub.service.course.CourseService;
import com.ehub.service.media.MediaStorageService;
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
import com.ehub.dto.course.CourseResponse;
import com.ehub.dto.course.CourseSearchRequest;
import com.ehub.repository.course.CourseSpecification;
import org.springframework.data.jpa.domain.Specification;
import com.ehub.entity.course.CourseAttachment;
import com.ehub.repository.course.CourseAttachmentRepository;
import com.ehub.service.media.MediaFileValidator;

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
    public AdminCourseResponse create(CreateCourseRequest request, MultipartFile video, MultipartFile thumbnail) {
        String videoExtension = mediaFileValidator.validateVideo(video);
        String thumbnailExtension = mediaFileValidator.validateImage(thumbnail);

        if (!categoryRepository.existsById(request.categoryId())) {              // Bước 2: kiểm TRƯỚC upload để không upload vô ích
            throw new BaseException(ErrorCode.CATEGORY_NOT_FOUND);               // 404
        }
        if (courseRepository.existsBySlug(request.slug())) {
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);               // 409
        }

        Course course = courseMapper.toEntity(request);
        CourseType type = request.type() == null ? CourseType.FREE : request.type();
        BigDecimal price = request.price() == null ? BigDecimal.ZERO : request.price();
        if ((type == CourseType.FREE && price.compareTo(BigDecimal.ZERO) != 0)
                || (type == CourseType.PAID && price.signum() <= 0)) {
            throw new BaseException(ErrorCode.PAID_COURSE_PRICE_INVALID);
        }
        course.setType(type);
        course.setPrice(price);
        String videoKey = CourseMediaKeys.newKey(course, "video", videoExtension);
        String thumbnailKey = CourseMediaKeys.newKey(course, "thumbnail", thumbnailExtension);
        try {
            mediaStorageService.upload(thumbnailKey, thumbnail);
            mediaStorageService.upload(videoKey, video);
            return transactionTemplate.execute(status -> saveCourseWithVideo(course, request, video, videoKey, thumbnailKey));
        } catch (RuntimeException exception) {
            mediaStorageService.deleteQuietly(videoKey);
            mediaStorageService.deleteQuietly(thumbnailKey);
            if (exception instanceof DataIntegrityViolationException && courseRepository.existsBySlug(request.slug())) {
                throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);
            }
            throw exception;
        }
    }

    private AdminCourseResponse saveCourseWithVideo(Course course, CreateCourseRequest request,
                                                    MultipartFile video,
                                                    String objectKey, String thumbnailKey) {
        Category category = categoryRepository.getReferenceById(request.categoryId()); // Lấy "tham chiếu" (proxy) để gán FK, chưa cần SELECT

        course.setCategory(category);
        course.setThumbnailObjectKey(thumbnailKey);
        Course savedCourse = courseRepository.saveAndFlush(course);

        CourseVideo courseVideo = CourseVideo.builder()                          // Dữ liệu video lấy từ FILE, không từ DTO, nên tạo bằng builder
                .course(savedCourse)
                .title(request.videoTitle())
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

    @Override
    @Transactional(readOnly = true)
    public String getCoverUrl(UUID id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new BaseException(ErrorCode.COURSE_NOT_FOUND));
        String key = course.getThumbnailObjectKey();
        if (key == null || key.isBlank()) return null;
        String url = mediaStorageService.thumbnailUrl(key);
        if (url == null) throw new BaseException(ErrorCode.COURSE_COVER_UNAVAILABLE);
        return url;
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
        Course course = lockCourse(id);
        if (request.slug() != null && courseRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw new BaseException(ErrorCode.COURSE_SLUG_EXISTS);               // 409
        }
        if (request.categoryId() != null) {                                      // Có đổi danh mục
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new BaseException(ErrorCode.CATEGORY_NOT_FOUND)); // 404
            course.setCategory(category);
        }
        courseMapper.updateEntity(request, course);                              // Chép field khác null; type/price/video không đổi
        if (request.type() != null || request.price() != null) {
            CourseType nextType = request.type() == null ? course.getType() : request.type();
            BigDecimal nextPrice = request.price() == null ? course.getPrice() : request.price();
            if ((nextType == CourseType.FREE && nextPrice.compareTo(BigDecimal.ZERO) != 0)
                    || (nextType == CourseType.PAID && nextPrice.signum() <= 0)) {
                throw new BaseException(ErrorCode.PAID_COURSE_PRICE_INVALID);
            }
            course.setType(nextType);
            course.setPrice(nextPrice);
        }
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
        Course course = lockCourse(id);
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

    private Course lockCourse(UUID id) {
        return courseRepository.lockById(id)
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
