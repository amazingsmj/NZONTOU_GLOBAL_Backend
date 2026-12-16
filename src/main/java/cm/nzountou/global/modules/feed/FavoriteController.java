package cm.nzountou.global.modules.feed;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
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
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final RetentionAndLeadService service;

    public FavoriteController(RetentionAndLeadService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedDtos.FavoriteResponse add(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody FeedDtos.FavoriteRequest req
    ) {
        return service.addFavorite(principal.id(), req.feedItemId());
    }

    @GetMapping
    public List<FeedDtos.FavoriteResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return service.listFavorites(principal.id());
    }

    @DeleteMapping("/{feedItemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID feedItemId
    ) {
        service.removeFavorite(principal.id(), feedItemId);
    }
}
