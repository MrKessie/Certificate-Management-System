package com.cms.Service;

import com.cms.Model.Faculty;

import java.util.List;
import java.util.Map;

public class FacultyImportResult {
    private List<Faculty> addedFaculties;
    private Map<Integer, String> notAddedFaculties;

    // Handles Faculty Import Result.
    public FacultyImportResult(List<Faculty> addedFaculties, Map<Integer, String> notAddedFaculties) {
        this.addedFaculties = addedFaculties;
        this.notAddedFaculties = notAddedFaculties;
    }

    // Gets Added Faculties.
    public List<Faculty> getAddedFaculties() {
        return addedFaculties;
    }

    // Sets Added Faculties.
    public void setAddedFaculties(List<Faculty> addedFaculties) {
        this.addedFaculties = addedFaculties;
    }

    // Gets Not Added Faculties.
    public Map<Integer, String> getNotAddedFaculties() {
        return notAddedFaculties;
    }

    // Sets Not Added Faculties.
    public void setNotAddedFaculties(Map<Integer, String> notAddedFaculties) {
        this.notAddedFaculties = notAddedFaculties;
    }
}
