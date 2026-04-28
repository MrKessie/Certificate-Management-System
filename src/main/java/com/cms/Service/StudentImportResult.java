package com.cms.Service;

import com.cms.Model.Student;

import java.util.List;
import java.util.Map;

public class StudentImportResult {
    private List<Student> addedStudent;
    private Map<Integer, String> notAddedStudent;
    // Handles Student Import Result.
    public StudentImportResult(List<Student> addedStudent, Map<Integer, String> notAddedStudent) {
        this.addedStudent = addedStudent;
        this.notAddedStudent = notAddedStudent;
    }

    // Gets Added Student.
    public List<Student> getAddedStudent() {
        return addedStudent;
    }

    // Sets Added Student.
    public void setAddedStudent(List<Student> addedStudent) {
        this.addedStudent = addedStudent;
    }

    // Gets Not Added Student.
    public Map<Integer, String> getNotAddedStudent() {
        return notAddedStudent;
    }

    // Sets Not Added Student.
    public void setNotAddedStudent(Map<Integer, String> notAddedStudent) {
        this.notAddedStudent = notAddedStudent;
    }
}
