package cm.nzountou.global.modules.iam;

import cm.nzountou.global.config.NzountouProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
public class JwtService {

    public static final long ACCESS_TOKEN_TTL_SECONDS = 900L; // 15 minutes
    private static final String JWT_ISSUER = "nzountou-global-api";
    private static final String JWT_AUDIENCE = "nzountou-global-clients";
    private final SecretKey signingKey;

    public JwtService(NzountouProperties properties) {
        byte[] keyBytes = properties.getSecurity().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(UserEntity user, AuthSurface surface) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(JWT_ISSUER)
                .audience().add(JWT_AUDIENCE).and()
                .subject(user.getId().toString())
                .claim("phone", user.getPhoneE164())
                .claim("role", user.getRole().name())
                .claim("surface", surface.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ACCESS_TOKEN_TTL_SECONDS)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Optional<AuthenticatedUser> parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(JWT_ISSUER)
                    .requireAudience(JWT_AUDIENCE)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String sub = claims.getSubject();
            String phone = claims.get("phone", String.class);
            String roleStr = claims.get("role", String.class);
            String surfaceStr = claims.get("surface", String.class);
            if (sub == null || phone == null || roleStr == null || surfaceStr == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedUser(
                    UUID.fromString(sub),
                    phone,
                    UserRole.valueOf(roleStr),
                    AuthSurface.valueOf(surfaceStr)
            ));
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }
}
