package cm.nzountou.global.modules.auth;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.config.NzountouProperties;
import cm.nzountou.global.domain.enums.AuthSurface;
import cm.nzountou.global.domain.enums.UserRole;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;

@Service
public class AuthService {

    private static final Duration REFRESH_TTL = Duration.ofDays(30);
    private final UserRepository userRepository;
    private final UserSessionRepository sessionRepository;
    private final OtpStore otpStore;
    private final OtpDeliveryGateway otpDeliveryGateway;
    private final LoginSecurityGuard loginSecurityGuard;
    private final JwtService jwtService;
    private final TotpService totpService;
    private final PasswordEncoder passwordEncoder;
    private final NzountouProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            UserSessionRepository sessionRepository,
            OtpStore otpStore,
            OtpDeliveryGateway otpDeliveryGateway,
            LoginSecurityGuard loginSecurityGuard,
            JwtService jwtService,
            TotpService totpService,
            PasswordEncoder passwordEncoder,
            NzountouProperties properties
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.otpStore = otpStore;
        this.otpDeliveryGateway = otpDeliveryGateway;
        this.loginSecurityGuard = loginSecurityGuard;
        this.jwtService = jwtService;
        this.totpService = totpService;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    public AuthDtos.OtpDispatchResponse requestOtp(AuthDtos.OtpRequest req) {
        userRepository.findByPhoneE164(req.phoneE164()).ifPresent(existing -> {
            if (!existing.isActive()) {
                throw new DomainException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Compte suspendu");
            }
            if (existing.getRole() != UserRole.BUYER) {
                throw new DomainException(
                        HttpStatus.FORBIDDEN,
                        "OTP_BLOCKED_FOR_PRIVILEGED_ROLE",
                        "Les comptes Partenaires et Admins doivent utiliser Mot de passe + 2FA"
                );
            }
        });

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        String otpHash = CryptoUtils.hmacSha256Hex(properties.getSecurity().getOtpHmacSecret(), req.phoneE164() + ":" + code);
        otpStore.storeOtpHash(req.phoneE164(), otpHash);
        otpDeliveryGateway.sendOtp(req.phoneE164(), code);
        return new AuthDtos.OtpDispatchResponse("OTP_SENT", 300);
    }

    @Transactional
    public AuthDtos.AuthResponse verifyOtp(AuthDtos.OtpVerifyRequest req, String ipAddress) {
        if (req.surface() == AuthSurface.BACKOFFICE) {
            throw new DomainException(HttpStatus.FORBIDDEN, "SURFACE_FORBIDDEN", "Connexion OTP non autorisée sur Back-Office");
        }
        String candidateHash = CryptoUtils.hmacSha256Hex(properties.getSecurity().getOtpHmacSecret(), req.phoneE164() + ":" + req.code());
        if (!otpStore.verifyAndConsumeOtp(req.phoneE164(), candidateHash)) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_OTP", "Code OTP invalide ou expiré");
        }

        UserEntity user = userRepository.findByPhoneE164(req.phoneE164()).orElseGet(() -> {
            try {
                UserEntity created = new UserEntity();
                created.setPhoneE164(req.phoneE164());
                created.setFullName((req.fullName() != null && !req.fullName().isBlank()) ? req.fullName().trim() : "Client Nzountou");
                created.setCity((req.city() != null && !req.city().isBlank()) ? req.city().trim() : "Yaoundé");
                created.setRole(UserRole.BUYER);
                created.setVerified(true);
                created.setActive(true);
                return userRepository.save(created);
            } catch (DataIntegrityViolationException ex) {
                return userRepository.findByPhoneE164(req.phoneE164()).orElseThrow(() -> ex);
            }
        });

