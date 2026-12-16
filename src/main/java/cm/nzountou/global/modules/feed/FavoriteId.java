package cm.nzountou.global.modules.feed;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class FavoriteId implements Serializable {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "feed_item_id", nullable = false)
    private UUID feedItemId;

    public FavoriteId() {
    }

    public FavoriteId(UUID userId, UUID feedItemId) {
        this.userId = userId;
        this.feedItemId = feedItemId;
    }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public UUID getFeedItemId() { return feedItemId; }
    public void setFeedItemId(UUID feedItemId) { this.feedItemId = feedItemId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FavoriteId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(feedItemId, that.feedItemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, feedItemId);
    }
}
