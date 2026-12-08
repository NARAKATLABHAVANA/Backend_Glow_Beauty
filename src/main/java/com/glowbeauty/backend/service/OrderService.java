package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AdminDtos.CouponValidationResponse;
import com.glowbeauty.backend.dto.AuthDtos.OtpStatusResponse;
import com.glowbeauty.backend.dto.OrderDtos.*;
import com.glowbeauty.backend.entity.Address;
import com.glowbeauty.backend.entity.CartItem;
import com.glowbeauty.backend.entity.CustomerOrder;
import com.glowbeauty.backend.entity.OrderItem;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.CartItemRepository;
import com.glowbeauty.backend.repository.CustomerOrderRepository;
import com.glowbeauty.backend.repository.ProductRepository;
import com.glowbeauty.backend.service.email.EmailService;
import com.glowbeauty.backend.service.email.EmailTemplateService;
import com.glowbeauty.backend.service.notifications.OrderNotificationService;
import com.glowbeauty.backend.service.otp.OtpService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Handles checkout order creation, coupon discounts, Order OTP confirmation,
 * status history tracking, and automatic deduplicated email notifications.
 */
@Service
public class OrderService {

    public static final int FREE_DELIVERY_THRESHOLD = 499;
    public static final int STANDARD_DELIVERY_CHARGE = 49;

    private final CustomerOrderRepository orderRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AuthService authService;
    private final AddressService addressService;
    private final CouponService couponService;
    private final OtpService otpService;
    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final OrderNotificationService orderNotificationService;

    public OrderService(
        CustomerOrderRepository orderRepository,
        CartItemRepository cartItemRepository,
        ProductRepository productRepository,
        AuthService authService,
        AddressService addressService,
        CouponService couponService,
        OtpService otpService,
        EmailService emailService,
        EmailTemplateService emailTemplateService,
        OrderNotificationService orderNotificationService
    ) {
        this.orderRepository = orderRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.authService = authService;
        this.addressService = addressService;
        this.couponService = couponService;
        this.otpService = otpService;
        this.emailService = emailService;
        this.emailTemplateService = emailTemplateService;
        this.orderNotificationService = orderNotificationService;
    }

    @Transactional
    public OrderResponse checkout(Long userId, CheckoutRequest request) {
        User user = authService.getUserEntity(userId);
        List<CartItem> cartItems = cartItemRepository.findByUserIdOrderByCreatedAtAsc(userId);

        if (cartItems.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Your shopping bag is empty.");
        }

        boolean requireOtp = request.requireOtp() == null || Boolean.TRUE.equals(request.requireOtp());

        CustomerOrder order = new CustomerOrder();
        order.setUser(user);
        order.setOrderNumber("GLW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStatus(requireOtp ? "PENDING_OTP" : "CONFIRMED");
        order.setPaymentStatus(requireOtp ? "PENDING" : "PAID");

        if (request.addressId() != null) {
            Address savedAddress = addressService.getOwnedAddress(userId, request.addressId());
            order.setShippingAddress(addressService.formatFullAddress(savedAddress));
            order.setDeliveryRecipientName(savedAddress.getFullName());
            order.setDeliveryPhone(savedAddress.getCountryCode() + savedAddress.getMobileNumber());
            order.setDeliveryPinCode(savedAddress.getPinCode());
            order.setDeliveryAddressType(savedAddress.getAddressType());
            order.setDeliveryLatitude(savedAddress.getLatitude());
            order.setDeliveryLongitude(savedAddress.getLongitude());
        } else if (request.shippingAddress() != null && request.shippingAddress().trim().length() >= 5) {
            order.setShippingAddress(request.shippingAddress().trim());
            order.setDeliveryRecipientName(user.getFullName());
            order.setDeliveryPhone(user.getPhone());
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a saved delivery address or enter a complete shipping address.");
        }

        int subtotal = 0;
        int originalTotal = 0;

        for (CartItem ci : cartItems) {
            Product product = ci.getProduct();
            int qty = ci.getQuantity();
            if (product.getStockQuantity() != null && product.getStockQuantity() < qty) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock for " + product.getName() + " (available: " + product.getStockQuantity() + ")"
                );
            }

            int price = product.getPrice();
            int origPrice = product.getOriginalPrice() != null ? product.getOriginalPrice() : price;

            subtotal += price * qty;
            originalTotal += origPrice * qty;

            order.addItem(new OrderItem(
                product.getId(),
                product.getName(),
                product.getBrand(),
                price,
                qty
            ));

            if (product.getStockQuantity() != null) {
                product.setStockQuantity(Math.max(0, product.getStockQuantity() - qty));
                productRepository.save(product);
            }
        }

