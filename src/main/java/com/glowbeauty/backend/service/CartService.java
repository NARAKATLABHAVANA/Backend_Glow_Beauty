package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.CartDtos.*;
import com.glowbeauty.backend.entity.CartItem;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.CartItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages persistent shopping bag operations for authenticated users.
 */
@Service
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final AuthService authService;
    private final ProductService productService;

    public CartService(
        CartItemRepository cartItemRepository,
        AuthService authService,
        ProductService productService
    ) {
        this.cartItemRepository = cartItemRepository;
        this.authService = authService;
        this.productService = productService;
    }

    public CartResponse getCart(Long userId) {
        List<CartItem> items = cartItemRepository.findByUserIdOrderByCreatedAtAsc(userId);
        return buildResponse(items);
    }

    @Transactional
    public CartResponse addItem(Long userId, String productId, int quantity) {
        User user = authService.getUserEntity(userId);
        Product product = productService.getById(productId);

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
            .map(existing -> {
                existing.setQuantity(Math.min(20, existing.getQuantity() + quantity));
                return existing;
            })
            .orElseGet(() -> new CartItem(user, product, quantity));

        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse updateQuantity(Long userId, String productId, int quantity) {
        if (quantity <= 0) {
            cartItemRepository.deleteByUserIdAndProductId(userId, productId);
            return getCart(userId);
        }

        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart item not found."));
        item.setQuantity(Math.min(20, quantity));
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartResponse removeItem(Long userId, String productId) {
        cartItemRepository.deleteByUserIdAndProductId(userId, productId);
        return getCart(userId);
    }

    @Transactional
    public CartResponse clearCart(Long userId) {
        cartItemRepository.deleteByUserId(userId);
        return getCart(userId);
    }

    private CartResponse buildResponse(List<CartItem> entities) {
        List<CartItemDto> itemDtos = entities.stream()
            .map(ci -> new CartItemDto(ci.getProduct(), ci.getQuantity()))
            .toList();

        int totalCount = 0;
        int totalPrice = 0;
        int originalTotal = 0;

        for (CartItem ci : entities) {
            int qty = ci.getQuantity();
            int price = ci.getProduct().getPrice();
            int originalPrice = ci.getProduct().getOriginalPrice() != null
                ? ci.getProduct().getOriginalPrice()
                : price;

            totalCount += qty;
            totalPrice += price * qty;
            originalTotal += originalPrice * qty;
        }

        int totalSavings = Math.max(0, originalTotal - totalPrice);
        return new CartResponse(itemDtos, totalCount, totalPrice, originalTotal, totalSavings);
    }
}
