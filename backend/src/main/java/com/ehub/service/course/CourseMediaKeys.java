package com.ehub.service.course;

import com.ehub.entity.course.Course;

import java.util.UUID;
import java.util.regex.Pattern;

final class CourseMediaKeys {
    private static final Pattern COVER_KEY = Pattern.compile(
            "courses/([a-z0-9]+(?:-[a-z0-9]+)*)/([^/]+)/thumbnail/[^/]+");

    private CourseMediaKeys() {}

    static String newKey(Course course, String folder, String extension) {
        return "courses/" + mediaSlug(course) + "/" + course.getId()
                + "/" + folder + "/" + UUID.randomUUID() + extension;
    }

    private static String mediaSlug(Course course) {
        // Keep new uploads in the original folder after an admin edits the catalog slug.
        String cover = course.getThumbnailObjectKey();
        if (cover != null) {
            var match = COVER_KEY.matcher(cover);
            if (match.matches() && course.getId().toString().equals(match.group(2))) {
                return match.group(1);
            }
        }
        return course.getSlug();
    }
}
