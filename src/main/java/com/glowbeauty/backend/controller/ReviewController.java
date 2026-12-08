package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.ReviewDtos.*;
import com.glowbeauty.backend.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public List<ReviewResponse> getReviews(@PathVariable String productId) {
        return reviewService.getProductReviews(productId);
    }

    @PostMapping
    public ResponseEntity<ReviewResponse> addReview(
        Authentication authentication,
        @PathVariable String productId,
        @Valid @RequestBody CreateReviewRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(reviewService.addReview(userId, productId, request));
    }
}
