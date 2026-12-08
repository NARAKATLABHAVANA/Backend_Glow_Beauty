package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.AdminDtos.*;
import com.glowbeauty.backend.dto.ApiMessageResponse;
import com.glowbeauty.backend.entity.Coupon;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.service.AdminService;
import com.glowbeauty.backend.service.CategoryService;
import com.glowbeauty.backend.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final CategoryService categoryService;
    private final CouponService couponService;

    public AdminController(
        AdminService adminService,
        CategoryService categoryService,
        CouponService couponService
    ) {
        this.adminService = adminService;
        this.categoryService = categoryService;
        this.couponService = couponService;
    }

    @GetMapping("/overview")
    public OverviewStatsResponse overview() {
        return adminService.getOverview();
    }

    @GetMapping("/analytics")
    public AdminAnalyticsResponse analytics() {
        return adminService.getAnalytics();
    }

    @GetMapping("/users")
    public List<AdminUserSummary> listUsers(@RequestParam(required = false) String search) {
        return adminService.listUsers(search);
    }

    @GetMapping("/users/{id}")
    public AdminUserDetailResponse getUserDetail(@PathVariable Long id) {
        return adminService.getUserDetail(id);
    }

    @PatchMapping("/users/{id}/status")
    public AdminUserSummary updateUserStatus(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        Long adminId = (Long) authentication.getPrincipal();
        return adminService.updateUserStatus(adminId, id, request.active());
    }

    @PostMapping("/products")
    public ResponseEntity<Product> createProduct(@Valid @RequestBody AdminProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createProduct(request));
    }

    @PutMapping("/products/{id}")
    public Product updateProduct(
        @PathVariable String id,
        @Valid @RequestBody AdminProductRequest request
    ) {
        return adminService.updateProduct(id, request);
    }

    @PatchMapping("/products/{id}/stock")
    public Product updateProductStock(
        @PathVariable String id,
        @Valid @RequestBody UpdateStockRequest request
    ) {
        return adminService.updateProductStock(id, request.stockQuantity());
    }

    @DeleteMapping("/products/{id}")
    public ApiMessageResponse deleteProduct(@PathVariable String id) {
        adminService.deleteProduct(id);
        return new ApiMessageResponse(true, "Product deleted successfully.");
    }

    @PostMapping(value = "/products/upload-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageUploadResponse uploadProductImage(@RequestParam("file") MultipartFile file) {
        return adminService.uploadProductImage(file);
    }

    @GetMapping("/categories")
    public List<CategorySummaryDto> listAllCategories() {
        return categoryService.listAllCategories();
    }

    @PostMapping("/categories")
    public CategorySummaryDto upsertCategory(@Valid @RequestBody CategoryRequest request) {
        return categoryService.upsertCategory(request);
    }

    @DeleteMapping("/categories/{slug}")
    public ApiMessageResponse deleteCategory(@PathVariable String slug) {
        categoryService.deleteCategory(slug);
        return new ApiMessageResponse(true, "Category deleted successfully.");
    }

    @GetMapping("/orders")
    public List<AdminOrderSummary> listOrders() {
        return adminService.listOrders();
    }

    @GetMapping("/orders/{id}")
    public AdminOrderSummary getOrderDetail(@PathVariable Long id) {
        return adminService.getOrderDetail(id);
    }

    @PatchMapping("/orders/{id}/status")
    public AdminOrderSummary updateOrderStatus(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        Long adminId = (Long) authentication.getPrincipal();
        return adminService.updateOrderStatus(adminId, id, request);
    }

    @GetMapping("/reviews")
    public List<AdminReviewSummary> listAllReviews() {
        return adminService.listAllReviews();
    }

    @DeleteMapping("/reviews/{id}")
    public ApiMessageResponse deleteReview(@PathVariable Long id) {
        adminService.deleteReview(id);
        return new ApiMessageResponse(true, "Review removed.");
    }

    @GetMapping("/coupons")
    public List<Coupon> listCoupons() {
        return couponService.listAllCoupons();
    }

    @PostMapping("/coupons")
    public ResponseEntity<Coupon> createCoupon(@Valid @RequestBody CouponRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(couponService.createCoupon(request));
    }

    @PutMapping("/coupons/{id}")
    public Coupon updateCoupon(@PathVariable Long id, @Valid @RequestBody CouponRequest request) {
        return couponService.updateCoupon(id, request);
    }

    @DeleteMapping("/coupons/{id}")
    public ApiMessageResponse deleteCoupon(@PathVariable Long id) {
        couponService.deleteCoupon(id);
        return new ApiMessageResponse(true, "Coupon deleted.");
    }

    @GetMapping("/settings")
    public StoreSettingsResponse getSettings() {
        return adminService.getStoreSettings();
    }

    @PutMapping("/settings")
    public StoreSettingsResponse updateSettings(@Valid @RequestBody UpdateStoreSettingsRequest request) {
        return adminService.updateStoreSettings(request);
    }
}
