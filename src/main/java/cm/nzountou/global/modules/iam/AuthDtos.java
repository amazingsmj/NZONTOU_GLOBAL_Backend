package cm.nzountou.global.modules.iam;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record OtpRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format téléphone invalide (ex. 655190279 ou +237655190279)")
            String phoneE164
    ) {
        public OtpRequest {
            phoneE164 = PhoneNormalizer.normalize(phoneE164);
        }
    }

    public record OtpDispatchResponse(
            String status,
            int expiresInSeconds
    ) {}

    public record OtpVerifyRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format téléphone invalide (ex. 655190279 ou +237655190279)")
            String phoneE164,
            @NotBlank
            @Pattern(regexp = "^\\d{6}$", message = "Code OTP à 6 chiffres requis")
            String code,
            @Size(max = 120) String fullName,
            @Size(max = 60) String city,
            @NotNull AuthSurface surface
    ) {
        public OtpVerifyRequest {
            phoneE164 = PhoneNormalizer.normalize(phoneE164);
        }
    }

    public record LoginRequest(
            @NotBlank @Size(max = 30) String identifier,
            @NotBlank @Size(max = 128) String password,
            @Size(max = 10) String totpCode,
            @NotNull AuthSurface surface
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

    public record RegisterRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format téléphone invalide (ex. 655190279 ou +237655190279)")
            String phoneE164,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @Size(max = 60) String city,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotNull AuthSurface surface
    ) {
        public RegisterRequest {
            phoneE164 = PhoneNormalizer.normalize(phoneE164);
        }
    }

    public record UpdateProfileRequest(
            @Size(min = 2, max = 120) String fullName,
            @Size(min = 2, max = 60) String city
    ) {}

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 128) String currentPassword,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {}

    public record TotpSetupRequest(
            @NotBlank @Size(max = 128) String currentPassword
    ) {}

    public record TotpSetupResponse(
            String base32Secret,
            String otpauthUri,
            String setupToken,
            long expiresInSeconds
    ) {}

    public record TotpConfirmRequest(
            @NotBlank String setupToken,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Code TOTP à 6 chiffres requis") String totpCode
    ) {}

    public record AdminCreateUserRequest(
            @NotBlank
            @Pattern(regexp = "^\\+[1-9][0-9]{6,14}$", message = "Format téléphone invalide (ex. 655190279 ou +237655190279)")
            String phoneE164,
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @Size(max = 120) String orgName,
            @NotNull UserRole role,
            @Size(max = 60) String city,
            @NotBlank @Size(min = 8, max = 128) String password,
            Boolean partnerCertified
    ) {
        public AdminCreateUserRequest {
            phoneE164 = PhoneNormalizer.normalize(phoneE164);
        }
    }

    public record AdminUpdateUserRequest(
            @Size(min = 2, max = 120) String fullName,
            @Size(max = 120) String orgName,
            @Size(min = 2, max = 60) String city,
            UserRole role,
            Boolean partnerCertified,
            Boolean active
    ) {}

    public record AdminResetPasswordRequest(
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {}

    public record AdminUserResponse(
            UUID id,
            String phoneE164,
            String fullName,
            String orgName,
            UserRole role,
            String city,
            boolean verified,
            boolean partnerCertified,
            boolean active,
            boolean totpEnabled,
            Instant createdAt
    ) {
        public static AdminUserResponse from(UserEntity u) {
            return new AdminUserResponse(
                    u.getId(),
                    u.getPhoneE164(),
                    u.getFullName(),
                    u.getOrgName(),
                    u.getRole(),
                    u.getCity(),
                    u.isVerified(),
                    u.isPartnerCertified(),
                    u.isActive(),
                    u.isTotpEnabled(),
                    u.getCreatedAt()
            );
        }
    }
}
