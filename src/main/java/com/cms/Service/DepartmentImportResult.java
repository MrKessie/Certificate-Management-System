package com.cms.Service;

import com.cms.Model.Department;

import java.util.List;
import java.util.Map;

public class DepartmentImportResult {
    private List<Department> addedDepartments;
    private Map<Integer, String> notAddedDepartments;

    // Handles Department Import Result.
    public DepartmentImportResult(List<Department> addedDepartments, Map<Integer, String> notAddedDepartments) {
        this.addedDepartments = addedDepartments;
        this.notAddedDepartments = notAddedDepartments;
    }

    // Gets Added Departments.
    public List<Department> getAddedDepartments() {
        return addedDepartments;
    }

    // Sets Added Departments.
    public void setAddedDepartments(List<Department> addedDepartments) {
        this.addedDepartments = addedDepartments;
    }

    // Gets Not Added Departments.
    public Map<Integer, String> getNotAddedDepartments() {
        return notAddedDepartments;
    }

    // Sets Not Added Departments.
    public void setNotAddedDepartments(Map<Integer, String> notAddedDepartments) {
        this.notAddedDepartments = notAddedDepartments;
    }
}
