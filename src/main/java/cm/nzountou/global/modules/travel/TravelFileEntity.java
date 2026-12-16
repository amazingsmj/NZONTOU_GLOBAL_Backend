package cm.nzountou.global.modules.travel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "travel_db", name = "travel_files")
public class TravelFileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "travel_offer_id", nullable = false)
    private UUID travelOfferId;

    @Column(name = "applicant_user_id")
    private UUID applicantUserId;

    @Column(name = "applicant_name", nullable = false, length = 120)
    private String applicantName;

    @Column(name = "applicant_phone", nullable = false, length = 20)
    private String applicantPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false)
    private FileStage stage = FileStage.INQUIRY;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTravelOfferId() { return travelOfferId; }
    public void setTravelOfferId(UUID travelOfferId) { this.travelOfferId = travelOfferId; }
    public UUID getApplicantUserId() { return applicantUserId; }
    public void setApplicantUserId(UUID applicantUserId) { this.applicantUserId = applicantUserId; }
    public String getApplicantName() { return applicantName; }
    public void setApplicantName(String applicantName) { this.applicantName = applicantName; }
    public String getApplicantPhone() { return applicantPhone; }
    public void setApplicantPhone(String applicantPhone) { this.applicantPhone = applicantPhone; }
    public FileStage getStage() { return stage; }
    public void setStage(FileStage stage) { this.stage = stage; }
    public Instant getUpdatedAt() { return updatedAt; }
}
