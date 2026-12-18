package com.cms.Service;

import com.cms.Model.*;
import com.cms.Repository.CertificateIssueRepository;
import com.cms.Repository.CertificateRepository;
import com.cms.Repository.StudentRepository;
import com.cms.Repository.UserRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class CertificateIssueService {

    @Autowired
    CertificateIssueRepository certificateIssueRepository;

    @Autowired
    CertificateRepository certificateRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    StudentRepository studentRepository;

    @Autowired
    CertificateStatusService certificateStatusService;


    public CertificateIssue saveIssueDetails(Student studentId, User userId, String collectorName, byte[] signature) {
        if (!studentRepository.existsByStudentId(studentId.getStudentId())) {
            return null;
        }

        CertificateIssue issue = new CertificateIssue();
        issue.setUserId(userId);
        issue.setStudentId(studentId);
        issue.setCollectorName(collectorName);
        issue.setSignature(signature);
        issue.setDateIssued(LocalDateTime.now());
        issue.setDateEdited(LocalDateTime.now());

        certificateIssueRepository.save(issue);
        certificateStatusService.markCollected(studentId, userId, collectorName);

        return issue;
    }


    public List<CertificateIssue> issueList() {
        return certificateIssueRepository.findAll();
    }


    public boolean existsByIssueId(int issueId) {
        return certificateIssueRepository.existsById(issueId);
    }


    public boolean deleteIssueDetail(int issueId) {
        if (certificateIssueRepository.existsById(issueId)) {
            certificateIssueRepository.deleteById(issueId);
            return true;
        }
        return false;
    }

    public Optional<CertificateIssue> findByStudentId(Student studentId) {
        return certificateIssueRepository.findByStudentId(studentId);
    }


    public List<Map<String, Object>> issueBulkCertificates(MultipartFile file, User currentUser) throws IOException {
        List<Map<String, Object>> results = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            for (Row row : sheet) {
//                Cell cell = row.getCell(0);
                int studentId = (int) row.getCell(0).getNumericCellValue();
                // Column 1 (user ID) is ignored: the record is always attributed to the logged-in user.
                String collectorName = row.getCell(2).getStringCellValue();

                // Find the Student entity first
                Optional<Student> student = studentRepository.findById(studentId);
                Map<String, Object> response = new HashMap<>();

                if (student.isPresent()) {
                    // Now use the Student entity to find the certificate
                    Optional<Certificate> certificate = certificateRepository.findByStudentId(student.get());

                    if (certificate.isPresent()) {
                        response.put("exists", true);
                        response.put("studentId", studentId);
                        response.put("name", certificate.get().getStudentName());
                        response.put("programme", certificate.get().getProgramme().getProgrammeName());
                        response.put("department", certificate.get().getDepartment().getDepartmentName());
                        response.put("academicYear", certificate.get().getAcademicYear().getAcademicYear());
                        response.put("classHonours", certificate.get().getGraduateClass());
                        response.put("viewLink", "/certificate/file/" + certificate.get().getCertificateId());

                        CertificateIssue certificateIssue = new CertificateIssue();
                        certificateIssue.setUserId(currentUser);
//                        certificateIssue.setUserId(userRepository.findById(userId).orElseThrow());
                        certificateIssue.setStudentId(student.get());
                        certificateIssue.setCollectorName(collectorName);
                        certificateIssue.setSignature(certificateIssue.getSignature());
                        certificateIssue.setDateIssued(LocalDateTime.now());
                        certificateIssue.setDateEdited(LocalDateTime.now());
                        certificateIssueRepository.save(certificateIssue);
                        certificateStatusService.markCollected(student.get(), currentUser, collectorName);

                    } else {
                        response.put("exists", false);
                        response.put("studentId", studentId);
                        response.put("message", "Certificate not found for existing student");
                    }
                } else {
                    response.put("exists", false);
                    response.put("studentId", studentId);
                    response.put("message", "Student not found");
                }

                results.add(response);
            }
        }
        return results;
    }

    public long totalCertificatesIssued() {
        return certificateIssueRepository.count();
    }

}
