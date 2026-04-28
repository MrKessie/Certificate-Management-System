package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
public class AcademicYear {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(nullable = false, unique = true)
    private String academicYear;

    @OneToMany(mappedBy = "academicYear")
    private Set<Certificate> certificates;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime dateAdded;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Gets Id.
    public int getId() {
        return id;
    }

    // Sets Id.
    public void setId(int id) {
        this.id = id;
    }

    // Gets Academic Year.
    public String getAcademicYear() {
        return academicYear;
    }

    // Sets Academic Year.
    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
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
