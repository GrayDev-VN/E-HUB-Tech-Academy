package com.ehub.dto.payment;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
public record AddCartItemRequest(@NotNull UUID courseId) {}
