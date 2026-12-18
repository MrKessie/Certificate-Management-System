package com.cms.Repository;

import com.cms.Model.Certificate;
import com.cms.Model.CertificateStatusChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CertificateStatusChangeRepository extends JpaRepository<CertificateStatusChange, Long> {
    List<CertificateStatusChange> findByCertificateInOrderByChangedAtDesc(Collection<Certificate> certificates);
}
