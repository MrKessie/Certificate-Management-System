package com.cms.Service;

import com.cms.Enum.NotificationChannel;
import com.cms.Enum.NotificationOutcome;
import com.cms.Model.Certificate;
import com.cms.Model.Student;
import com.cms.Model.StudentNotification;
import com.cms.Repository.CertificateRepository;
import com.cms.Repository.StudentNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tells students by email and SMS when their certificate is ready for collection. Runs in the background,
 * so a slow mail server never holds up the person changing the status. Every attempt is recorded,
 * including ones skipped because a channel is not set up, so staff can see who was told.
 */
@Service
public class StudentNotificationService {

    private static final Logger log = LoggerFactory.getLogger(StudentNotificationService.class);

    private final CertificateRepository certificateRepository;
    private final StudentNotificationRepository notificationRepository;
    private final MailService mailService;
    private final SmsService smsService;
    private final String institution;
    private final String collectionPoint;

    public StudentNotificationService(CertificateRepository certificateRepository,
                                      StudentNotificationRepository notificationRepository,
                                      MailService mailService, SmsService smsService,
                                      @Value("${cms.notify.institution:University of Education, Winneba}") String institution,
                                      @Value("${cms.notify.collection-point:the Certificate Unit}") String collectionPoint) {
        this.certificateRepository = certificateRepository;
        this.notificationRepository = notificationRepository;
        this.mailService = mailService;
        this.smsService = smsService;
        this.institution = institution;
        this.collectionPoint = collectionPoint;
    }

    @Async
    @Transactional
    public void certificateReady(int certificateId) {
        Certificate certificate = certificateRepository.findById(certificateId).orElse(null);
        if (certificate == null || certificate.getStudentId() == null) {
            return;
        }
        Student student = certificate.getStudentId();
        String name = certificate.getStudentName() != null ? certificate.getStudentName() : student.getStudentName();
        String programme = certificate.getProgramme() == null ? "your programme" : certificate.getProgramme().getProgrammeName();

        String sms = String.format("Dear %s, your %s certificate is ready for collection at %s, %s. Please bring a valid ID.",
                name, programme, collectionPoint, institution);
        String emailBody = String.format("""
                Dear %s,

                Your certificate for %s (student ID %d) is ready for collection at %s, %s.

                Please bring a valid photo ID. If someone else will collect it for you, they need a signed letter \
                from you and a copy of your ID.

                %s
                """, name, programme, student.getStudentId(), collectionPoint, institution, institution);

        sendEmail(student, certificateId, "Your certificate is ready for collection", emailBody);
        sendSms(student, certificateId, sms);
    }

    private void sendEmail(Student student, int certificateId, String subject, String body) {
        String to = student.getEmail() == null ? "" : student.getEmail().trim();
        if (to.isEmpty()) {
            record(student, certificateId, NotificationChannel.EMAIL, null, body, NotificationOutcome.SKIPPED, "No email address on record.");
            return;
        }
        if (!mailService.isEnabled()) {
            record(student, certificateId, NotificationChannel.EMAIL, to, body, NotificationOutcome.SKIPPED, "Email is not set up on the server.");
            return;
        }
        try {
            mailService.send(to, subject, body);
            record(student, certificateId, NotificationChannel.EMAIL, to, body, NotificationOutcome.SENT, null);
        } catch (RuntimeException e) {
            log.warn("Email to student {} failed: {}", student.getStudentId(), e.getMessage());
            record(student, certificateId, NotificationChannel.EMAIL, to, body, NotificationOutcome.FAILED, shorten(e.getMessage()));
        }
    }

    private void sendSms(Student student, int certificateId, String message) {
        String number = SmsService.cleanNumber(student.getPhone());
        if (number == null) {
            record(student, certificateId, NotificationChannel.SMS, student.getPhone(), message, NotificationOutcome.SKIPPED,
                    student.getPhone() == null || student.getPhone().isBlank() ? "No phone number on record." : "The phone number is not valid.");
            return;
        }
        if (!smsService.isEnabled()) {
            record(student, certificateId, NotificationChannel.SMS, number, message, NotificationOutcome.SKIPPED, "SMS is not set up on the server.");
            return;
        }
        try {
            smsService.send(number, message);
            record(student, certificateId, NotificationChannel.SMS, number, message, NotificationOutcome.SENT, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            record(student, certificateId, NotificationChannel.SMS, number, message, NotificationOutcome.FAILED, "Interrupted.");
        } catch (Exception e) {
            log.warn("SMS to student {} failed: {}", student.getStudentId(), e.getMessage());
            record(student, certificateId, NotificationChannel.SMS, number, message, NotificationOutcome.FAILED, shorten(e.getMessage()));
        }
    }

    private void record(Student student, int certificateId, NotificationChannel channel, String recipient, String message,
                        NotificationOutcome outcome, String detail) {
        notificationRepository.save(new StudentNotification(student, certificateId, channel, recipient,
                shorten(message, 1000), outcome, detail));
    }

    private static String shorten(String text) {
        return shorten(text, 500);
    }

    private static String shorten(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
