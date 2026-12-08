package com.glowbeauty.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.glowbeauty.backend.dto.LocationDtos.*;
import com.glowbeauty.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Integrates with India Post PIN Code API and OpenStreetMap Nominatim API
 * without exposing external service quirks or credentials to the browser.
 */
@Service
public class LocationService {

    private static final Pattern INDIAN_PIN_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");
    private static final String USER_AGENT = "GlowBeautyStore/1.0 (https://localhost:8080)";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public LocationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .build();
    }

    public PinCodeLookupResponse lookupPinCode(String pinCode) {
        String cleanPin = pinCode == null ? "" : pinCode.trim();
        if (!INDIAN_PIN_PATTERN.matcher(cleanPin).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please enter a valid 6-digit Indian PIN code.");
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.postalpincode.in/pincode/" + cleanPin))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "PIN code lookup service is temporarily unavailable.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            if (!root.isArray() || root.isEmpty()) {
                return new PinCodeLookupResponse(cleanPin, false, "No location data found for PIN code " + cleanPin, List.of());
            }

            JsonNode first = root.get(0);
            String status = first.path("Status").asText("");
            JsonNode postOfficesNode = first.path("PostOffice");

            if (!"Success".equalsIgnoreCase(status) || !postOfficesNode.isArray() || postOfficesNode.isEmpty()) {
                return new PinCodeLookupResponse(
                    cleanPin,
                    false,
                    "Invalid or unknown Indian PIN code: " + cleanPin,
                    List.of()
                );
            }

            List<PostOfficeOption> options = new ArrayList<>();
            for (JsonNode po : postOfficesNode) {
                options.add(new PostOfficeOption(
                    po.path("Name").asText(""),
                    po.path("BranchType").asText(""),
                    po.path("DeliveryStatus").asText(""),
                    po.path("Block").asText(""),
                    po.path("District").asText(""),
                    po.path("Division").asText(""),
                    po.path("State").asText("")
                ));
            }

            return new PinCodeLookupResponse(
                cleanPin,
                true,
                "Found " + options.size() + " locality option(s) for PIN code " + cleanPin,
                options
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Unable to reach the Indian PIN code service right now. You can enter city, district, and state manually."
            );
        }
    }

    public List<GeocodeResult> searchLocality(String query) {
        if (query == null || query.trim().length() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter at least 2 characters to search a locality.");
        }

        try {
            String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
            String url = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&countrycodes=in&limit=5&q=" + encoded;

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .header("Accept-Language", "en")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Map search service is temporarily unavailable.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            List<GeocodeResult> results = new ArrayList<>();
            if (root.isArray()) {
                for (JsonNode node : root) {
                    results.add(parseNominatimNode(node));
                }
            }
            return results;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to search map locations right now.");
        }
    }

    public GeocodeResult reverseGeocode(double lat, double lon) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid map coordinates.");
        }

        try {
            String url = String.format(
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&lat=%s&lon=%s",
                lat, lon
            );

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .header("Accept-Language", "en")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Reverse geocoding service is temporarily unavailable.");
            }

            JsonNode node = objectMapper.readTree(response.body());
            if (node.has("error")) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Could not identify an address at those coordinates.");
            }
            return parseNominatimNode(node);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to reverse geocode coordinates right now.");
        }
    }

    private GeocodeResult parseNominatimNode(JsonNode node) {
        Double lat = node.has("lat") ? node.path("lat").asDouble() : null;
        Double lon = node.has("lon") ? node.path("lon").asDouble() : null;
        String displayName = node.path("display_name").asText("");
        JsonNode addr = node.path("address");

        String road = firstNonBlank(addr, "road", "residential", "pedestrian", "neighbourhood");
        String suburb = firstNonBlank(addr, "suburb", "neighbourhood", "quarter", "village", "town");
        String city = firstNonBlank(addr, "city", "town", "municipality", "village", "state_district");
        String district = firstNonBlank(addr, "state_district", "county", "city");
        String state = addr.path("state").asText("");
        String pinCode = addr.path("postcode").asText("").replaceAll("\\D", "");
        if (pinCode.length() > 6) {
            pinCode = pinCode.substring(0, 6);
        }

        return new GeocodeResult(lat, lon, displayName, road, suburb, city, district, state, pinCode);
    }

    private String firstNonBlank(JsonNode node, String... keys) {
        for (String key : keys) {
            String val = node.path(key).asText("");
            if (!val.isBlank()) {
                return val;
            }
        }
        return "";
    }
}
