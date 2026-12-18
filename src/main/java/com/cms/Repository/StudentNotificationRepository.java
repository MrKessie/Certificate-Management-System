package com.cms.Repository;

import com.cms.Model.Student;
import com.cms.Model.StudentNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentNotificationRepository extends JpaRepository<StudentNotification, Long> {
    List<StudentNotification> findByStudentOrderByCreatedAtDesc(Student student);
}
