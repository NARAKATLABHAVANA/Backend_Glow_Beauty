package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.AdminDtos.CouponValidationResponse;
import com.glowbeauty.backend.entity.Coupon;
import com.glowbeauty.backend.service.CouponService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping("/active")
    public List<Coupon> listActiveCoupons() {
        return couponService.listActiveCoupons();
    }

    @PostMapping("/validate")
    public CouponValidationResponse validateCoupon(@RequestBody Map<String, Object> body) {
        String code = body.get("code") == null ? "" : String.valueOf(body.get("code"));
        int subtotal = 0;
        if (body.get("subtotal") instanceof Number num) {
            subtotal = num.intValue();
        }
        return couponService.validateForSubtotal(code, subtotal);
    }
}
