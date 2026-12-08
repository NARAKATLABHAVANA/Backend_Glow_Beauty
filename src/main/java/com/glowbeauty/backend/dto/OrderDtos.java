package com.glowbeauty.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * Request and response DTOs for checkout, coupon application,
 * order OTP confirmation, and order status history/tracking.
 */
public final class OrderDtos {

    private OrderDtos() {}

    public record CheckoutRequest(
        Long addressId,

        @Size(max = 500, message = "Shipping address cannot exceed 500 characters")
        String shippingAddress,

        Boolean requireOtp,

        @Size(max = 40, message = "Coupon code cannot exceed 40 characters")
        String couponCode
    ) {}

    public record VerifyOrderOtpRequest(
        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "OTP must be a 6-digit number")
        String otp
    ) {}

    public record OrderItemDto(
        String productId,
        String productName,
        String productBrand,
        Integer unitPrice,
        Integer quantity
    ) {}

    public record TrackingStepDto(
        String step,
        String label,
        boolean completed,
        boolean current
    ) {}

    public record OrderStatusHistoryDto(
        String status,
        String note,
        String changedBy,
        Instant createdAt
    ) {}

    public record OrderResponse(
        Long id,
        String orderNumber,
        Integer subtotalAmount,
        Integer deliveryCharge,
        Integer couponDiscountAmount,
        String couponCode,
        Integer totalAmount,
        Integer savingsAmount,
        String status,
        String paymentStatus,
        String trackingNumber,
        String courierName,
        Instant deliveredAt,
        String shippingAddress,
        String deliveryRecipientName,
        String deliveryPhone,
        String deliveryPinCode,
        String deliveryAddressType,
        Double deliveryLatitude,
        Double deliveryLongitude,
        Instant createdAt,
        boolean otpVerificationRequired,
        List<OrderItemDto> items,
        List<TrackingStepDto> trackingSteps,
        List<OrderStatusHistoryDto> statusHistory
    ) {}
}
