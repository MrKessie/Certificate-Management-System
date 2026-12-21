package com.cms.Controller;

import com.cms.Enum.CertificateStatus;
import com.cms.Repository.CertificateRepository;

import com.cms.Service.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Totals shown on the dashboard of the React app (available to every signed-in user). */
@RestController
public class DashboardController {

    private final AcademicYearService academicYearService;
    private final FacultyService facultyService;
    private final DepartmentService departmentService;
    private final StudentService studentService;
    private final CertificateService certificateService;
    private final ProgrammeService programmeService;
    private final CertificateVerifyService certificateVerifyService;
    private final CertificateIssueService certificateIssueService;
    private final UserService userService;
    private final CertificateRepository certificateRepository;
    private final ReportService reportService;

    public DashboardController(AcademicYearService academicYearService, FacultyService facultyService, DepartmentService departmentService,
                               StudentService studentService, CertificateService certificateService, ProgrammeService programmeService,
                               CertificateVerifyService certificateVerifyService, CertificateIssueService certificateIssueService, UserService userService,
                               CertificateRepository certificateRepository, ReportService reportService) {
        this.certificateRepository = certificateRepository;
        this.reportService = reportService;
        this.academicYearService = academicYearService;
        this.facultyService = facultyService;
        this.departmentService = departmentService;
        this.studentService = studentService;
        this.certificateService = certificateService;
        this.programmeService = programmeService;
        this.certificateVerifyService = certificateVerifyService;
        this.certificateIssueService = certificateIssueService;
        this.userService = userService;
    }

    @GetMapping("/info/dashboard-stats")
    public Map<String, Object> dashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("academicYears", academicYearService.totalAcademicYears());
        stats.put("faculties", facultyService.totalFaculties());
        stats.put("departments", departmentService.totalDepartments());
        stats.put("programmes", programmeService.totalProgrammes());
        stats.put("students", studentService.totalStudents());
        stats.put("users", userService.totalUsers());
        stats.put("certificates", certificateService.totalCertificates());
        stats.put("issuedCertificates", certificateIssueService.totalCertificatesIssued());
        stats.put("verifiedCertificates", certificateVerifyService.totalVerifiedCertificates());
        // Where the paper certificates are now
        long total = 0;
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (CertificateStatus status : CertificateStatus.values()) {
            long count = certificateRepository.countByStatus(status);
            byStatus.put(status.name(), count);
            total += count;
        }
        stats.put("statusCounts", byStatus);
        stats.put("readyForCollection", byStatus.get(CertificateStatus.READY.name()));
        stats.put("inProgress", total - byStatus.get(CertificateStatus.READY.name()) - byStatus.get(CertificateStatus.COLLECTED.name()));
        // Activity over the last 12 months, for the dashboard charts
        LocalDate today = LocalDate.now();
        Map<String, Object> summary = reportService.summary(today.withDayOfMonth(1).minusMonths(11), today);
        stats.put("monthly", summary == null ? List.of() : summary.getOrDefault("monthly", List.of()));
        return stats;
    }
}
