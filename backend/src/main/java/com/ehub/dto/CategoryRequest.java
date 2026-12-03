package com.ehub.dto;

import jakarta.validation.constraints.Size;             // Gioi han do dai
import jakarta.validation.constraints.Pattern;          // Kiem tra theo bieu thuc chinh quy

import java.util.Locale;

public record CategoryRequest(                    // record: lop chi chua du lieu, tu co constructor/getter/equals
                                                  @Size(min = 1, max = 255, message = "Category name must not exceed 255 characters.")
        String name,

                                                  @Size(min = 1, max = 255, message = "Slug name must not exceed 255 character.")
        @Pattern(regexp = "^[a-z0-9] + (-a[a-z0-9])*$",
                message = "Slug about a-z, 0-9 and -, example lap-trinh-java")
        String slug
) {
        public CategoryRequest {           // "compact constructor": chay khi Jackson tao object tu JSON, truoc khi @Valid kiem tra
                name = name == null ? null : name.trim();      // Bo khoang trang dau/cuoi: " Java " -> "Java"
                slug = slug == null ? null : slug.trim().toLowerCase(Locale.ROOT); // " Lap-Trinh " -> "lap-trinh" Locale.ROOT tranh loi chu hoa/thuong theo ngon ngu may
        }
}
