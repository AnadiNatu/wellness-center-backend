package com.demo.wellness_center.adapter.web.controller;

import com.demo.wellness_center.adapter.web.dto.AuthDto;
import com.demo.wellness_center.adapter.web.service.AuthService;
import com.demo.wellness_center.adapter.web.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;


    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDto.UserResponse register(@Valid @RequestBody AuthDto.RegisterRequest r) {
        return authService.register(r);
    }

    @PostMapping("/login")
    public AuthDto.AuthResponse login(@Valid @RequestBody AuthDto.LoginRequest r) {
        return authService.login(r);
    }

    @PostMapping("/refresh")
    public AuthDto.AuthResponse refresh(@Valid @RequestBody AuthDto.RefreshRequest r) {
        return authService.refresh(r.refreshToken());
    }

    @PostMapping("/logout")
    public AuthDto.MessageResponse logout(@RequestHeader(value = "Authorization", required = false) String header,
                                          @RequestBody(required = false) AuthDto.RefreshRequest r) {
        return authService.logout(header, r == null ? null : r.refreshToken());
    }

    @PostMapping("/send-email-otp")
    public AuthDto.MessageResponse sendEmailOtp(@Valid @RequestBody AuthDto.EmailRequest r) {
        return authService.sendEmailOtp(r.email());
    }

    @PostMapping("/verify-email-otp")
    public AuthDto.AuthResponse verifyEmailOtp(@Valid @RequestBody AuthDto.EmailOtpRequest r) {
        return authService.verifyEmailOtp(r);
    }

    @PostMapping("/send-phone-otp")
    public AuthDto.MessageResponse sendPhoneOtp(@Valid @RequestBody AuthDto.PhoneRequest r) {
        return authService.sendPhoneOtp(r.phoneNumber());
    }

    @PostMapping("/verify-phone-otp")
    public AuthDto.AuthResponse verifyPhoneOtp(@Valid @RequestBody AuthDto.PhoneOtpRequest r) {
        return authService.verifyPhoneOtp(r);
    }

    @PostMapping("/forgot-password")
    public AuthDto.MessageResponse forgotPassword(@Valid @RequestBody AuthDto.EmailRequest r) {
        return authService.forgotPassword(r.email());
    }

    @PostMapping("/reset-password")
    public AuthDto.MessageResponse resetPassword(@Valid @RequestBody AuthDto.ResetPasswordRequest r) {
        return authService.resetPassword(r);
    }

    @PostMapping("/change-password")
    public AuthDto.MessageResponse changePassword(Authentication a, @Valid @RequestBody AuthDto.ChangePasswordRequest r) {
        return authService.changePassword(UUID.fromString(a.getName()), r);
    }

    @GetMapping("/me")
    public AuthDto.UserResponse me(Authentication a) {
        return userService.getProfile(UUID.fromString(a.getName()));
    }


}