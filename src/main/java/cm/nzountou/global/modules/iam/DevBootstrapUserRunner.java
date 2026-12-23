package cm.nzountou.global.modules.iam;

import cm.nzountou.global.config.NzountouProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Initialise un compte administrateur local uniquement sous le profil {@code dev}.
 */
@Component
@Profile("dev")
public class DevBootstrapUserRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevBootstrapUserRunner.class);

    private final NzountouProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DevBootstrapUserRunner(
            NzountouProperties properties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        NzountouProperties.DevBootstrap cfg = properties.getDevBootstrap();
        if (!cfg.isEnabled() || cfg.getPassword() == null || cfg.getPassword().isBlank()) {
            return;
        }
        String phone = cfg.getPhoneE164().trim();
        String username = cfg.getUsername().trim();

        UserEntity user = userRepository.findByPhoneE164(phone).orElseGet(UserEntity::new);
        user.setPhoneE164(phone);
        user.setFullName(username);
        user.setOrgName("NZOUNTOU GLOBAL");
        user.setRole(UserRole.SUPER_ADMIN);
        user.setCity("Yaoundé");
        user.setPasswordHash(passwordEncoder.encode(cfg.getPassword()));
        user.setTotpSecretEnc(null);
        user.setVerified(true);
        user.setPartnerCertified(true);
        user.setActive(true);
        userRepository.save(user);

        log.info("Compte bootstrap DEV prêt : username='{}', role=SUPER_ADMIN (TOTP désactivé en dev)", username);
    }
}
