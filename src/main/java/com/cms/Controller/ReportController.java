package com.cms.Controller;

import com.cms.Model.OnlineVerification;
import com.cms.Repository.OnlineVerificationRepository;
import com.cms.Service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Statistics for administrators (see SecurityConfiguration: /reports/** is admin only). */
@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final OnlineVerificationRepository onlineVerificationRepository;

    public ReportController(ReportService reportService, OnlineVerificationRepository onlineVerificationRepository) {
        this.reportService = reportService;
        this.onlineVerificationRepository = onlineVerificationRepository;
    }

    @GetMapping("/summary")
    public ResponseEntity<?> summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate[] range = range(from, to);
        if (range == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "The start date must be on or before the end date, at most 10 years apart."));
        }
        return ResponseEntity.ok(reportService.summary(range[0], range[1]));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws IOException {
        LocalDate[] range = range(from, to);
        if (range == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"certificate-report-" + range[0] + "-to-" + range[1] + ".xlsx\"")
                .body(reportService.exportExcel(range[0], range[1]));
    }

    @GetMapping("/online-verifications")
    public List<OnlineVerification> onlineVerifications() {
        return onlineVerificationRepository.findAllByOrderByCheckedAtDesc();
    }

    /** Defaults to the last 12 months (this month included). */
    private static LocalDate[] range(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusMonths(11).withDayOfMonth(1);
        if (start.isAfter(end) || start.isBefore(end.minusYears(10))) {
            return null;
        }
        return new LocalDate[]{start, end};
    }
}
