package com.cms.Model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
public class Certificate {

    @Id
    private int certificateId;

    @ManyToOne
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_student_certificate",
            foreignKeyDefinition = "FOREIGN KEY (student_id) REFERENCES student(student_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Student studentId;

    private String studentName;

    @ManyToOne
    @JoinColumn(name = "academic_year_id", foreignKey = @ForeignKey(name = "fk_certificate_academic_year",
            foreignKeyDefinition = "FOREIGN KEY (academic_year_id) REFERENCES academic_year(id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private AcademicYear academicYear;

    @ManyToOne
    @JoinColumn(name = "programme_id", foreignKey = @ForeignKey(name = "fk_certificate_programme",
            foreignKeyDefinition = "FOREIGN KEY (programme_id) REFERENCES programme(programme_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Programme programme;

    @ManyToOne
    @JoinColumn(name = "department_id", foreignKey = @ForeignKey(name = "fk_certificate_department",
            foreignKeyDefinition = "FOREIGN KEY (department_id) REFERENCES department(department_id) ON UPDATE CASCADE ON DELETE CASCADE"))
    private Department department;

    @Column(name = "Class")
    private String graduateClass;

    private String certificatePath;

    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime dateAdded;

    @Column(nullable = false, updatable = false)
    @UpdateTimestamp
    private LocalDateTime dateEdited;

    // Handles Certificate.
    public Certificate() {
    }

    public Certificate(Student studentId, String studentName, AcademicYear academicYear, Programme programme, Department department,
                       String graduateClass, String certificatePath) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.academicYear = academicYear;
        this.programme = programme;
        this.department = department;
        this.graduateClass = graduateClass;
        this.certificatePath = certificatePath;
        this.dateAdded = LocalDateTime.now();
        this.dateEdited = LocalDateTime.now();
    }

    // Gets Certificate Id.
    public int getCertificateId() {
        return certificateId;
    }

    // Sets Certificate Id.
    public void setCertificateId(int certificateId) {
        this.certificateId = certificateId;
    }

    // Gets Student Id.
    public Student getStudentId() {
        return studentId;
    }

    // Sets Student Id.
    public void setStudentId(Student student) {
        this.studentId = student;
    }

    // Gets Student Name.
    public String getStudentName() {
        return studentName;
    }

    // Sets Student Name.
    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    // Gets Academic Year.
    public AcademicYear getAcademicYear() {
        return academicYear;
    }

    // Sets Academic Year.
    public void setAcademicYear(AcademicYear academicYear) {
        this.academicYear = academicYear;
    }

    // Gets Programme.
    public Programme getProgramme() {
        return programme;
    }

    // Sets Programme.
    public void setProgramme(Programme programme) {
        this.programme = programme;
    }

    // Gets Department.
    public Department getDepartment() {
        return department;
    }

    // Sets Department.
    public void setDepartment(Department department) {
        this.department = department;
    }

    // Gets Graduate Class.
    public String getGraduateClass() {
        return graduateClass;
    }

    // Sets Graduate Class.
    public void setGraduateClass(String graduateClass) {
        this.graduateClass = graduateClass;
    }

    // Gets Certificate Path.
    public String getCertificatePath() {
        return certificatePath;
    }

    // Sets Certificate Path.
    public void setCertificatePath(String certificatePath) {
        this.certificatePath = certificatePath;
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

