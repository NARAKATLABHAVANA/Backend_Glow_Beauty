package com.glowbeauty.backend.service;

import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.entity.WishlistItem;
import com.glowbeauty.backend.repository.WishlistItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Persists wishlist items per authenticated customer.
 */
@Service
public class WishlistService {

    private final WishlistItemRepository wishlistRepository;
    private final AuthService authService;
    private final ProductService productService;

    public WishlistService(
        WishlistItemRepository wishlistRepository,
        AuthService authService,
        ProductService productService
    ) {
        this.wishlistRepository = wishlistRepository;
        this.authService = authService;
        this.productService = productService;
    }

    public List<Product> getWishlist(Long userId) {
        return wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(WishlistItem::getProduct)
            .toList();
    }

    @Transactional
    public List<Product> addToWishlist(Long userId, String productId) {
        if (wishlistRepository.findByUserIdAndProductId(userId, productId).isEmpty()) {
            User user = authService.getUserEntity(userId);
            Product product = productService.getById(productId);
            wishlistRepository.save(new WishlistItem(user, product));
        }
        return getWishlist(userId);
    }

    @Transactional
    public List<Product> removeFromWishlist(Long userId, String productId) {
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
        return getWishlist(userId);
    }
}
