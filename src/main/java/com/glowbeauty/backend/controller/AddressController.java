package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.AddressDtos.*;
import com.glowbeauty.backend.dto.ApiMessageResponse;
import com.glowbeauty.backend.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public List<AddressResponse> list(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return addressService.listAddresses(userId);
    }

    @PostMapping
    public ResponseEntity<AddressResponse> create(
        Authentication authentication,
        @Valid @RequestBody SaveAddressRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.createAddress(userId, request));
    }

    @PutMapping("/{id}")
    public AddressResponse update(
        Authentication authentication,
        @PathVariable Long id,
        @Valid @RequestBody SaveAddressRequest request
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return addressService.updateAddress(userId, id, request);
    }

    @PatchMapping("/{id}/default")
    public AddressResponse setDefault(
        Authentication authentication,
        @PathVariable Long id
    ) {
        Long userId = (Long) authentication.getPrincipal();
        return addressService.setDefaultAddress(userId, id);
    }

    @DeleteMapping("/{id}")
    public ApiMessageResponse delete(
        Authentication authentication,
        @PathVariable Long id
    ) {
        Long userId = (Long) authentication.getPrincipal();
        addressService.deleteAddress(userId, id);
        return new ApiMessageResponse(true, "Address deleted successfully.");
    }
}
