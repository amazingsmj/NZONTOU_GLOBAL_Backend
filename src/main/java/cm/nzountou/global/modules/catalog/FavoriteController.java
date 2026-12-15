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
@RequestMapping("/api/v1/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogDtos.FavoriteResponse add(
            @Valid @RequestBody CatalogDtos.AddFavoriteRequest req,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return favoriteService.add(actor.id(), req.listingId());
    }

    @GetMapping
    public List<CatalogDtos.FavoriteResponse> list(@AuthenticationPrincipal AuthenticatedUser actor) {
        return favoriteService.list(actor.id());
    }

    @DeleteMapping("/{listingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID listingId, @AuthenticationPrincipal AuthenticatedUser actor) {
        favoriteService.remove(actor.id(), listingId);
    }
}
