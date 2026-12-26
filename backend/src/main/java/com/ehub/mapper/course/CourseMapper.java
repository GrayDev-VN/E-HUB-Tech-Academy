package com.ehub.mapper.course;

import com.ehub.dto.course.AttachmentResponse;
import com.ehub.entity.course.CourseAttachment;
import com.ehub.dto.course.CourseResponse;
import com.ehub.dto.course.AdminCourseResponse;
import com.ehub.dto.course.CourseVideoResponse;
import com.ehub.dto.course.CreateCourseRequest;
import com.ehub.dto.course.UpdateCourseRequest;
import com.ehub.entity.course.Course;
import com.ehub.entity.course.CourseVideo;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import com.ehub.dto.course.CourseSummary;


@Mapper(componentModel = "spring")
public interface CourseMapper {

    String CURRENCY_VND = "VND";

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "price", ignore = true)
    @Mapping(target = "thumbnailObjectKey", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Course toEntity(CreateCourseRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "type", ignore = true)
    @Mapping(target = "price", ignore = true)
    @Mapping(target = "thumbnailObjectKey", ignore = true)

    void updateEntity(UpdateCourseRequest request, @MappingTarget Course course);

    CourseVideoResponse toVideoResponse(CourseVideo video);
    default AdminCourseResponse toAdminResponse(Course course, CourseVideo video) {
        return new AdminCourseResponse(
                course.getId(),
                course.getCategory().getId(),              // Lấy id từ proxy LAZY không tốn câu SQL
                course.getCategory().getName(),            // Cần load Category: gọi khi còn trong transaction, hoặc đã @EntityGraph
                course.getTitle(),
                course.getSlug(),
                course.getDescription(),
                course.getSyllabusText(),
                course.getType(),
                course.getPrice(),
                CURRENCY_VND,
                coverUrl(course),
                toVideoResponse(video),                    // Gọi hàm map video ở trên
                course.getCreatedAt(),
                course.getUpdatedAt());
    }

    default CourseResponse toPublicResponse(Course course, CourseVideo video) { // Catalog public: không có key/URL private
        return new CourseResponse(
                course.getId(),
                course.getCategory().getId(),
                course.getCategory().getName(),            // Gọi trong transaction hoặc sau @EntityGraph
                course.getTitle(),
                course.getSlug(),
                course.getDescription(),
                course.getSyllabusText(),
                course.getType(),
                course.getPrice(),
                CURRENCY_VND,
                coverUrl(course),
                toVideoResponse(video),
                course.getCreatedAt());
    }

    default String coverUrl(Course course) {
        if (course.getThumbnailObjectKey() == null || course.getThumbnailObjectKey().isBlank()) return null;
        String path = "/api/v1/courses/" + course.getId() + "/cover";
        return course.getUpdatedAt() == null ? path : path + "?v=" + course.getUpdatedAt().toEpochMilli();
    }

    default AttachmentResponse toAttachmentResponse(CourseAttachment attachment) { //Không có objectKey
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getCourse().getId(),            //Lấy id từ proxy, không tốn SQL
                attachment.getOriginalName(),
                attachment.getContentType(),
                attachment.getSizeBytes(),
                attachment.getCreatedAt());
    }

    default CourseSummary toSummary(Course course) {
        if (course == null) {
            return null;
        }
        return CourseSummary.builder()
                .thumbnailObjectKey(course.getThumbnailObjectKey())
                .id(course.getId())
                .title(course.getTitle())
                .type(course.getType() != null ? course.getType().name() : null)
                .price(course.getPrice())
                .build();
    }
}
