package cm.nzountou.global.modules.auth;

import cm.nzountou.global.domain.enums.AuthSurface;
import cm.nzountou.global.domain.enums.UserRole;

import java.util.UUID;

public record AuthenticatedUser(
        UUID id,
        String phoneE164,
        UserRole role,
        AuthSurface surface
) {
    public boolean isAdminOrAbove() {
        return role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN;
    }
}