        if (!user.isActive()) {
            throw new DomainException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Compte suspendu");
        }
        if (user.getRole() != UserRole.BUYER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "OTP_BLOCKED_FOR_PRIVILEGED_ROLE", "Utilisez Mot de passe + 2FA");
        }
        if (!user.isVerified()) {
            user.setVerified(true);
            userRepository.save(user);
        }

        return issueTokens(user, req.surface(), UUID.randomUUID(), req.deviceLabel(), ipAddress).response();
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req, String ipAddress) {
        String id = req.identifier().trim().toLowerCase(Locale.ROOT);
        String rateKey = id + "|" + (ipAddress != null ? ipAddress : "unknown");
        loginSecurityGuard.checkNotLocked(rateKey);

        UserEntity user = (id.contains("@")
                ? userRepository.findByEmailIgnoreCase(id)
                : userRepository.findByPhoneE164(req.identifier().trim()))
                .orElse(null);

        if (user == null || !user.isActive() || user.getPasswordHash() == null
                || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            loginSecurityGuard.recordFailure(rateKey);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants invalides");
        }

        if (req.surface() == AuthSurface.BACKOFFICE && user.getRole() == UserRole.BUYER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "BACKOFFICE_FORBIDDEN", "Accès Back-Office refusé à ce rôle");
        }

        if (user.getRole() != UserRole.BUYER) {
            OptionalLong step = user.isTotpEnabled()
                    ? totpService.verifyEncryptedAndGetStep(user.getTotpSecretEnc(), req.totpCode())
                    : OptionalLong.empty();
            if (step.isEmpty() || !loginSecurityGuard.claimTotpStep(user.getId(), step.getAsLong())) {
                loginSecurityGuard.recordFailure(rateKey);
                throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants ou code 2FA invalides");
            }
        }

        loginSecurityGuard.clearFailures(rateKey);
        return issueTokens(user, req.surface(), UUID.randomUUID(), req.deviceLabel(), ipAddress).response();
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest req, String ipAddress) {
        String hash = CryptoUtils.sha256Hex(req.refreshToken());
        UserSessionEntity session = sessionRepository.findByRefreshTokenHashForUpdate(hash)
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session invalide"));

        Instant now = Instant.now();
        if (session.getRevokedAt() != null) {
            sessionRepository.revokeAllActiveByTokenFamilyId(session.getTokenFamilyId(), now);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_REUSED", "Session compromise, reconnexion requise");
        }
        if (!session.getExpiresAt().isAfter(now)) {
            session.setRevokedAt(now);
            sessionRepository.save(session);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Session expirée");
        }

        UserEntity user = userRepository.findById(session.getUserId())
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND", "Utilisateur introuvable"));
        if (!user.isActive()) {
            sessionRepository.revokeAllActiveByTokenFamilyId(session.getTokenFamilyId(), now);
            throw new DomainException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Compte suspendu");
        }
        if (session.getSurface() == AuthSurface.BACKOFFICE && user.getRole() == UserRole.BUYER) {
            sessionRepository.revokeAllActiveByTokenFamilyId(session.getTokenFamilyId(), now);
            throw new DomainException(HttpStatus.FORBIDDEN, "BACKOFFICE_FORBIDDEN", "Accès Back-Office révoqué");
        }

        IssuedSession issued = issueTokens(user, session.getSurface(), session.getTokenFamilyId(), session.getDeviceLabel(), ipAddress);
        session.setRevokedAt(now);
        session.setReplacedBySessionId(issued.session().getId());
        sessionRepository.save(session);
        return issued.response();
    }

    @Transactional
    public void logout(AuthDtos.LogoutRequest req) {
        String hash = CryptoUtils.sha256Hex(req.refreshToken());
        sessionRepository.findByRefreshTokenHash(hash).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.setRevokedAt(Instant.now());
                sessionRepository.save(session);
            }
        });
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileResponse me(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        return AuthDtos.UserProfileResponse.from(user);
    }

    private record IssuedSession(AuthDtos.AuthResponse response, UserSessionEntity session) {}

    private IssuedSession issueTokens(
            UserEntity user,
            AuthSurface surface,
            UUID familyId,
            String deviceLabel,
            String ipAddress
    ) {
        String accessToken = jwtService.generateAccessToken(user, surface);
        byte[] raw = new byte[36];
        secureRandom.nextBytes(raw);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        UserSessionEntity session = new UserSessionEntity();
        session.setUserId(user.getId());
        session.setTokenFamilyId(familyId);
        session.setSurface(surface);
        session.setRefreshTokenHash(CryptoUtils.sha256Hex(refreshToken));
        session.setDeviceLabel(deviceLabel);
        session.setIpAddress(ipAddress);
        session.setExpiresAt(Instant.now().plus(REFRESH_TTL));
        UserSessionEntity savedSession = sessionRepository.save(session);

        AuthDtos.AuthResponse resp = new AuthDtos.AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                JwtService.ACCESS_TOKEN_TTL_SECONDS,
                AuthDtos.UserProfileResponse.from(user)
        );
        return new IssuedSession(resp, savedSession);
    }
}
