package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.common.DomainException;
import cm.nzountou.global.config.NzountouProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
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
    private final String dummyPasswordHash;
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
        this.dummyPasswordHash = passwordEncoder.encode("nzountou-dummy-constant-time-check");
    }

    public AuthDtos.OtpDispatchResponse requestOtp(AuthDtos.OtpRequest req, String ipAddress) {
        String safeIp = normalizeIp(ipAddress);
        loginSecurityGuard.checkRateLimit("otp:req:ip:" + safeIp, 20, 900L);

        UserEntity existing = userRepository.findByPhoneE164(req.phoneE164()).orElse(null);
        if (existing != null && (!existing.isActive() || existing.getRole() != UserRole.BUYER)) {
            // Anti-énumération : réponse 202 identique sans émettre d'OTP
            String masked = req.phoneE164().length() > 4 ? "***" + req.phoneE164().substring(req.phoneE164().length() - 4) : "***";
            log.warn("OTP request silently suppressed for non-BUYER or disabled account phone={}", masked);
            return new AuthDtos.OtpDispatchResponse("OTP_SENT", 300);
        }

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        String otpHash = CryptoUtils.hmacSha256Hex(properties.getSecurity().getOtpHmacSecret(), req.phoneE164() + ":" + code);
        otpStore.storeOtpHash(req.phoneE164(), otpHash);
        otpDeliveryGateway.sendOtp(req.phoneE164(), code);
        return new AuthDtos.OtpDispatchResponse("OTP_SENT", 300);
    }

    @Transactional
    public AuthDtos.AuthResponse verifyOtp(AuthDtos.OtpVerifyRequest req, String ipAddress) {
        loginSecurityGuard.checkRateLimit("otp:ver:ip:" + normalizeIp(ipAddress), 30, 900L);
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

        return issueTokens(user, req.surface(), UUID.randomUUID()).response();
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req, String ipAddress) {
        String phone = req.identifier().trim();
        String safeIp = normalizeIp(ipAddress);
        String acctKey = "acct:" + phone;
        String ipKey = "ip:" + safeIp;
        String comboKey = phone + "|" + safeIp;
        loginSecurityGuard.checkNotLocked(acctKey);
        loginSecurityGuard.checkNotLocked(ipKey);
        loginSecurityGuard.checkNotLocked(comboKey);

        UserEntity user = userRepository.findByPhoneE164(phone).orElse(null);
        if (user == null) {
            String normalized = PhoneNormalizer.normalize(phone);
            if (normalized != null && !normalized.equals(phone) && normalized.startsWith("+")) {
                user = userRepository.findByPhoneE164(normalized).orElse(null);
            }
        }
        if (user == null && !phone.startsWith("+")) {
            List<UserEntity> matches = userRepository.findAllByFullNameIgnoreCase(phone);
            if (matches.size() == 1) {
                user = matches.get(0);
            }
        }
        String hashToCheck = (user != null && user.getPasswordHash() != null) ? user.getPasswordHash() : dummyPasswordHash;
        boolean passwordMatches = passwordEncoder.matches(req.password(), hashToCheck);

        if (user == null || !user.isActive() || user.getPasswordHash() == null || !passwordMatches) {
            loginSecurityGuard.recordFailure(acctKey);
            loginSecurityGuard.recordFailure(ipKey);
            loginSecurityGuard.recordFailure(comboKey);
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants invalides");
        }

        if (user.getRole() != UserRole.BUYER) {
            if (user.isTotpEnabled()) {
                OptionalLong step = totpService.verifyEncryptedAndGetStep(user.getTotpSecretEnc(), req.totpCode());
                if (step.isEmpty() || !loginSecurityGuard.claimTotpStep(user.getId(), step.getAsLong())) {
                    loginSecurityGuard.recordFailure(acctKey);
                    loginSecurityGuard.recordFailure(ipKey);
                    loginSecurityGuard.recordFailure(comboKey);
                    throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants invalides");
                }
            } else if (!properties.getSecurity().isDevAllowNoTotp()) {
                loginSecurityGuard.recordFailure(acctKey);
                loginSecurityGuard.recordFailure(ipKey);
                loginSecurityGuard.recordFailure(comboKey);
                throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Identifiants invalides");
            }
        }

        if (req.surface() == AuthSurface.BACKOFFICE && user.getRole() == UserRole.BUYER) {
            throw new DomainException(HttpStatus.FORBIDDEN, "BACKOFFICE_FORBIDDEN", "Accès Back-Office refusé à ce rôle");
        }

        loginSecurityGuard.clearFailures(acctKey);
        loginSecurityGuard.clearFailures(comboKey);
        return issueTokens(user, req.surface(), UUID.randomUUID()).response();
    }

    @Transactional(noRollbackFor = DomainException.class)
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest req, String ipAddress) {
        loginSecurityGuard.checkRateLimit("refresh:ip:" + normalizeIp(ipAddress), 60, 900L);
        String hash = CryptoUtils.sha256Hex(req.refreshToken());
        UserSessionEntity session = sessionRepository.findByRefreshTokenHashForUpdate(hash)
                .orElseThrow(() -> new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Session invalide"));

        Instant now = Instant.now();
        if (session.getRevokedAt() != null) {
            sessionRepository.revokeAllActiveByFamilyId(session.getFamilyId(), now);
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
            sessionRepository.revokeAllActiveByFamilyId(session.getFamilyId(), now);
            throw new DomainException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Compte suspendu");
        }
        if (session.getSurface() == AuthSurface.BACKOFFICE && user.getRole() == UserRole.BUYER) {
            sessionRepository.revokeAllActiveByFamilyId(session.getFamilyId(), now);
            throw new DomainException(HttpStatus.FORBIDDEN, "BACKOFFICE_FORBIDDEN", "Accès Back-Office révoqué");
        }

        IssuedSession issued = issueTokens(user, session.getSurface(), session.getFamilyId());
        session.setRevokedAt(now);
        sessionRepository.save(session);
        return issued.response();
    }

    @Transactional
    public void logout(AuthDtos.LogoutRequest req) {
        String hash = CryptoUtils.sha256Hex(req.refreshToken());
        sessionRepository.findByRefreshTokenHash(hash).ifPresent(session ->
                sessionRepository.revokeAllActiveByFamilyId(session.getFamilyId(), Instant.now())
        );
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req, String ipAddress) {
        loginSecurityGuard.checkRateLimit("reg:ip:" + normalizeIp(ipAddress), 15, 900L);
        if (req.surface() == AuthSurface.BACKOFFICE) {
            throw new DomainException(HttpStatus.FORBIDDEN, "SURFACE_FORBIDDEN", "Inscription publique non autorisée sur Back-Office");
        }
        validatePasswordStrength(req.password());
        if (userRepository.existsByPhoneE164(req.phoneE164())) {
            throw new DomainException(HttpStatus.CONFLICT, "PHONE_ALREADY_EXISTS", "Un compte existe déjà avec ce numéro");
        }
        UserEntity user = new UserEntity();
        user.setPhoneE164(req.phoneE164());
        user.setFullName(req.fullName().trim());
        user.setCity((req.city() != null && !req.city().isBlank()) ? req.city().trim() : "Yaoundé");
        user.setRole(UserRole.BUYER);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setVerified(false);
        user.setPartnerCertified(false);
        user.setActive(true);
        try {
            user = userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new DomainException(HttpStatus.CONFLICT, "PHONE_ALREADY_EXISTS", "Un compte existe déjà avec ce numéro");
        }
        return issueTokens(user, req.surface(), UUID.randomUUID()).response();
    }

    @Transactional
    public AuthDtos.UserProfileResponse updateProfile(UUID userId, AuthDtos.UpdateProfileRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.city() != null && !req.city().isBlank()) {
            user.setCity(req.city().trim());
        }
        return AuthDtos.UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(UUID userId, AuthDtos.ChangePasswordRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Mot de passe actuel invalide");
        }
        if (req.currentPassword().equals(req.newPassword())) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "SAME_PASSWORD", "Le nouveau mot de passe doit être différent de l'actuel");
        }
        validatePasswordStrength(req.newPassword());
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
        sessionRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    @Transactional(readOnly = true)
    public AuthDtos.TotpSetupResponse setupTotp(UUID userId, AuthDtos.TotpSetupRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Mot de passe actuel invalide");
        }
        String base32Secret = totpService.generateBase32Secret();
        String uri = totpService.buildOtpAuthUri(user.getPhoneE164(), base32Secret);
        String setupToken = totpService.createEnrollmentToken(userId, base32Secret);
        return new AuthDtos.TotpSetupResponse(base32Secret, uri, setupToken, TotpService.ENROLLMENT_TTL_SECONDS);
    }

    @Transactional
    public AuthDtos.UserProfileResponse confirmTotp(UUID userId, AuthDtos.TotpConfirmRequest req) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        String base32Secret;
        try {
            base32Secret = totpService.parseEnrollmentToken(req.setupToken(), userId);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_TOTP_SETUP", ex.getMessage());
        }
        OptionalLong step = totpService.verifyBase32AndGetStep(base32Secret, req.totpCode());
        if (step.isEmpty() || !loginSecurityGuard.claimTotpStep(userId, step.getAsLong())) {
            throw new DomainException(HttpStatus.UNAUTHORIZED, "INVALID_TOTP", "Code TOTP invalide ou déjà utilisé");
        }
        user.setTotpSecretEnc(totpService.encryptSecret(base32Secret));
        return AuthDtos.UserProfileResponse.from(userRepository.save(user));
    }

    public static void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8
                || !password.chars().anyMatch(Character::isLetter)
                || !password.chars().anyMatch(Character::isDigit)) {
            throw new DomainException(
                    HttpStatus.BAD_REQUEST,
                    "WEAK_PASSWORD",
                    "Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre"
            );
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileResponse me(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
        return AuthDtos.UserProfileResponse.from(user);
    }

    private String normalizeIp(String ipAddress) {
        return (ipAddress != null && !ipAddress.isBlank()) ? ipAddress.trim() : "unknown";
    }

    private record IssuedSession(AuthDtos.AuthResponse response, UserSessionEntity session) {}

    private IssuedSession issueTokens(UserEntity user, AuthSurface surface, UUID familyId) {
        String accessToken = jwtService.generateAccessToken(user, surface);
        byte[] raw = new byte[36];
        secureRandom.nextBytes(raw);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        UserSessionEntity session = new UserSessionEntity();
        session.setUserId(user.getId());
        session.setFamilyId(familyId);
        session.setSurface(surface);
        session.setRefreshTokenHash(CryptoUtils.sha256Hex(refreshToken));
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
