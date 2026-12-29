package com.ehub.controller.payment;

import com.ehub.common.ApiResponse;
import com.ehub.common.PageData;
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
    @GetMapping("/api/v1/me/refunds")
    public ApiResponse<PageData<RefundResponse>> mine(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size, @RequestParam(required=false) String status) {
        return ApiResponse.success(refunds.page(false,status,page,size));
    }

    @GetMapping("/api/v1/admin/refunds")
    public ApiResponse<PageData<RefundResponse>> all(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size, @RequestParam(required=false) String status) {
        return ApiResponse.success(refunds.page(true,status,page,size));
    }

    @PostMapping("/api/v1/admin/refunds/{id}/check")
    public ApiResponse<RefundResponse> check(@PathVariable UUID id) {
        return ApiResponse.success(refunds.check(id));
    }

    @PostMapping("/api/v1/admin/refunds/{id}/review") public ResponseEntity<ApiResponse<RefundResponse>> review(@PathVariable UUID id,@Valid @RequestBody RefundReviewRequest body){return ResponseEntity.ok(ApiResponse.success(refunds.review(id,body)));}
    @PostMapping("/api/v1/refunds/callback") public ResponseEntity<String> callback(@RequestBody String body){refunds.payoutCallback(body);return ResponseEntity.ok("OK");}
}
