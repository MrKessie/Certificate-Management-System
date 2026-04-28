package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class CertificateIssue {

    @Id
    @GeneratedValue(strategy= GenerationType.IDENTITY)
    private int issueId;

    private String collectorName;

    @ManyToOne
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_issue",
            foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User userId;

    @ManyToOne
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_student_issue",
            foreignKeyDefinition = "FOREIGN KEY (student_id) REFERENCES student(student_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Student studentId;

    @Lob
    @Column(columnDefinition = "LONGBLOB")
    private byte[] signature;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateIssued;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Gets Issue Id.
    public int getIssueId() {
        return issueId;
    }

    // Sets Issue Id.
    public void setIssueId(int issueId) {
        this.issueId = issueId;
    }

    // Gets Student Id.
    public Student getStudentId() {
        return studentId;
    }

    // Sets Student Id.
    public void setStudentId(Student studentId) {
        this.studentId = studentId;
    }

    // Gets Collector Name.
    public String getCollectorName() {
        return collectorName;
    }

    // Sets Collector Name.
    public void setCollectorName(String collectorName) {
        this.collectorName = collectorName;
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

    // Gets Date Issued.
    public LocalDateTime getDateIssued() {
        return dateIssued;
    }

    // Sets Date Issued.
    public void setDateIssued(LocalDateTime dateIssued) {
        this.dateIssued = dateIssued;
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
