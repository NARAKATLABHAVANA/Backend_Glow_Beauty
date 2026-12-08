package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.CartDtos.*;
import com.glowbeauty.backend.service.CartService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse getCart(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return cartService.getCart(userId);
    }

    @PostMapping("/items")
    public CartResponse addItem(
        Authentication authentication,
        @Valid @RequestBody AddCartItemRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        int qty = request.quantity() != null ? request.quantity() : 1;
        return cartService.addItem(userId, request.productId(), qty);
    }

    @PutMapping("/items/{productId}")
    public CartResponse updateItem(
        Authentication authentication,
        @PathVariable String productId,
        @Valid @RequestBody UpdateCartItemRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return cartService.updateQuantity(userId, productId, request.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(
        Authentication authentication,
        @PathVariable String productId
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return cartService.removeItem(userId, productId);
    }

    @DeleteMapping
    public CartResponse clearCart(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return cartService.clearCart(userId);
    }
}
