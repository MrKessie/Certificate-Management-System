package com.cms.Service;

import com.cms.Model.AcademicYear;
import com.cms.Repository.AcademicYearRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.logging.Logger;

@Service
public class AcademicYearService {
    private static final Logger logger = Logger.getLogger(AcademicYearService.class.getName());

    @Autowired
    AcademicYearRepository academicYearRepository;
    // Adds Academic Year.
    public AcademicYear addAcademicYear(String year) {
        if  (academicYearRepository.existsByAcademicYear(year)) {
            return null;
        }
        AcademicYear academicYear = new AcademicYear();
        academicYear.setAcademicYear(year);
        academicYearRepository.save(academicYear);
        return academicYear;
    }
    // Imports Academic Year.
    public AcademicYearImportResult importAcademicYear(MultipartFile file) throws IOException {
        List<AcademicYear> academicYears = importExcelFile(file);
        List<AcademicYear> addedAcademicYears = new ArrayList<>();
        Map<String, String> notAddedAcademicYears = new HashMap<>();

        for (AcademicYear academicYear : academicYears) {
            int academicYearId = academicYear.getId();
            String year = academicYear.getAcademicYear();

            if (academicYearRepository.existsByAcademicYear(year)) {
                notAddedAcademicYears.put(year, "Academic Year  already exist.");
            } else {
                academicYearRepository.save(academicYear);
                addedAcademicYears.add(academicYear);
            }
        }

        return new AcademicYearImportResult(addedAcademicYears, notAddedAcademicYears);
    }

    // Imports Excel File.
    public List<AcademicYear> importExcelFile(MultipartFile file) throws IOException {
        List<AcademicYear> academicYears = new ArrayList<>();
        try (InputStream inputStream = file.getInputStream()) {
            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();
            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                if (row.getRowNum() == 0) {
                        continue;
                    }
                AcademicYear academicYear = new AcademicYear();
                academicYear.setAcademicYear(row.getCell(0).getStringCellValue());

                academicYears.add(academicYear);
            }
        }
        return academicYears;
    }
    // Checks exists By Academic Year.
    public boolean existsByAcademicYear(String academicYear) {
        return academicYearRepository.existsByAcademicYear(academicYear);
    }
    // Handles academic Year List.
    public List<AcademicYear> academicYearList() {
        return academicYearRepository.findAll();
    }
    // Checks exist By Academic Year Id.
    public boolean existByAcademicYearId(int academicYearId) {
        return academicYearRepository.existsById(academicYearId);
    }
    // Deletes Academic Year.
    public boolean deleteAcademicYear(int academicYearId) {
        if (academicYearRepository.existsById(academicYearId)) {
            academicYearRepository.deleteById(academicYearId);
            return true;
        }
        return false;
    }
    // Updates an item.
    public void update(AcademicYear academicYear) {
        academicYearRepository.save(academicYear);
    }
    // Gets Academic Year By Id.
    public Optional<AcademicYear> getAcademicYearById(int academicYearId) {
        return Optional.of(academicYearRepository.getById(academicYearId));
    }
    // Finds By Id.
    public AcademicYear findById(int id) {
        return academicYearRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Invalid academic year ID: " + id));
    }
    // Updates an item.
    public void update(int id, String updatedAcademicYear) {
        AcademicYear existingAcademicYear = findById(id);
        existingAcademicYear.setAcademicYear(updatedAcademicYear);
        existingAcademicYear.setDateEdited(LocalDateTime.now());
        academicYearRepository.save(existingAcademicYear);
    }
    // Deletes an item.
    public void delete(int id) {
        academicYearRepository.deleteById(id);
    }
    // Returns total Academic Years.
    public long totalAcademicYears() {
        return academicYearRepository.count();
    }
    // Updates Academic Year.
    public AcademicYear updateAcademicYear(AcademicYear academicYear) {
        AcademicYear editeAcademicYear = academicYearRepository.findById(academicYear.getId())
                .orElseThrow(() -> new RuntimeException("Academic Year not found"));

        academicYear.setAcademicYear(academicYear.getAcademicYear());
        academicYear.setDateEdited(LocalDateTime.now());

        return academicYearRepository.save(academicYear);
    }

}
