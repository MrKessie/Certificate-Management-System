package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class UserActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(name = "fk_user_activity",
            foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES user(user_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private User user;

    private String action;
    private String details;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime timestamp;

    // Gets User.
    public User getUser() {
        return user;
    }

    // Sets User.
    public void setUser(User user) {
        this.user = user;
    }

    // Gets Action.
    public String getAction() {
        return action;
    }

    // Sets Action.
    public void setAction(String action) {
        this.action = action;
    }

    // Gets Details.
    public String getDetails() {
        return details;
    }

    // Sets Details.
    public void setDetails(String details) {
        this.details = details;
    }

    // Gets Timestamp.
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    // Sets Timestamp.
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    // Gets Id.
    public int getId() {
        return id;
    }

    // Sets Id.
    public void setId(int id) {
        this.id = id;
    }

    @Override
    // Handles to String.
    public String toString() {
        return "UserActivity{" +
                "id=" + id +
                ", user=" + user +
                ", action='" + action + '\'' +
                ", details='" + details + '\'' +
                ", timestamp=" + timestamp +
                '}';
    }
}
