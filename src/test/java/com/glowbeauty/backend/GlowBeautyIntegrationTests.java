package com.glowbeauty.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.glowbeauty.backend.service.email.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GlowBeautyIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EmailService emailService;

    @BeforeEach
    void setupMailMock() {
        reset(emailService);
        when(emailService.isSmtpConfigured()).thenReturn(true);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);
    }

    @Test
    void healthAllSevenCategoriesAndCouponsWork() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/categories"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(7)));

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(15))));

        mockMvc.perform(get("/api/products").param("category", "beauty-tools"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/products").param("category", "personal-care"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/coupons/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"GLOW20\",\"subtotal\":1000}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valid").value(true))
            .andExpect(jsonPath("$.discountAmount").value(200));
    }

    @Test
    void registrationOtpLoginForgotResetAndAdminSecurityWork() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Priya Sharma",
                      "email": "priya@glowtest.com",
                      "phone": "9876543210",
                      "password": "secret123",
                      "confirmPassword": "different123"
                    }
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Priya Sharma",
                      "email": "priya@glowtest.com",
                      "phone": "9876543210",
                      "password": "secret123",
                      "confirmPassword": "secret123"
                    }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.requiresVerification").value(true));

        ArgumentCaptor<String> htmlCap = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendHtmlEmail(eq("priya@glowtest.com"), anyString(), htmlCap.capture());
        String regOtp = extractOtpFromHtml(htmlCap.getValue());

        // Email + Password login must work directly without forcing OTP verification first
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\",\"password\":\"secret123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())));

        mockMvc.perform(post("/api/auth/resend-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\"}"))
            .andExpect(status().isTooManyRequests());

        mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\",\"otp\":\"000000\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message", containsString("attempt(s) remaining")));

        MvcResult verifyRes = mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\",\"otp\":\"" + regOtp + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andReturn();
        String customerToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/overview")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/analytics")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\",\"password\":\"secret123\"}"))
            .andExpect(status().isForbidden());

        reset(emailService);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\"}"))
            .andExpect(status().isOk());

        ArgumentCaptor<String> resetHtmlCap = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendHtmlEmail(eq("priya@glowtest.com"), anyString(), resetHtmlCap.capture());
        String resetToken = extractResetTokenFromHtml(resetHtmlCap.getValue());

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"newpass123\",\"confirmPassword\":\"newpass123\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"another123\",\"confirmPassword\":\"another123\"}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"priya@glowtest.com\",\"password\":\"newpass123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.fullName").value("Priya Sharma"));
    }

    @Test
    void adminDashboardAnalyticsCouponsInventoryReviewsAndOrderFlowWork() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Aarti Verma",
                      "email": "aarti@glowtest.com",
                      "phone": "9123456789",
                      "password": "secret123",
                      "confirmPassword": "secret123"
                    }
                    """))
            .andExpect(status().isCreated());

        ArgumentCaptor<String> otpHtmlCap = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendHtmlEmail(eq("aarti@glowtest.com"), anyString(), otpHtmlCap.capture());
        String userOtp = extractOtpFromHtml(otpHtmlCap.getValue());

        MvcResult verifyRes = mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"aarti@glowtest.com\",\"otp\":\"" + userOtp + "\"}"))
            .andExpect(status().isOk())
            .andReturn();
        String userToken = objectMapper.readTree(verifyRes.getResponse().getContentAsString()).get("token").asText();

        MvcResult addrRes = mockMvc.perform(post("/api/addresses")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Aarti Verma",
                      "mobileNumber": "9123456789",
                      "pinCode": "560001",
                      "houseNumber": "Suite 12",
                      "streetArea": "MG Road",
                      "city": "Bengaluru",
                      "district": "Bengaluru Urban",
                      "state": "Karnataka",
                      "addressType": "HOME",
                      "defaultAddress": true,
                      "latitude": 12.9716,
                      "longitude": 77.5946
                    }
                    """))
            .andExpect(status().isCreated())
            .andReturn();
        long addrId = objectMapper.readTree(addrRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/cart/items")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\"prod-1\",\"quantity\":1}"))
            .andExpect(status().isOk());

        // Checkout with GLOW20 coupon (1850 -> 20% = 370 discount -> total 1480)
        reset(emailService);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        MvcResult orderRes = mockMvc.perform(post("/api/orders/checkout")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"addressId\":" + addrId + ",\"requireOtp\":true,\"couponCode\":\"GLOW20\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING_OTP"))
            .andExpect(jsonPath("$.couponDiscountAmount").value(370))
            .andExpect(jsonPath("$.totalAmount").value(1480))
            .andReturn();
        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();

        ArgumentCaptor<String> orderOtpCap = ArgumentCaptor.forClass(String.class);
        verify(emailService, times(1)).sendHtmlEmail(eq("aarti@glowtest.com"), anyString(), orderOtpCap.capture());
        String orderOtp = extractOtpFromHtml(orderOtpCap.getValue());

        reset(emailService);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(post("/api/orders/" + orderId + "/verify-otp")
                .header("Authorization", "Bearer " + userToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"otp\":\"" + orderOtp + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        verify(emailService, times(1)).sendHtmlEmail(eq("aarti@glowtest.com"), contains("Order Confirmed"), anyString());

        // Admin Login
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@glowtest.com\",\"password\":\"AdminPass@123\"}"))
            .andExpect(status().isOk())
            .andReturn();
        String adminToken = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString()).get("token").asText();

        // Admin Analytics, Categories, Inventory, Coupons, Reviews, Settings
        mockMvc.perform(get("/api/admin/analytics")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.monthlySales", hasSize(6)))
            .andExpect(jsonPath("$.weeklyOrders", hasSize(7)))
            .andExpect(jsonPath("$.bestSellingProducts", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(patch("/api/admin/products/prod-1/stock")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockQuantity\":99}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stockQuantity").value(99));

        mockMvc.perform(get("/api/admin/coupons")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(get("/api/admin/settings")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.storeName").value("Glow Beauty Store"));

        MockMultipartFile imgFile = new MockMultipartFile("file", "lipstick.png", "image/png", new byte[]{1, 2, 3, 4});
        mockMvc.perform(multipart("/api/admin/products/upload-image")
                .file(imgFile)
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk());

        // Deduplicated status transition emails
        reset(emailService);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SHIPPED\",\"trackingNumber\":\"TRK998877\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SHIPPED\",\"trackingNumber\":\"TRK998877\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"OUT_FOR_DELIVERY\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"DELIVERED\"}"))
            .andExpect(status().isOk());

        verify(emailService, times(3)).sendHtmlEmail(eq("aarti@glowtest.com"), anyString(), anyString());
    }

    @Test
    void adminLoginValidatesCredentialsAndAuthorizesAllAdminEndpoints() throws Exception {
        // Wrong password must return 401 with exact message
        mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@glowtest.com\",\"password\":\"WrongPassword123\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid administrator credentials."));

        // Unknown email must return 401
        mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"unknown-admin@glowtest.com\",\"password\":\"AdminPass@123\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Invalid administrator credentials."));

        // Case-insensitive admin email with valid password succeeds
        MvcResult loginRes = mockMvc.perform(post("/api/auth/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ADMIN@glowtest.com\",\"password\":\"AdminPass@123\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andExpect(jsonPath("$.user.role").value("ADMIN"))
            .andReturn();

        String adminToken = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("token").asText();

        for (String endpoint : List.of(
            "/api/auth/me",
            "/api/admin/overview",
            "/api/admin/analytics",
            "/api/admin/users",
            "/api/admin/categories",
            "/api/admin/orders",
            "/api/admin/reviews",
            "/api/admin/coupons",
            "/api/admin/settings"
        )) {
            mockMvc.perform(get(endpoint).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        }
    }

    @Test
    void separateEmailOtpLoginWorksWithoutBreakingPasswordLogin() throws Exception {
        // Register and verify customer account first
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "fullName": "Neha Kapoor",
                      "email": "neha@glowtest.com",
                      "phone": "9812345670",
                      "password": "pass1234",
                      "confirmPassword": "pass1234"
                    }
                    """))
            .andExpect(status().isCreated());

        ArgumentCaptor<String> regCap = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendHtmlEmail(eq("neha@glowtest.com"), anyString(), regCap.capture());
        String regOtp = extractOtpFromHtml(regCap.getValue());

        mockMvc.perform(post("/api/auth/verify-otp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"neha@glowtest.com\",\"otp\":\"" + regOtp + "\"}"))
            .andExpect(status().isOk());

        // 1. Unknown email OTP login request -> 404
        mockMvc.perform(post("/api/auth/login-otp/request")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nobody@glowtest.com\"}"))
            .andExpect(status().isNotFound());

        // 2. Admin account cannot bypass password via customer OTP login -> 403
        mockMvc.perform(post("/api/auth/login-otp/request")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@glowtest.com\"}"))
            .andExpect(status().isForbidden());

        // 3. Valid customer OTP login request -> sends 6-digit OTP
        reset(emailService);
        when(emailService.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        mockMvc.perform(post("/api/auth/login-otp/request")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"neha@glowtest.com\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("neha@glowtest.com"));

        ArgumentCaptor<String> loginOtpCap = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendHtmlEmail(eq("neha@glowtest.com"), anyString(), loginOtpCap.capture());
        String loginOtp = extractOtpFromHtml(loginOtpCap.getValue());

        // 4. Verify login OTP issues valid customer JWT
        MvcResult otpLoginRes = mockMvc.perform(post("/api/auth/login-otp/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"neha@glowtest.com\",\"otp\":\"" + loginOtp + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andExpect(jsonPath("$.user.email").value("neha@glowtest.com"))
            .andReturn();

        String token = objectMapper.readTree(otpLoginRes.getResponse().getContentAsString()).get("token").asText();
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("neha@glowtest.com"));

        // 5. Password login still works independently
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"neha@glowtest.com\",\"password\":\"pass1234\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())));
    }

    private String extractOtpFromHtml(String html) {
        Matcher m = Pattern.compile(">(\\d{6})<").matcher(html);
        assertTrue(m.find(), "Expected 6-digit OTP in email HTML");
        return m.group(1);
    }

    private String extractResetTokenFromHtml(String html) {
        Matcher m = Pattern.compile("resetToken=([A-Za-z0-9_-]+)").matcher(html);
        assertTrue(m.find(), "Expected resetToken link in email HTML");
        return m.group(1);
    }
}
