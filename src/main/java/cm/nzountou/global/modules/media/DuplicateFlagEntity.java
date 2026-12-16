package cm.nzountou.global.modules.media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "media_db", name = "duplicate_flags")
public class DuplicateFlagEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "domain", nullable = false)
    private ServiceDomain domain;

    @Column(name = "source_entity_id", nullable = false)
    private UUID sourceEntityId;

    @Column(name = "suspect_entity_id", nullable = false)
    private UUID suspectEntityId;

    @Column(name = "similarity_score", nullable = false)
    private short similarityScore;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public UUID getId() { return id; }
    public ServiceDomain getDomain() { return domain; }
    public void setDomain(ServiceDomain domain) { this.domain = domain; }
    public UUID getSourceEntityId() { return sourceEntityId; }
    public void setSourceEntityId(UUID sourceEntityId) { this.sourceEntityId = sourceEntityId; }
    public UUID getSuspectEntityId() { return suspectEntityId; }
    public void setSuspectEntityId(UUID suspectEntityId) { this.suspectEntityId = suspectEntityId; }
    public short getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(short similarityScore) { this.similarityScore = similarityScore; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
