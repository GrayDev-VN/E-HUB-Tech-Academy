package com.ehub.service;

import com.ehub.common.PageData;
import com.ehub.dto.AdminCourseResponse;
import com.ehub.dto.CreateCourseRequest;
import com.ehub.dto.UpdateCourseRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface CourseService {

    AdminCourseResponse create(CreateCourseRequest request, MultipartFile video); 

    AdminCourseResponse getById(UUID id);

    PageData<AdminCourseResponse> getPage(String keyword, Pageable pageable);

    AdminCourseResponse update(UUID id, UpdateCourseRequest request);

    void delete(UUID id);
}