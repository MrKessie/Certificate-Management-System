package com.cms.Service;

import com.cms.Model.Programme;

import java.util.List;
import java.util.Map;

public class ProgrammeImportResult {
    private List<Programme> addedProgrammes;
    private Map<Integer, String> notAddedProgrammes;
    // Handles Programme Import Result.
    public ProgrammeImportResult(List<Programme> addedProgrammes, Map<Integer, String> notAddedProgrammes) {
        this.addedProgrammes = addedProgrammes;
        this.notAddedProgrammes = notAddedProgrammes;
    }

    // Gets Added Programmes.
    public List<Programme> getAddedProgrammes() {
        return addedProgrammes;
    }

    // Sets Added Programmes.
    public void setAddedProgrammes(List<Programme> addedProgrammes) {
        this.addedProgrammes = addedProgrammes;
    }

    // Gets Not Added Programmes.
    public Map<Integer, String> getNotAddedProgrammes() {
        return notAddedProgrammes;
    }

    // Sets Not Added Programmes.
    public void setNotAddedProgrammes(Map<Integer, String> notAddedProgrammes) {
        this.notAddedProgrammes = notAddedProgrammes;
    }
}
