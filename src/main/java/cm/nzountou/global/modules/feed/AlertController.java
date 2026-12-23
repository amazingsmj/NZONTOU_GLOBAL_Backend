package cm.nzountou.global.modules.feed;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final RetentionAndLeadService service;

    public AlertController(RetentionAndLeadService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedDtos.AlertResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FeedDtos.AlertRequest req
    ) {
        return service.createAlert(principal.id(), req);
    }

    @GetMapping
    public List<FeedDtos.AlertResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return service.listAlerts(principal.id());
    }

    @GetMapping("/matches")
    public List<FeedDtos.AlertMatchesResponse> listMatches(@AuthenticationPrincipal AuthenticatedUser principal) {
        return service.listAllAlertMatches(principal.id());
    }

    @GetMapping("/{alertId}/matches")
    public FeedDtos.AlertMatchesResponse getMatches(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID alertId
    ) {
        return service.getAlertMatches(principal.id(), alertId);
    }

    @PatchMapping("/{alertId}")
    public FeedDtos.AlertResponse toggle(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID alertId,
            @Valid @RequestBody FeedDtos.AlertToggleRequest req
    ) {
        return service.toggleAlert(principal.id(), alertId, req.active());
    }

    @DeleteMapping("/{alertId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID alertId
    ) {
        service.deleteAlert(principal.id(), alertId);
    }
}
