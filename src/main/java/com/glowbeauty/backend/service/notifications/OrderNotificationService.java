package com.glowbeauty.backend.service.notifications;

import com.glowbeauty.backend.entity.CustomerOrder;
import com.glowbeauty.backend.entity.User;
import com.glowbeauty.backend.service.email.EmailService;
import com.glowbeauty.backend.service.email.EmailTemplateService;
import org.springframework.stereotype.Service;

/**
 * Coordinates lifecycle email notifications whenever an order status transitions.
 */
@Service
public class OrderNotificationService {

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;

    public OrderNotificationService(
        EmailService emailService,
        EmailTemplateService emailTemplateService
    ) {
        this.emailService = emailService;
        this.emailTemplateService = emailTemplateService;
    }

    public void notifyOrderStatusChanged(CustomerOrder order) {
        User customer = order.getUser();
        if (customer == null || customer.getEmail() == null) return;

        String status = order.getStatus() == null ? "" : order.getStatus().toUpperCase();
        String subject;
        String html;

        switch (status) {
            case "CONFIRMED" -> {
                subject = "Order Confirmed #" + order.getOrderNumber() + " - Glow Beauty Store";
                html = emailTemplateService.buildOrderConfirmationEmail(order, customer.getFullName());
            }
            case "SHIPPED" -> {
                subject = "Order Shipped #" + order.getOrderNumber() + " - Glow Beauty Store";
                html = emailTemplateService.buildOrderShippedEmail(order, customer.getFullName());
            }
            case "OUT_FOR_DELIVERY" -> {
                subject = "Out for Delivery #" + order.getOrderNumber() + " - Glow Beauty Store";
                html = emailTemplateService.buildOutForDeliveryEmail(order, customer.getFullName());
            }
            case "DELIVERED" -> {
                subject = "Order Delivered #" + order.getOrderNumber() + " - Glow Beauty Store";
                html = emailTemplateService.buildOrderDeliveredEmail(order, customer.getFullName());
            }
            default -> {
                return;
            }
        }

        emailService.sendHtmlEmail(customer.getEmail(), subject, html);
    }
}
