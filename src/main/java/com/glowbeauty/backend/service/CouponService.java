package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AdminDtos.*;
import com.glowbeauty.backend.entity.Coupon;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.CouponRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Handles promotional coupon validation during checkout and Admin coupon CRUD.
 */
@Service
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    public List<Coupon> listAllCoupons() {
        return couponRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Coupon> listActiveCoupons() {
        LocalDate today = LocalDate.now();
        return couponRepository.findAllByOrderByCreatedAtDesc().stream()
            .filter(c -> c.isActive() && (c.getExpiryDate() == null || !c.getExpiryDate().isBefore(today)))
            .toList();
    }

    public CouponValidationResponse validateForSubtotal(String rawCode, int subtotal) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a coupon code.");
        }
        String code = rawCode.trim().toUpperCase();
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Invalid coupon code: " + code));

        if (!coupon.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Coupon " + code + " is currently inactive.");
        }

        if (coupon.getExpiryDate() != null && coupon.getExpiryDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Coupon " + code + " has expired.");
        }

        if (subtotal < coupon.getMinOrderAmount()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Minimum bag subtotal of ₹" + coupon.getMinOrderAmount() + " required to use " + code + "."
            );
        }

        int rawDiscount = (int) Math.round((subtotal * coupon.getDiscountPercent()) / 100.0);
        int appliedDiscount = Math.min(rawDiscount, coupon.getMaxDiscountAmount());
        appliedDiscount = Math.min(appliedDiscount, subtotal);

        return new CouponValidationResponse(
            true,
            coupon.getCode(),
            coupon.getDiscountPercent(),
            appliedDiscount,
            "Coupon " + coupon.getCode() + " applied! Saved ₹" + appliedDiscount + "."
        );
    }

    @Transactional
    public Coupon createCoupon(CouponRequest req) {
        String code = req.code().trim().toUpperCase();
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Coupon code " + code + " already exists.");
        }
        return couponRepository.save(new Coupon(
            code,
            req.discountPercent(),
            req.minOrderAmount(),
            req.maxDiscountAmount(),
            req.active(),
            req.expiryDate()
        ));
    }

    @Transactional
    public Coupon updateCoupon(Long id, CouponRequest req) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Coupon not found."));
        String code = req.code().trim().toUpperCase();
        coupon.setCode(code);
        coupon.setDiscountPercent(req.discountPercent());
        coupon.setMinOrderAmount(req.minOrderAmount());
        coupon.setMaxDiscountAmount(req.maxDiscountAmount());
        coupon.setActive(req.active());
        coupon.setExpiryDate(req.expiryDate());
        return couponRepository.save(coupon);
    }

    @Transactional
    public void deleteCoupon(Long id) {
        if (!couponRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Coupon not found.");
        }
        couponRepository.deleteById(id);
    }
}
