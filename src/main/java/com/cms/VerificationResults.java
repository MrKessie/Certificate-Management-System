package com.cms;

public class VerificationResults {
    private int studentId;
    private boolean certificateFound;
    private String certificatePath;

    // Gets Student Id.
    public int getStudentId() {
        return studentId;
    }

    // Sets Student Id.
    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    // Checks is Certificate Found.
    public boolean isCertificateFound() {
        return certificateFound;
    }

    // Sets Certificate Found.
    public void setCertificateFound(boolean certificateFound) {
        this.certificateFound = certificateFound;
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
