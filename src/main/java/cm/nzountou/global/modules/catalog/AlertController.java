package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.modules.auth.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.AlertResponse create(
            @Valid @RequestBody CatalogDtos.CreateAlertRequest req,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return alertService.create(actor.id(), req);
    }

    @GetMapping
    public List<CatalogDtos.AlertResponse> list(@AuthenticationPrincipal AuthenticatedUser actor) {
        return alertService.list(actor.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser actor) {
        alertService.delete(actor.id(), id);
    }
}
