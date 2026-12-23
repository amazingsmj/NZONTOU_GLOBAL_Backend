package cm.nzountou.global.modules.travel;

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
@RequestMapping("/api/v1/travel")
public class TravelController {

    private final TravelService travelService;

    public TravelController(TravelService travelService) {
        this.travelService = travelService;
    }

    @GetMapping
    public List<TravelDtos.TravelOfferResponse> search(
            @RequestParam(required = false) ProgramType programType,
            @RequestParam(required = false) String destinationCountry,
            @RequestParam(required = false) String departureCity,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return travelService.search(programType, destinationCountry, departureCity, page, size);
    }

    @GetMapping("/{refCode}")
    public TravelDtos.TravelOfferResponse getByRef(
            @PathVariable String refCode,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return travelService.getByRefCode(refCode, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public TravelDtos.TravelOfferResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody TravelDtos.CreateTravelOfferRequest req
    ) {
        return travelService.create(principal, req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public TravelDtos.TravelOfferResponse update(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody TravelDtos.UpdateTravelOfferRequest req
    ) {
        return travelService.update(id, principal, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        travelService.delete(id, principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public TravelDtos.TravelOfferResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody TravelDtos.UpdateTravelStatusRequest req
    ) {
        return travelService.updateStatus(id, principal, req.status());
    }

    @PostMapping("/{refCode}/files")
    @ResponseStatus(HttpStatus.CREATED)
    public TravelDtos.TravelFileResponse createFile(
            @PathVariable String refCode,
            @Valid @RequestBody TravelDtos.CreateTravelFileRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return travelService.createFile(refCode, req, principal);
    }

    @GetMapping("/{offerId}/files")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public List<TravelDtos.TravelFileResponse> listFiles(
            @PathVariable UUID offerId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return travelService.listFiles(offerId, principal);
    }

    @PatchMapping("/files/{fileId}/stage")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public TravelDtos.TravelFileResponse updateFileStage(
            @PathVariable UUID fileId,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody TravelDtos.UpdateTravelFileStageRequest req
    ) {
        return travelService.updateFileStage(fileId, principal, req.stage());
    }
}
