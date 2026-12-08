package com.glowbeauty.backend.controller;

import com.glowbeauty.backend.dto.LocationDtos.*;
import com.glowbeauty.backend.service.LocationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/location")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/pincode/{pinCode}")
    public PinCodeLookupResponse lookupPinCode(@PathVariable String pinCode) {
        return locationService.lookupPinCode(pinCode);
    }

    @GetMapping("/search")
    public List<GeocodeResult> searchLocality(@RequestParam String q) {
        return locationService.searchLocality(q);
    }

    @GetMapping("/reverse")
    public GeocodeResult reverseGeocode(
        @RequestParam double lat,
        @RequestParam double lon
    ) {
        return locationService.reverseGeocode(lat, lon);
    }
}
