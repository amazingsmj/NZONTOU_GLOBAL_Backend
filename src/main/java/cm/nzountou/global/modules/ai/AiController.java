package cm.nzountou.global.modules.ai;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import cm.nzountou.global.modules.iam.LoginSecurityGuard;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiOfferExtractionService extractionService;
    private final LoginSecurityGuard loginSecurityGuard;

    public AiController(AiOfferExtractionService extractionService, LoginSecurityGuard loginSecurityGuard) {
        this.extractionService = extractionService;
        this.loginSecurityGuard = loginSecurityGuard;
    }

    @PostMapping("/extract-offer")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public AiDtos.ExtractedOfferResponse extractOffer(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AiDtos.ExtractOfferRequest req
    ) {
        loginSecurityGuard.checkRateLimit("ai:extract:" + principal.id(), 30, 900L);
        return extractionService.extract(req.rawText());
    }
}
