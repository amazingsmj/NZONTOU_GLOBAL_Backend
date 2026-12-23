package cm.nzountou.global.modules.iam;

import cm.nzountou.global.common.DomainException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            UserSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.AdminUserResponse> listUsers(
            UserRole role,
            Boolean active,
            String q,
            int page,
            int size
    ) {
        int safePage = Math.max(0, Math.min(page, 1000));
        int safeSize = Math.max(1, Math.min(size, 100));
        Specification<UserEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            if (q != null && !q.isBlank()) {
                String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("phoneE164")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("orgName"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return userRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")))
                .stream()
                .map(AuthDtos.AdminUserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AuthDtos.AdminUserResponse getUser(UUID userId) {
        return AuthDtos.AdminUserResponse.from(findOrThrow(userId));
    }

    @Transactional
    public AuthDtos.AdminUserResponse createUser(AuthenticatedUser actor, AuthDtos.AdminCreateUserRequest req) {
        assertCanManageRole(actor, req.role());
        AuthService.validatePasswordStrength(req.password());
        if (userRepository.existsByPhoneE164(req.phoneE164())) {
            throw new DomainException(HttpStatus.CONFLICT, "PHONE_ALREADY_EXISTS", "Un compte existe déjà avec ce numéro");
        }
        UserEntity user = new UserEntity();
        user.setPhoneE164(req.phoneE164());
        user.setFullName(req.fullName().trim());
        user.setOrgName((req.orgName() != null && !req.orgName().isBlank()) ? req.orgName().trim() : null);
        user.setRole(req.role());
        user.setCity((req.city() != null && !req.city().isBlank()) ? req.city().trim() : "Yaoundé");
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setVerified(true);
        user.setPartnerCertified(Boolean.TRUE.equals(req.partnerCertified()));
        user.setActive(true);
        try {
            return AuthDtos.AdminUserResponse.from(userRepository.save(user));
        } catch (DataIntegrityViolationException ex) {
            throw new DomainException(HttpStatus.CONFLICT, "PHONE_ALREADY_EXISTS", "Un compte existe déjà avec ce numéro");
        }
    }

    @Transactional
    public AuthDtos.AdminUserResponse updateUser(
            AuthenticatedUser actor,
            UUID targetId,
            AuthDtos.AdminUpdateUserRequest req
    ) {
        UserEntity target = findOrThrow(targetId);
        assertCanManageRole(actor, target.getRole());

        if (req.role() != null) {
            assertCanManageRole(actor, req.role());
        }
        if (target.getId().equals(actor.id())) {
            if (Boolean.FALSE.equals(req.active())) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "SELF_LOCKOUT_FORBIDDEN", "Impossible de désactiver votre propre compte");
            }
            if (req.role() != null && req.role() != target.getRole()) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "SELF_LOCKOUT_FORBIDDEN", "Impossible de modifier votre propre rôle");
            }
        }

        boolean revokeSessions = false;
        if (req.fullName() != null && !req.fullName().isBlank()) {
            target.setFullName(req.fullName().trim());
        }
        if (req.orgName() != null) {
            target.setOrgName(req.orgName().isBlank() ? null : req.orgName().trim());
        }
        if (req.city() != null && !req.city().isBlank()) {
            target.setCity(req.city().trim());
        }
        if (req.role() != null && req.role() != target.getRole()) {
            target.setRole(req.role());
            revokeSessions = true;
        }
        if (req.partnerCertified() != null) {
            target.setPartnerCertified(req.partnerCertified());
        }
        if (req.active() != null && req.active() != target.isActive()) {
            target.setActive(req.active());
            if (!req.active()) {
                revokeSessions = true;
            }
        }

        UserEntity saved = userRepository.save(target);
        if (revokeSessions) {
            sessionRepository.revokeAllActiveByUserId(saved.getId(), Instant.now());
        }
        return AuthDtos.AdminUserResponse.from(saved);
    }

    @Transactional
    public void resetPassword(AuthenticatedUser actor, UUID targetId, AuthDtos.AdminResetPasswordRequest req) {
        UserEntity target = findOrThrow(targetId);
        assertCanManageRole(actor, target.getRole());
        AuthService.validatePasswordStrength(req.newPassword());
        target.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(target);
        sessionRepository.revokeAllActiveByUserId(target.getId(), Instant.now());
    }

    @Transactional
    public void resetTotp(UUID targetId) {
        UserEntity target = findOrThrow(targetId);
        target.setTotpSecretEnc(null);
        userRepository.save(target);
        sessionRepository.revokeAllActiveByUserId(target.getId(), Instant.now());
    }

    private UserEntity findOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new DomainException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Utilisateur introuvable"));
    }

    private void assertCanManageRole(AuthenticatedUser actor, UserRole targetRole) {
        boolean privilegedTarget = targetRole == UserRole.ADMIN || targetRole == UserRole.SUPER_ADMIN;
        if (privilegedTarget && actor.role() != UserRole.SUPER_ADMIN) {
            throw new DomainException(
                    HttpStatus.FORBIDDEN,
                    "ROLE_ESCALATION_FORBIDDEN",
                    "Seul un SUPER_ADMIN peut gérer les comptes ADMIN ou SUPER_ADMIN"
            );
        }
    }
}
