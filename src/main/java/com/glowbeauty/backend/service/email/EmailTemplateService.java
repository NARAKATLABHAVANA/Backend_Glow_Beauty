package com.glowbeauty.backend.service.email;

import com.glowbeauty.backend.entity.CustomerOrder;
import com.glowbeauty.backend.entity.OrderItem;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Generates responsive, beauty-themed HTML email templates matching
 * the Glow Beauty Store Rose Pink (#E83A73), Soft Pink (#FFF0F5),
 * and Warm Beige (#FDFAF7) palette.
 */
@Service
public class EmailTemplateService {

    private static final DateTimeFormatter DATE_FORMATTER =
        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z").withZone(ZoneId.of("Asia/Kolkata"));

    public String buildAccountVerificationOtpEmail(String fullName, String otpCode, int expiryMinutes) {
        String body = """
            <h2 style="margin:0 0 12px;color:#1f1d1d;font-size:22px;">Verify Your Glow Beauty Account</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Welcome to Glow Beauty Store! Enter the One-Time Password (OTP) below to verify your email address and activate your account:
            </p>
            <div style="margin:24px 0;padding:18px;background:#FFF0F5;border:2px dashed #E83A73;border-radius:12px;text-align:center;">
              <div style="font-size:12px;text-transform:uppercase;letter-spacing:1.5px;color:#E83A73;font-weight:700;margin-bottom:6px;">
                Account Verification OTP
              </div>
              <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#1f1d1d;">%s</div>
            </div>
            <p style="margin:0;color:#6b6664;font-size:13px;">
              This OTP expires in <strong>%d minutes</strong>. Do not share this code with anyone.
            </p>
            """.formatted(escape(fullName), escape(otpCode), expiryMinutes);

        return wrapInLayout("Verify Your Email - Glow Beauty Store", body);
    }

    public String buildOrderOtpEmail(String fullName, String orderNumber, String otpCode, int totalAmount, int expiryMinutes) {
        String body = """
            <h2 style="margin:0 0 12px;color:#1f1d1d;font-size:22px;">Confirm Your Glow Beauty Order</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Please verify your order <strong>#%s</strong> (Total Payable: <strong>&#8377;%d</strong>) using the confirmation OTP below:
            </p>
            <div style="margin:24px 0;padding:18px;background:#FFF0F5;border:2px dashed #E83A73;border-radius:12px;text-align:center;">
              <div style="font-size:12px;text-transform:uppercase;letter-spacing:1.5px;color:#E83A73;font-weight:700;margin-bottom:6px;">
                Order Confirmation OTP
              </div>
              <div style="font-size:32px;letter-spacing:8px;font-weight:800;color:#1f1d1d;">%s</div>
            </div>
            <p style="margin:0;color:#6b6664;font-size:13px;">
              This OTP expires in <strong>%d minutes</strong>. If you did not place this order, ignore this email.
            </p>
            """.formatted(escape(fullName), escape(orderNumber), totalAmount, escape(otpCode), expiryMinutes);

        return wrapInLayout("Order Verification OTP - Glow Beauty Store", body);
    }

    public String buildPasswordResetEmail(String fullName, String resetLink, int expiryMinutes) {
        String body = """
            <h2 style="margin:0 0 12px;color:#1f1d1d;font-size:22px;">Reset Your Password</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              We received a request to reset your Glow Beauty Store password. Click the button below to choose a new password:
            </p>
            <div style="margin:26px 0;text-align:center;">
              <a href="%s" style="display:inline-block;padding:14px 30px;background:#E83A73;color:#ffffff;text-decoration:none;font-weight:700;border-radius:50px;font-size:15px;">
                Reset My Password
              </a>
            </div>
            <p style="margin:0 0 10px;color:#6b6664;font-size:13px;line-height:1.5;">
              This secure link is valid for <strong>%d minutes</strong> and can only be used once.
            </p>
            <p style="margin:0;color:#8c8481;font-size:12px;word-break:break-all;">
              If the button does not work, copy this URL into your browser:<br>%s
            </p>
            """.formatted(escape(fullName), escape(resetLink), expiryMinutes, escape(resetLink));

        return wrapInLayout("Password Reset - Glow Beauty Store", body);
    }

    public String buildOrderConfirmationEmail(CustomerOrder order, String customerName) {
        String body = """
            <h2 style="margin:0 0 10px;color:#1f1d1d;font-size:22px;">Order Confirmed!</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Thank you for shopping with Glow Beauty Store! Your order <strong>#%s</strong> has been confirmed and is being prepared.
            </p>
            %s
            <div style="margin-top:18px;padding:14px;background:#FDFAF7;border:1px solid #ebdcd0;border-radius:10px;font-size:13px;color:#575053;">
              <strong>Delivery Address:</strong><br>
              %s (%s)<br>
              %s
            </div>
            """.formatted(
            escape(customerName),
            escape(order.getOrderNumber()),
            buildOrderItemsTable(order),
            escape(order.getDeliveryRecipientName()),
            escape(order.getDeliveryPhone()),
            escape(order.getShippingAddress())
        );

        return wrapInLayout("Order Confirmed #" + order.getOrderNumber(), body);
    }

    public String buildOrderShippedEmail(CustomerOrder order, String customerName) {
        String trackingInfo = (order.getTrackingNumber() != null && !order.getTrackingNumber().isBlank())
            ? escape(order.getTrackingNumber())
            : "Assigned via Express Partner";
        String courierInfo = (order.getCourierName() != null && !order.getCourierName().isBlank())
            ? escape(order.getCourierName())
            : "Glow Express Logistics";

        String body = """
            <h2 style="margin:0 0 10px;color:#1f1d1d;font-size:22px;">Your Order Has Shipped!</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Great news! Your Glow Beauty order <strong>#%s</strong> is on its way.
            </p>
            <div style="margin:18px 0;padding:16px;background:#FFF0F5;border-left:4px solid #E83A73;border-radius:8px;font-size:14px;color:#1f1d1d;">
              <div><strong>Order ID:</strong> #%s</div>
              <div><strong>Courier Partner:</strong> %s</div>
              <div><strong>Tracking ID:</strong> %s</div>
            </div>
            %s
            """.formatted(
            escape(customerName),
            escape(order.getOrderNumber()),
            escape(order.getOrderNumber()),
            courierInfo,
            trackingInfo,
            buildOrderItemsTable(order)
        );

        return wrapInLayout("Order Shipped #" + order.getOrderNumber(), body);
    }

    public String buildOutForDeliveryEmail(CustomerOrder order, String customerName) {
        String body = """
            <h2 style="margin:0 0 10px;color:#1f1d1d;font-size:22px;">Out for Delivery Today!</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Your Glow Beauty package <strong>#%s</strong> is out for delivery and will reach your doorstep shortly.
            </p>
            <div style="margin:16px 0;padding:14px;background:#FFE3EC;border-radius:10px;font-size:14px;color:#1f1d1d;">
              <strong>Delivering To:</strong> %s (%s)<br>
              %s
            </div>
            %s
            """.formatted(
            escape(customerName),
            escape(order.getOrderNumber()),
            escape(order.getDeliveryRecipientName()),
            escape(order.getDeliveryPhone()),
            escape(order.getShippingAddress()),
            buildOrderItemsTable(order)
        );

        return wrapInLayout("Out for Delivery #" + order.getOrderNumber(), body);
    }

    public String buildOrderDeliveredEmail(CustomerOrder order, String customerName) {
        String deliveredWhen = order.getDeliveredAt() != null
            ? DATE_FORMATTER.format(order.getDeliveredAt())
            : DATE_FORMATTER.format(java.time.Instant.now());

        String body = """
            <h2 style="margin:0 0 10px;color:#1f1d1d;font-size:22px;">Your Order Has Been Delivered!</h2>
            <p style="margin:0 0 16px;color:#575053;font-size:15px;line-height:1.6;">
              Hi <strong>%s</strong>,<br>
              Your Glow Beauty order <strong>#%s</strong> was successfully delivered on <strong>%s</strong>. We hope you love your beauty picks!
            </p>
            %s
            """.formatted(
            escape(customerName),
            escape(order.getOrderNumber()),
            escape(deliveredWhen),
            buildOrderItemsTable(order)
        );

        return wrapInLayout("Order Delivered #" + order.getOrderNumber(), body);
    }

    private String buildOrderItemsTable(CustomerOrder order) {
        StringBuilder rows = new StringBuilder();
        for (OrderItem item : order.getItems()) {
            rows.append("""
                <tr>
                  <td style="padding:10px 8px;border-bottom:1px solid #ebdcd0;font-size:13px;color:#1f1d1d;">
                    <strong>%s</strong><br><span style="color:#6b6664;">%s</span>
                  </td>
                  <td style="padding:10px 8px;border-bottom:1px solid #ebdcd0;font-size:13px;text-align:center;">%d</td>
                  <td style="padding:10px 8px;border-bottom:1px solid #ebdcd0;font-size:13px;text-align:right;font-weight:600;">&#8377;%d</td>
                </tr>
                """.formatted(
                escape(item.getProductName()),
                escape(item.getProductBrand()),
                item.getQuantity(),
                item.getUnitPrice() * item.getQuantity()
            ));
        }

        String couponRow = order.getCouponDiscountAmount() != null && order.getCouponDiscountAmount() > 0
            ? """
              <tr>
                <td colspan="2" style="padding:6px 8px;text-align:right;font-size:13px;color:#10b981;">Coupon (%s)</td>
                <td style="padding:6px 8px;text-align:right;font-size:13px;color:#10b981;font-weight:600;">-&#8377;%d</td>
              </tr>
              """.formatted(escape(order.getCouponCode()), order.getCouponDiscountAmount())
            : "";

        return """
            <table width="100%%" cellpadding="0" cellspacing="0" style="border-collapse:collapse;margin-top:12px;">
              <thead>
                <tr style="background:#FFF0F5;">
                  <th style="padding:10px 8px;text-align:left;font-size:12px;color:#E83A73;text-transform:uppercase;">Product</th>
                  <th style="padding:10px 8px;text-align:center;font-size:12px;color:#E83A73;text-transform:uppercase;">Qty</th>
                  <th style="padding:10px 8px;text-align:right;font-size:12px;color:#E83A73;text-transform:uppercase;">Amount</th>
                </tr>
              </thead>
              <tbody>%s</tbody>
              <tfoot>
                %s
                <tr>
                  <td colspan="2" style="padding:10px 8px;text-align:right;font-size:13px;color:#6b6664;">Delivery</td>
                  <td style="padding:10px 8px;text-align:right;font-size:13px;font-weight:600;">%s</td>
                </tr>
                <tr>
                  <td colspan="2" style="padding:10px 8px;text-align:right;font-size:15px;font-weight:700;color:#1f1d1d;">Total Amount</td>
                  <td style="padding:10px 8px;text-align:right;font-size:15px;font-weight:700;color:#E83A73;">&#8377;%d</td>
                </tr>
              </tfoot>
            </table>
            """.formatted(
            rows.toString(),
            couponRow,
            order.getDeliveryCharge() == 0 ? "FREE" : "&#8377;" + order.getDeliveryCharge(),
            order.getTotalAmount()
        );
    }

    private String wrapInLayout(String title, String contentHtml) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="UTF-8">
              <title>%s</title>
            </head>
            <body style="margin:0;padding:24px;background-color:#FDFAF7;font-family:'Segoe UI',Arial,sans-serif;">
              <table width="100%%" cellpadding="0" cellspacing="0" style="max-width:600px;margin:0 auto;background:#FFFFFF;border-radius:16px;overflow:hidden;border:1px solid #ebdcd0;">
                <tr>
                  <td style="background:linear-gradient(135deg,#E83A73 0%%,#ff6b9d 100%%);padding:24px;text-align:center;">
                    <div style="font-size:24px;font-weight:700;color:#FFFFFF;letter-spacing:0.5px;">&#10022; Glow Beauty Store</div>
                    <div style="font-size:12px;color:#FFE3EC;margin-top:4px;letter-spacing:1px;text-transform:uppercase;">Luxury Makeup &amp; Skincare Destination</div>
                  </td>
                </tr>
                <tr>
                  <td style="padding:28px 26px;">
                    %s
                  </td>
                </tr>
                <tr>
                  <td style="background:#FFF0F5;padding:16px 24px;text-align:center;font-size:12px;color:#6b6664;border-top:1px solid #FFE3EC;">
                    &copy; 2026 Glow Beauty Store. All rights reserved.
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(escape(title), contentHtml);
    }

    private String escape(String text) {
        if (text == null) return "";
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }
}
