package cm.nzountou.global.modules.feed;

import cm.nzountou.global.common.ModerationOfferProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/admin/offers")
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
public class AdminModerationController {

    private final List<ModerationOfferProvider> providers;

    public AdminModerationController(List<ModerationOfferProvider> providers) {
        this.providers = providers;
    }

    @GetMapping
    public List<ModerationOfferProvider.ModerationOfferSummary> listByStatus(
            @RequestParam(defaultValue = "PENDING") String status,
            @RequestParam(required = false) String pillar,
            @RequestParam(defaultValue = "50") int size
    ) {
        String normalizedStatus = status.trim().toUpperCase(Locale.ROOT);
        String normalizedPillar = (pillar != null && !pillar.isBlank())
                ? pillar.trim().toUpperCase(Locale.ROOT)
                : null;
        int cappedSize = Math.min(Math.max(size, 1), 100);

        return providers.stream()
                .filter(p -> normalizedPillar == null || p.domainName().equalsIgnoreCase(normalizedPillar))
                .flatMap(p -> p.findByStatus(normalizedStatus, cappedSize).stream())
                .sorted(Comparator.comparing(
                        ModerationOfferProvider.ModerationOfferSummary::updatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                ))
                .limit(cappedSize)
                .toList();
    }
}
