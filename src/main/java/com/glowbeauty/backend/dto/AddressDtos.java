package com.glowbeauty.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Request and response DTOs for Indian delivery address CRUD operations.
 */
public final class AddressDtos {

    private AddressDtos() {}

    public record SaveAddressRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Mobile number is required")
        @Pattern(
            regexp = "^[6-9][0-9]{9}$",
            message = "Enter a valid 10-digit Indian mobile number (starting with 6-9)"
        )
        String mobileNumber,

        @NotBlank(message = "PIN code is required")
        @Pattern(
            regexp = "^[1-9][0-9]{5}$",
            message = "PIN code must be exactly 6 numeric digits"
        )
        String pinCode,

        @NotBlank(message = "House / Flat / Building number is required")
        @Size(max = 150, message = "House / Building number cannot exceed 150 characters")
        String houseNumber,

        @NotBlank(message = "Street / Area / Locality is required")
        @Size(max = 220, message = "Street / Area cannot exceed 220 characters")
        String streetArea,

        @Size(max = 150, message = "Post office name cannot exceed 150 characters")
        String postOffice,

        @Size(max = 180, message = "Landmark cannot exceed 180 characters")
        String landmark,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City cannot exceed 100 characters")
        String city,

        @NotBlank(message = "District is required")
        @Size(max = 100, message = "District cannot exceed 100 characters")
        String district,

        @NotBlank(message = "State is required")
        @Size(max = 100, message = "State cannot exceed 100 characters")
        String state,

        @NotBlank(message = "Address type is required")
        @Pattern(regexp = "^(HOME|WORK|OTHER)$", message = "Address type must be HOME, WORK, or OTHER")
        String addressType,

        boolean defaultAddress,

        @DecimalMin(value = "-90.0", message = "Invalid latitude")
        @DecimalMax(value = "90.0", message = "Invalid latitude")
        Double latitude,

        @DecimalMin(value = "-180.0", message = "Invalid longitude")
        @DecimalMax(value = "180.0", message = "Invalid longitude")
        Double longitude,

        @Size(max = 350, message = "Map display name cannot exceed 350 characters")
        String mapDisplayName
    ) {}

    public record AddressResponse(
        Long id,
        String fullName,
        String countryCode,
        String mobileNumber,
        String pinCode,
        String houseNumber,
        String streetArea,
        String postOffice,
        String landmark,
        String city,
        String district,
        String state,
        String addressType,
        boolean defaultAddress,
        Double latitude,
        Double longitude,
        String mapDisplayName,
        Instant createdAt,
        Instant updatedAt
    ) {}
}
