package cm.nzountou.global.modules.auth;

import cm.nzountou.global.domain.enums.AuthSurface;
import cm.nzountou.global.domain.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record OtpRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format E.164 requis (ex. +237690000000)")
            String phoneE164
    ) {}

    public record OtpDispatchResponse(
            String status,
            int expiresInSeconds
    ) {}

    public record OtpVerifyRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$")
            String phoneE164,
            @NotBlank
            @Pattern(regexp = "^\\d{6}$", message = "Code OTP à 6 chiffres requis")
            String code,
            @Size(max = 120) String fullName,
            @Size(max = 60) String city,
            @NotNull AuthSurface surface,
            @Size(max = 120) String deviceLabel
    ) {}

    public record LoginRequest(
            @NotBlank @Size(max = 180) String identifier,
            @NotBlank @Size(max = 128) String password,
            @Size(max = 10) String totpCode,
            @NotNull AuthSurface surface,
            @Size(max = 120) String deviceLabel
    ) {}

    public record RefreshRequest(
            @NotBlank String refreshToken
    ) {}

    public record LogoutRequest(
            @NotBlank String refreshToken
    ) {}

    public record UserProfileResponse(
            UUID id,
            String phoneE164,
            String email,
            String fullName,
            String orgName,
            UserRole role,
            String city,
            boolean verified,
            boolean partnerCertified,
            boolean totpEnabled
    ) {
        public static UserProfileResponse from(UserEntity u) {
            return new UserProfileResponse(
                    u.getId(),
                    u.getPhoneE164(),
                    u.getEmail(),
                    u.getFullName(),
                    u.getOrgName(),
                    u.getRole(),
                    u.getCity(),
                    u.isVerified(),
                    u.isPartnerCertified(),
                    u.isTotpEnabled()
            );
        }
    }

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UserProfileResponse user
    ) {}
}
