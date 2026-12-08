package com.glowbeauty.backend.dto;

import com.glowbeauty.backend.entity.Product;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Request and response DTOs for shopping bag endpoints.
 */
public final class CartDtos {

    private CartDtos() {}

    public record AddCartItemRequest(
        @NotBlank(message = "Product ID is required")
        String productId,

        @Min(value = 1, message = "Quantity must be at least 1")
        @Max(value = 20, message = "Maximum 20 units allowed per item")
        Integer quantity
    ) {}

    public record UpdateCartItemRequest(
        @Min(value = 0, message = "Quantity cannot be negative")
        @Max(value = 20, message = "Maximum 20 units allowed per item")
        Integer quantity
    ) {}

    public record CartItemDto(
        Product product,
        Integer quantity
    ) {}

    public record CartResponse(
        List<CartItemDto> items,
        Integer totalCount,
        Integer totalPrice,
        Integer originalTotalPrice,
        Integer totalSavings
    ) {}
}
