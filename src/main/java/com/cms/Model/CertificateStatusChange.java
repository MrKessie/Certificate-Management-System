package com.cms.Model;

import com.cms.Enum.CertificateStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** One step in a certificate's history: who moved it from one status to another, and when. */
@Entity
public class CertificateStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "certificate_id", nullable = false, foreignKey = @ForeignKey(name = "fk_status_change_certificate",
            foreignKeyDefinition = "FOREIGN KEY (certificate_id) REFERENCES certificate(certificate_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    @JsonIgnore
    private Certificate certificate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CertificateStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private CertificateStatus toStatus;

    @ManyToOne
    @JoinColumn(name = "changed_by", foreignKey = @ForeignKey(name = "fk_status_change_user",
            foreignKeyDefinition = "FOREIGN KEY (changed_by) REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE SET NULL"))
    @JsonIgnore
    private User changedBy;

    @Column(length = 500)
    private String note;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    public CertificateStatusChange() {
    }

    public CertificateStatusChange(Certificate certificate, CertificateStatus fromStatus, CertificateStatus toStatus,
                                   User changedBy, String note) {
        this.certificate = certificate;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.note = note;
        this.changedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Certificate getCertificate() {
        return certificate;
    }

    public int getCertificateId() {
        return certificate.getCertificateId();
    }

    public CertificateStatus getFromStatus() {
        return fromStatus;
    }

    public CertificateStatus getToStatus() {
        return toStatus;
    }

    public User getChangedBy() {
        return changedBy;
    }

    /** Name shown in the history; the user may since have been deleted. */
    public String getChangedByName() {
        return changedBy == null ? null : changedBy.getFullName();
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
