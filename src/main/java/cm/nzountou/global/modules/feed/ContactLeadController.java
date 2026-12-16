package cm.nzountou.global.modules.feed;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/leads")
public class ContactLeadController {

    private final RetentionAndLeadService service;

    public ContactLeadController(RetentionAndLeadService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedDtos.ContactLeadResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FeedDtos.CreateLeadRequest req
    ) {
        return service.createLead(principal, req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public List<FeedDtos.ContactLeadResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return service.listLeads(principal);
    }

    @PatchMapping("/{leadId}/stage")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public FeedDtos.ContactLeadResponse updateStage(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID leadId,
            @Valid @RequestBody FeedDtos.UpdateLeadStageRequest req
    ) {
        return service.updateLeadStage(principal, leadId, req);
    }
}
