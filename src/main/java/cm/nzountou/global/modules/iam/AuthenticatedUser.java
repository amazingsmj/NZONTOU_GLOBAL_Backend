package cm.nzountou.global.modules.iam;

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
