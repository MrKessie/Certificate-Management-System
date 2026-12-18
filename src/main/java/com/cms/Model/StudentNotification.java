package com.cms.Model;

import com.cms.Enum.NotificationChannel;
import com.cms.Enum.NotificationOutcome;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** An email or SMS sent (or that could not be sent) to a student. */
@Entity
public class StudentNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_notification_student",
            foreignKeyDefinition = "FOREIGN KEY (student_id) REFERENCES student(student_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    @JsonIgnore
    private Student student;

    private Integer certificateId;

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    private NotificationChannel channel;

    @Column(length = 120)
    private String recipient;

    @Column(length = 1000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    private NotificationOutcome outcome;

    /** Why it was skipped or failed. */
    @Column(length = 500)
    private String detail;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public StudentNotification() {
    }

    public StudentNotification(Student student, Integer certificateId, NotificationChannel channel, String recipient,
                               String message, NotificationOutcome outcome, String detail) {
        this.student = student;
        this.certificateId = certificateId;
        this.channel = channel;
        this.recipient = recipient;
        this.message = message;
        this.outcome = outcome;
        this.detail = detail;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Integer getCertificateId() {
        return certificateId;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public NotificationOutcome getOutcome() {
        return outcome;
    }

    public String getDetail() {
        return detail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
