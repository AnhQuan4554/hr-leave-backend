package com.example.hrleavebackend.auth;
import com.example.hrleavebackend.security.AppPrincipal;
import jakarta.validation.constraints.*;
public final class AuthDtos {
    private AuthDtos() {}
    public record LoginRequest(@NotBlank @Size(max = 60) String username, @NotBlank @Size(max = 72) String password) {}
    public record LoginResponse(String accessToken, String tokenType, long expiresIn, AppPrincipal user) {}
}
