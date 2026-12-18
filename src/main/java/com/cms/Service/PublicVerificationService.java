package com.cms.Service;

import com.cms.Model.Certificate;
import com.cms.Model.OnlineVerification;
import com.cms.Repository.CertificateRepository;
import com.cms.Repository.OnlineVerificationRepository;
import com.cms.VerificationCodes;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** The lookup behind the public verification page. Every lookup is recorded. */
@Service
public class PublicVerificationService {

    private final CertificateRepository certificateRepository;
    private final OnlineVerificationRepository verificationRepository;

    public PublicVerificationService(CertificateRepository certificateRepository,
                                     OnlineVerificationRepository verificationRepository) {
        this.certificateRepository = certificateRepository;
        this.verificationRepository = verificationRepository;
    }

    /**
     * Looks a code up and records the check.
     *
     * @return the details an employer may see, or empty if no certificate has that code
     */
    public Optional<Map<String, Object>> verify(String typedCode, String organization, String ip, String userAgent) {
        String code = VerificationCodes.normalise(typedCode);
        Certificate certificate = code == null ? null : certificateRepository.findByVerificationCode(code).orElse(null);
        verificationRepository.save(new OnlineVerification(
                code != null ? code : shorten(typedCode, 40), certificate, shorten(blankToNull(organization), 150),
                shorten(ip, 64), shorten(userAgent, 300)));
        if (certificate == null) {
            return Optional.empty();
        }
        // Only what is printed on the certificate itself: no contact details, no file
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("code", certificate.getVerificationCode());
        details.put("certificateId", certificate.getCertificateId());
        details.put("studentName", certificate.getStudentName());
        details.put("programme", certificate.getProgramme() == null ? null : certificate.getProgramme().getProgrammeName());
        details.put("department", certificate.getDepartment() == null ? null : certificate.getDepartment().getDepartmentName());
        details.put("faculty", certificate.getDepartment() == null || certificate.getDepartment().getFaculty() == null
                ? null : certificate.getDepartment().getFaculty().getFacultyName());
        details.put("academicYear", certificate.getAcademicYear() == null ? null : certificate.getAcademicYear().getAcademicYear());
        details.put("graduateClass", certificate.getGraduateClass());
        return Optional.of(details);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static String shorten(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
