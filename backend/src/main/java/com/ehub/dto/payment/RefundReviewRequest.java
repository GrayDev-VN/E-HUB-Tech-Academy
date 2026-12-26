package com.ehub.dto.payment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
public record RefundReviewRequest(@NotBlank @Pattern(regexp="APPROVE|REJECT") String decision, @Size(max=1000) String reason) {}
