package com.ehub.controller.payment;

import com.ehub.common.ApiResponse;
import com.ehub.dto.payment.*;
import com.ehub.service.payment.RefundService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController @RequiredArgsConstructor
public class RefundController {
    private final RefundService refunds;
    @PostMapping("/api/v1/orders/{orderId}/refunds") public ResponseEntity<ApiResponse<List<RefundResponse>>> request(@PathVariable UUID orderId,@Valid @RequestBody RefundRequest body){return ResponseEntity.ok(ApiResponse.success(refunds.request(orderId,body)));}
    @GetMapping("/api/v1/me/refunds") public ResponseEntity<ApiResponse<List<RefundResponse>>> mine(){return ResponseEntity.ok(ApiResponse.success(refunds.mine()));}
    @GetMapping("/api/v1/admin/refunds") public ResponseEntity<ApiResponse<List<RefundResponse>>> all(){return ResponseEntity.ok(ApiResponse.success(refunds.all()));}
    @PostMapping("/api/v1/admin/refunds/{id}/review") public ResponseEntity<ApiResponse<RefundResponse>> review(@PathVariable UUID id,@Valid @RequestBody RefundReviewRequest body){return ResponseEntity.ok(ApiResponse.success(refunds.review(id,body)));}
    @PostMapping("/api/v1/refunds/callback") public ResponseEntity<String> callback(@RequestBody String body){refunds.payoutCallback(body);return ResponseEntity.ok("OK");}
}
