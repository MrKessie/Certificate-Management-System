package com.cms.Service;

import com.cms.Model.AcademicYear;

import java.util.List;
import java.util.Map;

public class AcademicYearImportResult {
    private List<AcademicYear> addedAcademicYears;
    private Map<String, String> notAddedAcademicYears;
    // Handles Academic Year Import Result.
    public AcademicYearImportResult(List<AcademicYear> addedAcademicYears, Map<String, String> notAddedAcademicYears) {
        this.addedAcademicYears = addedAcademicYears;
        this.notAddedAcademicYears = notAddedAcademicYears;
    }

    // Gets Added Academic Years.
    public List<AcademicYear> getAddedAcademicYears() {
        return addedAcademicYears;
    }

    // Sets Added Academic Years.
    public void setAddedAcademicYears(List<AcademicYear> addedAcademicYears) {
        this.addedAcademicYears = addedAcademicYears;
    }

    // Gets Not Added Academic Years.
    public Map<String, String> getNotAddedAcademicYears() {
        return notAddedAcademicYears;
    }

    // Sets Not Added Academic Years.
    public void setNotAddedAcademicYears(Map<String, String> notAddedAcademicYears) {
        this.notAddedAcademicYears = notAddedAcademicYears;
    }
}
