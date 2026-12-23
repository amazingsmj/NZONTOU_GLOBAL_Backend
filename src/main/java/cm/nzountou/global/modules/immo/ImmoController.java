package cm.nzountou.global.modules.immo;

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
@RequestMapping("/api/v1/immo")
public class ImmoController {

    private final ImmoService immoService;

    public ImmoController(ImmoService immoService) {
        this.immoService = immoService;
    }

    @GetMapping
    public List<ImmoDtos.PropertyResponse> search(
            @RequestParam(required = false) ImmoCategory category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String neighborhood,
            @RequestParam(required = false) LandTitleStatus titleStatus,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return immoService.search(category, city, neighborhood, titleStatus, maxPrice, page, size);
    }

    @GetMapping("/{refCode}")
    public ImmoDtos.PropertyResponse getByRef(
            @PathVariable String refCode,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return immoService.getByRefCode(refCode, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public ImmoDtos.PropertyResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ImmoDtos.CreatePropertyRequest req
    ) {
        return immoService.create(principal, req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public ImmoDtos.PropertyResponse update(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ImmoDtos.UpdatePropertyRequest req
    ) {
        return immoService.update(id, principal, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        immoService.delete(id, principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public ImmoDtos.PropertyResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ImmoDtos.UpdateImmoStatusRequest req
    ) {
        return immoService.updateStatus(id, principal, req.status());
    }
}
