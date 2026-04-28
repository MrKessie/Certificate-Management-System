package com.cms.Model;

import com.cms.Enum.*;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class User {

    @Id
    @Column(unique = true)
    private int userId;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Genders gender;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Roles role;

    private int status;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime dateAdded;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Gets User Id.
    public int getUserId() {
        return userId;
    }

    // Sets User Id.
    public void setUserId(int userId) {
        this.userId = userId;
    }

    // Gets Full Name.
    public String getFullName() {
        return fullName;
    }

    // Sets Full Name.
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    // Gets Gender.
    public Genders getGender() {
        return gender;
    }

    // Sets Gender.
    public void setGender(Genders gender) {
        this.gender = gender;
    }

    // Gets Role.
    public Roles getRole() {
        return role;
    }

    // Sets Role.
    public void setRole(Roles role) {
        this.role = role;
    }

    // Gets Status.
    public int getStatus() {
        return status;
    }

    // Sets Status.
    public void setStatus(int status) {
        this.status = status;
    }

    // Gets Password.
    public String getPassword() {
        return password;
    }

    // Sets Password.
    public void setPassword(String password) {
        this.password = password;
    }

    // Gets Username.
    public String getUsername() {
        return username;
    }

    // Sets Username.
    public void setUsername(String username) {
        this.username = username;
    }

    // Gets Date Added.
    public LocalDateTime getDateAdded() {
        return dateAdded;
    }

    // Sets Date Added.
    public void setDateAdded(LocalDateTime dateAdded) {
        this.dateAdded = dateAdded;
    }

    // Gets Date Edited.
    public LocalDateTime getDateEdited() {
        return dateEdited;
    }

    // Sets Date Edited.
    public void setDateEdited(LocalDateTime dateEdited) {
        this.dateEdited = dateEdited;
    }

    @Override
    // Handles to String.
    public String toString() {
        return "User{" +
                "userId=" + userId +
                '}';
    }
}
