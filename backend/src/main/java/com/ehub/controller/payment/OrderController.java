package com.ehub.controller.payment;

import com.ehub.common.ApiResponse;
import com.ehub.dto.payment.*;
import com.ehub.service.payment.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.ehub.common.PageData;
import java.time.Instant;
import java.util.UUID;

@RestController @RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;
    @PostMapping("/api/v1/orders") public ResponseEntity<ApiResponse<OrderResponse>> create(@Valid @RequestBody CreateOrderRequest body){return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(orders.create(body)));}
    @GetMapping("/api/v1/me/orders") public ResponseEntity<ApiResponse<PageData<OrderResponse>>> mine(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status){return ResponseEntity.ok(ApiResponse.success(orders.mine(page,size,status)));}
    @GetMapping("/api/v1/orders/{id}") public ResponseEntity<ApiResponse<OrderResponse>> get(@PathVariable UUID id){return ResponseEntity.ok(ApiResponse.success(orders.get(id)));}
    @PostMapping("/api/v1/orders/{id}/payments") public ResponseEntity<ApiResponse<PaymentSessionResponse>> pay(@PathVariable UUID id){return ResponseEntity.ok(ApiResponse.success(orders.createPayment(id)));}
    @PostMapping("/api/v1/orders/{id}/check-payment")
    public ApiResponse<OrderResponse> check(@PathVariable UUID id) {
        return ApiResponse.success(orders.checkPayment(id));
    }

    @GetMapping("/api/v1/admin/payment-exceptions")
    public ApiResponse<PageData<PaymentExceptionResponse>> exceptions(
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ApiResponse.success(orders.exceptions(page,size));
    }

    @GetMapping("/api/v1/admin/orders")
    public ApiResponse<PageData<OrderResponse>> adminOrders(
            @RequestParam(required = false) String status, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(orders.adminOrders(status, q, page, size));
    }

    @GetMapping("/api/v1/admin/transactions")
    public ApiResponse<PageData<TransactionResponse>> transactions(
            @RequestParam(required = false) String status, @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(orders.transactions(status, from, to, page, size));
    }
}
