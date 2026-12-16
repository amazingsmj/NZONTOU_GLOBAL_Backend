package cm.nzountou.global.modules.ps;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(schema = "ps_db", name = "service_options")
public class ServiceOptionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "package_id", nullable = false)
    private UUID packageId;

    @Column(name = "label", nullable = false, length = 120)
    private String label;

    @Column(name = "extra_price_fcfa", nullable = false)
    private long extraPriceFcfa;

    @Column(name = "is_mandatory", nullable = false)
    private boolean mandatory = false;

    public UUID getId() { return id; }
    public UUID getPackageId() { return packageId; }
    public void setPackageId(UUID packageId) { this.packageId = packageId; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public long getExtraPriceFcfa() { return extraPriceFcfa; }
    public void setExtraPriceFcfa(long extraPriceFcfa) { this.extraPriceFcfa = extraPriceFcfa; }
    public boolean isMandatory() { return mandatory; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }
}
