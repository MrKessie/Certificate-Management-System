package com.cms.Repository;

import com.cms.Model.OnlineVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OnlineVerificationRepository extends JpaRepository<OnlineVerification, Long> {
    List<OnlineVerification> findByStudentIdOrderByCheckedAtDesc(Integer studentId);

    List<OnlineVerification> findByCheckedAtBetweenOrderByCheckedAtDesc(LocalDateTime from, LocalDateTime to);

    List<OnlineVerification> findAllByOrderByCheckedAtDesc();
}
