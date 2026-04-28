package com.cms;

import com.cms.Model.AcademicYear;
import com.cms.Model.Department;
import com.cms.Model.Programme;

public class CertificateVerificationResult {
    private int studentId;
    private String status;
    private String name;
    private String programme;
    private String department;
    private String academicYear;
    private String graduateClass;
    private String certificatePath;

    // Handles Certificate Verification Result.
    public CertificateVerificationResult(String studentId, String verified, String studentName, Programme programme, Department department, AcademicYear academicYear, String graduateClass) {
    }

    // Gets Student Id.
    public int getStudentId() {
        return studentId;
    }

    // Sets Student Id.
    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    // Gets Status.
    public String getStatus() {
        return status;
    }

    // Sets Status.
    public void setStatus(String status) {
        this.status = status;
    }

    // Gets Name.
    public String getName() {
        return name;
    }

    // Sets Name.
    public void setName(String name) {
        this.name = name;
    }

    // Gets Programme.
    public String getProgramme() {
        return programme;
    }

    // Sets Programme.
    public void setProgramme(String programme) {
        this.programme = programme;
    }

    // Gets Department.
    public String getDepartment() {
        return department;
    }

    // Sets Department.
    public void setDepartment(String department) {
        this.department = department;
    }

    // Gets Academic Year.
    public String getAcademicYear() {
        return academicYear;
    }

    // Sets Academic Year.
    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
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
}
