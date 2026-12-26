package com.ehub.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** Hợp đồng Auth tạm, sẽ thay bằng principal đã thống nhất. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LearnerContext {
    private UUID userId;
    private String role;
    private String status;
}