        int couponDiscount = 0;
        String appliedCouponCode = null;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            CouponValidationResponse couponCheck = couponService.validateForSubtotal(request.couponCode(), subtotal);
            couponDiscount = couponCheck.discountAmount();
            appliedCouponCode = couponCheck.code();
        }

        int netSubtotal = Math.max(0, subtotal - couponDiscount);
        int deliveryCharge = netSubtotal >= FREE_DELIVERY_THRESHOLD ? 0 : STANDARD_DELIVERY_CHARGE;
        int savings = Math.max(0, originalTotal - subtotal) + couponDiscount;

        order.setSubtotalAmount(subtotal);
        order.setCouponCode(appliedCouponCode);
        order.setCouponDiscountAmount(couponDiscount);
        order.setDeliveryCharge(deliveryCharge);
        order.setTotalAmount(netSubtotal + deliveryCharge);
        order.setSavingsAmount(savings);
        order.addStatusHistory(
            order.getStatus(),
            requireOtp ? "Order created; awaiting email OTP confirmation." : "Order confirmed.",
            user.getEmail()
        );

        CustomerOrder saved = orderRepository.save(order);
        cartItemRepository.deleteByUserId(userId);

        if (requireOtp) {
            String otp = otpService.issueOtp(
                user.getEmail(),
                OtpService.PURPOSE_ORDER_CONFIRMATION,
                saved.getOrderNumber(),
                false
            );
            String html = emailTemplateService.buildOrderOtpEmail(
                user.getFullName(),
                saved.getOrderNumber(),
                otp,
                saved.getTotalAmount(),
                otpService.getExpirationMinutes()
            );
            emailService.sendHtmlEmail(
                user.getEmail(),
                "Confirm your Glow Beauty order #" + saved.getOrderNumber() + " (OTP)",
                html
            );
        } else {
            orderNotificationService.notifyOrderStatusChanged(saved);
        }

        return toResponse(saved);
    }

    @Transactional
    public OrderResponse verifyOrderOtp(Long userId, Long orderId, String otpCode) {
        User user = authService.getUserEntity(userId);
        CustomerOrder order = orderRepository.findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));

        if (!"PENDING_OTP".equalsIgnoreCase(order.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This order is already verified (" + order.getStatus() + ").");
        }

        otpService.verifyOtp(
            user.getEmail(),
            OtpService.PURPOSE_ORDER_CONFIRMATION,
            order.getOrderNumber(),
            otpCode
        );

        order.setStatus("CONFIRMED");
        order.setPaymentStatus("PAID");
        order.addStatusHistory("CONFIRMED", "Customer verified order via email OTP.", user.getEmail());
        CustomerOrder saved = orderRepository.save(order);

        orderNotificationService.notifyOrderStatusChanged(saved);
        return toResponse(saved);
    }

    @Transactional
    public OtpStatusResponse resendOrderOtp(Long userId, Long orderId) {
        User user = authService.getUserEntity(userId);
        CustomerOrder order = orderRepository.findByIdAndUserId(orderId, userId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found."));

        if (!"PENDING_OTP".equalsIgnoreCase(order.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Order is already verified.");
        }

        String otp = otpService.issueOtp(
            user.getEmail(),
            OtpService.PURPOSE_ORDER_CONFIRMATION,
            order.getOrderNumber(),
            true
        );
        String html = emailTemplateService.buildOrderOtpEmail(
            user.getFullName(),
            order.getOrderNumber(),
            otp,
            order.getTotalAmount(),
            otpService.getExpirationMinutes()
        );
        boolean sent = emailService.sendHtmlEmail(
            user.getEmail(),
            "Order Confirmation OTP #" + order.getOrderNumber(),
            html
        );

        String msg = sent
            ? "A new order confirmation OTP has been sent to " + user.getEmail() + "."
            : "New order OTP generated. Configure SMTP in .env to send emails.";
        return new OtpStatusResponse(true, user.getEmail(), otpService.getResendCooldownSeconds(), msg);
    }

    public List<OrderResponse> getOrdersForUser(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public CustomerOrder applyStatusTransition(
        CustomerOrder order,
        String nextStatus,
        String paymentStatus,
        String trackingNumber,
        String courierName,
        String note,
        String actorEmail
    ) {
        String normalizedNext = nextStatus.trim().toUpperCase();
        String previousStatus = order.getStatus() == null ? "" : order.getStatus().toUpperCase();

        if (paymentStatus != null && !paymentStatus.isBlank()) {
            order.setPaymentStatus(paymentStatus.trim().toUpperCase());
        }
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            order.setTrackingNumber(trackingNumber.trim());
        }
        if (courierName != null && !courierName.isBlank()) {
            order.setCourierName(courierName.trim());
        }

        boolean statusChanged = !normalizedNext.equals(previousStatus);
        if (statusChanged) {
            order.setStatus(normalizedNext);
            if ("DELIVERED".equals(normalizedNext) && order.getDeliveredAt() == null) {
                order.setDeliveredAt(Instant.now());
            }
            if ("RETURNED".equals(normalizedNext) || "CANCELLED".equals(normalizedNext)) {
                if ("PAID".equalsIgnoreCase(order.getPaymentStatus())) {
                    order.setPaymentStatus("REFUNDED");
                }
            }
            String historyNote = (note != null && !note.isBlank())
                ? note.trim()
                : "Order status updated from " + previousStatus + " to " + normalizedNext + ".";
            order.addStatusHistory(normalizedNext, historyNote, actorEmail);
        }

        CustomerOrder saved = orderRepository.save(order);
        if (statusChanged) {
            orderNotificationService.notifyOrderStatusChanged(saved);
        }
        return saved;
    }

    public OrderResponse toResponse(CustomerOrder order) {
        List<OrderItemDto> items = order.getItems().stream()
            .map(oi -> new OrderItemDto(
                oi.getProductId(),
                oi.getProductName(),
                oi.getProductBrand(),
                oi.getUnitPrice(),
                oi.getQuantity()
            ))
            .toList();

        List<OrderStatusHistoryDto> history = order.getStatusHistory().stream()
            .map(h -> new OrderStatusHistoryDto(
                h.getStatus(),
                h.getNote(),
                h.getChangedBy(),
                h.getCreatedAt()
            ))
            .toList();

        return new OrderResponse(
            order.getId(),
            order.getOrderNumber(),
            order.getSubtotalAmount(),
            order.getDeliveryCharge(),
            order.getCouponDiscountAmount(),
            order.getCouponCode(),
            order.getTotalAmount(),
            order.getSavingsAmount(),
            order.getStatus(),
            order.getPaymentStatus(),
            order.getTrackingNumber(),
            order.getCourierName(),
            order.getDeliveredAt(),
            order.getShippingAddress(),
            order.getDeliveryRecipientName(),
            order.getDeliveryPhone(),
            order.getDeliveryPinCode(),
            order.getDeliveryAddressType(),
            order.getDeliveryLatitude(),
            order.getDeliveryLongitude(),
            order.getCreatedAt(),
            "PENDING_OTP".equalsIgnoreCase(order.getStatus()),
            items,
            buildTrackingSteps(order.getStatus()),
            history
        );
    }

    private List<TrackingStepDto> buildTrackingSteps(String status) {
        String s = status == null ? "CONFIRMED" : status.toUpperCase();
        int stage = switch (s) {
            case "PENDING_OTP" -> 0;
            case "PACKED" -> 2;
            case "SHIPPED" -> 3;
            case "OUT_FOR_DELIVERY" -> 4;
            case "DELIVERED" -> 5;
            case "CANCELLED", "RETURN_REQUESTED", "RETURNED" -> 0;
            default -> 1;
        };

        return List.of(
            new TrackingStepDto("CONFIRMED", "Order Confirmed", stage >= 1, stage == 1),
            new TrackingStepDto("PACKED", "Packed at Warehouse", stage >= 2, stage == 2),
            new TrackingStepDto("SHIPPED", "Shipped", stage >= 3, stage == 3),
            new TrackingStepDto("OUT_FOR_DELIVERY", "Out for Delivery", stage >= 4, stage == 4),
            new TrackingStepDto("DELIVERED", "Delivered", stage >= 5, stage == 5)
        );
    }
}
