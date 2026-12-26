package com.ehub.dto.payment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.UUID;
public record RefundRequest(@NotEmpty List<UUID> orderItemIds, @NotBlank @Size(max=1000) String reason,
                            @NotBlank @Pattern(regexp="[0-9]{6,12}") String bankBin,
                            @NotBlank @Size(max=64) @Pattern(regexp="[A-Za-z0-9-]{6,64}") String bankAccountNumber,
                            @NotBlank @Size(max=255) String bankAccountName) {}
