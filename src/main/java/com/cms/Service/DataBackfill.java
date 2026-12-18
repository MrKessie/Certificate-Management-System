package com.cms.Service;

import com.cms.Enum.CertificateStatus;
import com.cms.Model.Certificate;
import com.cms.Repository.CertificateIssueRepository;
import com.cms.Repository.CertificateRepository;
import com.cms.VerificationCodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * On start-up, gives certificates added before verification codes and statuses existed a code, and a status:
 * "collected" if an issue record exists for the student, otherwise "ready for collection".
 */
@Component
public class DataBackfill implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataBackfill.class);

    private final CertificateRepository certificateRepository;
    private final CertificateIssueRepository issueRepository;

    public DataBackfill(CertificateRepository certificateRepository, CertificateIssueRepository issueRepository) {
        this.certificateRepository = certificateRepository;
        this.issueRepository = issueRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Certificate> certificates = certificateRepository.findByVerificationCodeIsNullOrStatusIsNull();
        for (Certificate certificate : certificates) {
            if (certificate.getVerificationCode() == null) {
                String code;
                do {
                    code = VerificationCodes.generate();
                } while (certificateRepository.findByVerificationCode(code).isPresent());
                certificate.setVerificationCode(code);
            }
            if (certificate.getStatus() == null) {
                boolean issued = certificate.getStudentId() != null && issueRepository.existsByStudentId(certificate.getStudentId());
                certificate.setStatus(issued ? CertificateStatus.COLLECTED : CertificateStatus.READY);
            }
        }
        if (!certificates.isEmpty()) {
            certificateRepository.saveAll(certificates);
            log.info("Gave {} existing certificate(s) a verification code and status", certificates.size());
        }
    }
}
