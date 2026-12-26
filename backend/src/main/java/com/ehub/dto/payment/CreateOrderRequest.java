package com.ehub.dto.payment;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
public record CreateOrderRequest(@NotEmpty @Size(max = 20) List<UUID> courseIds) {}
