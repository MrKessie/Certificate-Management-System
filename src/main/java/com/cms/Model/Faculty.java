package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class Faculty {

    @Id
    @Column(unique = true)
    private int facultyId;

    @Column(unique = true)
    private String facultyName;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime dateAdded;

    @Column(nullable = false, updatable = true)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Handles Faculty.
    public Faculty() {
    }

    // Handles Faculty.
    public Faculty(int facultyId) {
        this.facultyId = facultyId;
    }

    // Gets Faculty Id.
    public int getFacultyId() {
        return facultyId;
    }

    // Sets Faculty Id.
    public void setFacultyId(int facultyId) {
        this.facultyId = facultyId;
    }

    // Gets Faculty Name.
    public String getFacultyName() {
        return facultyName;
    }

    // Sets Faculty Name.
    public void setFacultyName(String facultyName) {
        this.facultyName = facultyName;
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
}
