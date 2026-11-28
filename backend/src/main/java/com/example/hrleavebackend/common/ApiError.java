package com.example.hrleavebackend.common;

import java.util.Map;

public record ApiError(String code, String message, Map<String, ?> details) {
    public ApiError(String code, String message) { this(code, message, Map.of()); }
}
