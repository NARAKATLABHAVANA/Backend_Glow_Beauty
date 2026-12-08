package com.glowbeauty.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * DTOs for the protected Administrator Dashboard APIs, including analytics,
 * categories, inventory, payments, reviews, coupons, and settings.
 */
public final class AdminDtos {

    private AdminDtos() {}

    public record OverviewStatsResponse(
        long totalUsers,
        long totalProducts,
        long totalOrders,
        long totalRevenue,
        long pendingOrders,
        long deliveredOrders
    ) {}

    public record ChartPoint(
        String label,
        long revenue,
        long orders
    ) {}

    public record BestSellerStat(
        String productId,
        String productName,
        String brand,
        long unitsSold,
        long revenue
    ) {}

    public record CategoryRevenueStat(
        String category,
        long revenue,
        long unitsSold
    ) {}

    public record AdminAnalyticsResponse(
        List<ChartPoint> monthlySales,
        List<ChartPoint> weeklyOrders,
        List<BestSellerStat> bestSellingProducts,
        List<CategoryRevenueStat> categoryBreakdown,
        List<AdminOrderSummary> recentTransactions,
        List<AdminUserSummary> recentCustomers
    ) {}

    public record AdminUserSummary(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean emailVerified,
        boolean active,
        Instant createdAt,
        long orderCount
    ) {}

    public record AdminUserDetailResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        boolean emailVerified,
        boolean active,
        Instant verifiedAt,
        Instant createdAt,
        long addressCount,
        long orderCount,
        long totalSpent,
        List<OrderDtos.OrderResponse> recentOrders
    ) {}

    public record UpdateUserStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean active
    ) {}

    public record AdminProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name cannot exceed 200 characters")
        String name,

        @NotBlank(message = "Brand is required")
        @Size(max = 120, message = "Brand cannot exceed 120 characters")
        String brand,

        @NotBlank(message = "Category is required")
        @Pattern(
            regexp = "^[a-z0-9-]+$",
            message = "Category slug must contain lowercase letters, numbers, or hyphens"
        )
        String category,

        @NotNull(message = "Price is required")
        @Min(value = 1, message = "Price must be at least ₹1")
        Integer price,

        @NotNull(message = "Original MRP is required")
        @Min(value = 1, message = "Original MRP must be at least ₹1")
        Integer originalPrice,

        @Size(max = 40)
        String discount,

        @Size(max = 50)
        String tag,

        @NotBlank(message = "Product image URL is required")
        @Size(max = 500)
        String image,

        @NotBlank(message = "Product description is required")
        @Size(max = 1000)
        String description,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock cannot be negative")
        Integer stockQuantity
    ) {}

    public record UpdateStockRequest(
        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock cannot be negative")
        Integer stockQuantity
    ) {}

    public record CategoryRequest(
        @NotBlank(message = "Category slug is required")
        @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug must be lowercase letters, digits, or hyphens")
        String slug,

        @NotBlank(message = "Category name is required")
        @Size(max = 100)
        String name,

        @Size(max = 20)
        String icon,

        @Size(max = 250)
        String description,

        boolean active,
        int displayOrder
    ) {}

    public record CategorySummaryDto(
        String slug,
        String name,
        String icon,
        String description,
        boolean active,
        int displayOrder,
        long productCount
    ) {}

    public record CouponRequest(
        @NotBlank(message = "Coupon code is required")
        @Size(min = 3, max = 40)
        String code,

        @NotNull(message = "Discount percentage is required")
        @Min(1)
        @Max(90)
        Integer discountPercent,

        @NotNull(message = "Minimum order amount is required")
        @Min(0)
        Integer minOrderAmount,

        @NotNull(message = "Maximum discount cap is required")
        @Min(1)
        Integer maxDiscountAmount,

        boolean active,
        LocalDate expiryDate
    ) {}

    public record CouponValidationResponse(
        boolean valid,
        String code,
        Integer discountPercent,
        Integer discountAmount,
        String message
    ) {}

    public record AdminReviewSummary(
        Long id,
        String productId,
        String productName,
        String reviewerName,
        Integer rating,
        String comment,
        Instant createdAt
    ) {}

    public record StoreSettingsResponse(
        String storeName,
        String announcementText,
        Integer freeDeliveryThreshold,
        Integer standardDeliveryCharge,
        boolean smtpConfigured,
        String smtpHost,
        String frontendUrl,
        String databaseType
    ) {}

    public record UpdateStoreSettingsRequest(
        @NotBlank(message = "Store name is required")
        @Size(max = 120)
        String storeName,

        @NotBlank(message = "Announcement banner text is required")
        @Size(max = 300)
        String announcementText
    ) {}

    public record UpdateOrderStatusRequest(
        @NotBlank(message = "Order status is required")
        @Pattern(
            regexp = "^(PENDING_OTP|CONFIRMED|PACKED|SHIPPED|OUT_FOR_DELIVERY|DELIVERED|CANCELLED|RETURN_REQUESTED|RETURNED)$",
            message = "Invalid order status"
        )
        String status,

        @Pattern(
            regexp = "^(PENDING|PAID|REFUNDED)$",
            message = "Payment status must be PENDING, PAID, or REFUNDED"
        )
        String paymentStatus,

        @Size(max = 80)
        String trackingNumber,

        @Size(max = 80)
        String courierName,

        @Size(max = 300)
        String note
    ) {}

    public record AdminOrderSummary(
        Long id,
        String orderNumber,
        Long customerId,
        String customerName,
        String customerEmail,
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
        Instant createdAt,
        List<OrderDtos.OrderItemDto> items,
        List<OrderDtos.OrderStatusHistoryDto> statusHistory
    ) {}

    public record ImageUploadResponse(
        String imageUrl,
        String fileName
    ) {}
}
