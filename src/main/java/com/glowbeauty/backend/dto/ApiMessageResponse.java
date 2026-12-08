package com.glowbeauty.backend.dto;

public record ApiMessageResponse(
    boolean success,
    String message,
    String code
) {
    public ApiMessageResponse(boolean success, String message) {
        this(success, message, null);
    }
}
