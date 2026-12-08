package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.ReviewDtos.*;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.entity.ProductReview;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.repository.ProductRepository;
import com.glowbeauty.backend.repository.ProductReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages product customer reviews and recalculates aggregate ratings.
 */
@Service
public class ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final AuthService authService;

    public ReviewService(
        ProductReviewRepository reviewRepository,
        ProductRepository productRepository,
        ProductService productService,
        AuthService authService
    ) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.productService = productService;
        this.authService = authService;
    }

    public List<ReviewResponse> getProductReviews(String productId) {
        productService.getById(productId);
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public ReviewResponse addReview(Long userId, String productId, CreateReviewRequest request) {
        Product product = productService.getById(productId);
        User user = authService.getUserEntity(userId);

        ProductReview review = new ProductReview(
            productId,
            user.getId(),
            user.getFullName(),
            request.rating(),
            request.comment().trim()
        );
        ProductReview saved = reviewRepository.save(review);

        int prevCount = product.getReviewsCount() != null ? product.getReviewsCount() : 0;
        double prevRating = product.getRating() != null ? product.getRating() : 4.5;
        double newAverage = ((prevRating * prevCount) + request.rating()) / (prevCount + 1);
        product.setReviewsCount(prevCount + 1);
        product.setRating(Math.round(newAverage * 10.0) / 10.0);
        productRepository.save(product);

        return toResponse(saved);
    }

    private ReviewResponse toResponse(ProductReview r) {
        return new ReviewResponse(
            r.getId(),
            r.getProductId(),
            r.getReviewerName(),
            r.getRating(),
            r.getComment(),
            r.getCreatedAt()
        );
    }
}
