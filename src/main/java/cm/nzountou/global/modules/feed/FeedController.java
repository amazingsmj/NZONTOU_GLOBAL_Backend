package cm.nzountou.global.modules.feed;

import cm.nzountou.global.modules.iam.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
public class FeedController {

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping("/api/v1/feed")
    public List<FeedDtos.FeedItemResponse> listFeed(
            @RequestParam(required = false) PillarCode pillar,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String neighborhood,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean includeClosed,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return feedService.searchFeed(pillar, city, neighborhood, maxPrice, q, includeClosed, page, size);
    }

    @GetMapping("/api/v1/feed/{refOrSlug}")
    public FeedDtos.FeedItemResponse getFeedItem(@PathVariable String refOrSlug) {
        return feedService.getByRefOrSlug(refOrSlug);
    }

    @PostMapping("/api/v1/feed/{refCode}/wa-click")
    public Map<String, Object> recordWaClick(@PathVariable String refCode, HttpServletRequest httpRequest) {
        int clicks = feedService.recordWaClick(refCode, httpRequest.getRemoteAddr());
        return Map.of("refCode", refCode, "waClicks", clicks);
    }

    @PostMapping("/api/v1/feed/{refCode}/report-unavailable")
    public FeedDtos.ReportUnavailableResponse reportUnavailable(
            @PathVariable String refCode,
            @Valid @RequestBody(required = false) FeedDtos.ReportUnavailableRequest req,
            @AuthenticationPrincipal AuthenticatedUser principal,
            HttpServletRequest httpRequest
    ) {
        return feedService.reportUnavailable(refCode, req, principal, httpRequest.getRemoteAddr());
    }

    @GetMapping("/r/{refCode}")
    public ResponseEntity<Void> shortRedirect(@PathVariable String refCode) {
        String target = feedService.resolveRedirectTarget(refCode);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, URI.create(target).toString())
                .build();
    }
}
