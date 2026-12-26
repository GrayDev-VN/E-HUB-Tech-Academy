package com.ehub.controller.payment;

import com.ehub.common.ApiResponse;
import com.ehub.dto.payment.*;
import com.ehub.service.payment.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/me/cart") @RequiredArgsConstructor
public class CartController {
    private final CartService cart;
    @GetMapping public ResponseEntity<ApiResponse<CartResponse>> get(){return ResponseEntity.ok(ApiResponse.success(cart.get()));}
    @PostMapping("/items") public ResponseEntity<ApiResponse<CartResponse>> add(@Valid @RequestBody AddCartItemRequest body){cart.add(body.courseId());return ResponseEntity.ok(ApiResponse.success(cart.get()));}
    @DeleteMapping("/items/{itemId}") public ResponseEntity<ApiResponse<Map<String,Boolean>>> remove(@PathVariable UUID itemId){cart.remove(itemId);return ResponseEntity.ok(ApiResponse.success(Map.of("deleted",true)));}
    @DeleteMapping("/items") public ResponseEntity<ApiResponse<Map<String,Boolean>>> clear(){cart.clear();return ResponseEntity.ok(ApiResponse.success(Map.of("deleted",true)));}
}
