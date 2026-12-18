package com.cms.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * One lookup on the public verification page. The certificate is kept as a plain id, not a foreign key,
 * so the record of the lookup survives if the certificate is later deleted.
 */
@Entity
@Table(indexes = @Index(name = "idx_online_verification_certificate", columnList = "certificateId"))
public class OnlineVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The code as typed (normalised when possible). */
    @Column(length = 40)
    private String code;

    private Integer certificateId;

    private Integer studentId;

    private boolean found;

    /** Optional: the organisation that did the check, as they entered it. */
    @Column(length = 150)
    private String organization;

    @Column(length = 64)
    private String ipAddress;

    @Column(length = 300)
    private String userAgent;

    @Column(nullable = false)
    private LocalDateTime checkedAt;

    public OnlineVerification() {
    }

    public OnlineVerification(String code, Certificate certificate, String organization, String ipAddress, String userAgent) {
        this.code = code;
        this.found = certificate != null;
        if (certificate != null) {
            this.certificateId = certificate.getCertificateId();
            this.studentId = certificate.getStudentId() == null ? null : certificate.getStudentId().getStudentId();
        }
        this.organization = organization;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.checkedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public Integer getCertificateId() {
        return certificateId;
    }

    public Integer getStudentId() {
        return studentId;
    }

    public boolean isFound() {
        return found;
    }

    public String getOrganization() {
        return organization;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public LocalDateTime getCheckedAt() {
        return checkedAt;
    }
}
