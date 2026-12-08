package com.glowbeauty.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ReviewDtos {

    private ReviewDtos() {}

    public record CreateReviewRequest(
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        int rating,

        @NotBlank(message = "Review comment is required")
        @Size(min = 3, max = 800, message = "Review comment must be between 3 and 800 characters")
        String comment
    ) {}

    public record ReviewResponse(
        Long id,
        String productId,
        String reviewerName,
        Integer rating,
        String comment,
        Instant createdAt
    ) {}
}
