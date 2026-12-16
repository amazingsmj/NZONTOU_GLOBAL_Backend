package cm.nzountou.global.modules.feed;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(schema = "feed_db", name = "favorites")
public class FavoriteEntity {

    @EmbeddedId
    private FavoriteId id;

    @Column(name = "saved_price_fcfa")
    private Long savedPriceFcfa;

    public FavoriteId getId() { return id; }
    public void setId(FavoriteId id) { this.id = id; }
    public Long getSavedPriceFcfa() { return savedPriceFcfa; }
    public void setSavedPriceFcfa(Long savedPriceFcfa) { this.savedPriceFcfa = savedPriceFcfa; }
}
