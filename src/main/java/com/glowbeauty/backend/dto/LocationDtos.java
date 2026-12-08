package com.glowbeauty.backend.dto;

import java.util.List;

/**
 * DTOs for Indian PIN code lookup and OpenStreetMap Nominatim geocoding.
 */
public final class LocationDtos {

    private LocationDtos() {}

    public record PostOfficeOption(
        String name,
        String branchType,
        String deliveryStatus,
        String block,
        String district,
        String division,
        String state
    ) {}

    public record PinCodeLookupResponse(
        String pinCode,
        boolean valid,
        String message,
        List<PostOfficeOption> postOffices
    ) {}

    public record GeocodeResult(
        Double latitude,
        Double longitude,
        String displayName,
        String road,
        String suburb,
        String city,
        String district,
        String state,
        String pinCode
    ) {}
}
