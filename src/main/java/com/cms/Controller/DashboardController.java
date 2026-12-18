package com.cms.Controller;

import com.cms.Service.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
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

    public DashboardController(AcademicYearService academicYearService, FacultyService facultyService, DepartmentService departmentService,
                               StudentService studentService, CertificateService certificateService, ProgrammeService programmeService,
                               CertificateVerifyService certificateVerifyService, CertificateIssueService certificateIssueService, UserService userService) {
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
        return stats;
    }
}
