package cm.nzountou.global.modules.events;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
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
@RequestMapping("/api/v1/events")
public class EventsController {

    private final EventsService eventsService;

    public EventsController(EventsService eventsService) {
        this.eventsService = eventsService;
    }

    @GetMapping
    public List<EventsDtos.EventOfferResponse> search(
            @RequestParam(required = false) EventCategory category,
            @RequestParam(required = false) String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return eventsService.search(category, city, page, size);
    }

    @GetMapping("/{refCode}")
    public EventsDtos.EventOfferResponse getByRef(
            @PathVariable String refCode,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return eventsService.getByRefCode(refCode, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public EventsDtos.EventOfferResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody EventsDtos.CreateEventOfferRequest req
    ) {
        return eventsService.create(principal, req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public EventsDtos.EventOfferResponse update(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody EventsDtos.UpdateEventOfferRequest req
    ) {
        return eventsService.update(id, principal, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        eventsService.delete(id, principal);
    }

    @GetMapping("/{eventId}/registrations")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public List<EventsDtos.RegistrationResponse> listRegistrations(
            @PathVariable UUID eventId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return eventsService.listRegistrations(eventId, principal);
    }

    @PostMapping("/registrations/verify-qr")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public EventsDtos.RegistrationResponse verifyQr(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody EventsDtos.VerifyQrRequest req
    ) {
        return eventsService.verifyAndCheckInQr(req.qrCodeToken(), principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public EventsDtos.EventOfferResponse updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody EventsDtos.UpdateEventStatusRequest req
    ) {
        return eventsService.updateStatus(id, principal, req.status());
    }

    @PostMapping("/{refCode}/registrations")
    @ResponseStatus(HttpStatus.CREATED)
    public EventsDtos.RegistrationResponse register(
            @PathVariable String refCode,
            @Valid @RequestBody EventsDtos.RegisterEventRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest httpRequest
    ) {
        return eventsService.register(refCode, req, principal, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/registrations/{registrationId}/confirm")
    @PreAuthorize("hasAnyRole('PARTNER','ADMIN','SUPER_ADMIN')")
    public EventsDtos.RegistrationResponse confirmRegistration(
            @PathVariable UUID registrationId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return eventsService.confirmRegistration(registrationId, principal);
    }

    @PatchMapping("/registrations/{registrationId}/cancel")
    @PreAuthorize("isAuthenticated()")
    public EventsDtos.RegistrationResponse cancelRegistration(
            @PathVariable UUID registrationId,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return eventsService.cancelRegistration(registrationId, principal);
    }
}
