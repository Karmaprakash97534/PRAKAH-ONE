package com.prakashone.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(max = 120) String ownerName,
        @NotBlank @Size(max = 150) String businessName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record UserResponse(Long id, String ownerName, String businessName, String email, String role) {
        public static UserResponse from(AppUser user) {
            return new UserResponse(user.getId(), user.getOwnerName(), user.getBusinessName(), user.getEmail(), user.getRole());
        }
    }

    public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
    public record MessageResponse(String message) {}
}
