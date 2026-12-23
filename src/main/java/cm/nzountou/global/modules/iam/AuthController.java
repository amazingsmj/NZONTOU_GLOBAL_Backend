package cm.nzountou.global.modules.iam;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
    public AuthDtos.OtpDispatchResponse requestOtp(
            @Valid @RequestBody AuthDtos.OtpRequest req,
            HttpServletRequest httpRequest
    ) {
        return authService.requestOtp(req, clientIp(httpRequest));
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

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthDtos.AuthResponse register(
            @Valid @RequestBody AuthDtos.RegisterRequest req,
            HttpServletRequest httpRequest
    ) {
        return authService.register(req, clientIp(httpRequest));
    }

    @GetMapping("/me")
    public AuthDtos.UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.me(principal.id());
    }

    @PatchMapping("/me")
    public AuthDtos.UserProfileResponse updateProfile(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AuthDtos.UpdateProfileRequest req
    ) {
        return authService.updateProfile(principal.id(), req);
    }

    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest req
    ) {
        authService.changePassword(principal.id(), req);
    }

    @PostMapping("/totp/setup")
    public AuthDtos.TotpSetupResponse setupTotp(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AuthDtos.TotpSetupRequest req
    ) {
        return authService.setupTotp(principal.id(), req);
    }

    @PostMapping("/totp/confirm")
    public AuthDtos.UserProfileResponse confirmTotp(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AuthDtos.TotpConfirmRequest req
    ) {
        return authService.confirmTotp(principal.id(), req);
    }

    private String clientIp(HttpServletRequest req) {
        String addr = req.getRemoteAddr();
        if (addr == null || addr.isBlank()) {
            return "unknown";
        }
        return addr.length() > 45 ? addr.substring(0, 45) : addr;
    }
}
