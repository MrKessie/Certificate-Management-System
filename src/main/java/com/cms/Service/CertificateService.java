package com.cms.Service;

import com.cms.Model.Certificate;
import com.cms.Model.Student;
import com.cms.Repository.*;
import com.cms.VerificationResults;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CertificateService {

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    ProgrammeRepository programmeRepository;

    @Autowired
    DepartmentRepository departmentRepository;

    @Autowired
    AcademicYearRepository academicYearRepository;

    @Autowired
    StudentService studentService;
    // Adds Certificate.
    public Certificate addCertificate(Certificate certificate) {
        if (certificateRepository.existsById(certificate.getCertificateId())) {
            return null; 
        }

        certificate.setDateAdded(LocalDateTime.now());
        certificate.setDateEdited(LocalDateTime.now());
        return certificateRepository.save(certificate);
    }

    // Handles all Certificate Lis.
    public List<Certificate> allCertificateLis() {
        return certificateRepository.findAll();
    }

    // Checks exists By Certificate Path.
    public boolean existsByCertificatePath(String certificatePath) {
        return certificateRepository.existsByCertificatePath(certificatePath);
    }

    // Checks exists By Certificate Id.
    public boolean existsByCertificateId(int certificateId) {
        return certificateRepository.existsById(certificateId);
    }

    // Deletes Certificate.
    public boolean deleteCertificate(int certificateId) {
        if (certificateRepository.existsById(certificateId)) {
            certificateRepository.deleteById(certificateId);
            return true;
        }
        return false;
    }
    // Finds By Student Id.
    public Optional<Certificate> findByStudentId(Student studentId) {
        return certificateRepository.findByStudentId(studentId);
    }

    // Gets All Certificates.
    public List<Certificate> getAllCertificates() {
        return certificateRepository.findAll();
    }
    // Handles bulk Verify.
    public List<VerificationResults> bulkVerify(List<Integer> studentIds) {
        List<VerificationResults> results = new ArrayList<>();

        for (Integer studentId : studentIds) {
            Student student = studentService.findByStudentId(studentId);
            VerificationResults result = new VerificationResults();
            result.setStudentId(studentId);

            if (student != null && !student.getCertificates().isEmpty()) {
                result.setCertificateFound(true);
                result.setCertificatePath(student.getCertificates().get(0).getCertificatePath());
            } else {
                result.setCertificateFound(false);
            }

            results.add(result);
        }

        return results;
    }

    // Handles parse Excel File.
    public List<Integer> parseExcelFile(MultipartFile file) throws Exception {
        List<Integer> studentIds = new ArrayList<>();

        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
                Cell cell = row.getCell(0);
                if (cell != null && cell.getCellType() == CellType.NUMERIC) {
                    studentIds.add((int) cell.getNumericCellValue());
                }
            }
        }

        return studentIds;
    }

    // Imports Certificates.
    public List<Map<String, Object>> importCertificates(MultipartFile file) throws IOException {
        List<Map<String, Object>> results = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
                if (row.getRowNum() == 0) continue; 

                Map<String, Object> result = new HashMap<>();
                int certificateId = (int) row.getCell(0).getNumericCellValue();

                if (certificateRepository.existsById(certificateId)) {
                    result.put("status", "error");
                    result.put("message", "Certificate with ID " + certificateId + " already exists.");
                } else {
                    Certificate certificate = createCertificateFromRow(row);
                    certificateRepository.save(certificate);
                    result.put("status", "success");
                    result.put("message", "Certificate with ID " + certificateId + " imported successfully.");
                }

                results.add(result);
            }
        }

        return results;
    }

    // Handles create Certificate From Row.
    private Certificate createCertificateFromRow(Row row) {
        Certificate certificate = new Certificate();
        certificate.setCertificateId((int) row.getCell(0).getNumericCellValue());
        certificate.setStudentId(studentRepository.findById((int) row.getCell(1).getNumericCellValue()).orElse(null));
        certificate.setStudentName(row.getCell(2).getStringCellValue());
        certificate.setProgramme(programmeRepository.findById((int) row.getCell(3).getNumericCellValue()).orElse(null));
        certificate.setAcademicYear(academicYearRepository.findById((int) row.getCell(4).getNumericCellValue()).orElse(null));
        certificate.setDepartment(departmentRepository.findById((int) row.getCell(5).getNumericCellValue()).orElse(null));
        certificate.setGraduateClass(row.getCell(6).getStringCellValue());
        certificate.setCertificatePath(row.getCell(7).getStringCellValue());
        certificate.setDateAdded(LocalDateTime.now());
        certificate.setDateEdited(LocalDateTime.now());
        return certificate;
    }
    // Returns total Certificates.
    public long totalCertificates() {
        return certificateRepository.count();
    }

}
