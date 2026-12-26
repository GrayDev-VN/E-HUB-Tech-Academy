package com.ehub.dto.payment;
import java.math.BigDecimal;
import java.util.List;
public record CartResponse(List<CartItemResponse> items, BigDecimal total, String currency) {}
