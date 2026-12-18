package com.cms.Service;

import com.cms.Enum.CertificateStatus;
import com.cms.Model.Certificate;
import com.cms.Model.CertificateStatusChange;
import com.cms.Model.Student;
import com.cms.Model.User;
import com.cms.Repository.CertificateRepository;
import com.cms.Repository.CertificateStatusChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

/** Moves certificates between statuses, keeps their history and tells the student when one is ready. */
@Service
public class CertificateStatusService {

    private final CertificateRepository certificateRepository;
    private final CertificateStatusChangeRepository changeRepository;
    private final StudentNotificationService notificationService;

    public CertificateStatusService(CertificateRepository certificateRepository,
                                    CertificateStatusChangeRepository changeRepository,
                                    StudentNotificationService notificationService) {
        this.certificateRepository = certificateRepository;
        this.changeRepository = changeRepository;
        this.notificationService = notificationService;
    }

    /**
     * Sets a certificate's status. Any move is allowed, so mistakes can be corrected; moving to
     * "ready for collection" notifies the student (once the change is saved).
     *
     * @return false if the certificate already had that status
     */
    @Transactional
    public boolean changeStatus(Certificate certificate, CertificateStatus status, User by, String note) {
        CertificateStatus from = certificate.getStatus();
        if (from == status) {
            return false;
        }
        certificate.setStatus(status);
        certificateRepository.save(certificate);
        String cleanNote = note == null || note.isBlank() ? null : note.trim();
        if (cleanNote != null && cleanNote.length() > 500) {
            cleanNote = cleanNote.substring(0, 500);
        }
        changeRepository.save(new CertificateStatusChange(certificate, from, status, by, cleanNote));
        if (status == CertificateStatus.READY) {
            int id = certificate.getCertificateId();
            afterCommit(() -> notificationService.certificateReady(id));
        }
        return true;
    }

    /** Marks every certificate of a student as collected (called when a certificate is issued). */
    @Transactional
    public void markCollected(Student student, User by, String collectorName) {
        List<Certificate> certificates = certificateRepository.findByStudentIdOrderByDateAddedDesc(student);
        for (Certificate certificate : certificates) {
            changeStatus(certificate, CertificateStatus.COLLECTED, by,
                    collectorName == null || collectorName.isBlank() ? "Issued" : "Issued to " + collectorName.trim());
        }
    }

    /** Runs the task after the current transaction commits, or straight away if there is none. */
    private static void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }
}
