package com.example.hrleavebackend.security;

import com.example.hrleavebackend.common.ApiError;
import com.example.hrleavebackend.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration @EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean SecretKey jwtKey(@Value("${app.jwt.secret}") String secret) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret must contain at least 32 bytes. Run setup-local.ps1 or set JWT_SECRET.");
        }
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }
    @Bean JwtDecoder jwtDecoder(SecretKey key, @Value("${app.jwt.issuer}") String issuer) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }
    @Bean SecurityFilterChain filterChain(HttpSecurity http, UserRepository users, ObjectMapper mapper) throws Exception {
        var entryPoint = (org.springframework.security.web.AuthenticationEntryPoint) (request, response, error) -> {
            response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
            mapper.writeValue(response.getOutputStream(), new ApiError("UNAUTHORIZED", "Vui lòng đăng nhập hoặc đăng nhập lại"));
        };
        var deniedHandler = (org.springframework.security.web.access.AccessDeniedHandler) (request, response, error) -> {
            response.setStatus(403); response.setContentType("application/json;charset=UTF-8");
            mapper.writeValue(response.getOutputStream(), new ApiError("FORBIDDEN", "Bạn không có quyền thực hiện thao tác này"));
        };
        return http.csrf(csrf -> csrf.disable()).cors(cors -> {})
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/api/**").authenticated().anyRequest().denyAll())
            .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
            .oauth2ResourceServer(oauth -> oauth.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler)
                .jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                    try {
                        var user = users.findById(Long.valueOf(token.getSubject())).filter(AppPrincipal::enabled)
                            .orElseThrow(() -> new OAuth2AuthenticationException("invalid_token"));
                        return new UsernamePasswordAuthenticationToken(AppPrincipal.of(user), token,
                            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
                    } catch (NumberFormatException e) { throw new OAuth2AuthenticationException("invalid_token"); }
                }))).build();
    }
    @Bean CorsConfigurationSource corsConfiguration(@Value("${app.cors.allowed-origins}") List<String> origins) {
        var config = new CorsConfiguration();
        config.setAllowedOrigins(origins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**", config); return source;
    }
}
