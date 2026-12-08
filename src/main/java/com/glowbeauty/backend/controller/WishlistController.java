package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.service.WishlistService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {

    private final WishlistService wishlistService;

    public WishlistController(WishlistService wishlistService) {
        this.wishlistService = wishlistService;
    }

    @GetMapping
    public List<Product> getWishlist(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return wishlistService.getWishlist(userId);
    }

    @PostMapping("/{productId}")
    public List<Product> addToWishlist(
        Authentication authentication,
        @PathVariable String productId
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return wishlistService.addToWishlist(userId, productId);
    }

    @DeleteMapping("/{productId}")
    public List<Product> removeFromWishlist(
        Authentication authentication,
        @PathVariable String productId
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return wishlistService.removeFromWishlist(userId, productId);
    }
}
