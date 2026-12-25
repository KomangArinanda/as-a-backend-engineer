package lab.idp.toko.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;

@Entity
@Table(name = "audit_log")
@Getter
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String aksi;

    private String detail;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    protected AuditLog() {}

    public AuditLog(String aksi, String detail) {
        this.aksi = aksi;
        this.detail = detail;
        this.createdAt = OffsetDateTime.now();
    }
}
