package com.agriconnect.dto;

import com.agriconnect.entity.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

// ─── Auth DTOs ───────────────────────────────────────────
public class AuthDto {

    @Data
    public static class RegisterRequest {
        private String name;
        private String email;
        private String password;
        private String role;
        private String phone;
        private String location;
        private String profileImg;
        private String bio;
    }

    @Data
    public static class LoginRequest {
        private String email;
        private String password;
    }

    @Data @Builder
    public static class AuthResponse {
        private String message;
        private String token;
        private UserDto user;
    }

    @Data @Builder
    public static class UserDto {
        private Long id;
        private String name;
        private String email;
        private String role;
        private String phone;
        private String location;
        private String profileImg;
        private String bio;
        private Boolean isOnline;
        private Boolean kycVerified;
        private LocalDateTime createdAt;

        public static UserDto from(User u) {
            return UserDto.builder()
                    .id(u.getId()).name(u.getName()).email(u.getEmail())
                    .role(u.getRole().name()).phone(u.getPhone())
                    .location(u.getLocation()).profileImg(u.getProfileImg())
                    .bio(u.getBio()).isOnline(u.getIsOnline())
                    .kycVerified(u.getKycVerified() != null ? u.getKycVerified() : false)
                    .createdAt(u.getCreatedAt())
                    .build();
        }
    }

    @Data
    public static class UpdateProfileRequest {
        private String name;
        private String phone;
        private String location;
        private String bio;
        private String profileImg;
    }
}
