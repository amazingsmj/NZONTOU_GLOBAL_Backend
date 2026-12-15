package cm.nzountou.global.modules.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/otp/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AuthDtos.OtpDispatchResponse requestOtp(@Valid @RequestBody AuthDtos.OtpRequest req) {
        return authService.requestOtp(req);
    }

    @PostMapping("/otp/verify")
    public AuthDtos.AuthResponse verifyOtp(
            @Valid @RequestBody AuthDtos.OtpVerifyRequest req,
            HttpServletRequest httpRequest
    ) {
        return authService.verifyOtp(req, clientIp(httpRequest));
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(
            @Valid @RequestBody AuthDtos.LoginRequest req,
            HttpServletRequest httpRequest
    ) {
        return authService.login(req, clientIp(httpRequest));
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(
            @Valid @RequestBody AuthDtos.RefreshRequest req,
            HttpServletRequest httpRequest
    ) {
        return authService.refresh(req, clientIp(httpRequest));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody AuthDtos.LogoutRequest req) {
        authService.logout(req);
    }

    @GetMapping("/me")
    public AuthDtos.UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.me(principal.id());
    }

    private String clientIp(HttpServletRequest req) {
        // S'appuie sur remoteAddr (résolu par server.forward-headers-strategy en prod derrière Cloudflare/Traefik) et borne à 45 chars.
        String addr = req.getRemoteAddr();
        if (addr == null || addr.isBlank()) {
            return "unknown";
        }
        return addr.length() > 45 ? addr.substring(0, 45) : addr;
    }
}
