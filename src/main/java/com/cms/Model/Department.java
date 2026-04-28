package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
public class Department {

    @Id
    @Column(unique = true)
    private int departmentId;

    @Column(unique = true)
    private String departmentName;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "faculty_id", foreignKey = @ForeignKey(name = "fk_department_faculty",
            foreignKeyDefinition = "FOREIGN KEY (faculty_id) REFERENCES faculty(faculty_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    Faculty faculty;
    @OneToMany(mappedBy = "department")
    private Set<Certificate> certificates;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime dateAdded;

    @Column(nullable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Handles Department.
    public Department() {
    }

    // Handles Department.
    public Department(int departmentId) {
        this.departmentId = departmentId;
    }

    // Gets Department Id.
    public int getDepartmentId() {
        return departmentId;
    }

    // Sets Department Id.
    public void setDepartmentId(int departmentId) {
        this.departmentId = departmentId;
    }

    // Gets Department Name.
    public String getDepartmentName() {
        return departmentName;
    }

    // Sets Department Name.
    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    // Gets Faculty.
    public Faculty getFaculty() {
        return faculty;
    }

    // Sets Faculty.
    public void setFaculty(Faculty facultyId) {
        this.faculty = facultyId;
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
