package com.ehub.dto.course;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/** DTO Course tạm, sẽ thay bằng hợp đồng đọc Course đã thống nhất. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CourseSummary {
    private UUID id;
    private String title;
    private String thumbnailObjectKey;
    private String type;
    private BigDecimal price;
}
