package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AdminDtos.*;
import com.glowbeauty.backend.dto.OrderDtos.OrderItemDto;
import com.glowbeauty.backend.dto.OrderDtos.OrderResponse;
import com.glowbeauty.backend.dto.OrderDtos.OrderStatusHistoryDto;
import com.glowbeauty.backend.entity.*;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.*;
import com.glowbeauty.backend.service.email.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Business logic for Administrator Dashboard metrics, live DB analytics,
 * user/order/product/inventory/category/review/coupon/settings management.
 */
@Service
public class AdminService {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp", ".gif");
    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy");
    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM");

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CustomerOrderRepository orderRepository;
    private final AddressRepository addressRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistItemRepository wishlistItemRepository;
    private final ProductReviewRepository reviewRepository;
    private final StoreSettingRepository settingRepository;
    private final OrderService orderService;
    private final EmailService emailService;
    private final Path uploadDir;
    private final String frontendUrl;
    private final String datasourceUrl;

    public AdminService(
        UserRepository userRepository,
        ProductRepository productRepository,
        CustomerOrderRepository orderRepository,
        AddressRepository addressRepository,
        CartItemRepository cartItemRepository,
        WishlistItemRepository wishlistItemRepository,
        ProductReviewRepository reviewRepository,
        StoreSettingRepository settingRepository,
        OrderService orderService,
        EmailService emailService,
        @Value("${app.upload.dir:./uploads}") String uploadRoot,
        @Value("${app.frontend.url:http://localhost:5500/index.html}") String frontendUrl,
        @Value("${spring.datasource.url:}") String datasourceUrl
    ) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.addressRepository = addressRepository;
        this.cartItemRepository = cartItemRepository;
        this.wishlistItemRepository = wishlistItemRepository;
        this.reviewRepository = reviewRepository;
        this.settingRepository = settingRepository;
        this.orderService = orderService;
        this.emailService = emailService;
        this.uploadDir = Paths.get(uploadRoot, "products").toAbsolutePath().normalize();
        this.frontendUrl = frontendUrl;
        this.datasourceUrl = datasourceUrl != null ? datasourceUrl : "";
    }

    public OverviewStatsResponse getOverview() {
        long totalUsers = userRepository.count();
        long totalProducts = productRepository.count();
        List<CustomerOrder> orders = orderRepository.findAll();

        long totalOrders = orders.size();
        long totalRevenue = 0;
        long pendingOrders = 0;
        long deliveredOrders = 0;

        for (CustomerOrder order : orders) {
            String st = order.getStatus() == null ? "" : order.getStatus().toUpperCase();
            if (!"CANCELLED".equals(st) && !"RETURNED".equals(st) && !"PENDING_OTP".equals(st)) {
                totalRevenue += order.getTotalAmount() != null ? order.getTotalAmount() : 0;
            }
            if ("DELIVERED".equals(st)) {
                deliveredOrders++;
            } else if (!"CANCELLED".equals(st) && !"RETURNED".equals(st)) {
                pendingOrders++;
            }
        }

        return new OverviewStatsResponse(
            totalUsers,
            totalProducts,
            totalOrders,
            totalRevenue,
            pendingOrders,
            deliveredOrders
        );
    }

    public AdminAnalyticsResponse getAnalytics() {
        List<CustomerOrder> allOrders = orderRepository.findAllByOrderByCreatedAtDesc();
        List<Product> allProducts = productRepository.findAll();
        Map<String, String> productCategoryMap = new HashMap<>();
        for (Product p : allProducts) {
            productCategoryMap.put(p.getId(), p.getCategory());
        }

        // Last 6 months sales series from real DB orders
        LocalDate today = LocalDate.now(IST_ZONE);
        Map<String, long[]> monthlyMap = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            String lbl = today.minusMonths(i).format(MONTH_LABEL);
            monthlyMap.put(lbl, new long[]{0L, 0L});
        }

        // Last 7 days orders & revenue series
        Map<String, long[]> weeklyMap = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            String lbl = today.minusDays(i).format(DAY_LABEL);
            weeklyMap.put(lbl, new long[]{0L, 0L});
        }

        Map<String, long[]> bestSellerAgg = new HashMap<>();
        Map<String, String[]> bestSellerMeta = new HashMap<>();
        Map<String, long[]> categoryAgg = new HashMap<>();

        for (CustomerOrder o : allOrders) {
            String st = o.getStatus() == null ? "" : o.getStatus().toUpperCase();
            boolean validRevenue = !"CANCELLED".equals(st) && !"RETURNED".equals(st) && !"PENDING_OTP".equals(st);
            long amount = validRevenue && o.getTotalAmount() != null ? o.getTotalAmount() : 0L;

            LocalDate orderDate = o.getCreatedAt() != null
                ? o.getCreatedAt().atZone(IST_ZONE).toLocalDate()
                : today;

            String monthKey = orderDate.format(MONTH_LABEL);
            if (monthlyMap.containsKey(monthKey)) {
                monthlyMap.get(monthKey)[0] += amount;
                monthlyMap.get(monthKey)[1] += 1;
            }

            String dayKey = orderDate.format(DAY_LABEL);
            if (weeklyMap.containsKey(dayKey)) {
                weeklyMap.get(dayKey)[0] += amount;
                weeklyMap.get(dayKey)[1] += 1;
            }

            if (validRevenue) {
                for (OrderItem oi : o.getItems()) {
                    long qty = oi.getQuantity() != null ? oi.getQuantity() : 0;
                    long lineRev = (oi.getUnitPrice() != null ? oi.getUnitPrice() : 0L) * qty;

                    bestSellerAgg.computeIfAbsent(oi.getProductId(), k -> new long[]{0L, 0L});
                    bestSellerAgg.get(oi.getProductId())[0] += qty;
                    bestSellerAgg.get(oi.getProductId())[1] += lineRev;
                    bestSellerMeta.putIfAbsent(oi.getProductId(), new String[]{oi.getProductName(), oi.getProductBrand()});

                    String cat = productCategoryMap.getOrDefault(oi.getProductId(), "other");
                    categoryAgg.computeIfAbsent(cat, k -> new long[]{0L, 0L});
                    categoryAgg.get(cat)[0] += lineRev;
                    categoryAgg.get(cat)[1] += qty;
                }
            }
        }

        List<ChartPoint> monthlySales = monthlyMap.entrySet().stream()
            .map(e -> new ChartPoint(e.getKey(), e.getValue()[0], e.getValue()[1]))
            .toList();

        List<ChartPoint> weeklyOrders = weeklyMap.entrySet().stream()
            .map(e -> new ChartPoint(e.getKey(), e.getValue()[0], e.getValue()[1]))
            .toList();

        List<BestSellerStat> bestSellingProducts = bestSellerAgg.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
            .limit(6)
            .map(e -> {
                String[] meta = bestSellerMeta.getOrDefault(e.getKey(), new String[]{e.getKey(), ""});
                return new BestSellerStat(e.getKey(), meta[0], meta[1], e.getValue()[0], e.getValue()[1]);
            })
            .toList();

        List<CategoryRevenueStat> categoryBreakdown = categoryAgg.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
            .map(e -> new CategoryRevenueStat(e.getKey(), e.getValue()[0], e.getValue()[1]))
            .toList();

        List<AdminOrderSummary> recentTransactions = allOrders.stream()
            .limit(6)
            .map(this::toAdminOrderSummary)
            .toList();

        List<AdminUserSummary> recentCustomers = userRepository.findAllByOrderByCreatedAtDesc().stream()
            .limit(6)
            .map(u -> new AdminUserSummary(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getPhone(),
                u.getRole(),
                u.isEmailVerified(),
                u.isActive(),
                u.getCreatedAt(),
                orderRepository.findByUserIdOrderByCreatedAtDesc(u.getId()).size()
            ))
            .toList();

        return new AdminAnalyticsResponse(
            monthlySales,
            weeklyOrders,
            bestSellingProducts,
            categoryBreakdown,
            recentTransactions,
            recentCustomers
        );
    }

    public List<AdminUserSummary> listUsers(String search) {
        List<User> users = (search == null || search.isBlank())
            ? userRepository.findAllByOrderByCreatedAtDesc()
            : userRepository.searchUsers(search.trim());

        return users.stream()
            .map(u -> new AdminUserSummary(
                u.getId(),
                u.getFullName(),
                u.getEmail(),
                u.getPhone(),
                u.getRole(),
                u.isEmailVerified(),
                u.isActive(),
                u.getCreatedAt(),
                orderRepository.findByUserIdOrderByCreatedAtDesc(u.getId()).size()
            ))
            .toList();
    }

    public AdminUserDetailResponse getUserDetail(Long userId) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        List<CustomerOrder> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
        long totalSpent = orders.stream()
            .filter(o -> !"CANCELLED".equalsIgnoreCase(o.getStatus()) && !"RETURNED".equalsIgnoreCase(o.getStatus()))
            .mapToLong(o -> o.getTotalAmount() != null ? o.getTotalAmount() : 0)
            .sum();

        List<OrderResponse> orderDtos = orders.stream()
            .map(orderService::toResponse)
            .toList();

        return new AdminUserDetailResponse(
            u.getId(),
            u.getFullName(),
            u.getEmail(),
            u.getPhone(),
            u.getRole(),
            u.isEmailVerified(),
            u.isActive(),
            u.getVerifiedAt(),
            u.getCreatedAt(),
            addressRepository.countByUserId(userId),
            orders.size(),
            totalSpent,
            orderDtos
        );
    }

    @Transactional
    public AdminUserSummary updateUserStatus(Long adminId, Long targetUserId, boolean active) {
        if (adminId.equals(targetUserId) && !active) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Administrators cannot deactivate their own active session.");
        }

        User user = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));

        user.setActive(active);
        User saved = userRepository.save(user);

        return new AdminUserSummary(
            saved.getId(),
            saved.getFullName(),
            saved.getEmail(),
            saved.getPhone(),
            saved.getRole(),
            saved.isEmailVerified(),
            saved.isActive(),
            saved.getCreatedAt(),
            orderRepository.findByUserIdOrderByCreatedAtDesc(saved.getId()).size()
        );
    }

    @Transactional
    public Product createProduct(AdminProductRequest req) {
        String id = "prod-" + UUID.randomUUID().toString().substring(0, 8);
        String computedDiscount = computeDiscountLabel(req.price(), req.originalPrice(), req.discount());

        Product product = new Product(
            id,
            req.name().trim(),
            req.brand().trim(),
            normalizeCategory(req.category()),
            req.price(),
            Math.max(req.price(), req.originalPrice()),
            computedDiscount,
            4.5,
            0,
            req.tag() != null && !req.tag().isBlank() ? req.tag().trim() : "New Arrival",
            req.image().trim(),
            req.description().trim(),
            req.stockQuantity()
        );
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(String productId, AdminProductRequest req) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found."));

        product.setName(req.name().trim());
        product.setBrand(req.brand().trim());
        product.setCategory(normalizeCategory(req.category()));
        product.setPrice(req.price());
        product.setOriginalPrice(Math.max(req.price(), req.originalPrice()));
        product.setDiscount(computeDiscountLabel(req.price(), req.originalPrice(), req.discount()));
        product.setTag(req.tag() != null && !req.tag().isBlank() ? req.tag().trim() : product.getTag());
        product.setImage(req.image().trim());
        product.setDescription(req.description().trim());
        product.setStockQuantity(req.stockQuantity());
        return productRepository.save(product);
    }

    @Transactional
    public Product updateProductStock(String productId, int stockQuantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found."));
        product.setStockQuantity(stockQuantity);
        return productRepository.save(product);
    }

    @Transactional
    public void deleteProduct(String productId) {
        if (!productRepository.existsById(productId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        cartItemRepository.deleteByProductId(productId);
        wishlistItemRepository.deleteByProductId(productId);
        productRepository.deleteById(productId);
    }

    public ImageUploadResponse uploadProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select an image file to upload.");
        }

        String originalName = file.getOriginalFilename() == null ? "image.png" : file.getOriginalFilename();
        int dotIdx = originalName.lastIndexOf('.');
        String ext = dotIdx >= 0 ? originalName.substring(dotIdx).toLowerCase() : "";
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(ext)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PNG, JPG, JPEG, WEBP, or GIF images are allowed.");
        }

        try {
            Files.createDirectories(uploadDir);
            String fileName = "product-" + UUID.randomUUID().toString().substring(0, 10) + ext;
            Path destination = uploadDir.resolve(fileName).normalize();
            if (!destination.startsWith(uploadDir)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path.");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
            return new ImageUploadResponse("http://localhost:8080/uploads/products/" + fileName, fileName);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store product image.");
        }
    }

    public List<AdminOrderSummary> listOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(this::toAdminOrderSummary)
            .toList();
    }

    public AdminOrderSummary getOrderDetail(Long orderId) {
        CustomerOrder order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));
        return toAdminOrderSummary(order);
    }

    @Transactional
    public AdminOrderSummary updateOrderStatus(Long adminId, Long orderId, UpdateOrderStatusRequest req) {
        User admin = userRepository.findById(adminId)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Admin account not found."));
        CustomerOrder order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));

        CustomerOrder updated = orderService.applyStatusTransition(
            order,
            req.status(),
            req.paymentStatus(),
            req.trackingNumber(),
            req.courierName(),
            req.note(),
            admin.getEmail()
        );
        return toAdminOrderSummary(updated);
    }

    public List<AdminReviewSummary> listAllReviews() {
        Map<String, String> productNames = new HashMap<>();
        for (Product p : productRepository.findAll()) {
            productNames.put(p.getId(), p.getName());
        }
        return reviewRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(r -> new AdminReviewSummary(
                r.getId(),
                r.getProductId(),
                productNames.getOrDefault(r.getProductId(), r.getProductId()),
                r.getReviewerName(),
                r.getRating(),
                r.getComment(),
                r.getCreatedAt()
            ))
            .toList();
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        if (!reviewRepository.existsById(reviewId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Review not found.");
        }
        reviewRepository.deleteById(reviewId);
    }

    public StoreSettingsResponse getStoreSettings() {
        String storeName = settingRepository.findById("storeName")
            .map(StoreSetting::getValue)
            .orElse("Glow Beauty Store");
        String announcement = settingRepository.findById("announcementText")
            .map(StoreSetting::getValue)
            .orElse("GRAND GLOW SALE: Flat 20% OFF on orders over ₹499 with code GLOW20 | Free Delivery over ₹499");

        return new StoreSettingsResponse(
            storeName,
            announcement,
            OrderService.FREE_DELIVERY_THRESHOLD,
            OrderService.STANDARD_DELIVERY_CHARGE,
            emailService.isSmtpConfigured(),
            emailService.getSmtpHost(),
            frontendUrl,
            resolveDatabaseLabel()
        );
    }

    private String resolveDatabaseLabel() {
        String lower = datasourceUrl.toLowerCase(Locale.ROOT);
        if (lower.contains("tidbcloud")) {
            return "TiDB Cloud Serverless (MySQL Protocol)";
        }
        if (lower.contains(":mysql:")) {
            return "MySQL Relational Database";
        }
        if (lower.contains(":h2:")) {
            return "H2 Database";
        }
        return "Configured SQL Datasource";
    }

    @Transactional
    public StoreSettingsResponse updateStoreSettings(UpdateStoreSettingsRequest req) {
        settingRepository.save(new StoreSetting("storeName", req.storeName().trim()));
        settingRepository.save(new StoreSetting("announcementText", req.announcementText().trim()));
        return getStoreSettings();
    }

    private AdminOrderSummary toAdminOrderSummary(CustomerOrder o) {
        User customer = o.getUser();
        List<OrderItemDto> items = o.getItems().stream()
            .map(oi -> new OrderItemDto(
                oi.getProductId(),
                oi.getProductName(),
                oi.getProductBrand(),
                oi.getUnitPrice(),
                oi.getQuantity()
            ))
            .toList();

        List<OrderStatusHistoryDto> history = o.getStatusHistory().stream()
            .map(h -> new OrderStatusHistoryDto(
                h.getStatus(),
                h.getNote(),
                h.getChangedBy(),
                h.getCreatedAt()
            ))
            .toList();

        return new AdminOrderSummary(
            o.getId(),
            o.getOrderNumber(),
            customer != null ? customer.getId() : null,
            customer != null ? customer.getFullName() : o.getDeliveryRecipientName(),
            customer != null ? customer.getEmail() : "",
            o.getSubtotalAmount(),
            o.getDeliveryCharge(),
            o.getCouponDiscountAmount(),
            o.getCouponCode(),
            o.getTotalAmount(),
            o.getSavingsAmount(),
            o.getStatus(),
            o.getPaymentStatus(),
            o.getTrackingNumber(),
            o.getCourierName(),
            o.getDeliveredAt(),
            o.getShippingAddress(),
            o.getDeliveryRecipientName(),
            o.getDeliveryPhone(),
            o.getCreatedAt(),
            items,
            history
        );
    }

    private String normalizeCategory(String category) {
        String c = category.trim().toLowerCase();
        if ("fragrance".equals(c)) return "fragrances";
        if ("beauty-accessories".equals(c)) return "beauty-tools";
        return c;
    }

    private String computeDiscountLabel(int price, int originalPrice, String explicit) {
        if (explicit != null && !explicit.isBlank()) {
            return explicit.trim();
        }
        if (originalPrice > price) {
            int pct = (int) Math.round(((originalPrice - price) * 100.0) / originalPrice);
            return pct > 0 ? pct + "% OFF" : "";
        }
        return "";
    }
}
