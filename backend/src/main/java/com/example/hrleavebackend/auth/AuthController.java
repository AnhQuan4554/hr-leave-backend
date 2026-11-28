package com.example.hrleavebackend.auth;
import com.example.hrleavebackend.auth.AuthDtos.*;
import com.example.hrleavebackend.security.AppPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final AuthService service;
    @PostMapping("/login") public LoginResponse login(@Valid @RequestBody LoginRequest request) { return service.login(request); }
    @GetMapping("/me") public AppPrincipal me(@AuthenticationPrincipal AppPrincipal user) { return user; }
}
