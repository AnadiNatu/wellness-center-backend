package com.demo.wellness_center.adapter.security;

import com.demo.wellness_center.adapter.web.dto.AuthDto;
import com.demo.wellness_center.adapter.web.service.AuthService;
import com.demo.wellness_center.exception.GlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    // static: lets AuthService depend on it without creating a cycle with this class
    @Bean
    static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Exact origins only. Auth uses the Authorization header (not cookies), so credentials are not allowed. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origins) {
        List<String> allowed = Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(allowed);
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Trace-Id"));
        c.setExposedHeaders(List.of("X-Trace-Id", "Retry-After"));
        c.setAllowCredentials(false);
        c.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", c);
        return source;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, AuthService auth, ObjectMapper mapper,
                                    @Value("${app.frontend-url}") String frontendUrl) throws Exception {
        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                // IF_REQUIRED: a session exists only during the Google OAuth2 handshake and is
                // invalidated in the success handler. All API calls are stateless JWT.
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/register", "/api/auth/login", "/api/auth/refresh",
                                "/api/auth/forgot-password", "/api/auth/reset-password",
                                "/api/auth/send-email-otp", "/api/auth/verify-email-otp",
                                "/api/auth/send-phone-otp", "/api/auth/verify-phone-otp").permitAll()
                        .requestMatchers("/oauth2/**", "/login/oauth2/**", "/actuator/health/**",
                                "/api/health/**", "/api/contact").permitAll()
                        // must come BEFORE the public GET rule below, first match wins
                        .requestMatchers("/api/reviews/my").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/services/**", "/api/media/**", "/api/reviews/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // JSON bodies with path and traceId, same format as the controller errors
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                GlobalExceptionHandler.writeJson(mapper, req, res, 401, "Authentication required"))
                        .accessDeniedHandler((req, res, ex) ->
                                GlobalExceptionHandler.writeJson(mapper, req, res, 403, "Access denied")))
                .oauth2Login(o -> o
                        .successHandler((req, res, authentication) -> {
                            OAuth2User googleUser = (OAuth2User) authentication.getPrincipal();
                            HttpSession session = req.getSession(false);
                            try {
                                AuthDto.AuthResponse r = auth.loginWithGoogle(googleUser.getAttributes());
                                res.sendRedirect(frontendUrl + "/oauth2/callback#accessToken=" + enc(r.accessToken())
                                        + "&refreshToken=" + enc(r.refreshToken()));
                            } catch (RuntimeException e) {
                                res.sendRedirect(frontendUrl + "/login?error=" + enc(e.getMessage()));
                            } finally {
                                if (session != null) session.invalidate();
                            }
                        })
                        .failureHandler((req, res, ex) ->
                                res.sendRedirect(frontendUrl + "/login?error=" + enc("Google sign-in failed"))))
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}