package cm.nzountou.global.modules.ps;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ps")
public class PsController {

    private final PsService psService;

    public PsController(PsService psService) {
        this.psService = psService;
    }

    @GetMapping
    public List<PsDtos.ServicePackageResponse> search(
            @RequestParam(required = false) ServiceCategory category,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return psService.search(category, city, page, size);
    }

    @GetMapping("/{refCode}")
    public PsDtos.ServicePackageResponse getByRef(
            @PathVariable String refCode,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return psService.getByRefCode(refCode, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public PsDtos.ServicePackageResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PsDtos.CreateServicePackageRequest req
    ) {
        return psService.create(principal, req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public PsDtos.ServicePackageResponse update(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PsDtos.UpdateServicePackageRequest req
    ) {
        return psService.update(id, principal, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        psService.delete(id, principal);
    }

    @DeleteMapping("/{packageId}/options/{optionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void deleteOption(
            @PathVariable UUID packageId,
            @PathVariable UUID optionId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        psService.deleteOption(packageId, optionId, principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public PsDtos.ServicePackageResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PsDtos.UpdatePsStatusRequest req
    ) {
        return psService.updateStatus(id, principal, req.status());
    }

    @PostMapping("/{packageId}/options")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public PsDtos.ServiceOptionResponse addOption(
            @PathVariable UUID packageId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody PsDtos.CreateOptionInput req
    ) {
        return psService.addOption(packageId, principal, req);
    }

    @PostMapping("/{refCode}/quote")
    public PsDtos.QuoteResponse calculateQuote(
            @PathVariable String refCode,
            @Valid @RequestBody(required = false) PsDtos.CalculateQuoteRequest req
    ) {
        return psService.calculateQuote(refCode, req);
    }
}
