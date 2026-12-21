package com.demo.wellness_center.adapter.web.dto;

import com.demo.wellness_center.domain.enums.Gender;
import com.demo.wellness_center.domain.enums.UserRole;
import com.demo.wellness_center.domain.models.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class AuthDto {
    // No role field anywhere in requests: users can never choose their role.
    public record RegisterRequest(
            @NotBlank String firstName,
            @NotBlank String lastName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password,
            String phoneNumber,
            String countryCode) {}

    public record UpdateProfileRequest(
            String firstName, String lastName, String phoneNumber, String countryCode,
            LocalDate dateOfBirth, Gender gender, String bio, String address,
            String city, String state, String country, String postalCode) {}

    public record PermissionsRequest(
            Boolean isActive, Boolean isApproved, Boolean isBookingEnabled,
            Boolean isReviewEnabled, Boolean isNotificationEnabled) {}

    public record UserResponse(
            UUID id, String firstName, String lastName, String email, String phoneNumber,
            String countryCode, LocalDate dateOfBirth, Gender gender, UserRole role,
            String profilePhotoUrl, String bio, String address, String city, String state,
            String country, String postalCode, Boolean emailVerified, Boolean phoneVerified,
            Boolean isActive, Boolean isApproved, Boolean isBookingEnabled,
            Boolean isReviewEnabled, Boolean isNotificationEnabled,
            LocalDateTime createdAt, LocalDateTime lastLoginAt) {

        // password hash is never included
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(),
                    u.getPhoneNumber(), u.getCountryCode(), u.getDateOfBirth(), u.getGender(),
                    u.getRole(), u.getProfilePhotoUrl(), u.getBio(), u.getAddress(), u.getCity(),
                    u.getState(), u.getCountry(), u.getPostalCode(), u.getEmailVerified(),
                    u.getPhoneVerified(), u.getActive(), u.getApproved(), u.getBookingEnabled(),
                    u.getReviewEnabled(), u.getNotificationEnabled(), u.getCreatedAt(),
                    u.getLastLoginAt());
        }
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record EmailRequest(@NotBlank @Email String email) {}

    public record EmailOtpRequest(@NotBlank @Email String email, @NotBlank String otp) {}

    public record PhoneRequest(@NotBlank String phoneNumber) {}

    public record PhoneOtpRequest(@NotBlank String phoneNumber, @NotBlank String otp) {}

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank String otp,
            @NotBlank @Size(min = 8, message = "must be at least 8 characters") String newPassword) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, message = "must be at least 8 characters") String newPassword) {}

    public record MessageResponse(String message) {}

    public record AuthResponse(
            String accessToken, String refreshToken, String tokenType,
            long accessExpiresInSeconds, long refreshExpiresInSeconds, UserResponse user) {}
}
