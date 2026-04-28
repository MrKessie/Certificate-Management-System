package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class CertificateVerify {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int verificationId;

    @ManyToOne
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_verify",
            foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User userId;
    @ManyToOne
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_student_verify",
            foreignKeyDefinition = "FOREIGN KEY (student_id) REFERENCES student(student_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Student student;

    private String employer;
    private String organization;
    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] signature;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateVerified;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Gets Verification Id.
    public int getVerificationId() {
        return verificationId;
    }

    // Sets Verification Id.
    public void setVerificationId(int verificationId) {
        this.verificationId = verificationId;
    }

    // Gets Student.
    public Student getStudent() {
        return student;
    }

    // Sets Student.
    public void setStudent(Student student) {
        this.student = student;
    }

    // Gets Employer.
    public String getEmployer() {
        return employer;
    }

    // Sets Employer.
    public void setEmployer(String employer) {
        this.employer = employer;
    }

    // Gets User Id.
    public User getUserId() {
        return userId;
    }

    // Sets User Id.
    public void setUserId(User userId) {
        this.userId = userId;
    }

    // Gets Signature.
    public byte[] getSignature() {
        return signature;
    }

    // Sets Signature.
    public void setSignature(byte[] signature) {
        this.signature = signature;
    }

    // Gets Organization.
    public String getOrganization() {
        return organization;
    }

    // Sets Organization.
    public void setOrganization(String organization) {
        this.organization = organization;
    }

    // Gets Date Verified.
    public LocalDateTime getDateVerified() {
        return dateVerified;
    }

    // Sets Date Verified.
    public void setDateVerified(LocalDateTime dateVerified) {
        this.dateVerified = dateVerified;
    }

    // Gets Date Edited.
    public LocalDateTime getDateEdited() {
        return dateEdited;
    }

    // Sets Date Edited.
    public void setDateEdited(LocalDateTime dateEdited) {
        this.dateEdited = dateEdited;
    }
}
