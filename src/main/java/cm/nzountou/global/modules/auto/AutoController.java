package cm.nzountou.global.modules.auto;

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
@RequestMapping("/api/v1/auto")
public class AutoController {

    private final AutoService autoService;

    public AutoController(AutoService autoService) {
        this.autoService = autoService;
    }

    @GetMapping
    public List<AutoDtos.VehicleResponse> search(
            @RequestParam(required = false) AutoCategory category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) SteeringSide steering,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return autoService.search(category, brand, steering, city, maxPrice, page, size);
    }

    @GetMapping("/{refCode}")
    public AutoDtos.VehicleResponse getByRef(
            @PathVariable String refCode,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return autoService.getByRefCode(refCode, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public AutoDtos.VehicleResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AutoDtos.CreateVehicleRequest req
    ) {
        return autoService.create(principal, req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public AutoDtos.VehicleResponse update(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AutoDtos.UpdateVehicleRequest req
    ) {
        return autoService.update(id, principal, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        autoService.delete(id, principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public AutoDtos.VehicleResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AutoDtos.UpdateAutoStatusRequest req
    ) {
        return autoService.updateStatus(id, principal, req.status());
    }
}
