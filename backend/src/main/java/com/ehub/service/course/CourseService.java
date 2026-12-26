package com.ehub.service.course;

import com.ehub.common.PageData;
import com.ehub.dto.course.AdminCourseResponse;
import com.ehub.dto.course.CreateCourseRequest;
import com.ehub.dto.course.UpdateCourseRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;
import com.ehub.dto.course.CourseResponse;
import com.ehub.dto.course.CourseSearchRequest;

import java.util.UUID;

public interface CourseService {

    AdminCourseResponse create(CreateCourseRequest request, MultipartFile video, MultipartFile thumbnail);

    AdminCourseResponse getById(UUID id);

    PageData<AdminCourseResponse> getPage(String keyword, Pageable pageable);

    AdminCourseResponse update(UUID id, UpdateCourseRequest request);

    void delete(UUID id);

    PageData<CourseResponse> search(CourseSearchRequest criteria, Pageable pageable);

    CourseResponse getPublicById(UUID id);
    String getCoverUrl(UUID id);
}
