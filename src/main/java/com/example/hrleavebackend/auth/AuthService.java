package com.example.hrleavebackend.auth;
import com.example.hrleavebackend.auth.AuthDtos.*;
import com.example.hrleavebackend.common.AppException;
import com.example.hrleavebackend.security.AppPrincipal;
import com.example.hrleavebackend.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
@Service @RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    @Value("${app.jwt.issuer}") private String issuer;
    @Value("${app.jwt.ttl-seconds}") private long ttl;
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        var user = users.findByUsernameIgnoreCase(request.username().trim()).orElse(null);
        if (user == null || request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72 ||
            !passwords.matches(request.password(), user.getPasswordHash()) || !AppPrincipal.enabled(user)) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Tên đăng nhập hoặc mật khẩu không đúng");
        }
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(issuer).subject(user.getId().toString())
            .issuedAt(now).expiresAt(now.plusSeconds(ttl)).build();
        var token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", ttl, AppPrincipal.of(user));
    }
}
