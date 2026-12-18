package com.cms.Repository;

import com.cms.Model.Certificate;
import com.cms.Model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, Integer> {
    /** The student's latest certificate (a student may have more than one). */
    default Optional<Certificate> findByStudentId(Student studentId) {
        return findByStudentIdOrderByDateAddedDesc(studentId).stream().findFirst();
    }

    boolean existsByCertificatePath(String certificatePath);

    @Query("select c.certificatePath from Certificate c where c.certificatePath is not null")
    List<String> findAllCertificatePaths();

    boolean existsByCertificateId(int certificateId);

    Optional<Certificate> findByVerificationCode(String verificationCode);

    List<Certificate> findByStudentIdOrderByDateAddedDesc(Student studentId);

    List<Certificate> findByVerificationCodeIsNullOrStatusIsNull();

    long countByStatus(com.cms.Enum.CertificateStatus status);

    @Query("select coalesce(max(c.certificateId), 0) from Certificate c")
    int findMaxCertificateId();
}
