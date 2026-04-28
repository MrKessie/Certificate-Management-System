package com.cms.Model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;  

    private boolean isRead;  

    private LocalDateTime timestamp;

    // Gets Id.
    public int getId() {
        return id;
    }

    // Sets Id.
    public void setId(int id) {
        this.id = id;
    }

    // Gets Message.
    public Message getMessage() {
        return message;
    }

    // Sets Message.
    public void setMessage(Message message) {
        this.message = message;
    }

    // Gets User.
    public User getUser() {
        return user;
    }

    // Sets User.
    public void setUser(User user) {
        this.user = user;
    }

    // Checks is Read.
    public boolean isRead() {
        return isRead;
    }

    // Sets Read.
    public void setRead(boolean read) {
        isRead = read;
    }

    // Gets Timestamp.
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    // Sets Timestamp.
    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
