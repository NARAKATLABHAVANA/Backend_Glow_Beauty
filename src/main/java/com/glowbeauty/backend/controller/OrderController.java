package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.AuthDtos.OtpStatusResponse;
import com.glowbeauty.backend.dto.OrderDtos.*;
import com.glowbeauty.backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderResponse> checkout(
        Authentication authentication,
        @Valid @RequestBody CheckoutRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.checkout(userId, request));
    }

    @PostMapping("/{orderId}/verify-otp")
    public ResponseEntity<OrderResponse> verifyOrderOtp(
        Authentication authentication,
        @PathVariable Long orderId,
        @Valid @RequestBody VerifyOrderOtpRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(orderService.verifyOrderOtp(userId, orderId, request.otp()));
    }

    @PostMapping("/{orderId}/resend-otp")
    public ResponseEntity<OtpStatusResponse> resendOrderOtp(
        Authentication authentication,
        @PathVariable Long orderId
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.ok(orderService.resendOrderOtp(userId, orderId));
    }

    @GetMapping
    public List<OrderResponse> getOrders(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return orderService.getOrdersForUser(userId);
    }
}
