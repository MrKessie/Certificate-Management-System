package com.cms.Service;

import com.cms.Model.*;
import com.cms.Repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/** Everything about one student in one place: details, certificates, history, collections and checks. */
@Service
public class StudentProfileService {

    private final StudentRepository studentRepository;
    private final CertificateRepository certificateRepository;
    private final CertificateStatusChangeRepository statusChangeRepository;
    private final CertificateIssueRepository issueRepository;
    private final CertificateVerifyRepository verifyRepository;
    private final StudentNotificationRepository notificationRepository;
    private final OnlineVerificationRepository onlineVerificationRepository;

    public StudentProfileService(StudentRepository studentRepository, CertificateRepository certificateRepository,
                                 CertificateStatusChangeRepository statusChangeRepository,
                                 CertificateIssueRepository issueRepository, CertificateVerifyRepository verifyRepository,
                                 StudentNotificationRepository notificationRepository,
                                 OnlineVerificationRepository onlineVerificationRepository) {
        this.studentRepository = studentRepository;
        this.certificateRepository = certificateRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.issueRepository = issueRepository;
        this.verifyRepository = verifyRepository;
        this.notificationRepository = notificationRepository;
        this.onlineVerificationRepository = onlineVerificationRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Map<String, Object>> profile(int studentId) {
        Student student = studentRepository.findByStudentId(studentId);
        if (student == null) {
            return Optional.empty();
        }
        List<Certificate> certificates = certificateRepository.findByStudentIdOrderByDateAddedDesc(student);

        List<Map<String, Object>> issues = new ArrayList<>();
        for (CertificateIssue issue : issueRepository.findAllByStudentIdOrderByDateIssuedDesc(student)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("issueId", issue.getIssueId());
            row.put("collectorName", issue.getCollectorName());
            row.put("issuedBy", issue.getUserId() == null ? null : issue.getUserId().getFullName());
            row.put("dateIssued", issue.getDateIssued());
            row.put("hasSignature", issue.getSignature() != null && issue.getSignature().length > 0);
            issues.add(row);
        }

        List<Map<String, Object>> verifications = new ArrayList<>();
        for (CertificateVerify verify : verifyRepository.findAllByStudentOrderByDateVerifiedDesc(student)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("kind", "staff");
            row.put("organization", verify.getOrganization());
            row.put("person", verify.getEmployer());
            row.put("by", verify.getUserId() == null ? null : verify.getUserId().getFullName());
            row.put("date", verify.getDateVerified());
            verifications.add(row);
        }
        for (OnlineVerification online : onlineVerificationRepository.findByStudentIdOrderByCheckedAtDesc(studentId)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("kind", "online");
            row.put("organization", online.getOrganization());
            row.put("person", null);
            row.put("by", null);
            row.put("date", online.getCheckedAt());
            verifications.add(row);
        }
        verifications.sort(Comparator.comparing((Map<String, Object> r) -> (Comparable) r.get("date"),
                Comparator.nullsLast(Comparator.reverseOrder())));

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("student", student);
        profile.put("certificates", certificates);
        profile.put("statusHistory", certificates.isEmpty() ? List.of()
                : statusChangeRepository.findByCertificateInOrderByChangedAtDesc(certificates));
        profile.put("issues", issues);
        profile.put("verifications", verifications);
        profile.put("notifications", notificationRepository.findByStudentOrderByCreatedAtDesc(student));
        return Optional.of(profile);
    }
}
